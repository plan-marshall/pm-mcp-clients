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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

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
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.locks.LockSupport;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.jline.terminal.Terminal;
import org.jline.terminal.impl.DumbTerminal;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.control.ReviewResource;
import de.planmarshall.api.host.HostDetection;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.resource.ApiErrorCode;
import de.planmarshall.api.resource.ErrorTexts;
import de.planmarshall.api.resource.StoreDigestComparison;
import de.planmarshall.api.testsupport.FakeRuntimeServer;
import de.planmarshall.api.testsupport.RuntimeFixture;
import de.planmarshall.operator.tui.VirtualScreenTerminal;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.api.parallel.Resources;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import picocli.CommandLine;
import picocli.CommandLine.Command;

/**
 * Checks the exit codes of every registered verb across success, refusal and usage, and the causes
 * of the exit codes 130, 3 and 4, as specified in
 * {@code doc/design/terminal-client/01-commands.adoc#exit-codes}.
 *
 * <p>The cases live in one registry keyed by verb name. The registry is checked against the verbs
 * {@link PmOperator} registers: a registered verb without a success, a refusal and a usage case
 * fails the suite, and so does a registry entry that names no registered verb.
 *
 * <p>A refusal row asserts exit 1, nothing on stdout and the three lines {@link RefusalRenderer}
 * renders on stderr (title, cause, fix), so a refusal that reaches {@link PmOperator}'s generic
 * one-line handler fails its row. Four refusals print a line of their own instead, and their rows
 * assert that catalogue line exactly, which the generic handler's {@code verb: message} form does not
 * match either: {@code drain} sends no request to the runtime and names the process it cannot
 * identify, the read of {@code credentials status} and the digest read of {@code accept-edit}
 * keep the line that names their key or store, with the refusal's title as its cause, and the
 * refused first read of {@code answer} names the decision it could not read and that nothing was sent.
 */
@EnableGeneratorController
@DisplayName("Exit codes of operator verbs")
@EnabledOnOs({OS.MAC, OS.LINUX})
@ResourceLock(Resources.SYSTEM_PROPERTIES)
class ExitCodesTest {

    /** The placeholder of an argument that takes the test's generated id. */
    private static final String ID = "{id}";

    /** The placeholder of an argument that takes the harness client the test prepared. */
    private static final String CLIENT = "{client}";

    /** The placeholder of the unknown option a usage row passes; generated at run time. */
    private static final String UNKNOWN_OPTION_TOKEN = "{unknown-option}";
    private static final String HELP = "--help";

    /** The refusal every refusal row's runtime answers with. */
    private static final ApiErrorCode REFUSAL = ApiErrorCode.INTERNAL_FAULT;

    private static final String GLYPH_REFUSED = "✗ ";
    private static final String GLYPH_FIX = "→ ";
    private static final Duration INTERRUPT_TIMEOUT = Duration.ofSeconds(20);
    private static final Duration POLL = Duration.ofMillis(20);
    private static final Setup REFUSE_EVERYTHING = ExitCodesTest::refuseEverything;

    /** The cases of every verb, keyed by verb name. */
    private static final Map<String, VerbCases> REGISTRY = registry();

    private final String id = Generators.letterStrings(4, 10).next();

    @TempDir
    Path tempDir;

    private RuntimeFixture fixture;
    private StringWriter out;
    private StringWriter err;
    private final Map<String, String> extraEnvironment = new HashMap<>();
    private @Nullable String client;
    private byte[] terminalInput = new byte[0];
    private @Nullable FakeRuntimeServer server;

    @BeforeEach
    void setUp() throws IOException {
        System.setProperty("pm.test.no.browser", "true");
        fixture = RuntimeFixture.create();
        out = new StringWriter();
        err = new StringWriter();
    }

    @AfterEach
    void tearDown() throws IOException {
        System.clearProperty("pm.test.no.browser");
        if (fixture != null) {
            fixture.close();
        }
    }

    // ---------------------------------------------------------------------------------------------
    // The registry
    // ---------------------------------------------------------------------------------------------

    /** Prepares the machine and the runtime a case runs against. */
    @FunctionalInterface
    interface Setup {
        /**
         * @param test the running test
         * @throws IOException when the machine cannot be prepared
         */
        void apply(ExitCodesTest test) throws IOException;
    }

    /**
     * One invocation of a verb.
     *
     * @param label    the name of the case
     * @param setup    what the case runs against
     * @param args     the arguments after the verb, {@link #ID} and {@link #CLIENT} replaced at run
     *                 time; the verb itself is the name {@link PmOperator} registers, prepended by
     *                 {@link #run(String, Row)}
     * @param ownLines the lines a refusal that renders no runtime refusal prints on stderr, or
     *                 {@code null} for the three lines of {@link RefusalRenderer}
     */
    record Row(String label, Setup setup, List<String> args,
    @Nullable Function<ExitCodesTest, List<String>> ownLines) {
    }

