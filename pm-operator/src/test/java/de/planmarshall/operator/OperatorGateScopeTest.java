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
import static org.junit.jupiter.api.Assertions.assertThrows;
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
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.jline.terminal.impl.DumbTerminal;

import de.planmarshall.api.control.ReviewItemAction;
import de.planmarshall.api.host.HostDetection;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.resource.AcceptEditRequest;
import de.planmarshall.api.resource.StoreDigestComparison;
import de.planmarshall.api.testsupport.FakeRuntimeServer;
import de.planmarshall.api.testsupport.RuntimeFixture;
import de.planmarshall.operator.actions.WorkActionsClient;
import de.planmarshall.operator.dialogue.OnboardingSource;
import de.planmarshall.operator.dialogue.ProjectOnboardingSource;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import picocli.CommandLine;

/**
 * The operator gate on act paths (PM-SEC-3, CLI-CC-S-02): with a coding-agent marker set, the
 * read-only verbs run and the act verbs refuse with exit code {@code 4} and the catalogue text.
 *
 * <p>Every row of the two matrices is one verb of the client. A read-only row runs in a
 * non-interactive context, so no verb can open a dialogue; an act row runs in an interactive one,
 * so the agent marker alone decides, and it runs under the marker of every host; the runtime
 * receives no request of them. A read-only row carries {@code CLAUDECODE=1}. "Runs" means the gate did not
 * refuse the read: the runtime behind it is a fake that answers {@code {}}, so a verb that needs a
 * field it does not get may still fail for that reason.
 */
@DisplayName("the operator gate on act paths")
@EnableGeneratorController
class OperatorGateScopeTest {

    private static final String AGENT = "CLAUDECODE";

    /**
     * The verbs of the command tree that neither matrix holds: {@code runtime start} runs without the
     * operator checks by design, {@code web qr} says in the shell what to do instead,
     * {@code completion} prints the script of the command tree, and the others print their usage when
     * no subcommand follows them.
     */
    private static final Set<String> WITHOUT_A_ROW = Set.of("runtime start", "web qr", "completion",
                        "accept-edit", "client", "credentials", "lesson", "recipe", "runtime");

    private RuntimeFixture fixture;
    private FakeRuntimeServer server;

    @BeforeEach
    void setUp() throws IOException {
        fixture = RuntimeFixture.create();
        PmOperatorTest.writeLiveRecord(fixture);
        server = fixture.start((request, response) -> response.json(200, "{}"));
    }

    @AfterEach
    void tearDown() throws IOException {
        server.close();
        fixture.close();
    }

    /** The read-only verbs of the client: they read, they send nothing. */
    static List<Arguments> readOnlyVerbs() {
        var plan = workId("plan");
        var epic = workId("epic");
        return asArguments(
                            new String[]{"questions"},
                            new String[]{"status"},
                            new String[]{"needs"},
                            new String[]{"find", plan, "--print"},
                            new String[]{"sweep"},
                            new String[]{"plans"},
                            new String[]{"system"},
                            new String[]{"drain"},
                            new String[]{"client", "status"},
                            new String[]{"reports"},
                            new String[]{"reports", "--older"},
                            new String[]{"projects", "--list"},
                            new String[]{"plan", plan, "--print"},
                            new String[]{"plan", "report", plan},
                            new String[]{"plan", "settings", plan},
                            new String[]{"plan", "findings", plan},
                            new String[]{"plan", "watches", plan},
                            new String[]{"epic", epic},
                            new String[]{"epic", "findings", epic},
                            new String[]{"epic", "watches", epic},
                            new String[]{"roles"},
                            new String[]{"roles", "list"},
                            new String[]{"roles", "show", "implementer"},
                            new String[]{"config"},
                            new String[]{"config", "show"},
                            new String[]{"config", "check"},
                            new String[]{"catalogue", "domains", "show"},
                            new String[]{"credentials", "status", "github"},
                            new String[]{"web"},
                            new String[]{"web", "devices"},
                            new String[]{"project", "pm-mcp-clients"},
                            new String[]{"runtime", "upgrade", "--check"},
                            new String[]{"runtime", "upgrade", "--notes"},
                            new String[]{"lesson", "check", lessonId(), "--project", "pm-mcp-clients"});
    }

