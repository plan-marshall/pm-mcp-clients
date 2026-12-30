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
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.jline.terminal.impl.DumbTerminal;

import de.planmarshall.api.testsupport.FakeRuntimeServer;
import de.planmarshall.api.testsupport.RuntimeFixture;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import picocli.CommandLine;
import picocli.CommandLine.Model.CommandSpec;

/**
 * A refusal names the true cause, the exact next command and nothing that cannot be done, and its
 * exit code tells a wrong line ({@code 2}) from a wrong state ({@code 1})
 * ({@code doc/design/terminal-client/03-dialogues.adoc#refusals},
 * {@code 01-commands.adoc#exit-codes}).
 */
@DisplayName("A refusal names its cause and the next command")
@EnableGeneratorController
class RefusalCauseAndCommandTest {

    private static final String SCOPE_NOT_FOUND = "{\"error\":\"scope_not_found\"}";
    private static final String TARGET_NOT_FOUND = "{\"error\":\"target_not_found\"}";
    /** The ten aspects {@code 01-commands.adoc} names as taking {@code --no-input}. */
    private static final List<String> ASPECTS = List.of("language", "harnesses", "models", "roles", "credentials",
                        "providers", "plan-defaults", "consents", "documents", "cleanup");
    private static final String ENGLISH = "en_US.UTF-8";
    private static final String GERMAN = "de_DE.UTF-8";

    @TempDir
    Path tempDir;

    private RuntimeFixture fixture;
    /** What the runtime says of itself: its version and its web port are any, no test reads them. */
    private final String status = "{\"status\":\"ready\",\"onboarded\":true,\"version\":\""
                        + Generators.integers(0, 9).next() + "." + Generators.integers(0, 99).next() + "."
                        + Generators.integers(0, 99).next() + "\",\"needs_operator\":{},\"web\":{\"enabled\":false,"
                        + "\"port\":" + Generators.integers(1024, 65535).next() + "}}";
    private StringWriter out;
    private StringWriter err;
    private final Map<String, String> extra = new HashMap<>();
    private boolean interactive = true;
    private String terminalType = "xterm-256color";

    @BeforeEach
    void setUp() throws IOException {
        fixture = RuntimeFixture.create();
        out = new StringWriter();
        err = new StringWriter();
    }

    @AfterEach
    void tearDown() throws IOException {
        fixture.close();
    }

    private static String word() {
        return Generators.letterStrings(6, 12).next().toLowerCase(Locale.ROOT);
    }

    /** A runtime that answers the console's own reads and refuses everything else as {@code other} says. */
    private void serve(FakeRuntimeServer.Handler other) throws IOException {
        PmOperatorTest.writeLiveRecord(fixture);
        fixture.start((request, response) -> {
            if ("/api/v1/status".equals(request.target())) {
                response.json(200, status);
            } else if ("/api/v1/reports".equals(request.target())) {
                response.json(200, "{\"unread_count\":0}");
            } else if ("/api/v1/decisions".equals(request.target())) {
                response.json(200, "[]");
            } else {
                other.handle(request, response);
            }
        });
    }

    private void serveNotFound() throws IOException {
        serve((_, response) -> response.send(404, null, SCOPE_NOT_FOUND));
    }

    private int execute(String... args) {
        return executeTyping("", ENGLISH, args);
    }