    /**
     * The cases of one verb.
     *
     * @param success the invocations that exit 0
     * @param refusal the invocations that exit 1 with a refusal
     * @param usage   the invocations that exit 2
     */
    record VerbCases(List<Row> success, List<Row> refusal, List<Row> usage) {
    }

    /**
     * Collects the cases of one verb. Every case stores only the arguments after the verb: the verb
     * the case runs is the name {@link PmOperator} registers, so a row cannot name another verb than
     * the registry entry it belongs to.
     */
    private static final class Cases {
        private final String verb;
        private final List<Row> success = new ArrayList<>();
        private final List<Row> refusal = new ArrayList<>();
        private final List<Row> usage = new ArrayList<>();

        private Cases(String verb) {
            this.verb = verb;
            usage.add(new Row(verb + " --<unknown>", ExitCodesTest::noRuntime, List.of(UNKNOWN_OPTION_TOKEN), null));
        }

        private String label(String... args) {
            return args.length == 0 ? verb : verb + " " + String.join(" ", args);
        }

        /** Replaces the default usage case, for a verb whose required parameter picocli checks first. */
        Cases usage(String... args) {
            usage.clear();
            usage.add(new Row(label(args), ExitCodesTest::noRuntime, List.of(args), null));
            return this;
        }

        Cases success(Setup setup, String... args) {
            success.add(new Row(label(args), setup, List.of(args), null));
            return this;
        }

        Cases refusal(String... args) {
            refusal.add(new Row(label(args), REFUSE_EVERYTHING, List.of(args), null));
            return this;
        }

        Cases refusal(Setup setup, @Nullable Function<ExitCodesTest, List<String>> ownLines, String... args) {
            refusal.add(new Row(label(args), setup, List.of(args), ownLines));
            return this;
        }

        VerbCases build() {
            return new VerbCases(List.copyOf(success), List.copyOf(refusal), List.copyOf(usage));
        }

        String verb() {
            return verb;
        }
    }

    /**
     * The success rows that call their verb with no argument, each with the reason it carries none:
     * {@code drain} takes no argument at all, its runtime being the one the record names. A group
     * verb without its sub-verb is a usage error, so {@code credentials}, {@code recipe} and
     * {@code roles}, whose sub-verbs the shared setup cannot serve, succeed with their help.
     */
    private static final Map<String, String> NO_ARGUMENT_ROWS = Map.of(
                        "drain", "the verb takes no argument: the runtime it signals is the one the record names");

    /**
     * The verbs that have no refusal, each with the reason: nothing of a state can stop them, so
     * what stops them is a wrong line, which is their usage case.
     */
    private static final Map<String, String> NO_REFUSAL = Map.of(
                        "completion", "it prints a script and asks neither the runtime nor the machine: a shell"
                                            + " without a script is a wrong value and ends with 2");