    /** The act verbs of the client: each of them sends or changes something. */
    static List<Arguments> actVerbs() {
        var plan = workId("plan");
        var epic = workId("epic");
        var description = "description-" + Generators.integers(100, 999).next();
        var reason = "reason-" + Generators.integers(100, 999).next();
        var pullRequest = String.valueOf(Generators.integers(1, 9_999).next());
        var lesson = lessonId();
        var key = "custom." + Generators.letterStrings(4, 8).next();
        return asArguments(
                            new String[]{"answer", "Q-007"},
                            new String[]{"plan", "add", "--project", "pm-mcp-clients", "--description", description},
                            new String[]{"plan", "chat", plan},
                            new String[]{"plan", "pause", plan, "--now"},
                            new String[]{"plan", "start", plan},
                            new String[]{"plan", "cancel", plan, "--reason", reason},
                            new String[]{"plan", "abandon", plan, "--reason", reason},
                            new String[]{"plan", "resolve", plan, "HLD-0001", "--act", "resume"},
                            new String[]{"plan", "settings", plan, "--set", "models.plan=opus"},
                            new String[]{"epic", "next", epic},
                            new String[]{"epic", "add", "--project", "pm-mcp-clients", "--description", description},
                            new String[]{"epic", "archive", epic},
                            new String[]{"epic", "cancel", epic, "--reason", reason},
                            new String[]{"epic", "chat", epic},
                            new String[]{"epic", "decompose", epic},
                            new String[]{"epic", "review", epic, "--agree"},
                            new String[]{"epic", "instruct", epic, "--plan", plan,
                                                "--instruction", "change it"},
                            new String[]{"project", "add", ".", "--pilot"},
                            new String[]{"enrol-harness", "claude", "--yes"},
                            new String[]{"accept-edit", "enrolment", "pm-mcp-clients"},
                            new String[]{"accept-edit", "workspace", "grants.jsonl", "--project", "pm-mcp-clients"},
                            new String[]{"accept-edit", "plan", plan, "plan.json", "--project", "pm-mcp-clients"},
                            new String[]{"accept-edit", "epic", epic, "epic.json", "--project",
                                                "pm-mcp-clients"},
                            new String[]{"accept-edit", "lesson", lesson, "--project", "pm-mcp-clients"},
                            new String[]{"accept-edit", "entry", workId("entry"), "--project", "pm-mcp-clients"},
                            new String[]{"epic", "auto", epic, "on"},
                            new String[]{"lesson", "release", "--lesson", lesson},
                            new String[]{"credentials", "verify", "github"},
                            new String[]{"credentials", "migrate", "file"},
                            new String[]{"config", "harnesses"},
                            new String[]{"config", "models"},
                            new String[]{"config", "roles"},
                            new String[]{"config", "credentials"},
                            new String[]{"config", "providers"},
                            new String[]{"config", "plan-defaults"},
                            new String[]{"config", "cleanup", "--plans", "30", "--yes"},
                            new String[]{"runtime", "install"},
                            new String[]{"runtime", "uninstall"},
                            new String[]{"client", "update", "claude"},
                            new String[]{"credentials", "rotate", "github"},
                            new String[]{"credentials", "remove", "github", "--yes"},
                            new String[]{"credentials", "set", "github", "--kind", "fine-grained"},
                            new String[]{"config", "set", key, "on"},
                            new String[]{"config", "unset", key},
                            new String[]{"config", "language", "--interface", "de"},
                            new String[]{"config", "consents"},
                            new String[]{"config", "documents", "--mode", "copy"},
                            new String[]{"catalogue", "domains", "set", "java", "implementation", "gradle", "--yes"},
                            new String[]{"catalogue", "domains", "unset", "java", "ecosystem"},
                            new String[]{"catalogue", "domains", "enable", "java"},
                            new String[]{"catalogue", "domains", "disable", "java"},
                            new String[]{"cleanup"},
                            new String[]{"cleanup", "--delete", "--yes"},
                            new String[]{"cleanup", "--kept"},
                            new String[]{"cleanup", "--release", "1"},
                            new String[]{"sweep", "--apply"},
                            new String[]{"runtime", "stop"},
                            new String[]{"runtime", "restart"},
                            new String[]{"runtime", "upgrade"},
                            new String[]{"runtime", "upgrade", "--withdraw"},
                            new String[]{"web", "enable"},
                            new String[]{"web", "disable"},
                            new String[]{"web", "pair"},
                            new String[]{"web", "open"},
                            new String[]{"web", "devices", "revoke", "dev-1"},
                            new String[]{"web", "devices", "revoke", "--all"},
                            new String[]{"web", "devices", "rename", "dev-1", "laptop"},
                            new String[]{"web", "devices", "listener-off"},
                            new String[]{"reports", "read", "--all"},
                            new String[]{"reports", "open", "rep-0142"},
                            new String[]{"roles", "qualify", "implementer", "--yes"},
                            new String[]{"project", "setup", "my-service"},
                            new String[]{"project", "add", "."},
                            new String[]{"project", "favourite", "my-service"},
                            new String[]{"project", "release", "my-service", "--reason", "archived", "--yes"},
                            new String[]{"project", "unenrol", "my-service", "--yes"},
                            new String[]{"recipe", "run", "--project", "pm-mcp-clients"},
                            new String[]{"client", "install", "claude"},
                            new String[]{"client", "remove", "claude"},
                            new String[]{"plan", "add", "--project", "pm-mcp-clients", "--pull-request", pullRequest},
                            new String[]{"plan", "add", "--project", "pm-mcp-clients", "--local-changes"});
    }

