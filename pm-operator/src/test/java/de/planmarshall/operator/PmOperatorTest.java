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
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.attribute.PosixFilePermissions;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.jline.terminal.impl.DumbTerminal;

import de.planmarshall.api.MachinePaths;
import de.planmarshall.api.PmVersion;
import de.planmarshall.api.testsupport.FakeRuntimeServer;
import de.planmarshall.api.testsupport.RuntimeFixture;
import de.planmarshall.mock.MockRuntime;
import de.planmarshall.mock.MockRuntimeConfig;
import de.planmarshall.mock.StandardScenarios;
import de.planmarshall.mock.runtime.MockTiming;
import de.planmarshall.operator.tui.VirtualScreenTerminal;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.api.parallel.Resources;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import picocli.CommandLine.Command;

@DisplayName("pm-operator command line")
@EnableGeneratorController
@EnabledOnOs({OS.MAC, OS.LINUX})
@ResourceLock(Resources.SYSTEM_PROPERTIES)
class PmOperatorTest {

    /** What status prints without a runtime: the state, and the command that starts one. */
    private static final String NOT_RUNNING = "runtime   not running\n"
                        + "The runtime is not running. pm-operator runtime start starts it.";

    static final String STATUS = "{\"version\":\"0.1\",\"pid\":42,\"listener\":\"unix\",\"socket_path\":\"/s\","
                        + "\"started_at\":\"2026-10-05T10:00:00Z\",\"web\":{\"enabled\":true,\"lan\":false,\"port\":7420,\"open\":true}}";

    private RuntimeFixture fixture;
    private StringWriter out;
    private StringWriter err;
    private final List<URI> openedUris = new ArrayList<>();
    private boolean simulateBrowserError = false;

    @BeforeEach
    void setUp() throws IOException {
        System.setProperty("pm.test.no.browser", "true");
        fixture = RuntimeFixture.create();
        out = new StringWriter();
        err = new StringWriter();
        openedUris.clear();
        simulateBrowserError = false;
    }

    @Test
    @DisplayName("the machine-readable spelling is read the way picocli reads a boolean option")
    void machineReadableSpellings() {
        assertAll(
                            () -> assertFalse(PmOperator.machineReadable("plans")),
                            () -> assertTrue(PmOperator.machineReadable("plans", "--json")),
                            () -> assertTrue(PmOperator.machineReadable("plans", "--json=TRUE")),
                            () -> assertFalse(PmOperator.machineReadable("plans", "--json=false")),
                            () -> assertTrue(PmOperator.machineReadable("plans", "--json=false", "--json")),
                            () -> assertFalse(PmOperator.machineReadable("find", "--", "--json")));
    }

    @AfterEach
    void tearDown() throws IOException {
        System.clearProperty("pm.test.no.browser");
        fixture.close();
    }

    private int run(String... args) {
        return run(Clock.systemDefaultZone(), args);
    }