    private static Map<String, VerbCases> registry() {
        var all = List.of(
                            new Cases("status")
                                                .success(ExitCodesTest::noRuntime, "--json")
                                                .refusal(),
                            new Cases("plans")
                                                .success(ExitCodesTest::serveReads, "--json")
                                                .refusal(),
                            new Cases("web")
                                                .success(ExitCodesTest::serveReads, "devices")
                                                .refusal("devices"),
                            new Cases("runtime")
                                                .success(ExitCodesTest::serveReads, "upgrade", "--notes")
                                                .refusal("upgrade", "--notes"),
                            new Cases("drain")
                                                .success(ExitCodesTest::noRuntime)
                                                .refusal(ExitCodesTest::recordUnidentifiableRuntime,
                                                                    ExitCodesTest::drainNotIdentifiable),
                            new Cases("config")
                                                .success(ExitCodesTest::serveReads, "show")
                                                .refusal()
                                                .refusal("show"),
                            new Cases("catalogue")
                                                .usage("domains", "show", UNKNOWN_OPTION_TOKEN)
                                                .success(ExitCodesTest::serveReads, "domains", "show")
                                                .refusal("domains", "show"),
                            new Cases("credentials")
                                                .success(ExitCodesTest::noRuntime, HELP)
                                                .refusal(ExitCodesTest::refuseEverything,
                                                                    test -> List.of(MessageCatalogue.format(test.locale(),
                                                                                        "operator.credentials.status_failed",
                                                                                        Map.of("key", test.id, "reason", test.refusalTitle()))),
                                                                    "status", ID),
                            new Cases("project")
                                                .success(ExitCodesTest::serveReads, "favourite", ID)
                                                .refusal(ID),
                            new Cases("projects")
                                                .success(ExitCodesTest::serveReads)
                                                .refusal(),
                            new Cases("client")
                                                .success(ExitCodesTest::noRuntime, "status")
                                                .refusal(ExitCodesTest::refuseEverything,
                                                                    test -> List.of(MessageCatalogue.format(test.locale(),
                                                                                        "operator.client.install_failed",
                                                                                        Map.of("reason", test.refusalTitle()))),
                                                                    "install"),
                            new Cases("plan")
                                                .success(ExitCodesTest::serveReads, "watches", ID)
                                                .refusal(ID)
                                                .refusal("findings", ID)
                                                .refusal("watches", ID)
                                                .refusal("settings", ID),
                            new Cases("epic")
                                                .success(ExitCodesTest::serveReadsAndDecline, "findings", ID)
                                                .refusal(ID)
                                                .refusal("findings", ID)
                                                .refusal("watches", ID),
                            new Cases("recipe")
                                                .success(ExitCodesTest::noRuntime, HELP)
                                                .refusal("run", ID, "--project", ID, "--no-input"),
                            new Cases("lesson")
                                                .success(ExitCodesTest::serveReads, "check", ID, "--project", ID)
                                                .refusal("check", ID),
                            new Cases("questions")
                                                .success(ExitCodesTest::serveReads)
                                                .refusal(),
                            new Cases("answer")
                                                .usage(ID, UNKNOWN_OPTION_TOKEN)
                                                .success(ExitCodesTest::serveReads, ID, "later")
                                                .refusal(ExitCodesTest::serveDecisionRefuseActs, null, ID, "later")
                                                .refusal(ExitCodesTest::refuseEverything,
                                                                    test -> List.of(MessageCatalogue.format(test.locale(),
                                                                                        "operator.decision.unreadable",
                                                                                        Map.of("id", test.id))),
                                                                    ID, "1"),
                            new Cases("reports")
                                                .success(ExitCodesTest::serveReads)
                                                .refusal(),
                            new Cases("system")
                                                .success(ExitCodesTest::serveReads, "--json")
                                                .refusal(),
                            new Cases("cleanup")
                                                .success(ExitCodesTest::serveReads, "--kept")
                                                .refusal()
                                                .refusal("--kept"),
                            new Cases("sweep")
                                                .success(ExitCodesTest::serveReads)
                                                .refusal(),
                            new Cases("enrol-harness")
                                                .usage("claude", UNKNOWN_OPTION_TOKEN)
                                                .success(ExitCodesTest::serveReadsWithHarness, CLIENT, "--yes")
                                                .refusal(ExitCodesTest::refuseEverythingWithHarness, null, CLIENT),
                            new Cases("roles")
                                                .success(ExitCodesTest::noRuntime, HELP)
                                                .refusal("list")
                                                .refusal("show", ID),
                            new Cases("accept-edit")
                                                .success(ExitCodesTest::serveReads, "workspace", ID, "--project", ID)
                                                .refusal(ExitCodesTest::refuseEverything,
                                                                    test -> List.of(MessageCatalogue.format(test.locale(),
                                                                                        "enrolment.accept.failed",
                                                                                        Map.of("path", test.id, "reason", test.refusalTitle()))),
                                                                    "workspace", ID, "--project", ID),
                            new Cases("needs")
                                                .success(ExitCodesTest::serveReads, "--json")
                                                .refusal(),
                            new Cases("find")
                                                .success(ExitCodesTest::serveReads, ID, "--print")
                                                .refusal(ID),
                            new Cases("completion")
                                                .usage("bash", UNKNOWN_OPTION_TOKEN)
                                                .success(ExitCodesTest::noRuntime, "bash")
        );
        var registry = new LinkedHashMap<String, VerbCases>();
        for (var cases : all) {
            registry.put(cases.verb(), cases.build());
        }
        return Map.copyOf(registry);
    }

    static List<String> registeredVerbs() {
        return Arrays.stream(PmOperator.class.getAnnotation(Command.class).subcommands())
                            .map(type -> type.getAnnotation(Command.class).name())
                            .toList();
    }

    /**
     * @param kind which cases of a verb
     * @return one argument set per case of every registered verb, and one per registered verb that
     *         the registry has no case of this kind for, which fails
     */
    private static Stream<Arguments> rows(Function<VerbCases, List<Row>> kind) {
        return registeredVerbs().stream().flatMap(verb -> {
            var cases = REGISTRY.get(verb);
            var rows = cases == null ? List.<Row>of() : kind.apply(cases);
            if (rows.isEmpty()) {
                return Stream.of(Arguments.of(verb + ": no case", verb, -1));
            }
            return IntStream.range(0, rows.size())
                                .mapToObj(index -> Arguments.of(rows.get(index).label(), verb, index));
        });
    }