    /** @return the id of a plan or an epic; its prefix keeps it apart from the name of a subcommand */
    private static String workId(String kind) {
        return kind + "-" + Generators.letterStrings(5, 12).next().toLowerCase(Locale.ROOT);
    }

    private static String lessonId() {
        return "les-%04d".formatted(Generators.integers(1, 9_999).next());
    }

    /**
     * @return every variable the gate refuses with the value it asks for, read from the definitions the
     *         gate itself reads, and one more name with the prefix of Codex; that the known names are among
     *         them is the subject of {@link OperatorGateTest}
     */
    private Map<String, String> hostMarkers() {
        var harnesses = OperatorGate.harnessesFor(fixture.environment());
        var markers = new TreeMap<String, String>();
        Stream.concat(harnesses.stream().flatMap(harness -> OperatorGate.signalsOf(harness.client(), harnesses).stream()),
                            HostDetection.UNMAPPED_AGENT_SIGNALS.stream())
                            .forEach(signal -> markers.put(signal.variable(),
                                                Objects.requireNonNullElse(signal.requiredValue(), "1")));
        markers.put(OperatorGate.CODEX_PREFIX + Generators.letterStrings(8, 12).next().toUpperCase(Locale.ROOT), "1");
        return markers;
    }

    /**
     * @param verbs the verb rows
     * @return one argument set per row, the whole argument vector as its single argument
     */
    private static List<Arguments> asArguments(String[]... verbs) {
        var rows = new ArrayList<Arguments>();
        for (var verb : verbs) {
            rows.add(Arguments.of((Object) verb));
        }
        return rows;
    }

    @ParameterizedTest
    @MethodSource("readOnlyVerbs")
    @DisplayName("a read-only verb runs with a coding-agent marker set")
    void readOnlyVerbRuns(String[] args) {
        var result = run(false, args);

        assertNotEquals(OperatorGate.EXIT_OPERATOR_CHECKS, result.code(),
                            String.join(" ", args) + " was refused: " + result.err());
        assertFalse(result.err().contains(refusalText("en")),
                            String.join(" ", args) + " was refused: " + result.err());
    }

    @ParameterizedTest
    @MethodSource("actVerbs")
    @DisplayName("an act verb refuses under the marker of every host, names it, and sends nothing")
    void actVerbRefuses(String[] args) {
        assertAll(String.join(" ", args), hostMarkers().entrySet().stream().map(marker -> () -> {
            var result = runWith(fixture, Map.of(marker.getKey(), marker.getValue()), true, "", args);

            assertEquals(OperatorGate.EXIT_OPERATOR_CHECKS, result.code(), marker + ": " + result.err());
            assertTrue(TestText.plain(result.err()).contains(marker.getKey() + " is set"), result.err());
            assertEquals(List.of(), server.requests(), marker + ": sent before it refused");
        }));
    }

    @ParameterizedTest
    @MethodSource("actVerbs")
    @DisplayName("an act verb refuses without a terminal and sends nothing")
    void actVerbRefusesWithoutTerminal(String[] args) {
        var result = runWith("UNMARKED", false, args);

        assertAll(String.join(" ", args),
                            () -> assertEquals(OperatorGate.EXIT_OPERATOR_CHECKS, result.code(), result.err()),
                            () -> assertEquals(List.of(), server.requests(), "sent before it refused"));
    }

    @ParameterizedTest
    @MethodSource("actVerbs")
    @DisplayName("without a runtime a refused act verb starts none and writes nothing")
    void refusedActVerbStartsNoRuntime(String[] args) throws Exception {
        try (var untouched = RuntimeFixture.create()) {
            var result = runWith(untouched, Map.of(AGENT, "1"), true, "", args);

            assertAll(String.join(" ", args),
                                () -> assertEquals(OperatorGate.EXIT_OPERATOR_CHECKS, result.code(), result.err()),
                                () -> assertFalse(Files.exists(untouched.base()), "created the machine root"));
        }
    }

    /**
     * The act verbs that take a project, with the project left for the client to find: {@code .} is the
     * one of the working directory and {@code ?} asks. Both are resolved before the verb runs.
     */
    static Stream<Arguments> actVerbsWithOpenProject() {
        var environment = Map.<String, String>of();
        var root = PmOperator.rootCommandLine(new OperatorContext(environment, Path.of(""), false,
                                                ClientEnvironment.capture(environment)), new PrintWriter(new StringWriter()),
                            new PrintWriter(new StringWriter()));
        return actVerbs().stream().map(row -> (String[]) row.get()[0])
                            .filter(row -> root.parseArgs(row).asCommandLineList().getLast().getCommandSpec().optionsMap()
                                                .containsKey("--project"))
                            .filter(row -> !hasOnlyTheMachineLevel(row))
                            .flatMap(row -> Stream.of(".", "?").map(project -> withProject(row, project)))
                            .map(row -> Arguments.of((Object) row));
    }