    private int executeTyping(String input, String language, String... args) {
        var environment = new HashMap<>(fixture.environment());
        environment.put("LANG", language);
        environment.putAll(extra);
        var rendered = new ByteArrayOutputStream();
        DumbTerminal terminal;
        try {
            terminal = new DumbTerminal(terminalType, terminalType,
                                new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)), rendered,
                                StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new AssertionError(e);
        }
        var context = new OperatorContext(environment, tempDir, interactive,
                            ClientEnvironment.capture(environment), () -> terminal, null);
        var code = PmOperator.execute(context, new PrintWriter(out, true), new PrintWriter(err, true), args);
        try {
            terminal.writer().flush();
        } catch (IllegalStateException _) {
            // the verb closed the terminal it owned; what it wrote is in the buffer
        }
        out.append(rendered.toString(StandardCharsets.UTF_8));
        return code;
    }

    private String errText() {
        return TestText.plain(err.toString());
    }

    private String outText() {
        return TestText.plain(out.toString());
    }

    private String errLine() {
        return TestText.unwrapped(errText()).strip();
    }

    @Nested
    @DisplayName("a wrong line")
    class WrongLine {

        @Test
        @DisplayName("a word in the place of a sub-verb is named, not the id behind it (CR2-115)")
        void unknownSubVerbIsNamed() throws Exception {
            serveNotFound();
            var id = word();

            var code = execute("plan", "timeline", id);

            assertAll(
                                () -> assertEquals(2, code, errText()),
                                () -> assertTrue(errText().contains("plan has no command in timeline " + id + "."),
                                                    errText()),
                                () -> assertTrue(errText().contains("pm-operator plan --help lists the commands."),
                                                    errText()),
                                () -> assertFalse(errText().contains(id + " is not accepted"), errText())
            );
        }

        @ParameterizedTest(name = "{0} <id> <word>")
        @ValueSource(strings = {"plan", "epic", "project"})
        @DisplayName("a word behind the id is named with the id, and the id alone is never called a command (R2-M1)")
        void aWordBehindTheIdIsNamed(String verb) throws Exception {
            serveNotFound();
            var id = word();
            var extraWord = word();

            var code = execute(verb, id, extraWord);

            assertAll(
                                () -> assertEquals(2, code, errText()),
                                () -> assertEquals("\u2717 " + verb + " has no command in " + id + " " + extraWord
                                                    + ". \u2192 pm-operator " + verb + " --help lists the commands.", errLine()),
                                () -> assertFalse(errText().contains("has no command " + id + "."), errText())
            );
        }

        @Test
        @DisplayName("a usage error refused before the selector is painted as every other one (R2-N2)")
        void usageErrorBeforeTheSelectorIsPainted() throws Exception {
            serveNotFound();

            var code = execute("config", "set", word(), word(), "--machine", "--project", word());

            assertAll(
                                () -> assertEquals(2, code, errText()),
                                () -> assertTrue(err.toString().contains("\u001B[31m\u2717\u001B[0m "), err.toString())
            );
        }

        @ParameterizedTest(name = "config {0} --project <id>")
        @ValueSource(strings = {"harnesses", "credentials"})
        @DisplayName("an aspect without a project level is a usage error with its help command (CR2-303)")
        void aspectWithoutAProjectLevel(String aspect) throws Exception {
            serveNotFound();
            interactive = false;

            var code = execute("config", aspect, "--project", word());

            assertAll(
                                () -> assertEquals(2, code, errText()),
                                () -> assertEquals("\u2717 " + aspect + " has only the machine level; this setting has no"
                                                    + " project level. \u2192 pm-operator config " + aspect
                                                    + " --help shows what it takes.", errLine())
            );
        }

        @Test
        @DisplayName("--by-others without a document is a usage error with its help command (CR2-303)")
        void byOthersNeedsADocument() throws Exception {
            serveNotFound();

            var code = execute("plan", "add", "--by-others", "--no-input");

            assertAll(
                                () -> assertEquals(2, code, errText()),
                                () -> assertEquals("\u2717 --by-others needs --document. \u2192 pm-operator plan add --help"
                                                    + " shows what it takes.", errLine())
            );
        }

        @Test
        @DisplayName("--copy with --move is a usage error with its help command (CR2-303)")
        void copyAndMoveExcludeEachOther() throws Exception {
            serveNotFound();

            var code = execute("epic", "add", "--copy", "--move", "--no-input");

            assertAll(
                                () -> assertEquals(2, code, errText()),
                                () -> assertEquals("\u2717 --copy and --move exclude each other. \u2192 pm-operator epic add"
                                                    + " --help shows what it takes.", errLine())
            );
        }

        @Test
        @DisplayName("epic instruct without its words is a usage error where no terminal is (CR2-303)")
        void instructNeedsItsWords() throws Exception {
            serveNotFound();
            interactive = false;

            var code = execute("epic", "instruct", word());

            assertAll(
                                () -> assertEquals(2, code, errText()),
                                () -> assertEquals("\u2717 What should change? Give it with --instruction. \u2192 pm-operator"
                                                    + " epic instruct --help shows what it takes.", errLine())
            );
        }

        @Test
        @DisplayName("epic instruct that edits no named plan is a usage error (CR2-303)")
        void instructNeedsThePlanItEdits() throws Exception {
            serveNotFound();

            var code = execute("epic", "instruct", word(), "--instruction", word());

            assertAll(
                                () -> assertEquals(2, code, errText()),
                                () -> assertEquals("\u2717 --plan is required to edit a staged plan. \u2192 pm-operator"
                                                    + " epic instruct --help shows what it takes.", errLine())
            );
        }

        @Test
        @DisplayName("a harness the machine does not know is a usage error where no terminal is (R2-E4)")
        void unknownHarnessIsAUsageError() throws Exception {
            serveNotFound();
            interactive = false;
            var harness = word();

            var code = execute("enrol-harness", harness);

            assertAll(
                                () -> assertEquals(2, code, errText()),
                                () -> assertTrue(errLine().startsWith("\u2717 "), errLine()),
                                () -> assertTrue(errLine().contains(harness), errLine()),
                                () -> assertTrue(errLine().endsWith("\u2192 pm-operator enrol-harness --help shows what it takes."),
                                                    errLine())
            );
        }

        @ParameterizedTest(name = "web devices {0}")
        @ValueSource(strings = {"rename", "revoke"})
        @DisplayName("web devices without what it changes is a usage error where no terminal is (R2-E5)")
        void devicesNeedTheirArgument(String action) throws Exception {
            serveNotFound();
            interactive = false;

            var code = execute("web", "devices", action);

            assertAll(
                                () -> assertEquals(2, code, errText()),
                                () -> assertTrue(errLine().endsWith("\u2192 pm-operator web devices --help shows what it takes."),
                                                    errLine())
            );
        }

        @Test
        @DisplayName("two levels on an act are a usage error where no terminal is, before the gate (R2, order of the checks)")
        void twoLevelsComeBeforeTheGate() throws Exception {
            serveNotFound();
            interactive = false;

            var code = execute("config", "set", word(), word(), "--machine", "--project", ".");

            assertEquals(2, code, errText());
        }

        @Test
        @DisplayName("--json given to a verb that hands it down is a usage error, as a document (R2-E3)")
        void jsonHandedDownIsAUsageError() throws Exception {
            serveNotFound();

            var code = execute("plan", "--json", "report", word());

            assertAll(
                                () -> assertEquals(2, code, errText()),
                                () -> assertTrue(errText().startsWith("{\"error\":"), errText())
            );
        }

        @Test
        @DisplayName("the console names the same word and the help without the program name (CR2-115)")
        void consoleNamesTheUnknownSubVerb() throws Exception {
            serveNotFound();

            var behind = word();

            executeTyping("plan timeline " + behind + "\nexit\n", ENGLISH);

            assertAll(
                                () -> assertTrue(outText().contains("plan has no command in timeline " + behind + "."),
                                                    outText()),
                                () -> assertTrue(outText().contains("\u2192 plan --help lists the commands."), outText()),
                                () -> assertFalse(outText().contains("pm-operator plan --help"), outText())
            );
        }

        @Test
        @DisplayName("an argument too many of a verb without sub-verbs points at what the verb takes (CR2-115)")
        void unknownArgumentPointsAtTheForm() throws Exception {
            serveNotFound();
            var extraWord = word();

            var code = execute("questions", extraWord);

            assertAll(
                                () -> assertEquals(2, code, errText()),
                                () -> assertTrue(errText().contains(extraWord + " is not accepted for questions."),
                                                    errText()),
                                () -> assertTrue(errText().contains("pm-operator questions --help shows what it takes."),
                                                    errText())
            );
        }

        @Test
        @DisplayName("a shell without a completion script is a wrong value: one line, exit 2 (CR2-216)")
        void unknownShellIsAUsageError() throws Exception {
            serveNotFound();
            var shell = word();

            var code = execute("completion", shell);

            assertAll(
                                () -> assertEquals(2, code, errText()),
                                () -> assertEquals("\u2717 " + shell + " is no value for <shell>. \u2192 Use one of: bash, zsh.",
                                                    errLine())
            );
        }

        @Test
        @DisplayName("an action catalogue does not have is a wrong value: exit 2 (CR2-216)")
        void unknownCatalogueActionIsAUsageError() throws Exception {
            serveNotFound();
            var action = word();

            var code = execute("catalogue", word(), action);

            assertAll(
                                () -> assertEquals(2, code, errText()),
                                () -> assertEquals("\u2717 " + action + " is no value for <action>."
                                                    + " \u2192 Use one of: show, set, unset, enable, disable.", errLine())
            );
        }

        @Test
        @DisplayName("a missing argument is said in the interface language with the verb's help (CR2-303)")
        void missingParameterIsGerman() throws Exception {
            serveNotFound();

            var code = executeTyping("", GERMAN, "credentials", "migrate");

            assertAll(
                                () -> assertEquals(2, code, errText()),
                                () -> assertEquals("\u2717 credentials migrate braucht <store>."
                                                    + " \u2192 pm-operator credentials migrate --help zeigt die Form.", errLine()),
                                () -> assertFalse(errText().contains("Missing required parameter"), errText())
            );
        }

        @Test
        @DisplayName("a missing argument is said in English with the verb's help (CR2-303)")
        void missingParameterIsEnglish() throws Exception {
            serveNotFound();

            var code = execute("roles", "show");

            assertAll(
                                () -> assertEquals(2, code, errText()),
                                () -> assertEquals("\u2717 roles show needs <role>."
                                                    + " \u2192 pm-operator roles show --help shows the form.", errLine())
            );
        }

        @Test
        @DisplayName("a value an option cannot take is named with the option (CR2-303)")
        void invalidValueIsNamed() throws Exception {
            serveNotFound();
            var value = word();

            var code = execute("needs", "--page", value);

            assertAll(
                                () -> assertEquals(2, code, errText()),
                                () -> assertEquals("\u2717 " + value + " is no value for --page."
                                                    + " \u2192 Give a whole number.", errLine())
            );
        }
    }

    @Nested
    @DisplayName("a wrong state")
    class WrongState {

        @Test
        @DisplayName("a local refusal prints its own line and no general lines below it (CR2-216)")
        void localRefusalIsOneLine() throws Exception {
            // An answer without candidates is a state this client finds itself: reports read without
            // ids, the case this test had, is a usage error since the merge (CC-076).
            serve((_, response) -> response.json(200, "{}"));

            var code = execute("sweep");

            assertAll(
                                () -> assertEquals(1, code, errText()),
                                () -> assertEquals("\u2717 The runtime did not report the sweep's candidates.", errLine())
            );
        }

        @Test
        @DisplayName("a catalogue the runtime does not hold is named by the word that was typed (CR2-216)")
        void unknownCatalogueIsNamed() throws Exception {
            serve((_, response) -> response.send(404, null, TARGET_NOT_FOUND));
            var name = word();

            var code = execute("catalogue", name, "show");

            assertAll(
                                () -> assertEquals(1, code, errText()),
                                () -> assertTrue(errText().contains("\u2717 No catalogue called " + name), errText()),
                                () -> assertFalse(errText().contains("device, credential"), errText())
            );
        }

        @ParameterizedTest(name = "roles {0}")
        @ValueSource(strings = {"show", "qualify"})
        @DisplayName("a roles request the runtime does not know is not a role that is missing (CR2-217)")
        void rolesRouteMissingIsNotARoleNotFound(String verb) throws Exception {
            serve((_, response) -> response.send(404, null, ""));
            var role = word();

            var code = execute("roles", verb, role);

            assertAll(
                                () -> assertEquals(1, code, errText()),
                                () -> assertTrue(errText().contains("This runtime does not know the request"), errText()),
                                () -> assertFalse(errText().contains("not found."), errText()),
                                () -> assertFalse(errText().contains("No role called"), errText())
            );
        }

        @ParameterizedTest(name = "roles {0}")
        @ValueSource(strings = {"show", "qualify"})
        @DisplayName("a role missing from the roles that were read is named with the listing command (CR2-217)")
        void roleNotFoundNamesTheList(String verb) throws Exception {
            serveNotFound();
            var role = word();

            var code = execute("roles", verb, role);

            assertAll(
                                () -> assertEquals(1, code, errText()),
                                () -> assertTrue(errText().contains("\u2717 No role called " + role), errText()),
                                () -> assertTrue(errText().contains("\u2192 pm-operator roles list shows them."), errText())
            );
        }

        @Test
        @DisplayName("a code this client does not know is printed with its status, and no details are promised"
                            + " (CR2-272)")
        void unknownCodeIsPrinted() throws Exception {
            var code = "x_" + word();
            serve((_, response) -> response.send(409, null, "{\"error\":\"" + code + "\"}"));

            var exit = execute("sweep");

            assertAll(
                                () -> assertEquals(1, exit, errText()),
                                () -> assertTrue(errText().contains("Its code is " + code
                                                    + " (status 409); this client does not know it."), errText()),
                                () -> assertTrue(TestText.unwrapped(errText()).contains("\u2192 pm-operator --version and"
                                                    + " pm-operator status show both versions; update the older one."), errText()),
                                () -> assertFalse(errText().contains("look at the details"), errText())
            );
        }

        @Test
        @DisplayName("plan <unknown> as a shell command names the listing verbs with the program (CR2-304)")
        void shellFixNamesTheProgram() throws Exception {
            serveNotFound();
            var id = word();

            var code = execute("plan", id);

            assertAll(
                                () -> assertEquals(1, code, errText()),
                                () -> assertTrue(errText().contains("No plan called " + id), errText()),
                                () -> assertTrue(TestText.unwrapped(errText()).contains(
                                                    "list the plans with pm-operator plans or pm-operator needs."), errText())
            );
        }

        @Test
        @DisplayName("plan <unknown> typed in the console names the verbs as they are typed there (CR2-304)")
        void consoleFixNamesTheBareVerb() throws Exception {
            serveNotFound();
            var id = word();

            executeTyping("plan " + id + " --print\nexit\n", ENGLISH);

            assertAll(
                                () -> assertTrue(outText().contains("No plan called " + id), outText()),
                                () -> assertTrue(TestText.unwrapped(outText()).contains("list the plans with plans or needs."),
                                                    outText()),
                                () -> assertFalse(outText().contains("pm-operator plans"), outText())
            );
        }

        @Test
        @DisplayName("the selector's refusal on a --json run is the error document, never a human line (R2-N5)")
        void selectorRefusesAsADocument() throws Exception {
            serveNotFound();

            var code = execute("plans", "--project", "?", "--json");

            assertAll(
                                () -> assertEquals(3, code, errText()),
                                () -> assertTrue(errText().startsWith("{\"error\":\"refused\",\"message\":\""), errText()),
                                () -> assertFalse(errText().contains("\u2717"), errText())
            );
        }

        @Test
        @DisplayName("a refusal a verb renders itself names its commands as they are typed in the console (R2-N3)")
        void consoleFixOfAVerbsOwnRender() throws Exception {
            var code = "x_" + word();
            serve((_, response) -> response.send(404, null, "{\"error\":\"" + code + "\"}"));

            executeTyping("plan " + word() + " --print\nexit\n", ENGLISH);

            assertAll(
                                () -> assertTrue(TestText.unwrapped(outText()).contains(
                                                    "pm-operator --version and status show both versions"), outText()),
                                () -> assertFalse(TestText.unwrapped(outText()).contains("pm-operator status show"), outText())
            );
        }

        @Test
        @DisplayName("epic <unknown> names the epic and the command that lists the epics (CR2-159)")
        void unknownEpicIsNamed() throws Exception {
            serveNotFound();
            var id = word();

            var code = execute("epic", id);

            assertAll(
                                () -> assertEquals(1, code, errText()),
                                () -> assertTrue(errText().contains("\u2717 No epic called " + id), errText()),
                                () -> assertTrue(TestText.unwrapped(errText()).contains(
                                                                        "\u2192 Check the id, or list the epics with pm-operator status --by epic."),
                                                    errText()),
                                () -> assertFalse(errText().contains("This entry does not exist"), errText())
            );
        }

        @Test
        @DisplayName("reports open <unknown> names the report and the listing verb (CR2-159)")
        void unknownReportIsNamed() throws Exception {
            serveNotFound();
            var id = "rep-" + word();

            var code = execute("reports", "open", id);

            assertAll(
                                () -> assertEquals(1, code, errText()),
                                () -> assertTrue(TestText.unwrapped(errText()).contains("\u2717 " + id
                                                                        + " is no report of this machine; pm-operator reports lists the unread ones."),
                                                    errText()),
                                () -> assertFalse(errText().contains("This entry does not exist"), errText())
            );
        }

        @Test
        @DisplayName("project <unknown> names the project and the listing verb (CR2-159)")
        void unknownProjectIsNamed() throws Exception {
            serve((_, response) -> response.send(404, null, ""));
            var id = word();

            var code = execute("project", id);

            assertAll(
                                () -> assertEquals(1, code, errText()),
                                () -> assertTrue(errText().contains("\u2717 No project called " + id), errText()),
                                () -> assertTrue(TestText.unwrapped(errText()).contains(
                                                    "\u2192 Check the id, or list the projects with pm-operator projects."), errText())
            );
        }

        @Test
        @DisplayName("project add without its choice says which option answers it (CR2-303)")
        void missingChoiceNamesTheOption() throws Exception {
            serveNotFound();

            var code = execute("project", "add", "--no-input");

            assertAll(
                                () -> assertEquals(3, code, errText()),
                                () -> assertTrue(outText().lines().anyMatch("Needs a choice: --pilot"::equals), outText()),
                                () -> assertEquals("", errLine())
            );
        }

        @ParameterizedTest(name = "project {0} --no-input")
        @CsvSource(delimiter = '|', textBlock = """
                            release %s             | --reason
                            release %s --reason %s | --yes
                            unenrol %s             | --yes
                            """)
        @DisplayName("a missing reason or confirmation is the one line of a choice, on stdout, exit 3 (CR2-303, R2-N1)")
        void missingConfirmationIsAChoice(String form, String option) throws Exception {
            serveNotFound();
            var words = new ArrayList<>(List.of("project"));
            words.addAll(List.of(form.formatted(word(), word()).split(" ")));
            words.add("--no-input");

            var code = execute(words.toArray(String[]::new));

            assertAll(
                                () -> assertEquals(3, code, errText()),
                                () -> assertTrue(outText().lines().anyMatch(("Needs a choice: " + option)::equals), outText()),
                                () -> assertEquals("", errLine())
            );
        }

        @Test
        @DisplayName("a store accept-edit does not find is a refusal with the command that helps (CR2-303)")
        void unknownStoreIsARefusal() throws Exception {
            serveNotFound();
            var store = word();

            var code = execute("accept-edit", "workspace", store, "--project", word());

            assertAll(
                                () -> assertEquals(1, code, errText()),
                                () -> assertTrue(errText().contains("\u2717 No store at " + store), errText()),
                                () -> assertTrue(TestText.unwrapped(errText()).contains(
                                                    "\u2192 pm-operator accept-edit --help shows where the stores are."), errText())
            );
        }
    }

    @Nested
    @DisplayName("without a runtime or a terminal")
    class WithoutRuntimeOrTerminal {

        /**
         * @return the aspects as the command tree registers them: every sub-verb of {@code config}
         *         that is named by its word alone and takes no argument of its own
         */
        static List<String> aspects() {
            var environment = Map.of("LANG", ENGLISH);
            var context = new OperatorContext(environment, Path.of(System.getProperty("java.io.tmpdir")), false,
                                ClientEnvironment.capture(environment),
                                null, null);
            var config = PmOperator.rootCommandLine(context, new PrintWriter(new StringWriter()),
                                new PrintWriter(new StringWriter())).getSubcommands().get("config");
            return config.getSubcommands().values().stream().map(CommandLine::getCommandSpec)
                                .filter(spec -> spec.positionalParameters().isEmpty()).map(CommandSpec::name).toList();
        }

        @Test
        @DisplayName("the aspects the command tree registers are the ten the design names (CR2-218)")
        void theAspectsAreTheDesigns() {
            assertEquals(ASPECTS, aspects());
        }

        @ParameterizedTest(name = "config {0} --no-input")
        @MethodSource("aspects")
        @DisplayName("every aspect of config takes --no-input (CR2-218)")
        void everyAspectTakesNoInput(String aspect) throws Exception {
            serve((_, response) -> response.send(404, null, ""));

            var code = execute("config", aspect, "--no-input");

            assertAll(
                                () -> assertNotEquals(2, code, errText()),
                                () -> assertFalse(errText().contains("--no-input is not an option"), errText())
            );
        }

        @Test
        @DisplayName("a project setup that meets no runtime does not blame the setup (CR2-328)")
        void setupWithoutARuntimeDoesNotBlameTheSetup() throws Exception {
            PmOperatorTest.writeLiveRecord(fixture);
            fixture.start((_, response) -> response.send(404, null, "")).close();
            var id = word();

            var code = execute("project", "setup", id);

            assertAll(
                                () -> assertEquals(1, code, errText()),
                                () -> assertEquals("\u2717 The runtime is not running. pm-operator runtime start starts it.",
                                                    errLine())
            );
        }

        @Test
        @DisplayName("status without a runtime names the command that starts it (CR2-328)")
        void statusNamesTheStart() {
            interactive = false;

            var code = execute("status");

            assertAll(
                                () -> assertEquals(0, code, errText()),
                                () -> assertEquals(List.of("runtime   not running",
                                                                        "The runtime is not running. pm-operator runtime start starts it."),
                                                    outText().strip().lines().toList())
            );
        }

        @Test
        @DisplayName("the bare program without a terminal says so on stderr and exits 4 (CR2-306)")
        void bareProgramWithoutATerminal() throws Exception {
            serveNotFound();
            interactive = false;

            var code = execute();

            assertAll(
                                () -> assertEquals(4, code, errText()),
                                () -> assertEquals("\u2717 The console needs an interactive terminal. pm-operator status prints the"
                                                    + " running work, pm-operator --help lists the verbs.", errLine()),
                                () -> assertEquals("", outText().strip())
            );
        }

        @Test
        @DisplayName("--tui on a terminal that cannot draw the view says why, as plans does (CR2-305)")
        void tuiOnADumbTerminalSaysWhy() throws Exception {
            serveNotFound();
            terminalType = "dumb";
            extra.put("TERM", "dumb");

            var code = execute("--tui");

            assertAll(
                                () -> assertTrue(errLine().startsWith("This terminal cannot draw the full-screen view"
                                                    + " (dumb terminal); here is the scrollback instead."), errLine()),
                                () -> assertFalse(outText().contains("pm "), outText()),
                                () -> assertNotEquals(2, code)
            );
        }

        @Test
        @DisplayName("plan <id> without a terminal says why no view opens, and --print says nothing (CR2-353)")
        void planInAPipeSaysWhy() throws Exception {
            var id = word();
            var tree = "{\"plan_id\":\"" + id + "\",\"current_phase\":\"execute\",\"phase_state\":\"running\","
                                + "\"nodes\":[]}";
            serve((request, response) -> {
                if (request.target().startsWith("/api/v1/plans/" + id + "/process")) {
                    response.json(200, tree);
                } else {
                    response.send(404, null, SCOPE_NOT_FOUND);
                }
            });
            interactive = false;

            var code = execute("plan", id);
            var said = errLine();
            err.getBuffer().setLength(0);
            var printed = execute("plan", id, "--print");

            assertAll(
                                () -> assertEquals(0, code, said),
                                () -> assertEquals("The full-screen view needs an interactive terminal; here is the scrollback"
                                                    + " instead.", said),
                                () -> assertEquals(0, printed, errText()),
                                () -> assertEquals("", errLine())
            );
        }

        @Test
        @DisplayName("the German gate refusal is a German sentence and names the whole act (CR2-397)")
        void germanGateNamesTheWholeAct() throws Exception {
            PmOperatorTest.writeLiveRecord(fixture);
            extra.put("CLAUDECODE", "1");

            var code = executeTyping("", GERMAN, "runtime", "stop");

            assertAll(
                                () -> assertEquals(4, code, errText()),
                                () -> assertTrue(errText().contains(
                                                    "\u2717 Hier werden keine Bedienhandlungen angenommen: runtime stop"), errText()),
                                () -> assertFalse(errText().contains("Operatorische"), errText())
            );
        }
    }

    @Nested
    @DisplayName("what the form of a refusal still owes")
    class FormOfARefusal {

        @Test
        @DisplayName("a wrong number of arguments is the one marked line with the verb's help, in the shell")
        void wrongCountIsMarked() throws Exception {
            serveNotFound();

            var code = execute("catalogue", word(), "set");

            assertAll(
                                () -> assertEquals(2, code, errText()),
                                () -> assertEquals("\u2717 The catalogue set action needs its arguments: <key> [<member> <value>]"
                                                    + " \u2192 pm-operator catalogue --help shows what it takes.", errLine())
            );
        }

        @Test
        @DisplayName("a wrong number of arguments is a wrong line whatever the machine is in: exit 2 without a terminal")
        void wrongCountIsRefusedBeforeTheOperatorIsChecked() throws Exception {
            serveNotFound();
            interactive = false;

            var code = execute("catalogue", word(), "unset", word());

            assertAll(
                                () -> assertEquals(2, code, errText()),
                                () -> assertTrue(errLine().startsWith("\u2717 The catalogue unset action needs its arguments"),
                                                    errLine())
            );
        }

        @Test
        @DisplayName("a wrong number of arguments names the bare verb inside the console")
        void wrongCountInTheConsole() throws Exception {
            serveNotFound();

            executeTyping("catalogue " + word() + " enable\nexit\n", ENGLISH);

            assertAll(
                                () -> assertTrue(TestText.unwrapped(outText()).contains(
                                                    "\u2717 The catalogue enable action needs its arguments: <key> [<member> <value>]"
                                                                        + " \u2192 catalogue --help shows what it takes."), outText()),
                                () -> assertFalse(outText().contains("pm-operator catalogue --help"), outText())
            );
        }

        @Test
        @DisplayName("the name the operator typed stays whole in the console, also where it holds the program's name")
        void typedNameKeepsTheProgramsName() throws Exception {
            serve((_, response) -> response.send(404, null, TARGET_NOT_FOUND));
            var name = "pm-operator " + word();

            executeTyping("catalogue \"" + name + "\" show\nexit\n", ENGLISH);

            assertAll(
                                () -> assertTrue(TestText.unwrapped(outText()).contains("\u2717 No catalogue called " + name + " "),
                                                    outText()),
                                () -> assertTrue(TestText.unwrapped(outText()).contains(
                                                    "\u2192 Check the name; catalogue --help shows the form."), outText())
            );
        }

        @Test
        @DisplayName("a sub-verb's name behind -- is the id: the word too many is the one refused")
        void registeredNameBehindTheSeparatorIsTheId() throws Exception {
            serveNotFound();
            var extraWord = word();

            var code = execute("plan", "--", "cancel", extraWord);

            assertAll(
                                () -> assertEquals(2, code, errText()),
                                () -> assertEquals("\u2717 " + extraWord + " is not accepted for plan."
                                                    + " \u2192 pm-operator plan --help shows what it takes.", errLine())
            );
        }

        @Test
        @DisplayName("--tui where no terminal can be opened says why before the tree, as plans does")
        void tuiWithoutATerminalToOpenSaysWhy() throws Exception {
            serveNotFound();
            var environment = new HashMap<>(fixture.environment());
            environment.put("LANG", ENGLISH);
            var context = new OperatorContext(environment, tempDir, true, ClientEnvironment.capture(environment),
                                () -> {
                                    throw new IOException(word());
                                }, null);

            var code = PmOperator.execute(context, new PrintWriter(out, true), new PrintWriter(err, true), "--tui");

            assertAll(
                                () -> assertTrue(errLine().startsWith("The full-screen view needs an interactive terminal;"
                                                    + " here is the scrollback instead."), errLine()),
                                () -> assertNotEquals(2, code)
            );
        }
    }
}