    static Stream<Arguments> successRows() {
        return rows(VerbCases::success);
    }

    static Stream<Arguments> refusalRows() {
        return rows(VerbCases::refusal).filter(row -> !NO_REFUSAL.containsKey((String) row.get()[1]));
    }

    static Stream<Arguments> usageRows() {
        return rows(VerbCases::usage);
    }

    /**
     * Normalized argument lists ({@link #ID} replaced by {@code idPlaceholder}) for every refusal
     * case in {@link #REGISTRY} that exercises runtime HTTP {@code 500}.
     */
    static Set<List<String>> http500RefusalCommandForms(String idPlaceholder) {
        return REGISTRY.entrySet().stream()
                            .flatMap(entry -> entry.getValue().refusal().stream()
                                                .filter(row -> row.setup() == REFUSE_EVERYTHING)
                                                .map(row -> {
                                                    var full = new ArrayList<String>(1 + row.args().size());
                                                    full.add(entry.getKey());
                                                    for (var arg : row.args()) {
                                                        full.add(ID.equals(arg) ? idPlaceholder : arg);
                                                    }
                                                    return List.copyOf(full);
                                                }))
                            .collect(Collectors.toUnmodifiableSet());
    }

    private static Row row(String verb, int index, Function<VerbCases, List<Row>> kind) {
        if (index < 0) {
            fail("the registry of ExitCodesTest has no such case for the registered verb " + verb);
        }
        return kind.apply(REGISTRY.get(verb)).get(index);
    }

    // ---------------------------------------------------------------------------------------------
    // Setups
    // ---------------------------------------------------------------------------------------------

    private static void noRuntime(ExitCodesTest test) {
        // nothing runs: no runtime record, no runtime
    }

    private static void refuseEverything(ExitCodesTest test) throws IOException {
        PmOperatorTest.writeLiveRecord(test.fixture);
        test.server = test.fixture.start((request, response) -> response.send(500, null,
                            "{\"error\":\"internal_fault\"}"));
    }

    private static void refuseEverythingWithHarness(ExitCodesTest test) throws IOException {
        test.prepareHarness();
        refuseEverything(test);
    }

    /** Answers the decision of the test's id with one part, and refuses every act on it. */
    private static void serveDecisionRefuseActs(ExitCodesTest test) throws IOException {
        PmOperatorTest.writeLiveRecord(test.fixture);
        var decision = "/api/v1/plans/" + test.id + "/decisions/" + test.id;
        test.server = test.fixture.start(OpenDecisions.listing((request, response) -> {
            if (decision.equals(request.target()) && "GET".equals(request.method().toUpperCase(Locale.ROOT))) {
                response.json(200, test.decision());
            } else {
                response.send(500, null, "{\"error\":\"internal_fault\"}");
            }
        }, decision));
    }

    private static void serveReads(ExitCodesTest test) throws IOException {
        PmOperatorTest.writeLiveRecord(test.fixture);
        var decision = "/api/v1/plans/" + test.id + "/decisions/" + test.id;
        var digest = new StoreDigestComparison(test.id, 1, test.id, 1, test.id, null).toJson();
        var review = new ReviewResource(test.id, test.id, "findings", List.of(), 0, 0, "open", null, null).toJson();
        test.server = test.fixture.start(OpenDecisions.listing((request, response) -> {
            var target = request.target();
            var get = "GET".equals(request.method().toUpperCase(Locale.ROOT));
            if ("/api/v1/projects".equals(target)) {
                response.json(200, "{\"projects\":[]}");
            } else if ("/api/v1/reports".equals(target)) {
                response.json(200, "{\"unread_count\":0,\"items\":[]}");
            } else if ("/api/v1/config".equals(target)) {
                response.json(200, "[{\"key\":\"web.port\",\"value\":" + Generators.integers(1024, 65_535).next()
                                    + ",\"origin\":\"machine\",\"revision\":" + Generators.integers(1, 99).next() + "}]");
            } else if (decision.equals(target) && get) {
                response.json(200, test.decision());
            } else if (target.startsWith(decision + "/")) {
                response.json(200, "{\"ok\":true}");
            } else if (target.contains("/stores/digest")) {
                response.json(200, digest);
            } else if (target.startsWith("/api/v1/epics/") && get) {
                response.json(200, review);
            } else if ("/api/v1/system/cleanup/kept".equals(target)) {
                response.json(200, "[]");
            } else if (target.startsWith("/api/v1/operator/sweep")) {
                response.json(200, "{\"next_check_at\":\"tomorrow 03:00\",\"items\":[]}");
            } else if (target.startsWith("/api/v1/system/release-notes")) {
                response.send(200, null, "release notes");
            } else if (target.startsWith("/api/v1/harnesses/") && get) {
                response.send(404, null, "");
            } else if (target.endsWith("/premise-check")) {
                response.json(200, "{\"lesson_id\":\"" + test.id + "\",\"status\":\"holds\"}");
            } else {
                response.json(200, "{}");
            }
        }, decision));
    }