    /** Whether the verb takes {@code --project} only to refuse it: such a line is wrong before any check. */
    private static boolean hasOnlyTheMachineLevel(String[] row) {
        return "config".equals(row[0]) && Set.of("harnesses", "credentials").contains(row[1]);
    }

    private static String[] withProject(String[] row, String project) {
        var args = new ArrayList<>(List.of(row));
        var named = args.indexOf("--project");
        if (named >= 0) {
            args.remove(named + 1);
            args.remove(named);
        }
        args.addAll(List.of("--project", project));
        return args.toArray(String[]::new);
    }

    @ParameterizedTest
    @MethodSource("actVerbsWithOpenProject")
    @DisplayName("an act verb refuses before the client looks for its project")
    void actVerbRefusesBeforeItsProjectIsResolved(String[] args) throws Exception {
        var result = run(true, args);

        assertAll(String.join(" ", args),
                            () -> assertEquals(OperatorGate.EXIT_OPERATOR_CHECKS, result.code(), result.err()),
                            () -> assertTrue(TestText.plain(result.err()).contains(AGENT + " is set"), result.err()),
                            () -> assertEquals(List.of(), server.requests(), "read the projects before it refused"));
        try (var untouched = RuntimeFixture.create()) {
            runWith(untouched, Map.of(AGENT, "1"), true, "", args);

            assertFalse(Files.exists(untouched.base()), String.join(" ", args) + " started a runtime");
        }
    }

    @ParameterizedTest
    @MethodSource("actVerbsWithOpenProject")
    @DisplayName("the same verb without a marker reads the projects first (matched control)")
    void actVerbResolvesItsProjectWhereTheGatePermits(String[] args) {
        runWith("UNMARKED", true, args);

        assertTrue(server.requests().getFirst().target().startsWith("/api/v1/projects"), String.join(" ", args));
    }

    @ParameterizedTest
    @MethodSource("actVerbsWithOpenProject")
    @DisplayName("an act verb without a terminal is refused as an act, also where the client cannot ask for its project")
    void actVerbWithOpenProjectRefusesWithoutTerminal(String[] args) {
        actVerbRefusesWithoutTerminal(args);
    }

    @Test
    @DisplayName("an act that must not ask is refused as an act under a marker; without one it needs the project")
    void actThatMustNotAskIsRefusedFirst() {
        var refused = run(true, "plan", "add", "--project", "?", "--no-input");
        var permitted = runWith("UNMARKED", true, "plan", "add", "--project", "?", "--no-input");

        assertAll(
                            () -> assertEquals(OperatorGate.EXIT_OPERATOR_CHECKS, refused.code(), refused.err()),
                            () -> assertEquals(3, permitted.code(), permitted.err()),
                            () -> assertEquals(List.of(), server.requests()));
    }

    @Test
    @DisplayName("an act verb refuses before the client asks for its plan; without a marker it reads the plans")
    void actVerbRefusesBeforeItsPlanIsChosen() {
        var refused = run(true, "config", "roles", "--plan", "?");
        var untilRefused = List.copyOf(server.requests());

        runWith("UNMARKED", true, "config", "roles", "--plan", "?");

        assertAll(
                            () -> assertEquals(OperatorGate.EXIT_OPERATOR_CHECKS, refused.code(), refused.err()),
                            () -> assertEquals(List.of(), untilRefused, "read before it refused"),
                            () -> assertFalse(server.requests().isEmpty(), "the control read nothing"));
    }

    /** Lines whose act stands behind an option of its parent. */
    static List<Arguments> actVerbsBehindAnOption() {
        var description = "description-" + Generators.integers(100, 999).next();
        return asArguments(
                            new String[]{"plan", "--print", "add", "--project", ".", "--description", description},
                            new String[]{"plan", "--print", "add", "--project", "?", "--description", description},
                            new String[]{"plan", "--print", "add", "--description", description, "--project"},
                            new String[]{"plan", "--print=true", "add", "--project=.", "--description", description});
    }

    /** What the parser refuses is a wrong line whatever the operator checks say (01-commands.adoc, Exit Codes). */
    @ParameterizedTest
    @ValueSource(strings = {"plan --unknown add --project .", "plan add --project ? --json",
                        "plan pause plan-1 --project . --json"})
    @DisplayName("an act whose line carries an option it does not take is a usage error, before the check and the project")
    void wrongLineOfAnActIsAUsageError(String line) throws Exception {
        var args = line.split(" ");

        var result = run(true, args);

        assertAll(
                            () -> assertEquals(2, result.code(), result.err()),
                            () -> assertTrue(TestText.plain(result.err()).contains(" is not an option for plan"), result.err()),
                            () -> assertEquals(List.of(), server.requests()));
        try (var untouched = RuntimeFixture.create()) {
            runWith(untouched, Map.of(AGENT, "1"), true, "", args);

            assertFalse(Files.exists(untouched.base()), "started a runtime for a wrong line");
        }
    }