    /** Runs the command at the moment and in the zone of a clock. */
    private int run(Clock clock, String... args) {
        var env = new HashMap<>(fixture.environment());
        env.putIfAbsent("TERM", "dumb");
        var context = new OperatorContext(
                            env,
                            fixture.base().getParent(),
                            true,
                            ClientEnvironment.capture(env),
                            null,
                            uri -> {
                                if (simulateBrowserError) {
                                    throw new IOException("simulated browser failure");
                                }
                                openedUris.add(uri);
                            },
                            clock
        );
        return PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), args);
    }

    /** Writes a live runtime record naming this process. */
    static void writeLiveRecord(RuntimeFixture fixture) throws IOException {
        var self = ProcessHandle.current();
        Files.createDirectories(fixture.paths().stateDir());
        Files.writeString(fixture.paths().runtimeRecord(), "{\"pid\":" + self.pid() + ",\"start_instant\":\""
                            + self.info().startInstant().orElseThrow() + "\"}");
    }

    private FakeRuntimeServer runtime(FakeRuntimeServer.Handler handler) throws IOException {
        writeLiveRecord(fixture);
        return fixture.start(handler);
    }

    @Test
    @DisplayName("--version prints the release version")
    void version() {
        assertEquals(0, run("--version"));
        assertEquals("pm-operator " + PmVersion.current(), out.toString().strip());
    }

    @Test
    @DisplayName("--tui opens the full-screen overview and leaves on q")
    void tuiOpensFullScreen() throws Exception {
        runtime((request, response) -> {
            var path = request.target();
            if ("/api/v1/status".equals(path)) {
                response.json(200, STATUS);
            } else if ("/api/v1/projects".equals(path)) {
                response.json(200, "{\"projects\":[]}");
            } else if ("/api/v1/reports".equals(path)) {
                response.json(200, "{\"unread_count\":0,\"items\":[]}");
            } else if ("/api/v1/events".equals(path)) {
                response.events(200);
            } else {
                response.send(404, null, "");
            }
        });
        try (var virtual = VirtualScreenTerminal.create(120, 30)) {
            var context = new OperatorContext(
                                fixture.environment(), fixture.base().getParent(), true,
                                ClientEnvironment.capture(fixture.environment()), virtual::terminal, null);
            virtual.type("q");

            var code = PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), "--tui");

            assertAll(
                                () -> assertEquals(0, code),
                                () -> assertFalse(virtual.screen().alternateScreenActive()),
                                () -> assertEquals(1, virtual.screen().alternation().entries()),
                                () -> assertEquals(1, virtual.screen().alternation().exits())
            );
        }
    }

    @Test
    @DisplayName("bare pm-operator opens console and executes exit")
    void bareOperatorOpensConsole() throws Exception {
        runtime((request, response) -> {
            if ("/api/v1/status".equals(request.target())) {
                response.json(200, "{\"version\":\"0.1\",\"pid\":42,\"onboarded\":true,\"web\":{\"enabled\":true,\"lan\":false,\"port\":7420,\"open\":true}}");
            } else if ("/api/v1/web/devices".equals(request.target())) {
                response.json(200, "[]");
            } else if ("/api/v1/web/pairings".equals(request.target())) {
                response.json(201, "{\"code\":\"TEST-CODE\",\"url\":\"http://127.0.0.1:7420/pair#code=TEST-CODE\"}");
            } else {
                response.send(404, null, "");
            }
        });

        var inStream = new ByteArrayInputStream("exit\n".getBytes(StandardCharsets.UTF_8));
        var context = new OperatorContext(
                            fixture.environment(), fixture.base().getParent(), true,
                            ClientEnvironment.capture(fixture.environment()),
                            () -> new DumbTerminal(inStream, new ByteArrayOutputStream()),
                            openedUris::add
        );

        int exitCode = PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err));
        assertEquals(0, exitCode);
    }

    @Nested
    @DisplayName("command tree")
    class CommandTree {

        /**
         * The registered verbs, stated as the contract expectation: the 27 subcommands of
         * {@code PmOperator}'s {@code @Command}. The test keeps its own copy rather than reading the
         * design document (ADR 002), as the specification of the command line asks.
         */
        private static final Set<String> CONTRACT_VERBS = Set.of(
                            "status", "plans", "web", "runtime", "drain", "config", "credentials",
                            "project", "projects", "client", "plan", "epic", "recipe", "lesson",
                            "questions", "answer", "reports", "system", "cleanup", "sweep", "enrol-harness",
                            "roles", "accept-edit", "needs", "find", "catalogue", "completion");

        private List<String> registeredVerbs() {
            return Arrays.stream(PmOperator.class.getAnnotation(Command.class).subcommands())
                                .map(type -> type.getAnnotation(Command.class).name())
                                .toList();
        }

        @Test
        @DisplayName("registers exactly the 27 verbs of the contract")
        void registersTheContractVerbs() {
            assertEquals(CONTRACT_VERBS, new TreeSet<>(registeredVerbs()));
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {"start", "onboard", "abort", "unenrol", "enrol", "settings", "git-source", "help"})
        @DisplayName("reports a folded verb as an unknown verb with the usage exit code")
        void foldedVerbIsUnknown(String verb) {
            var code = run(verb);

            assertAll(
                                () -> assertEquals(2, code),
                                () -> assertTrue(err.toString().contains(verb), err.toString()));
        }

        @Test
        @DisplayName("--help lists every registered verb and none of the folded ones")
        void helpListsEveryRegisteredVerb() {
            assertEquals(0, run("--help"));

            var help = out.toString();
            var listed = help.lines().map(String::strip).toList();
            var assertions = new ArrayList<Executable>();
            for (var verb : registeredVerbs()) {
                assertions.add(() -> assertTrue(listed.stream().anyMatch(line -> namesVerb(line, verb)),
                                    verb + " is not listed: " + help));
            }
            assertions.add(() -> assertFalse(help.contains("git-source"), help));
            assertions.add(() -> assertFalse(help.contains("onboard "), help));
            assertions.add(() -> assertFalse(listed.stream().anyMatch(line -> line.startsWith("start ")), help));

            assertAll(assertions);
        }

        private boolean namesVerb(String line, String verb) {
            return line.startsWith(verb) && line.length() > verb.length()
                                && Character.isWhitespace(line.charAt(verb.length()));
        }
    }

    @Nested
    @DisplayName("status")
    class Status {

        @Test
        @DisplayName("reports not running without a runtime record, starting and writing nothing")
        void notRunning() {
            assertEquals(0, run("status"));
            assertEquals(NOT_RUNNING, out.toString().strip());
            assertFalse(Files.exists(fixture.base()));
        }

        @Test
        @DisplayName("reports not running for a record of a dead process")
        void deadRecord() throws Exception {
            Files.createDirectories(fixture.paths().stateDir());
            Files.writeString(fixture.paths().runtimeRecord(), "{\"pid\":" + (Integer.MAX_VALUE - 1) + "}");

            assertEquals(0, run("status", "--json"));
            assertEquals("{\"running\":false}", out.toString().strip());
        }

        @Test
        @DisplayName("reports not running for a dead process that left its record and its token")
        void deadRecordWithStaleToken() throws Exception {
            Files.createDirectories(fixture.paths().stateDir());
            Files.writeString(fixture.paths().runtimeRecord(), "{\"pid\":" + (Integer.MAX_VALUE - 1) + "}");
            fixture.writeToken(Generators.letterStrings(16, 32).next());

            assertEquals(0, run("status"));
            assertEquals(NOT_RUNNING, out.toString().strip());
        }

        @Test
        @DisplayName("reports not running when the recorded runtime does not answer")
        void silentRecord() throws Exception {
            writeLiveRecord(fixture);
            fixture.writeToken("t");

            assertEquals(0, run("status"));
            assertEquals(NOT_RUNNING, out.toString().strip());
        }

        @Test
        @DisplayName("fetches and prints the runtime status")
        void running() throws Exception {
            var server = runtime((request, response) -> response.json(200, STATUS));

            assertEquals(0, run("status"));
            var text = out.toString();
            assertTrue(text.contains("runtime   running"));
            assertTrue(text.contains("pid       42"));
            assertTrue(text.contains("web       enabled (loopback), port 7420, open"));
            assertTrue(server.awaitRequest(Duration.ofSeconds(1)).header("User-Agent").startsWith("pm-operator/"));

            out.getBuffer().setLength(0);
            assertEquals(0, run("status", "--json"));
            assertEquals(STATUS, out.toString().strip());
        }

        @Test
        @DisplayName("fails on an unexpected answer")
        void refused() throws Exception {
            runtime((request, response) -> response.json(500, "{\"code\":\"internal_fault\"}"));

            assertEquals(PmOperator.EXIT_FAILURE, run("status"));
            assertTrue(err.toString().contains("The runtime hit an unexpected fault"), err.toString());

            fixture.stop();
            fixture.start((request, response) -> response.json(200, "[]"));
            assertEquals(PmOperator.EXIT_FAILURE, run("status"));
        }
    }

    @Nested
    @DisplayName("web")
    class Web {

        @Test
        @DisplayName("bare web prints usage")
        void bareWeb() {
            assertEquals(0, run("web"));
            assertTrue(out.toString().contains("web open"), out.toString());
        }

        @Test
        @DisplayName("enable sends PUT /api/v1/web with lan and port and prints the listener")
        void enable() throws Exception {
            var port = Generators.integers(20_000, 29_999).next();
            var server = runtime((request, response) -> response.json(200,
                                "{\"enabled\":true,\"lan\":true,\"port\":" + port + ",\"open\":true}"));

            assertEquals(0, run("web", "enable", "--lan", "--yes", "--port", String.valueOf(port)));

            var request = server.awaitRequest(Duration.ofSeconds(1));
            assertEquals("PUT", request.method());
            assertEquals("/api/v1/web", request.target());
            assertEquals("{\"enabled\":true,\"lan\":true,\"port\":" + port + "}", request.bodyText());
            assertEquals("en", request.header("accept-language"));
            assertEquals("web       enabled (lan), port " + port + ", open", out.toString().strip());
        }

        @Test
        @DisplayName("enable --lan reports the LAN URL and certificate fingerprint")
        void enableLanReportsFingerprint() throws Exception {
            runtime((request, response) -> {
                if ("/api/v1/status/connection".equals(request.target())) {
                    response.json(200, """
                                        {"loopback_open":true,"lan_enabled":true,
                                         "lan_url":"https://mbp-oliver.local:7421",
                                         "lan_fingerprint":"4F:1A:9C","paired_devices_count":0,"onboarded":true}
                                        """);
                } else {
                    response.json(200, "{\"enabled\":true,\"lan\":true,\"port\":7420,\"open\":true}");
                }
            });

            assertEquals(0, run("web", "enable", "--lan", "--yes"));

            var output = out.toString();
            assertTrue(output.contains("web       enabled (lan), port 7420, open"));
            assertTrue(output.contains("https://mbp-oliver.local:7421"), "LAN URL is reported");
            assertTrue(output.contains("4F:1A:9C"), "Certificate fingerprint is reported");
        }

        @Test
        @DisplayName("enable --lan reports the LAN URL without a fingerprint when none is present")
        void enableLanWithoutFingerprint() throws Exception {
            runtime((request, response) -> {
                if ("/api/v1/status/connection".equals(request.target())) {
                    response.json(200, "{\"lan_enabled\":true,\"lan_url\":\"https://host:7421\","
                                        + "\"paired_devices_count\":0,\"onboarded\":true}");
                } else {
                    response.json(200, "{\"enabled\":true,\"lan\":true,\"port\":7420,\"open\":true}");
                }
            });

            assertEquals(0, run("web", "enable", "--lan", "--yes"));

            var output = out.toString();
            assertTrue(output.contains("https://host:7421"), "LAN URL is reported");
            assertFalse(output.contains("Fingerprint"), "No fingerprint line without a fingerprint");
        }

        @Test
        @DisplayName("enable --lan tolerates a missing connection status")
        void enableLanWithoutConnectionStatus() throws Exception {
            runtime((request, response) -> {
                if ("/api/v1/status/connection".equals(request.target())) {
                    response.json(404, "{\"error\":\"not_found\"}");
                } else {
                    response.json(200, "{\"enabled\":true,\"lan\":true,\"port\":7420,\"open\":true}");
                }
            });

            assertEquals(0, run("web", "enable", "--lan", "--yes"));
            assertEquals("web       enabled (lan), port 7420, open", out.toString().strip());
        }

        @Test
        @DisplayName("disable sends enabled false with the default port")
        void disable() throws Exception {
            var server = runtime((request, response) -> response.json(200,
                                "{\"enabled\":false,\"lan\":false,\"port\":7420,\"open\":false}"));

            assertEquals(0, run("web", "disable"));

            assertEquals("{\"enabled\":false,\"lan\":false,\"port\":7420}",
                                server.awaitRequest(Duration.ofSeconds(1)).bodyText());
            assertEquals(List.of("web       disabled", "\u2713 Web access closed"), out.toString().lines().toList());
        }

        @Test
        @DisplayName("reports a conflict")
        void conflict() throws Exception {
            runtime((request, response) -> response.json(409, "{\"code\":\"web_listener_conflict\"}"));

            assertEquals(PmOperator.EXIT_FAILURE, run("web", "enable"));
            assertTrue(err.toString().contains("The port is already in use"), err.toString());
        }

        @Test
        @DisplayName("describes a missing and a closed listener")
        void describe() {
            assertEquals("none", WebCommand.describe(null));
            assertEquals("enabled (loopback), port 1, not open", WebCommand.describe(Map.of("enabled", true,
                                "port", 1)));
        }

        @Test
        @DisplayName("refuses execution when token file has insecure permissions (PM-SEC-4)")
        void insecureTokenFile() throws Exception {
            runtime((request, response) -> response.json(200, "{\"enabled\":true}"));
            Files.setPosixFilePermissions(fixture.paths().runtimeToken(),
                                PosixFilePermissions.fromString("rw-r--r--"));

            assertEquals(PmOperator.EXIT_FAILURE, run("web", "enable"));
            assertTrue(err.toString().contains("has mode 0644, expected 0600"));
        }

        @Test
        @DisplayName("web pair issues pairing code and prints QR code")
        void pair() throws Exception {
            var server = runtime((request, response) -> {
                if ("/api/v1/web/pairings".equals(request.target()) && "POST".equals(request.method())) {
                    response.json(201, "{\"code\":\"CODE-999\",\"url\":\"http://127.0.0.1:7420/pair#code=CODE-999\"}");
                } else {
                    response.send(404, null, "");
                }
            });

            assertEquals(0, run("web", "pair", "--label", "my-phone"));
            var req = server.awaitRequest(Duration.ofSeconds(1));
            assertTrue(req.bodyText().contains("\"label\":\"my-phone\""));
            assertTrue(out.toString().contains("✓ Pairing code for my-phone: CODE-999 (valid until "), out.toString());
            assertTrue(out.toString().contains("http://127.0.0.1:7420/pair#code=CODE-999"));
        }

        @Test
        @DisplayName("web pair reports refusal on failure")
        void pairRefused() throws Exception {
            runtime((request, response) -> response.send(500, null, ""));
            assertEquals(PmOperator.EXIT_FAILURE, run("web", "pair"));
        }

        @ParameterizedTest(name = "web pair refuses the answer {0} and shows no made-up code")
        @ValueSource(strings = {"{}", "{\"code\":\"\"}", "{\"code\":\"   \"}", "{\"url\":\"http://127.0.0.1:7420/pair\"}"})
        @DisplayName("web pair refuses an answer without a usable code")
        void pairRefusesAnAnswerWithoutACode(String answer) throws Exception {
            runtime((request, response) -> {
                if ("/api/v1/web/pairings".equals(request.target()) && "POST".equals(request.method())) {
                    response.json(201, answer);
                } else {
                    response.send(404, null, "");
                }
            });

            assertEquals(PmOperator.EXIT_FAILURE, run("web", "pair", "--label", "my-phone"));
            assertFalse(out.toString().contains("Pairing code"), out.toString());
            assertFalse(out.toString().contains("CODE"), out.toString());
        }

        @Test
        @DisplayName("web pair prints URL returned by runtime on ephemeral port rather than default 7420")
        void pairPrintsUrlReturnedByRuntimeOnEphemeralPort() throws Exception {
            try (var mock = MockRuntime.start(MockRuntimeConfig.builder()
                                     .scenario(StandardScenarios.FULLY_ONBOARDED)
                                     .webPort(0)
                                     .timing(MockTiming.ORDERED)
                                     .build())) {
                var self = ProcessHandle.current();
                Files.writeString(mock.paths().runtimeRecord(),
                                    "{\"pid\":" + self.pid() + ",\"start_instant\":\"" + self.info().startInstant().orElseThrow() + "\"}",
                                    StandardCharsets.UTF_8);

                var outWriter = new StringWriter();
                var errWriter = new StringWriter();
                var env = Map.of(MachinePaths.ENV_BASE, mock.base().toString());
                var context = new OperatorContext(
                                    env,
                                    mock.base().getParent(),
                                    true,
                                    ClientEnvironment.capture(env),
                                    () -> null,
                                    null
                );

                int exitCode = PmOperator.execute(context, new PrintWriter(outWriter), new PrintWriter(errWriter), "web", "pair");
                assertEquals(0, exitCode);

                int livePort = mock.webPort();
                assertNotEquals(7420, livePort);
                String output = outWriter.toString();
                assertTrue(output.contains("http://127.0.0.1:" + livePort + "/pair#code="),
                                    "Output must contain live port " + livePort + ", but was:\n" + output);
                assertFalse(output.contains("7420"),
                                    "Output must not contain default port 7420, but was:\n" + output);
            }
        }

        @Test
        @DisplayName("web pair falls back to default port when runtime answer carries no url")
        void pairFallsBackToDefaultPortWhenRuntimeCarriesNoUrl() throws Exception {
            runtime((request, response) -> {
                if ("/api/v1/web/pairings".equals(request.target()) && "POST".equals(request.method())) {
                    response.json(201, "{\"code\":\"CODE-NOURL\"}");
                } else {
                    response.send(404, null, "");
                }
            });

            assertEquals(0, run("web", "pair"));
            assertTrue(out.toString().contains("✓ Pairing code: CODE-NOURL"));
            assertTrue(out.toString().contains("http://127.0.0.1:7420/pair#code=CODE-NOURL"));
        }

        @Test
        @DisplayName("web open opens browser with paired url or new code")
        void open() throws Exception {
            runtime((request, response) -> {
                if ("/api/v1/status".equals(request.target())) {
                    response.json(200, STATUS);
                } else if ("/api/v1/web/devices".equals(request.target())) {
                    response.json(200, "[{\"label\":\"paired-device\",\"paired_from\":\"loopback\","
                                        + "\"paired_by\":\"open\"}]");
                } else {
                    response.send(404, null, "");
                }
            });

            assertEquals(0, run("web", "open"));
            assertEquals(1, openedUris.size());
            assertEquals("http://127.0.0.1:7420", openedUris.get(0).toString());
            assertTrue(out.toString().contains("✓ Browser opened: http://127.0.0.1:7420"));
        }

        @Test
        @DisplayName("web open with --pair forces new pairing code")
        void openForcePair() throws Exception {
            runtime((request, response) -> {
                if ("/api/v1/status".equals(request.target())) {
                    response.json(200, STATUS);
                } else if ("/api/v1/web/pairings".equals(request.target())) {
                    response.json(201, "{\"code\":\"FORCE-1\",\"url\":\"http://127.0.0.1:7420/pair#code=FORCE-1\"}");
                } else {
                    response.send(404, null, "");
                }
            });

            assertEquals(0, run("web", "open", "--pair", "--yes"));
            assertEquals(1, openedUris.size());
            assertEquals("http://127.0.0.1:7420/pair#code=FORCE-1", openedUris.get(0).toString());
            assertTrue(out.toString().contains("✓ Browser opened: http://127.0.0.1:7420/pair#code=FORCE-1"));
        }

        @Test
        @DisplayName("web open reports manual link when browser opener fails")
        void openBrowserFailure() throws Exception {
            simulateBrowserError = true;
            runtime((request, response) -> {
                if ("/api/v1/status".equals(request.target())) {
                    response.json(200, STATUS);
                } else if ("/api/v1/web/devices".equals(request.target())) {
                    response.json(200, "[{\"label\":\"dev\"}]");
                } else if ("/api/v1/web/pairings".equals(request.target())) {
                    response.json(201, "{\"code\":\"MANUAL-1\"}");
                } else {
                    response.send(404, null, "");
                }
            });

            assertEquals(0, run("web", "open", "--yes"));
            assertTrue(out.toString().contains("– No browser opened: simulated browser failure"));
            assertTrue(out.toString().contains("Open manually: http://127.0.0.1:7420/pair#code=MANUAL-1"), out.toString());
        }

        @Test
        @DisplayName("web open opens no browser when the runtime issues no pairing code")
        void openWithoutCode() throws Exception {
            runtime((request, response) -> {
                if ("/api/v1/status".equals(request.target())) {
                    response.json(200, STATUS);
                } else if ("/api/v1/web/devices".equals(request.target())) {
                    response.json(200, "[]");
                } else {
                    response.send(404, null, "");
                }
            });

            var code = run("web", "open", "--yes");

            assertAll(
                                () -> assertNotEquals(0, code, "a refused code fails the verb: " + out),
                                () -> assertEquals(List.of(), openedUris, "no browser opens with a made-up code"),
                                () -> assertFalse(out.toString().contains("pair#code="), out.toString()));
        }

        @Test
        @DisplayName("web devices lists paired devices or empty message")
        void devicesList() throws Exception {
            runtime((request, response) -> {
                if ("/api/v1/web/devices".equals(request.target()) && "GET".equals(request.method())) {
                    response.json(200, """
                                        [
                                          {"label":"Work Laptop","paired_from":"127.0.0.1"},
                                          {"label":"Mobile","paired_from":"192.168.1.100"}
                                        ]
                                        """);
                } else {
                    response.send(404, null, "");
                }
            });

            assertEquals(0, run("web", "devices"));
            var text = out.toString();
            assertTrue(text.contains("Paired devices"));
            assertTrue(text.contains("Work Laptop"));
            assertTrue(text.contains("192.168.1.100"));

            out.getBuffer().setLength(0);
            fixture.stop();
            fixture.start((request, response) -> response.json(200, "[]"));
            assertEquals(0, run("web", "devices", "list"));
            assertTrue(out.toString().contains("No paired devices."));
        }

        @Test
        @DisplayName("web devices rename updates device label")
        void devicesRename() throws Exception {
            var server = runtime((request, response) -> {
                if ("/api/v1/web/devices/dev-123".equals(request.target()) && "PUT".equals(request.method())) {
                    response.send(200, null, "");
                } else {
                    response.send(404, null, "");
                }
            });

            assertEquals(0, run("web", "devices", "rename", "dev-123", "New Desktop"));
            assertTrue(out.toString().contains("Renamed: New Desktop"));
            var req = server.awaitRequest(Duration.ofSeconds(1));
            assertTrue(req.bodyText().contains("\"label\":\"New Desktop\""));
        }

        @Test
        @DisplayName("web devices rename requires arguments")
        void devicesRenameMissingArgs() throws Exception {
            runtime((request, response) -> response.send(200, null, ""));
            assertEquals(2, run("web", "devices", "rename"));
        }

        @Test
        @DisplayName("web devices revoke removes devices by id, others, or all")
        void devicesRevoke() throws Exception {
            var server = runtime((request, response) -> {
                if ("GET".equals(request.method()) && request.target().startsWith("/api/v1/web/devices")) {
                    response.json(200, "[]");
                } else if (request.target().startsWith("/api/v1/web/devices") && "DELETE".equals(request.method())) {
                    response.send(204, null, "");
                } else {
                    response.send(404, null, "");
                }
            });

            assertEquals(0, run("web", "devices", "revoke", "dev-1", "--yes"));
            assertTrue(out.toString().contains("Revoked: dev-1"));
            assertEquals("/api/v1/web/devices", server.awaitRequest(Duration.ofSeconds(1)).target());
            assertEquals("/api/v1/web/devices/dev-1", server.awaitRequest(Duration.ofSeconds(1)).target());

            out.getBuffer().setLength(0);
            assertEquals(0, run("web", "devices", "revoke", "--others", "--yes"));
            assertTrue(out.toString().contains("The devices are revoked. No browser is paired"),
                                "the runtime counted nothing: " + out);
            assertEquals("/api/v1/web/devices?scope=others", server.awaitRequest(Duration.ofSeconds(1)).target());

            out.getBuffer().setLength(0);
            assertEquals(0, run("web", "devices", "revoke", "--all", "--yes"));
            assertTrue(out.toString().contains("The devices are revoked. No browser is paired"),
                                "the runtime counted nothing: " + out);
            assertEquals("/api/v1/web/devices?scope=all", server.awaitRequest(Duration.ofSeconds(1)).target());
        }

        @Test
        @DisplayName("web devices revoke requires arguments")
        void devicesRevokeMissingArgs() throws Exception {
            runtime((request, response) -> response.send(200, null, ""));
            assertEquals(2, run("web", "devices", "revoke"));
        }

        @Test
        @DisplayName("web devices listener-off turns off network listener")
        void devicesListenerOff() throws Exception {
            var server = runtime((request, response) -> {
                if ("/api/v1/web/listeners/lan".equals(request.target()) && "DELETE".equals(request.method())) {
                    response.send(200, null, "");
                } else {
                    response.send(404, null, "");
                }
            });

            assertEquals(0, run("web", "devices", "listener-off"));
            assertTrue(out.toString().contains("✓ The network listener is off"));
            var request = server.awaitRequest(Duration.ofSeconds(1));
            // devices.listener-off closes the network listener alone (paired-devices.adoc#listener-off)
            assertEquals("DELETE /api/v1/web/listeners/lan", request.method() + " " + request.target());
        }
    }

    @Nested
    @DisplayName("runtime")
    class Runtime {

        @Test
        @DisplayName("bare runtime is a usage error: its usage on stderr, exit code 2")
        void bareRuntime() {
            assertEquals(2, run("runtime"));
            assertTrue(TestText.plain(err.toString()).contains("Usage: pm-operator runtime"), err.toString());
            assertEquals("", out.toString());
        }

        @Test
        @DisplayName("start reports a runtime that answers")
        void start() throws Exception {
            runtime((request, response) -> response.json(200, STATUS));

            assertEquals(0, run(Clock.fixed(Instant.parse("2026-10-05T12:00:00Z"), ZoneOffset.UTC), "runtime", "start"));
            assertEquals("\u2713 Runtime pm-mcpd 0.1 already running since 10:00.", out.toString().strip());
        }

        @Test
        @DisplayName("stop posts the stop request")
        void stop() throws Exception {
            var server = runtime((request, response) -> response.send(202, null, ""));

            assertEquals(0, run("runtime", "stop", "--now"));

            var request = server.awaitRequest(Duration.ofSeconds(1));
            assertEquals("POST", request.method());
            assertEquals("/api/v1/operator/runtime/stop", request.target());
            assertTrue(server.requests().stream()
                                                    .noneMatch(recorded -> "/api/v1/runtime/stop".equals(recorded.target())),
                                "no stop request goes to the legacy path");
            assertTrue(out.toString().contains("\u25d0 Stopping now. Start it again on this machine: pm-operator runtime start."),
                                out.toString());
            assertFalse(out.toString().contains("runtime stop --now"), "the act just done is no way on: " + out);
        }

        @Test
        @DisplayName("stop with --drain reports draining")
        void stopDrain() throws Exception {
            var server = runtime((request, response) -> response.send(202, null, ""));

            assertEquals(0, run("runtime", "stop", "--drain"));
            var req = server.awaitRequest(Duration.ofSeconds(1));
            assertEquals("/api/v1/operator/runtime/stop", req.target(), "the drain request takes the operator path");
            assertTrue(req.bodyText().contains("\"drain\":true"));
            // This runtime answers no status: nothing says that a way on applies, so none is named.
            assertEquals("\u25d0 Stopping when what runs is done.", TestText.plain(out.toString()).strip());
        }

        private String runtimeEndpoint(RuntimeActDialogue.Act act) {
            return act == RuntimeActDialogue.Act.UPGRADE
                                ? "/api/v1/operator/runtime/upgrade"
                                : "/api/v1/operator/runtime/stop";
        }

        private String[] runtimeArgs(RuntimeActDialogue.Act act, String flag) {
            return act == RuntimeActDialogue.Act.UPGRADE && "--now".equals(flag)
                                ? new String[]{"runtime", act.value(), "1.5.0", flag}
                                : new String[]{"runtime", act.value(), flag};
        }

        @ParameterizedTest(name = "{0} with --now")
        @EnumSource(RuntimeActDialogue.Act.class)
        @DisplayName("runtime stop|restart|upgrade with --now answers the choice of when")
        void runtimeActNow(RuntimeActDialogue.Act act) throws Exception {
            var endpoint = runtimeEndpoint(act);
            var server = runtime((request, response) -> {
                if (endpoint.equals(request.target()) && "POST".equals(request.method())) {
                    response.send(200, null, "");
                } else {
                    response.send(404, null, "");
                }
            });

            assertEquals(0, run(runtimeArgs(act, "--now")));
            var req = server.awaitRequest(Duration.ofSeconds(1));
            assertTrue(req.bodyText().contains("\"now\":true"), req.bodyText());
            assertTrue(req.bodyText().contains("\"when\":\"now\""), req.bodyText());
            if (act == RuntimeActDialogue.Act.STOP) {
                assertTrue(out.toString().contains("\u25d0 Stopping now."), out.toString());
            }
        }

        @ParameterizedTest(name = "{0} with --when-done")
        @EnumSource(RuntimeActDialogue.Act.class)
        @DisplayName("runtime stop|restart|upgrade with --when-done answers the choice of when for scripts")
        void runtimeActWhenDone(RuntimeActDialogue.Act act) throws Exception {
            var endpoint = runtimeEndpoint(act);
            var server = runtime((request, response) -> {
                if (endpoint.equals(request.target()) && "POST".equals(request.method())) {
                    response.send(202, null, "");
                } else {
                    response.send(404, null, "");
                }
            });

            assertEquals(0, run("runtime", act.value(), "--when-done"));
            var req = server.awaitRequest(Duration.ofSeconds(1));
            assertTrue(req.bodyText().contains("\"drain\":true"), req.bodyText());
            assertTrue(req.bodyText().contains("\"when\":\"drain\""), req.bodyText());
            assertFalse(req.bodyText().contains("\"now\":true"), req.bodyText());
            if (act == RuntimeActDialogue.Act.STOP) {
                assertTrue(out.toString().contains("\u25d0 Stopping when what runs is done."), out.toString());
            }
        }

        @ParameterizedTest(name = "{0} --no-input without an answer")
        @EnumSource(RuntimeActDialogue.Act.class)
        @DisplayName("runtime stop|restart|upgrade --no-input without an answer stops at the choice with exit 3")
        void runtimeActNoInputStopsAtTheChoice(RuntimeActDialogue.Act act) throws Exception {
            var server = runtime((request, response) -> response.send(404, null, ""));

            assertEquals(StartDialogue.EXIT_MISSING_INPUT, run("runtime", act.value(), "--no-input"));
            assertTrue(out.toString().contains(
                                                    "runtime " + act.value() + " needs the choice of when; answer it with --when-done or --now."),
                                out.toString());
            assertTrue(server.requests().isEmpty(),
                                "no runtime request before the missing-input guidance");
        }

        @Test
        @DisplayName("stop --when-done --no-input sends the drain without asking")
        void stopWhenDoneWithNoInput() throws Exception {
            var server = runtime((request, response) -> response.send(202, null, ""));

            assertEquals(0, run("runtime", "stop", "--when-done", "--no-input"));
            var req = server.awaitRequest(Duration.ofSeconds(1));
            assertTrue(req.bodyText().contains("\"when\":\"drain\""), req.bodyText());
        }

        @Test
        @DisplayName("stop refuses --now together with --when-done")
        void stopRejectsAContradiction() throws Exception {
            var server = runtime((request, response) -> response.send(202, null, ""));

            assertEquals(2, run("runtime", "stop", "--now", "--when-done"));
            assertTrue(err.toString().contains("--now cannot be combined with --drain or --when-done."),
                                err.toString());
            assertTrue(server.requests().isEmpty(), "no request before the usage error");
        }

        @Test
        @DisplayName("stop --no-input without a runtime says that there is nothing to stop")
        void stopNoInputWithoutRuntime() {
            assertEquals(0, run("runtime", "stop", "--no-input"));
            assertEquals("The runtime is not running; there is nothing to stop.", out.toString().strip());
        }

        @Test
        @DisplayName("stop --withdraw withdraws the drain on the operator's path")
        void stopWithdraw() throws Exception {
            var server = runtime((request, response) -> {
                if ("/api/v1/operator/runtime/stop".equals(request.target()) && "DELETE".equals(request.method())) {
                    response.send(200, null, "");
                } else {
                    response.send(404, null, "");
                }
            });

            assertEquals(0, run("runtime", "stop", "--withdraw"));

            var request = server.awaitRequest(Duration.ofSeconds(1));
            assertAll(
                                () -> assertEquals("DELETE", request.method()),
                                () -> assertEquals("/api/v1/operator/runtime/stop", request.target()),
                                () -> assertEquals("\u2713 The runtime keeps running; the stop was withdrawn.",
                                                    out.toString().strip()));
        }

        @Test
        @DisplayName("stop --withdraw of a drain of a signal prints its refusal")
        void stopWithdrawSignalDrain() throws Exception {
            runtime((request, response) -> response.json(409,
                                "{\"error\":\"not_withdrawable\",\"detail\":{\"key\":\"operator.system.signal_drain\",\"args\":{}}}"));

            assertEquals(1, run("runtime", "stop", "--withdraw"));
            assertAll(
                                () -> assertEquals("\u2717 The drain was started by a signal; it cannot be withdrawn.",
                                                    err.toString().strip()),
                                () -> assertFalse(err.toString().contains("HTTP"), err.toString()));
        }

        @Test
        @DisplayName("stop --withdraw too late prints its refusal")
        void stopWithdrawTooLate() throws Exception {
            runtime((request, response) -> response.json(409,
                                "{\"error\":\"not_withdrawable\",\"detail\":{\"key\":\"system.stopping.too_late\",\"args\":{}}}"));

            assertEquals(1, run("runtime", "stop", "--withdraw"));
            assertEquals("\u2717 Too late to keep it running; the runtime is stopping.", err.toString().strip());
        }

        @Test
        @DisplayName("stop --withdraw refused without a detail is too late")
        void stopWithdrawNotWithdrawable() throws Exception {
            runtime((request, response) -> response.json(409, "{\"error\":\"not_withdrawable\"}"));

            assertEquals(1, run("runtime", "stop", "--withdraw"));
            assertEquals("\u2717 Too late to keep it running; the runtime is stopping.", err.toString().strip());
        }

        @Test
        @DisplayName("stop --withdraw reports every other refusal as refused by the runtime")
        void stopWithdrawFailed() throws Exception {
            runtime((request, response) -> response.send(500, null, ""));

            assertEquals(1, run("runtime", "stop", "--withdraw"));
            assertAll(
                                () -> assertTrue(err.toString().contains("The runtime refused the request"), err.toString()),
                                () -> assertFalse(err.toString().contains("Failed to withdraw"), err.toString()));
        }

        @Test
        @DisplayName("stop without a runtime says that there is nothing to stop")
        void stopWithoutRuntime() {
            assertEquals(0, run("runtime", "stop", "--now"));
            assertEquals("The runtime is not running; there is nothing to stop.", out.toString().strip());
        }

        @Test
        @DisplayName("stop without a runtime asks nothing and says that there is nothing to stop")
        void stopWithoutRuntimeAsksNothing() {
            assertEquals(0, run("runtime", "stop"));
            assertEquals("The runtime is not running; there is nothing to stop.", out.toString().strip());
        }

        @Test
        @DisplayName("stop reports an unexpected answer")
        void stopRefused() throws Exception {
            runtime((request, response) -> response.send(500, null, ""));

            assertEquals(PmOperator.EXIT_FAILURE, run("runtime", "stop", "--now"));
        }

        @Test
        @DisplayName("restart posts restart request")
        void restart() throws Exception {
            var server = runtime((request, response) -> {
                if ("/api/v1/operator/runtime/stop".equals(request.target()) && "POST".equals(request.method())) {
                    response.send(202, null, "");
                } else {
                    response.send(404, null, "");
                }
            });

            assertEquals(0, run("runtime", "restart", "--drain"));
            assertTrue(out.toString().contains("Restarting"), out.toString());
            assertFalse(out.toString().contains("runtime   restarting"), out.toString());
            var req = server.awaitRequest(Duration.ofSeconds(1));
            assertTrue(req.bodyText().contains("\"then\":\"restart\""));
            assertTrue(req.bodyText().contains("\"drain\":true"));
        }

        @Test
        @DisplayName("upgrade posts upgrade request")
        void upgrade() throws Exception {
            var server = runtime((request, response) -> {
                if ("/api/v1/operator/runtime/upgrade".equals(request.target()) && "POST".equals(request.method())) {
                    response.send(200, null, "");
                } else {
                    response.send(404, null, "");
                }
            });

            assertEquals(0, run("runtime", "upgrade", "1.5.0", "--drain"));
            assertTrue(out.toString().contains("Upgrading to 1.5.0"), out.toString());
            assertFalse(out.toString().contains("runtime   upgrading"), out.toString());
            var req = server.awaitRequest(Duration.ofSeconds(1));
            assertTrue(req.bodyText().contains("\"version\":\"1.5.0\""));
            assertTrue(req.bodyText().contains("\"drain\":true"));
        }

        @Test
        @DisplayName("runtime start prints a line and exits 0 when the status carries no pid")
        void startWithoutAPidPrintsALineAndExitsZero() throws Exception {
            var version = Generators.letterStrings(1, 8).next();
            runtime((request, response) -> {
                if ("/api/v1/status".equals(request.target())) {
                    response.json(200, "{\"version\":\"" + version + "\"}");
                } else {
                    response.send(500, null, "");
                }
            });

            assertEquals(0, run("runtime", "start"));
            assertTrue(out.toString().contains("\u2713 Runtime pm-mcpd "), out.toString());
            assertTrue(out.toString().contains(" running."), out.toString());
            assertFalse(out.toString().contains("null"), out.toString());
        }

        @Test
        @DisplayName("upgrade --check performs version check and names both versions")
        void upgradeCheck() throws Exception {
            runtime((request, response) -> {
                if ("/api/v1/operator/runtime/upgrade/check".equals(request.target())) {
                    response.send(200, null,
                                        "{\"version\":\"0.10.0\",\"available\":true,\"release_date\":\"2026-10-11\"}");
                } else if ("/api/v1/status".equals(request.target())) {
                    response.send(200, null, "{\"version\":\"0.9.1\"}");
                } else {
                    response.send(404, null, "");
                }
            });

            assertEquals(0, run("runtime", "upgrade", "--check", "--consent", "check_updates"));
            assertTrue(out.toString().contains("0.10.0 available (2026-10-11), installed 0.9.1"), out.toString());
        }

        @Test
        @DisplayName("upgrade --notes displays release notes")
        void upgradeNotes() throws Exception {
            runtime((request, response) -> {
                if ("/api/v1/system/release-notes".equals(request.target())) {
                    response.send(200, null, "Release Notes: v1.5.0 introduces new features.");
                } else {
                    response.send(404, null, "");
                }
            });

            assertEquals(0, run("runtime", "upgrade", "--notes"));
            assertTrue(out.toString().contains("Release Notes: v1.5.0 introduces new features."));
        }

        @Test
        @DisplayName("upgrade --notes reports a refused read as the runtime's refusal and exits 1")
        void upgradeNotesNotFound() throws Exception {
            runtime((request, response) -> response.send(404, null, ""));

            assertEquals(1, run("runtime", "upgrade", "--notes"));
            assertTrue(err.toString().contains("\u2717"), err.toString());
            assertTrue(err.toString().contains("does not know the request"), err.toString());
            assertFalse(err.toString().contains("HTTP"), err.toString());
        }

        @Test
        @DisplayName("upgrade --withdraw withdraws pending upgrade")
        void upgradeWithdraw() throws Exception {
            runtime((request, response) -> {
                if ("/api/v1/operator/runtime/upgrade".equals(request.target()) && "DELETE".equals(request.method())) {
                    response.send(200, null, "");
                } else {
                    response.send(404, null, "");
                }
            });

            assertEquals(0, run("runtime", "upgrade", "--withdraw"));
            assertTrue(out.toString().contains("\u2713 The upgrade was withdrawn; "), out.toString());
        }

        @Test
        @DisplayName("upgrade --check reports a refusal and exits 1, printing no HTTP status")
        void upgradeCheckFailedIsARefusal() throws Exception {
            var detail = Generators.letterStrings(6, 20).next();
            runtime((request, response) -> response.send(500, null,
                                "{\"error\":\"internal_error\",\"message\":\"" + detail + "\"}"));

            assertEquals(1, run("runtime", "upgrade", "--check", "--consent", "check_updates"));
            assertTrue(err.toString().contains(detail), err.toString());
            assertFalse(err.toString().contains("HTTP"), err.toString());
        }

        @Test
        @DisplayName("upgrade --withdraw reports failure as the runtime's refusal and exits 1")
        void upgradeWithdrawFailed() throws Exception {
            runtime((request, response) -> response.send(500, null, ""));

            assertEquals(1, run("runtime", "upgrade", "--withdraw"));
            assertTrue(err.toString().contains("\u2717"), err.toString());
            assertFalse(err.toString().contains("HTTP"), err.toString());
        }
    }
}