    /** Serves the reads, and the operator types {@code n} at the first prompt the verb draws. */
    private static void serveReadsAndDecline(ExitCodesTest test) throws IOException {
        test.terminalInput = "n\n".getBytes(StandardCharsets.UTF_8);
        serveReads(test);
    }

    private static void serveReadsWithHarness(ExitCodesTest test) throws IOException {
        test.prepareHarness();
        serveReads(test);
    }

    /** Records a runtime under this process's id with a start instant this process does not have. */
    private static void recordUnidentifiableRuntime(ExitCodesTest test) throws IOException {
        var self = ProcessHandle.current();
        var start = self.info().startInstant().orElseThrow().minus(Duration.ofDays(1));
        Files.createDirectories(test.fixture.paths().stateDir());
        Files.writeString(test.fixture.paths().runtimeRecord(),
                            "{\"pid\":" + self.pid() + ",\"start_instant\":\"" + start + "\"}");
    }

    private static List<String> drainNotIdentifiable(ExitCodesTest test) {
        return List.of(MessageCatalogue.format(test.locale(), "operator.drain.not_identifiable",
                            Map.of("pid", String.valueOf(ProcessHandle.current().pid()))));
    }

    /**
     * Puts a probe of the first supported harness client on the path of the run, which answers its
     * version probe.
     */
    private void prepareHarness() throws IOException {
        var bin = Files.createDirectories(tempDir.resolve("bin"));
        for (var candidate : HostDetection.clientIds()) {
            var harness = HostDetection.harness(candidate).orElse(null);
            if (harness == null) {
                continue;
            }
            var probe = harness.versionProbe();
            var executable = probe.isEmpty() ? candidate : probe.getFirst();
            var script = bin.resolve(executable);
            Files.writeString(script, "#!/bin/sh\necho '1.0.0'\n");
            assertTrue(script.toFile().setExecutable(true), "cannot make " + script + " executable");
            extraEnvironment.put("PATH", bin.toString());
            client = candidate;
            return;
        }
        fail("no supported harness client carries a profile");
    }

    // ---------------------------------------------------------------------------------------------
    // Running
    // ---------------------------------------------------------------------------------------------

    private Map<String, String> environment() {
        var environment = new HashMap<>(fixture.environment());
        environment.putIfAbsent("TERM", "dumb");
        environment.putAll(extraEnvironment);
        return environment;
    }

    private String locale() {
        return ClientEnvironment.capture(environment()).locale();
    }

    private String refusalTitle() {
        return ErrorTexts.title(locale(), REFUSAL);
    }

    /** @return a decision of the test's id with one part of one option, as the runtime serves it */
    private String decision() {
        return """
                            {
                              "id": "%s", "revision": 1, "title": "%s", "subject": "plan %s",
                              "scope": "plan", "blocks": "plan", "reversibility": "reversible",
                              "plan": "%s", "project": "%s",
                              "parts": [{"part_id": "1", "question": "%s", "options": [{"key": "1", "label": "%s"}]}]
                            }
                            """.formatted(id, id, id, id, id, id, id);
    }

    /**
     * @return the line a verb that would open a full-screen view prints on stderr when the terminal of
     *         the run is dumb, before it prints to the scrollback
     */
    private String fullScreenNotice() {
        return MessageCatalogue.format(locale(), "operator.tui.unavailable.dumb_terminal", Map.of());
    }

    /** @return the lines on stderr, without the full-screen notice a dumb terminal prints first */
    private List<String> errLinesAfterNotice() {
        var lines = errLines();
        return !lines.isEmpty() && lines.getFirst().equals(fullScreenNotice()) ? lines.subList(1, lines.size()) : lines;
    }

    private int execute(String... args) {
        var environment = environment();
        var input = terminalInput;
        var context = new OperatorContext(
                            environment,
                            tempDir,
                            true,
                            ClientEnvironment.capture(environment),
                            () -> new DumbTerminal(new ByteArrayInputStream(input), new ByteArrayOutputStream()),
                            _ -> {
                            }
        );
        return PmOperator.execute(context, new PrintWriter(out, true), new PrintWriter(err, true), args);
    }

    private String unknownOption = "";