    @ParameterizedTest
    @MethodSource("actVerbsBehindAnOption")
    @DisplayName("an option before the subcommand does not hide the act from the check")
    void actVerbBehindAnOptionRefusesBeforeItsProjectIsResolved(String[] args) throws Exception {
        actVerbRefusesBeforeItsProjectIsResolved(args);
    }

    @ParameterizedTest
    @ValueSource(strings = {".", "?"})
    @DisplayName("the help of an act is printed before the check and before the project is looked for")
    void helpOfAnActIsPrintedWithoutTheCheck(String project) throws Exception {
        try (var untouched = RuntimeFixture.create()) {
            for (var marker : List.of(AGENT, "UNMARKED")) {
                var result = runWith(marker, true, "plan", "add", "--project", project, "--help");
                var withoutRuntime = runWith(untouched, Map.of(marker, "1"), true, "", "plan", "add", "--project", project,
                                    "--help");

                assertAll(marker,
                                    () -> assertEquals(0, result.code(), result.err()),
                                    () -> assertTrue(TestText.plain(result.out()).contains("pm-operator plan add"), result.out()),
                                    () -> assertEquals(List.of(), server.requests(), "read the projects for the help"),
                                    () -> assertEquals(0, withoutRuntime.code(), withoutRuntime.err()),
                                    () -> assertFalse(Files.exists(untouched.base()), "started a runtime for the help"));
            }
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"plan --print add", "reports --older read --all", "sweep --apply=true", "web devices --all",
                        "web devices --others", "runtime upgrade --check=false", "plan fix-relay add",
                        "plan settings fix-relay --set --project .", "plan settings fix-relay --remove --project ?"})
    @DisplayName("the console dispatcher takes an act for one in every spelling the parser accepts")
    void actInAnotherSpellingIsAnAct(String line) {
        assertTrue(isAct(line.split(" ")), line);
    }

    @ParameterizedTest
    @ValueSource(strings = {"plan -- add", "sweep --apply=false", "sweep -- --apply", "runtime upgrade --check=true",
                        "web copy", "web unknown", "unknown add"})
    @DisplayName("the console dispatcher does not take a read or an undeclared verb for an act by one of its words")
    void wordOfAnActIsNoAct(String line) {
        assertFalse(isAct(line.split(" ")), line);
    }

    @ParameterizedTest
    @ValueSource(strings = {"plan --json add --project .", "epic --json add --project ?",
                        "reports --json --project . read R-1"})
    @DisplayName("a --json beside an act is refused as one JSON document before the operator checks and the project")
    void refusalBeforeTheProjectIsJson(String line) throws Exception {
        var result = run(true, line.split(" "));

        assertAll(
                            () -> assertEquals(CommandLine.ExitCode.USAGE, result.code(), result.err()),
                            () -> assertEquals("refused",
                                                JsonTree.string(JsonTree.asObject(JsonTree.parse(result.err())), "error")),
                            () -> assertEquals(List.of(), server.requests()));
    }

    @Test
    @DisplayName("every verb of the command tree has a row in one of the two matrices")
    void everyVerbHasARow() {
        var environment = markerEnvironment("UNMARKED");
        var root = PmOperator.rootCommandLine(new OperatorContext(environment, fixture.base().getParent(), false,
                                                ClientEnvironment.capture(environment)), new PrintWriter(new StringWriter()),
                            new PrintWriter(new StringWriter()));
        var rows = Stream.concat(actVerbs().stream(), readOnlyVerbs().stream())
                            .map(row -> root.parseArgs((String[]) row.get()[0]).asCommandLineList().getLast())
                            .map(OperatorGateScopeTest::verb).collect(Collectors.toSet());

        var missing = below(root).map(OperatorGateScopeTest::verb).filter(verb -> !WITHOUT_A_ROW.contains(verb))
                            .filter(verb -> !rows.contains(verb)).sorted().toList();

        assertEquals(List.of(), missing);
    }

    /** @return every command below the given one: a command with subcommands can be called itself too */
    private static Stream<CommandLine> below(CommandLine command) {
        return command.getSubcommands().values().stream().flatMap(sub -> Stream.concat(Stream.of(sub), below(sub)));
    }

    /** @return the command as it is typed after the name of the program */
    private static String verb(CommandLine command) {
        return command.getCommandSpec().qualifiedName(" ").replaceFirst("^pm-operator ", "");
    }