    /**
     * @return every option name of every command {@link PmOperator} registers, at any depth: a
     *         generated unknown option must be none of them
     */
    private Set<String> registeredOptions() {
        var context = new OperatorContext(environment(), tempDir, true);
        var root = new CommandLine(new PmOperator(context),
                            new CommandLine.IFactory() {
                                @Override
                                public <K> K create(Class<K> type) throws Exception {
                                    try {
                                        return type.getDeclaredConstructor(OperatorContext.class).newInstance(context);
                                    } catch (NoSuchMethodException _) {
                                        return CommandLine.defaultFactory().create(type);
                                    }
                                }
                            });
        var names = new HashSet<String>();
        var pending = new ArrayDeque<CommandLine>();
        pending.add(root);
        while (!pending.isEmpty()) {
            var command = pending.poll();
            names.addAll(command.getCommandSpec().optionsMap().keySet());
            pending.addAll(command.getSubcommands().values());
        }
        return names;
    }

    /** @return a generated option name no registered command recognises */
    private String generateUnknownOption() {
        var registered = registeredOptions();
        var candidate = "--" + Generators.letterStrings(6, 12).next().toLowerCase(Locale.ROOT);
        while (registered.contains(candidate)) {
            candidate = "--" + Generators.letterStrings(6, 12).next().toLowerCase(Locale.ROOT);
        }
        return candidate;
    }

    /**
     * Runs a row of a registered verb: the command line is the verb {@link PmOperator} registers
     * followed by the row's arguments, never a verb the row names itself.
     */
    private int run(String verb, Row row) throws IOException {
        assertTrue(registeredVerbs().contains(verb), verb + " is no verb PmOperator registers");
        row.setup().apply(this);
        unknownOption = generateUnknownOption();
        var args = Stream.concat(Stream.of(verb), row.args().stream()
                            .map(arg -> switch (arg) {
                                case ID -> id;
                                case CLIENT -> {
                                    assertNotNull(client, "the case names a harness client but prepared none");
                                    yield client;
                                }
                                case UNKNOWN_OPTION_TOKEN -> unknownOption;
                                default -> arg;
                            }))
                            .toArray(String[]::new);
        return execute(args);
    }

    private List<String> errLines() {
        return err.toString().lines().toList();
    }

    private String streams() {
        return " stdout: [" + out + "] stderr: [" + err + "]";
    }

    // ---------------------------------------------------------------------------------------------
    // The tests
    // ---------------------------------------------------------------------------------------------

    @Test
    @DisplayName("the registry names exactly the registered verbs, each with a success, a refusal and a usage case")
    void registryCoversEveryRegisteredVerb() {
        assertEquals(new TreeSet<>(registeredVerbs()), new TreeSet<>(REGISTRY.keySet()),
                            "the verbs of the registry differ from the verbs PmOperator registers");
        assertAll(REGISTRY.entrySet().stream().map(entry -> (Executable) () -> {
            var cases = entry.getValue();
            assertFalse(cases.success().isEmpty(), entry.getKey() + " has no success case");
            assertEquals(NO_REFUSAL.containsKey(entry.getKey()), cases.refusal().isEmpty(),
                                entry.getKey() + " has no refusal case, or has one and is named as having none");
            assertFalse(cases.usage().isEmpty(), entry.getKey() + " has no usage case");
        }));
    }

    @Nested
    @DisplayName("Exit code 0: Success")
    class Success {

        @ParameterizedTest(name = "{0}")
        @MethodSource("de.planmarshall.operator.ExitCodesTest#successRows")
        @DisplayName("Every registered verb has a success that exits 0 with nothing on stderr")
        void successExitsZero(String label, String verb, int index) throws Exception {
            var row = row(verb, index, VerbCases::success);

            var code = run(verb, row);

            assertEquals(0, code, label + " did not exit 0." + streams());
            assertEquals(List.of(), errLinesAfterNotice(), label + " printed on stderr." + streams());
            var printed = out.toString();
            var usage = "Usage: pm-operator " + verb;
            if ("web".equals(verb) && row.args().equals(List.of("devices"))) {
                // web devices stays the one row it was: it is exempt from the parent-help rule, and its
                // default output is the devices listing instead.
                assertTrue(printed.contains("No paired devices."),
                                    label + " did not print the devices listing." + streams());
            } else if (row.args().equals(List.of(HELP))) {
                // A group verb whose sub-verbs the shared setup cannot serve succeeds with its help.
                assertTrue(printed.contains(usage), label + " did not print its help." + streams());
            } else if (row.args().isEmpty()) {
                // A row without an argument reaches the verb's work too, never stops at its parent help;
                // the rows that cannot are the recorded ones, each with the reason it carries no argument.
                var reason = NO_ARGUMENT_ROWS.get(verb);
                if (reason != null) {
                    assertFalse(reason.isBlank(), verb + " is listed with no reason");
                    assertFalse(printed.isBlank(), label + " printed nothing." + streams());
                } else {
                    assertFalse(printed.contains(usage),
                                        label + " printed the parent help instead of doing its work." + streams());
                }
            } else {
                assertFalse(printed.contains(usage),
                                    label + " printed the parent help instead of doing its work." + streams());
            }
        }

        @Test
        @DisplayName("-h and --help exit 0")
        void helpExitsZero() {
            assertAll(
                                () -> assertEquals(0, execute("-h")),
                                () -> assertEquals(0, execute("--help"))
            );
        }

        @Test
        @DisplayName("-V and --version exit 0")
        void versionExitsZero() {
            assertAll(
                                () -> assertEquals(0, execute("-V")),
                                () -> assertEquals(0, execute("--version"))
            );
        }
    }

    @Nested
    @DisplayName("Exit code 1: Refusals")
    class Refusals {

        @ParameterizedTest(name = "{0}")
        @MethodSource("de.planmarshall.operator.ExitCodesTest#refusalRows")
        @DisplayName("Every registered verb renders its refusal on stderr in three lines and exits 1")
        void refusalRendersThreeLines(String label, String verb, int index) throws Exception {
            var row = row(verb, index, VerbCases::refusal);

            var code = run(verb, row);

            assertEquals(1, code, label + " did not exit 1." + streams());
            assertEquals("", out.toString(), label + " printed on stdout." + streams());
            var ownLines = row.ownLines();
            if (ownLines != null) {
                // A verb's own refusal has the one form too: its first line begins with the mark
                // (03-dialogues.adoc#refusals, CR2-303).
                var own = new ArrayList<>(ownLines.apply(ExitCodesTest.this));
                own.set(0, GLYPH_REFUSED + own.getFirst());
                assertEquals(own, errLines(), label + " did not print its own refusal line." + streams());
                return;
            }
            var lines = errLinesAfterNotice();
            assertEquals(3, lines.size(), label + " did not render the three refusal lines." + streams());
            assertAll(
                                () -> assertEquals(GLYPH_REFUSED + ErrorTexts.title(locale(), REFUSAL), lines.get(0),
                                                    label + ": title line." + streams()),
                                () -> assertEquals(ErrorTexts.cause(locale(), REFUSAL), lines.get(1),
                                                    label + ": cause line." + streams()),
                                () -> assertEquals(GLYPH_FIX + ErrorTexts.fix(locale(), REFUSAL), lines.get(2),
                                                    label + ": fix line." + streams())
            );
        }
    }

    @Nested
    @DisplayName("Exit code 2: Usage errors")
    class UsageErrors {

        @Test
        @DisplayName("Unknown top-level verb exits 2 and names the verb")
        void unknownVerbExitsTwo() {
            var verb = "x" + Generators.letterStrings(6, 12).next().toLowerCase(Locale.ROOT);

            var code = execute(verb);

            assertEquals(2, code, streams());
            assertEquals(MessageCatalogue.format(locale(), "operator.cli.unknown_verb", Map.of("verb", verb)),
                                err.toString().strip(), streams());
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource("de.planmarshall.operator.ExitCodesTest#usageRows")
        @DisplayName("Every registered verb exits 2 on an unknown option and names the option")
        void unknownOptionExitsTwo(String label, String verb, int index) throws Exception {
            var row = row(verb, index, VerbCases::usage);

            var code = run(verb, row);

            assertEquals(2, code, label + " did not exit 2." + streams());
            assertEquals(MessageCatalogue.format(locale(), "operator.cli.unknown_option",
                                                    Map.of("option", unknownOption, "verb", verb, "hint",
                                                                        "pm-operator " + verb)),
                                TestText.plain(err.toString()).strip(), label + streams());
        }
    }

    @Nested
    @DisplayName("Exit code 3: Choice not answered (--no-input)")
    class NeedsInput {

        @Test
        @DisplayName("An unasked choice prints its question and the Needs a choice line, sends nothing and exits 3")
        void unaskedChoiceExitsThree() throws Exception {
            serveReads(ExitCodesTest.this);

            var code = execute("cleanup", "--release", "--all", "--no-input");

            assertEquals(3, code, streams());
            assertEquals(List.of(
                                                    MessageCatalogue.format(locale(), "system.cleanup.kept.confirm_all", Map.of("count", 0)),
                                                    MessageCatalogue.format(locale(), "operator.common.needs_choice", Map.of("option", "--yes"))),
                                out.toString().lines().toList(), streams());
            assertEquals("", err.toString(), streams());
            assertNoAct();
        }
    }

    @Nested
    @DisplayName("Exit code 4: Operator security checks")
    class OperatorChecks {