    @ParameterizedTest
    @MethodSource("actVerbs")
    @DisplayName("the same verb with a terminal and without a marker sends its request (matched control)")
    void actVerbSendsWhereTheGatePermits(String[] args) throws Exception {
        // enrol-harness asks the harness on the PATH for its version before it sends anything.
        var harness = harnessDirectory(fixture).resolve("claude");
        Files.createDirectories(harness.getParent());
        Files.writeString(harness, "#!/bin/sh\necho 2.0.0\n");
        Files.setPosixFilePermissions(harness, PosixFilePermissions.fromString("rwx------"));

        var result = runWith("UNMARKED", true, args);

        assertNotEquals(OperatorGate.EXIT_OPERATOR_CHECKS, result.code(), result.err());
        // Many acts read before they ask or send, so any request is the counterpart of the refusal, which
        // sends none, not even a read. That an accepted edit arrives is acceptEditSendsItsAcceptance's subject.
        assertFalse(server.requests().isEmpty(), String.join(" ", args) + " sent nothing: " + result.err());
    }

    static Stream<Arguments> acceptForms() {
        return actVerbs().stream().filter(row -> "accept-edit".equals(((String[]) row.get()[0])[0]));
    }

    @ParameterizedTest
    @MethodSource("acceptForms")
    @DisplayName("a confirmed accept-edit without a marker sends its acceptance with the digest it showed")
    void acceptEditSendsItsAcceptance(String[] args) throws Exception {
        var bytes = Generators.integers(1, 99_999);
        var stored = new StoreDigestComparison(Generators.letterStrings(5, 10).next() + ".json", bytes.next(),
                            "a" + Generators.integers(1_000, 9_999).next(), bytes.next(),
                            "b" + Generators.integers(1_000, 9_999).next(), null);
        server.close();
        server = fixture.start((request, response) -> response.json(200, "GET".equals(request.method())
                            ? JsonTree.write(stored.toMap())
                            : "{\"status\":\"accepted\",\"new_sha256\":\"" + stored.currentSha256() + "\"}"));

        var result = runWith(fixture, Map.of(), true, "y\n", args);

        var acceptance = server.requests().getLast();
        assertAll(String.join(" ", args),
                            () -> assertEquals(0, result.code(), result.err()),
                            () -> assertEquals("POST", acceptance.method()),
                            () -> assertEquals("/api/v1/projects/pm-mcp-clients/"
                                                + ("enrolment".equals(args[1]) ? "enrolment" : "stores") + "/accept-edit",
                                                acceptance.target()),
                            () -> assertEquals(new AcceptEditRequest(stored.storePath(), stored.currentSha256()).toJson(),
                                                acceptance.bodyText()));
    }

    @Test
    @DisplayName("reports read --all refuses at the gate before it reads the list")
    void reportsReadAllRefusesBeforeTheListRead() throws Exception {
        var requests = new CopyOnWriteArrayList<String>();
        server.close();
        server = fixture.start((request, response) -> {
            requests.add(request.method() + " " + request.target());
            response.json(200, "{\"items\":[],\"unread_count\":0,\"has_older\":false,\"older_count\":0}");
        });

        var result = run(true, "reports", "read", "--all");

        assertAll(
                            () -> assertEquals(OperatorGate.EXIT_OPERATOR_CHECKS, result.code(), result.err()),
                            () -> assertTrue(TestText.plain(result.err()).contains("Operator acts are refused here"),
                                                result.err()),
                            () -> assertTrue(TestText.plain(result.err()).contains("CLAUDECODE is set"), result.err()),
                            () -> assertTrue(requests.isEmpty(),
                                                "the gate must refuse the act before any list read: " + requests)
        );
    }

    @Test
    @DisplayName("the act refusal names the marker that was set, not a fixed variable")
    void actRefusalNamesTheMarker() {
        var result = run(true, "runtime", "stop");

        assertAll(
                            () -> assertTrue(TestText.plain(result.err()).contains("Operator acts are refused here"),
                                                result.err()),
                            () -> assertTrue(TestText.plain(result.err()).contains("CLAUDECODE is set"), result.err()),
                            () -> assertTrue(TestText.plain(lastLine(result.err()))
                                                                    .startsWith("\u2192 Run pm-operator in a terminal of your own."),
                                                result.err())
        );
    }

    private boolean isAct(String... args) {
        var environment = markerEnvironment();
        return OperatorActs.isAct(PmOperator.readLine(new OperatorContext(environment, fixture.base().getParent(), true,
                            ClientEnvironment.capture(environment)), List.of(args)));
    }

    @ParameterizedTest
    @MethodSource("readOnlyVerbs")
    @DisplayName("the console dispatcher does not take a read-only verb for an act")
    void readOnlyVerbIsNotAnAct(String[] args) {
        assertFalse(isAct(args), String.join(" ", args));
    }

    @ParameterizedTest
    @MethodSource("actVerbs")
    @DisplayName("the console dispatcher takes an act verb for an act")
    void actVerbIsAnAct(String[] args) {
        assertTrue(isAct(args), String.join(" ", args));
    }

    @Test
    @DisplayName("the read-only verbs the review names print with a coding-agent marker set")
    void readOnlyVerbsPrint() {
        var verbs = List.of(
                            new String[]{"questions"},
                            new String[]{"reports"},
                            new String[]{"projects", "--list"},
                            new String[]{"plan", "fix-relay", "--print"});
        for (var args : verbs) {
            var result = run(false, args);

            assertEquals(0, result.code(), String.join(" ", args) + ": " + result.err());
            assertFalse(result.out().isBlank(), String.join(" ", args) + " printed nothing");
        }
        // The count the act rows compare is one that counts: these verbs did send their reads.
        assertFalse(server.requests().isEmpty(), "the fake runtime recorded no read");
    }

    @Test
    @DisplayName("the console entry is not gated: a monitor-only verb still enters")
    void consoleEntryIsNotGated() {
        var environment = markerEnvironment();
        environment.put("LANG", "en_US.UTF-8");
        var context = new OperatorContext(environment, fixture.base().getParent(), true,
                            ClientEnvironment.capture(environment), () -> {
                                throw new IOException("no terminal in this test");
                            }, null);
        var out = new StringWriter();
        var err = new StringWriter();

        var code = PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err));

        assertNotEquals(OperatorGate.EXIT_OPERATOR_CHECKS, code, err.toString());
        assertFalse(err.toString().contains("Operator acts are refused here"), err.toString());
        assertTrue(err.toString().contains("no terminal in this test"), "the console was not entered: " + err);
    }

    @Test
    @DisplayName("the console dispatcher refuses a typed act, sends nothing, and the entry flow sends no act")
    void consoleRefusesAct() throws Exception {
        var requests = new CopyOnWriteArrayList<String>();
        server.close();
        server = fixture.start((request, response) -> {
            requests.add(request.method() + " " + request.target());
            if ("/api/v1/status".equals(request.target())) {
                response.json(200, "{\"status\":\"ready\",\"onboarded\":true,\"version\":\"0.9.0\","
                                    + "\"needs_operator\":{},\"web\":{\"enabled\":true,\"port\":7420}}");
            } else {
                response.json(200, "{}");
            }
        });
        // `web pair` is the console's own handler: only the dispatcher can refuse it before it
        // issues a code, so the refusal and the absent pairing request prove the dispatcher's check.
        var text = runConsole(requests, "web pair\nexit\n");

        assertAll(
                            () -> assertTrue(TestText.plain(text).contains("Operator acts are refused here"), text),
                            () -> assertFalse(requests.stream()
                                                                    .anyMatch(r -> r.contains("pairings")),
                                                requests.toString()),
                            () -> assertFalse(requests.stream()
                                                                    .anyMatch(r -> r.startsWith("PUT") && r.contains("/api/v1/web")),
                                                requests.toString()));
    }

    @Test
    @DisplayName("the un-onboarded entry offers the web app only where the gate permits")
    void unonboardedEntrySendsNoAct() throws Exception {
        var requests = new CopyOnWriteArrayList<String>();
        server.close();
        server = fixture.start((request, response) -> {
            requests.add(request.method() + " " + request.target());
            if ("/api/v1/status".equals(request.target())) {
                response.json(200, "{\"status\":\"needs_setup\",\"version\":\"0.9.0\","
                                    + "\"web\":{\"enabled\":true,\"port\":7420}}");
            } else {
                response.json(200, "{}");
            }
        });

        var text = runConsole(requests, "w\nq\nexit\n");

        assertAll(
                            () -> assertFalse(requests.stream()
                                                                    .anyMatch(r -> r.startsWith("PUT") && r.contains("/api/v1/web")),
                                                requests.toString()),
                            () -> assertFalse(requests.stream()
                                                                    .anyMatch(r -> r.contains("pairings")),
                                                requests.toString()),
                            () -> assertTrue(text.contains(
                                                                    MessageCatalogue.format("en",
                                                                                        "operator.entry.setup_here_only", Map.of())),
                                                text));
    }

    /**
     * @param requests the requests the fake runtime received
     * @param typed    the lines typed into the console
     * @return what the console rendered
     */
    private String runConsole(CopyOnWriteArrayList<String> requests, String typed) throws Exception {
        var environment = markerEnvironment();
        var rendered = new ByteArrayOutputStream();
        var context = new OperatorContext(environment, fixture.base().getParent(), true,
                            ClientEnvironment.capture(environment),
                            () -> new DumbTerminal(new ByteArrayInputStream(typed.getBytes(StandardCharsets.UTF_8)),
                                                rendered),
                            null);

        var code = new PmConsole(context).run();

        assertEquals(0, code);
        requests.removeIf(request -> request.endsWith("/api/v1/events"));
        return rendered.toString(StandardCharsets.UTF_8);
    }

    @Test
    @DisplayName("the acts of the full-screen views refuse at their shared client and send nothing")
    void viewActsRefuseAtTheClient() throws Exception {
        var requests = new CopyOnWriteArrayList<String>();
        server.close();
        server = fixture.start((request, response) -> {
            requests.add(request.method() + " " + request.target());
            response.json(200, "{}");
        });
        var environment = markerEnvironment();
        var context = new OperatorContext(environment, fixture.base().getParent(), true,
                            ClientEnvironment.capture(environment));
        var client = new WorkActionsClient(context);

        var refusal = assertThrows(OperatorRefusedException.class,
                            () -> client.perform("plan", "fix-relay", "pause", Map.of()));
        assertAll(
                            () -> assertEquals(refusalText("en"), refusal.getMessage()),
                            () -> assertThrows(OperatorRefusedException.class,
                                                () -> client.resolveHold("plan", "fix-relay", "HLD-0001", "resume", null)),
                            () -> assertThrows(OperatorRefusedException.class,
                                                () -> client.updateSettings("fix-relay", 1L, "a", "b")),
                            () -> assertThrows(OperatorRefusedException.class,
                                                () -> client.reviewItemAct("relay-hardening", "findings", "F-1",
                                                                    ReviewItemAction.KEEP, Map.of())),
                            () -> assertThrows(OperatorRefusedException.class,
                                                () -> client.acceptRemaining("relay-hardening", "findings", List.of())),
                            () -> assertThrows(OperatorRefusedException.class,
                                                () -> client.finishReview("relay-hardening", "findings")),
                            () -> assertThrows(OperatorRefusedException.class,
                                                () -> client.chatTurn("plan", "fix-relay", "hi")),
                            () -> assertThrows(OperatorRefusedException.class,
                                                () -> client.chatProposal("plan", "fix-relay", "T-1", true)),
                            () -> assertThrows(OperatorRefusedException.class,
                                                () -> client.performLanding("pm-mcp-clients", "unit", "land")),
                            () -> assertThrows(OperatorRefusedException.class,
                                                () -> new OnboardingSource(context.runtime(true), context.gate())
                                                                    .choose("begin")),
                            () -> assertThrows(OperatorRefusedException.class,
                                                () -> new ProjectOnboardingSource(context.runtime(true),
                                                                    context.gate(), "c1").choose("begin")),
                            () -> assertTrue(requests.isEmpty(), requests.toString()));
    }

    /** @return the refusal text the catalogue answers in the given locale */
    static String refusalText(String locale) {
        return MessageCatalogue.format(locale, "operator.gate.agent.refused",
                            Map.of("marker", AGENT));
    }

    private static String lastLine(String text) {
        var lines = new ArrayList<>(List.of(text.strip().split("\n")));
        return lines.getLast().replaceFirst("^[a-z-]+: ", "");
    }

    private Map<String, String> markerEnvironment() {
        return markerEnvironment(AGENT);
    }

    private Map<String, String> markerEnvironment(String marker) {
        return markerEnvironment(fixture, Map.of(marker, "1"));
    }

    private static Map<String, String> markerEnvironment(RuntimeFixture machine, Map<String, String> markers) {
        var environment = new HashMap<>(machine.environment());
        environment.putAll(markers);
        environment.put("LANG", "en_US.UTF-8");
        environment.put("PATH", harnessDirectory(machine).toString());
        return environment;
    }

    private static Path harnessDirectory(RuntimeFixture machine) {
        return machine.base().getParent().resolve("bin");
    }

    private Result run(boolean interactive, String... args) {
        return runWith(AGENT, interactive, args);
    }

    private Result runWith(String marker, boolean interactive, String... args) {
        return runWith(fixture, Map.of(marker, "1"), interactive, "", args);
    }

    /**
     * @param machine     the machine the client runs on
     * @param markers     the marker variables of its environment
     * @param interactive whether it runs in a terminal
     * @param typed       what the operator types before the input ends
     * @param args        the command line
     */
    private static Result runWith(RuntimeFixture machine, Map<String, String> markers, boolean interactive,
                        String typed, String... args) {
        var environment = markerEnvironment(machine, markers);
        var context = new OperatorContext(environment, machine.base().getParent(), interactive,
                            ClientEnvironment.capture(environment),
                            // A verb that asks finds the end of input, never the standard input of the test run.
                            new OperatorContext.Seams(() -> new DumbTerminal(
                                                new ByteArrayInputStream(typed.getBytes(StandardCharsets.UTF_8)),
                                                new ByteArrayOutputStream()), _ -> {
                                // No browser opens on the machine that runs the test.
                            }, null));
        var out = new StringWriter();
        var err = new StringWriter();
        var code = PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), args);
        return new Result(code, out.toString(), err.toString());
    }

    /** One run of the command line. */
    private record Result(int code, String out, String err) {
    }
}