        @Test
        @DisplayName("Act command in a coding agent environment exits 4 and names the marker")
        void agentEnvironmentExitsFour() throws Exception {
            PmOperatorTest.writeLiveRecord(fixture);
            var marker = "CLAUDE_CODE";
            extraEnvironment.put(marker, "1");

            var code = execute("runtime", "stop");

            assertEquals(4, code, streams());
            var expected = String.join("\n",
                                "\u2717 " + MessageCatalogue.format(locale(), "operator.gate.agent.title",
                                                    Map.of("act", "runtime stop")),
                                MessageCatalogue.format(locale(), "operator.gate.agent.cause", Map.of("marker", marker)),
                                "\u2192 " + MessageCatalogue.format(locale(), "operator.gate.agent.fix", Map.of()));
            assertEquals(expected, TestText.plain(err.toString()).strip(), streams());
            assertEquals("", out.toString(), streams());
        }

        @Test
        @DisplayName("Act command on a non-interactive terminal exits 4 and names the terminal")
        void nonInteractiveTerminalExitsFour() throws Exception {
            PmOperatorTest.writeLiveRecord(fixture);
            var environment = environment();
            var context = new OperatorContext(
                                environment,
                                tempDir,
                                false,
                                ClientEnvironment.capture(environment),
                                () -> new DumbTerminal(new ByteArrayInputStream(new byte[0]), new ByteArrayOutputStream()),
                                _ -> {
                                }
            );

            var code = PmOperator.execute(context, new PrintWriter(out, true), new PrintWriter(err, true),
                                "runtime", "stop");

            assertEquals(4, code, streams());
            var expected = String.join("\n",
                                "\u2717 " + MessageCatalogue.format(locale(), "operator.gate.terminal.title",
                                                    Map.of("act", "runtime stop")),
                                MessageCatalogue.format(locale(), "operator.gate.terminal.cause", Map.of()),
                                "\u2192 " + MessageCatalogue.format(locale(), "operator.gate.terminal.fix", Map.of()));
            assertEquals(expected, TestText.plain(err.toString()).strip(), streams());
            assertEquals("", out.toString(), streams());
        }
    }

    @Nested
    @DisplayName("Exit code 130: Interrupted")
    class Interrupted {

        @Test
        @DisplayName("Ctrl+C at a confirmation exits 130, prints no refusal and sends nothing")
        void interruptAtConfirmationExitsOneThirty() throws Exception {
            serveReads(ExitCodesTest.this);
            try (var virtual = VirtualScreenTerminal.create(160, 40)) {
                var environment = environment();
                environment.put("LANG", "en_US.UTF-8");
                var context = new OperatorContext(environment, tempDir, true,
                                    ClientEnvironment.capture(environment), virtual::terminal, null);

                var code = interruptedAt(virtual, "Revoke?", () -> PmOperator.execute(context,
                                    new PrintWriter(out, true), new PrintWriter(err, true),
                                    "web", "devices", "revoke", id));

                assertEquals(StartPrompt.EXIT_INTERRUPTED, code, streams());
                assertEquals("", err.toString(), streams());
                assertNoAct();
            }
        }

        /**
         * Runs a verb and raises the terminal's interrupt as soon as its prompt is drawn, repeating
         * the raise until the verb returns, because the reader installs its handler only once it reads.
         */
        private int interruptedAt(VirtualScreenTerminal virtual, String marker, Verb verb) throws Exception {
            var code = new AtomicInteger(-1);
            var failure = new AtomicReference<RuntimeException>();
            var runner = Thread.ofPlatform().name("verb-under-test").start(() -> {
                try {
                    code.set(verb.run());
                }
                // cui-rewrite:disable InvalidExceptionUsageRecipe
                catch (RuntimeException failed) {
                    failure.set(failed);
                }
            });
            var deadline = System.nanoTime() + INTERRUPT_TIMEOUT.toNanos();
            var prompted = false;
            while (runner.isAlive() && System.nanoTime() < deadline) {
                if (out.toString().contains(marker) || String.join("\n", virtual.screen().lines()).contains(marker)) {
                    prompted = true;
                    virtual.terminal().raise(Terminal.Signal.INT);
                    virtual.type("\u0003");
                }
                LockSupport.parkNanos(POLL.toNanos());
            }
            runner.join(TimeUnit.SECONDS.toMillis(1));
            assertFalse(runner.isAlive(), "the verb did not leave after the interrupt." + streams());
            assertNull(failure.get(), "the verb failed: " + failure.get());
            assertTrue(prompted, marker + " was never drawn, the interrupt was not sent." + streams());
            return code.get();
        }
    }

    /** A verb run on its own thread. */
    @FunctionalInterface
    private interface Verb {
        /** @return the exit code */
        int run();
    }

    private void assertNoAct() {
        assertNotNull(server, "no runtime was started");
        var sent = server.requests().stream()
                            .filter(request -> !"GET".equals(request.method().toUpperCase(Locale.ROOT)))
                            .toList();
        assertTrue(sent.isEmpty(), "expected no act at the runtime, got " + sent);
    }
}
