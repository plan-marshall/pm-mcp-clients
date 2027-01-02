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
import static org.junit.jupiter.api.Assertions.assertNotNull;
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
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.jline.terminal.impl.DumbTerminal;

import de.planmarshall.api.config.ConfigCheckResult;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.onboarding.DocumentsMode;
import de.planmarshall.api.onboarding.OnboardingAspect;
import de.planmarshall.api.resource.ApiErrorCode;
import de.planmarshall.api.resource.ErrorTexts;
import de.planmarshall.api.system.CleanupDurations;
import de.planmarshall.api.testsupport.FakeRuntimeServer;
import de.planmarshall.api.testsupport.RuntimeFixture;
import de.planmarshall.mock.MockRuntime;
import de.planmarshall.mock.MockRuntimeConfig;
import de.planmarshall.mock.StandardScenarios;
import de.planmarshall.mock.runtime.MockTiming;
import de.planmarshall.mock.scenario.RouteDefinition;
import de.planmarshall.mock.scenario.Scenario;
import de.planmarshall.mock.scenario.ScenarioRegistry;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import picocli.CommandLine.Command;

@EnableGeneratorController
@DisplayName("ConfigCommand")
class ConfigCommandTest {

    @TempDir
    Path tempDir;

    private RuntimeFixture fixture;
    private StringWriter out;
    private StringWriter err;

    @BeforeEach
    void setUp() throws IOException {
        fixture = RuntimeFixture.create();
        PmOperatorTest.writeLiveRecord(fixture);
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
        return executeWithTyped(TYPED, args);
    }

    /** What the terminal shows: the prompts, which the command's own output does not hold. */
    private final ByteArrayOutputStream terminal = new ByteArrayOutputStream();

    private String prompts() {
        return TestText.plain(terminal.toString(StandardCharsets.UTF_8));
    }

    private int executeWithTyped(String typed, String... args) {
        var input = new ByteArrayInputStream(typed.getBytes(StandardCharsets.UTF_8));
        var context = new OperatorContext(fixture.environment(), tempDir, true,
                            ClientEnvironment.capture(fixture.environment()),
                            () -> new DumbTerminal(input, terminal), null);
        return PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), args);
    }

    /** The keys a test types at a prompt: leaving it is enough for every case that reaches one. */
    private static final String TYPED = "q\n";

    @Test
    @DisplayName("bare config prints machine settings")
    void bareConfig() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/machine/settings".equals(request.target())) {
                response.json(200, SETTINGS);
            } else if ("/api/v1/config".equals(request.target())) {
                response.json(200, "[" + PORT_VALUE + "," + FLAG_VALUE + "]");
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("config");
        assertAll(
                            () -> assertEquals(3, code),
                            () -> assertTrue(out.toString().contains("How this machine is set up"), out.toString()),
                            () -> assertTrue(out.toString().contains("Language"), out.toString())
        );
    }

    @Test
    @DisplayName("config --no-input prints the settings, asks for no entry and exits 0 (CR2-218)")
    void bareConfigWithoutInputListsAndEnds() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/machine/settings".equals(request.target())) {
                response.json(200, SETTINGS);
            } else if ("/api/v1/config".equals(request.target())) {
                response.json(200, "[" + PORT_VALUE + "," + FLAG_VALUE + "]");
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("config", "--no-input");

        assertAll(
                            () -> assertEquals(0, code, err.toString()),
                            () -> assertTrue(out.toString().contains("How this machine is set up"), out.toString()),
                            () -> assertTrue(out.toString().contains("English, models English"), out.toString()),
                            () -> assertEquals("", prompts()),
                            () -> assertEquals("", err.toString())
        );
    }

    @Test
    @DisplayName("bare config falls back to the effective values the runtime serves")
    void bareConfigFallsBackToTheEffectiveValues() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/config".equals(request.target())) {
                response.json(200, "[" + PORT_VALUE + "," + FLAG_VALUE + "]");
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("config");
        assertAll(
                            () -> assertEquals(3, code),
                            () -> assertTrue(out.toString().contains("web.port"), out.toString()),
                            () -> assertTrue(out.toString().contains("7420"), out.toString())
        );
    }

    @ParameterizedTest(name = "in {0}")
    @ValueSource(strings = {"en", "de"})
    @DisplayName("bare config whose input ends before a choice leaves with 3 and says so, as its leave key does")
    void bareConfigWithEndedInputNamesItsCause(String language) throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/machine/settings".equals(request.target())) {
                response.json(200, SETTINGS);
            } else if ("/api/v1/config".equals(request.target())) {
                response.json(200, "[" + PORT_VALUE + "," + FLAG_VALUE + "]");
            } else {
                response.send(404, null, "");
            }
        });
        var environment = new HashMap<>(fixture.environment());
        environment.put("LANG", "de".equals(language) ? "de_DE.UTF-8" : "en_US.UTF-8");
        var context = new OperatorContext(environment, tempDir, true, ClientEnvironment.capture(environment),
                            () -> new DumbTerminal(new ByteArrayInputStream(new byte[0]), new ByteArrayOutputStream()),
                            null);

        int code = PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), "config");

        var left = "de".equals(language) ? "Verlassen: Die Einstellungen. Es wurde nichts gesendet."
                            : "Left the settings. Nothing was sent.";
        var errLines = err.toString().lines().toList();
        assertAll(
                            () -> assertEquals(3, code, err.toString()),
                            () -> assertTrue(out.toString().contains(left), out.toString()),
                            () -> assertFalse(errLines.stream().anyMatch(line -> "config:".equals(line.strip())),
                                                err.toString()));
    }

    @Test
    @DisplayName("config show reads the effective values and names each origin")
    void configShowListsTheEffectiveValues() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/config".equals(request.target())) {
                response.json(200, "[" + PORT_VALUE + "," + FLAG_VALUE + "," + OVERRIDDEN_VALUE + "]");
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("config", "show");
        var text = out.toString();
        assertAll(
                            () -> assertEquals(0, code, text),
                            () -> assertTrue(text.contains("Configuration"), text),
                            () -> assertTrue(text.contains("web.port"), text),
                            () -> assertTrue(text.contains("7420"), text),
                            () -> assertTrue(text.contains("machine"), text),
                            () -> assertTrue(text.contains("team"), text),
                            () -> assertTrue(text.contains("overrides machine"), text)
        );
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', textBlock = """
                        models.allowed            | Allowed models
                        providers.enabled         | Enabled providers
                        roles.assigned            | Assigned roles
                        cleanup.plans_after_days  | Archived plans (days)
                        cleanup.remind_after_days | Ask me again (days)
                        """)
    @DisplayName("config show names a setting of an aspect by its label, not by its key (CR2-212)")
    void configShowNamesASettingByItsLabel(String key, String label) throws Exception {
        var value = Generators.letterStrings(4, 9).next();
        fixture.start((request, response) -> {
            if ("/api/v1/config".equals(request.target())) {
                response.json(200, "[{\"key\":\"" + key + "\",\"value\":\"" + value
                                    + "\",\"origin\":\"machine\",\"revision\":1}]");
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("config", "show");
        var text = out.toString();
        assertAll(
                            () -> assertEquals(0, code, text + err),
                            () -> assertTrue(text.lines().anyMatch(line -> line.startsWith("  " + label + "   " + value)), text),
                            () -> assertFalse(text.contains(key), text)
        );
    }

    @Test
    @DisplayName("config show --machine is the explicit form of the read without a scope")
    void configShowMachineIsTheReadWithoutAScope() throws Exception {
        var targets = new CopyOnWriteArrayList<String>();
        fixture.start((request, response) -> {
            targets.add(request.target());
            if ("/api/v1/config".equals(request.target())) {
                response.json(200, "[" + PORT_VALUE + "," + FLAG_VALUE + "," + OVERRIDDEN_VALUE + "]");
            } else {
                response.send(404, null, "");
            }
        });

        int plainCode = execute("config", "show");
        var plain = out.toString();
        out.getBuffer().setLength(0);
        int machineCode = execute("config", "show", "--machine");
        var machine = out.toString();

        assertAll(
                            () -> assertEquals(0, plainCode, plain),
                            () -> assertEquals(0, machineCode, err.toString()),
                            () -> assertTrue(machine.contains("web.port"), machine),
                            () -> assertEquals(plain, machine),
                            () -> assertEquals(List.of("/api/v1/config", "/api/v1/config"), targets.stream()
                                                .filter(target -> target.startsWith("/api/v1/config")).toList()));
    }

    @ParameterizedTest(name = "--machine with {0}")
    @ValueSource(strings = {"--project", "--plan"})
    @DisplayName("config show refuses --machine together with another level and reads nothing")
    void configShowRefusesTwoLevels(String other) throws Exception {
        var targets = new CopyOnWriteArrayList<String>();
        fixture.start((request, response) -> {
            targets.add(request.target());
            response.json(200, "[" + PORT_VALUE + "]");
        });

        int code = execute("config", "show", "--machine", other, Generators.letterStrings(4, 12).next());

        assertAll(
                            () -> assertEquals(2, code, out.toString()),
                            () -> assertTrue(err.toString().contains("Name one level: --machine, --project or --plan."),
                                                err.toString()),
                            () -> assertTrue(targets.stream().noneMatch(target -> target.startsWith("/api/v1/config")),
                                                targets.toString()));
    }

    @ParameterizedTest(name = "config {0}")
    @ValueSource(strings = {"show --machine --project ?", "show --machine --project=?", "show --machine --project",
                        "show --machine --project .", "show --machine --plan ?", "show --project ? --plan ?",
                        "set --machine --project ? web.port PORT", "unset --machine --plan ? web.port"})
    @DisplayName("two levels are refused before the project or the plan is asked for, and nothing is read")
    void refusesTwoLevelsBeforeTheSelector(String line) throws Exception {
        var targets = new CopyOnWriteArrayList<String>();
        fixture.start((request, response) -> {
            targets.add(request.target());
            response.json(200, "[]");
        });

        var port = String.valueOf(Generators.integers(1024, 65535).next());

        int code = execute(("config " + line).replace("PORT", port).split(" "));

        assertAll(
                            () -> assertEquals(2, code, out.toString()),
                            () -> assertTrue(err.toString().contains("Name one level: --machine, --project or --plan."),
                                                err.toString()),
                            () -> assertEquals(List.of(), targets));
    }

    @Test
    @DisplayName("two levels typed at the console's prompt are refused before a project is asked for too")
    void refusesTwoLevelsBeforeTheSelectorInTheConsole() throws Exception {
        try (var session = ConsoleSession.start(StandardScenarios.FULLY_ONBOARDED)) {
            session.run();
            session.awaitPrompt();

            session.virtual().type("config show --machine --project ?\n");

            session.awaitRaw("Name one level: --machine, --project or --plan.");
            assertFalse(session.virtual().rawOutput().contains("Project?   1-"), "a project was asked for");
        }
    }

    @Test
    @DisplayName("config show aligns the values in one column")
    void configShowAlignsTheValues() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/config".equals(request.target())) {
                response.json(200, "[" + PORT_VALUE + "," + FLAG_VALUE + "]");
            } else {
                response.send(404, null, "");
            }
        });

        execute("config", "show");
        var text = out.toString();
        var port = rowOf(text, "web.port");
        var flag = rowOf(text, "console.full_screen");

        assertAll(
                            () -> assertNotNull(port, text),
                            () -> assertNotNull(flag, text),
                            () -> assertEquals(port.indexOf("7420"), flag.indexOf("true"), text),
                            () -> assertEquals("machine", port.substring(port.indexOf("7420")).replace("7420", "").trim(),
                                                text));
    }

    @Test
    @DisplayName("config show of an aspect: its title with the level, labels, values in words, what is overridden, and the command that changes it")
    void configShowDrawsAnAspect() throws Exception {
        var project = "pr-" + Generators.letterStrings(4, 8).next().toLowerCase(Locale.ROOT);
        fixture.start((request, response) -> {
            if (("/api/v1/config?project=" + project).equals(request.target())) {
                response.json(200, "[" + PORT_VALUE + "," + OVERRIDDEN_VALUE + ","
                                    + "{\"key\":\"plan_defaults.method\",\"value\":\"method.test-first\",\"origin\":\"machine\",\"revision\":1},"
                                    + "{\"key\":\"plan_defaults.asking\",\"value\":\"ask.key-points\",\"origin\":\"default\",\"revision\":0}]");
            } else if ("/api/v1/config".equals(request.target())) {
                response.json(200, "[{\"key\":\"plan_defaults.landing\",\"value\":\"landing.main\",\"origin\":\"machine\",\"revision\":2}]");
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("config", "show", "plan-defaults", "--project", project);

        var text = out.toString();
        var lines = text.lines().toList();
        var landing = rowOf(text, "Landing");
        var method = rowOf(text, "Method");
        assertAll(
                            () -> assertEquals(0, code, text + err),
                            () -> assertEquals("Plan defaults \u00b7 project " + project, lines.getFirst(), text),
                            () -> assertNotNull(landing, text),
                            () -> assertNotNull(method, text),
                            () -> assertTrue(landing.startsWith("  Landing   Pull request"), text),
                            () -> assertTrue(landing.endsWith("team      overrides machine: Main branch"), text),
                            () -> assertEquals(landing.indexOf("Pull request"), method.indexOf("Test first"), text),
                            () -> assertTrue(text.contains("  Asking    Ask at key points   default"), text),
                            () -> assertTrue(lines.contains("Change: pm-operator config plan-defaults --project " + project), text),
                            () -> assertTrue(text.contains("  Landing is set by the project's team (.marshall/config/); change it in the project setup."), text),
                            () -> assertFalse(text.contains("plan_defaults."), text),
                            () -> assertFalse(text.contains("web.port"), text));
    }

    @Test
    @DisplayName("config show names the store as config does, and a key no aspect owns keeps its key and names config set")
    void configShowNamesTheStoreAndKeepsAPlainKey() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/config".equals(request.target())) {
                response.json(200, "[" + PORT_VALUE + ","
                                    + "{\"key\":\"credentials.store\",\"value\":\"os\",\"origin\":\"machine\",\"revision\":1}]");
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("config", "show");

        var text = out.toString();
        var lines = text.lines().toList();
        assertAll(
                            () -> assertEquals(0, code, text + err),
                            () -> assertTrue(lines.contains("Credentials \u00b7 machine"), text),
                            () -> assertTrue(lines.contains("  Store   the operating system's store   machine"), text),
                            () -> assertTrue(lines.contains("Change: pm-operator config credentials"), text),
                            () -> assertTrue(lines.contains("Configuration \u00b7 machine"), text),
                            () -> assertTrue(lines.contains("  web.port   7420   machine"), text),
                            () -> assertTrue(lines.contains("Change: pm-operator config set <key> <value>"), text),
                            () -> assertFalse(text.contains("credentials.store"), text));
    }

    @Test
    @DisplayName("config show selects one key and leaves with 1 when it is not set")
    void configShowSelectsOneKey() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/config".equals(request.target())) {
                response.json(200, "[" + PORT_VALUE + "," + FLAG_VALUE + "]");
            } else {
                response.send(404, null, "");
            }
        });

        int selected = execute("config", "show", "web.port");
        var text = out.toString();
        assertAll(
                            () -> assertEquals(0, selected, text),
                            () -> assertTrue(text.contains("web.port"), text),
                            () -> assertFalse(text.contains("console.full_screen"), text));
        // A key that selects nothing is a refusal: LocalRefusalStreamTest proves it on stderr.
    }

    @Test
    @DisplayName("config set writes one key at one level")
    void configSetWritesTheLevelRoute() throws Exception {
        var requests = new ArrayList<String>();
        fixture.start((request, response) -> {
            requests.add(request.method() + " " + request.target());
            if ("GET".equals(request.method()) && "/api/v1/config".equals(request.target())) {
                response.json(200, "[" + valueOf("custom.timeout", "30", 4) + "]");
            } else if ("PUT".equals(request.method())
                                && "/api/v1/config/machine/custom.timeout".equals(request.target())) {
                response.json(200, "{\"key\":\"custom.timeout\",\"value\":\"60\",\"origin\":\"machine\"}");
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("config", "set", "custom.timeout", "60");
        assertAll(
                            () -> assertEquals(0, code, out.toString()),
                            () -> assertTrue(TestText.plain(out.toString()).contains("✓ Config custom.timeout set to 60"),
                                                out.toString()),
                            () -> assertTrue(requests.contains("PUT /api/v1/config/machine/custom.timeout"),
                                                requests.toString()));
    }

    @ParameterizedTest(name = "{0} {1}")
    @CsvSource({"--project, project", "--plan, plan"})
    @DisplayName("CR2-037: the result of a write names the level below the machine")
    void configSetNamesTheLevel(String option, String level) throws Exception {
        var name = Generators.letterStrings(4, 12).next().toLowerCase(Locale.ROOT);
        fixture.start((request, response) -> {
            if ("GET".equals(request.method()) && request.target().startsWith("/api/v1/config")) {
                response.json(200, "[" + valueOf("custom.timeout", "30", 4) + "]");
            } else if ("PUT".equals(request.method())) {
                response.json(200, "{\"key\":\"custom.timeout\",\"value\":\"60\",\"origin\":\"" + level + "\"}");
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("config", "set", "custom.timeout", "60", option, name);

        var text = TestText.plain(out.toString());
        assertAll(
                            () -> assertEquals(0, code, text + err),
                            () -> assertTrue(text.contains("Config custom.timeout set to 60 \u00b7 " + level + " " + name), text));
    }

    @Test
    @DisplayName("config set sends the revision the value was read with")
    void configSetSendsTheRevision() throws Exception {
        var bodies = new ArrayList<String>();
        fixture.start((request, response) -> {
            if ("/api/v1/config".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, "[" + valueOf("custom.timeout", "30", 4) + "]");
            } else if ("PUT".equals(request.method())) {
                bodies.add(request.bodyText());
                response.json(200, valueOf("custom.timeout", "60", 5));
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("config", "set", "custom.timeout", "60");

        assertAll(
                            () -> assertEquals(0, code, out.toString()),
                            () -> assertEquals(1, bodies.size(), bodies.toString()),
                            () -> assertTrue(bodies.get(0).contains("\"revision\":4"), bodies.get(0)),
                            () -> assertTrue(bodies.get(0).contains("\"value\":\"60\""), bodies.get(0)));
    }

    @Test
    @DisplayName("config unset sends the revision the value was read with")
    void configUnsetSendsTheRevision() throws Exception {
        var bodies = new ArrayList<String>();
        fixture.start((request, response) -> {
            if ("/api/v1/config".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, "[" + valueOf("custom.flag", "on", 4) + "]");
            } else if ("DELETE".equals(request.method())) {
                bodies.add(request.bodyText());
                response.send(204, null, "");
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("config", "unset", "custom.flag");

        assertAll(
                            () -> assertEquals(0, code, out.toString()),
                            () -> assertEquals(1, bodies.size(), bodies.toString()),
                            () -> assertTrue(bodies.get(0).contains("\"revision\":4"), bodies.get(0)),
                            () -> assertFalse(bodies.get(0).contains("\"value\""), bodies.get(0)));
    }

    @Test
    @DisplayName("a conflict prints the current value without the HTTP status and applies again")
    void configSetConflictAppliesAgain() throws Exception {
        var bodies = new ArrayList<String>();
        fixture.start((request, response) -> {
            if ("/api/v1/config".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, "[" + valueOf("custom.timeout", "30", 4) + "]");
            } else if ("PUT".equals(request.method())) {
                bodies.add(request.bodyText());
                if (bodies.size() == 1) {
                    response.json(409, conflictOf("custom.timeout", "30", 5));
                } else {
                    response.json(200, valueOf("custom.timeout", "60", 6));
                }
            } else {
                response.send(404, null, "");
            }
        });

        int code = executeWithTyped("\n", "config", "set", "custom.timeout", "60");
        var text = out.toString();

        assertAll(
                            () -> assertEquals(0, code, text),
                            () -> assertTrue(err.toString().contains(
                                                "Changed meanwhile: it is now 30. Yours was not applied."), err.toString()),
                            () -> assertFalse(err.toString().contains("HTTP 409"), err.toString()),
                            () -> assertFalse(text.contains("Changed meanwhile"), text),
                            () -> assertEquals(2, bodies.size(), bodies.toString()),
                            () -> assertTrue(bodies.get(1).contains("\"revision\":5"), bodies.get(1)));
    }

    @Test
    @DisplayName("a conflict kept with k leaves the current value")
    void configSetConflictKeepsTheCurrentValue() throws Exception {
        var bodies = new ArrayList<String>();
        fixture.start((request, response) -> {
            if ("/api/v1/config".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, "[" + valueOf("custom.timeout", "30", 4) + "]");
            } else if ("PUT".equals(request.method())) {
                bodies.add(request.bodyText());
                response.json(409, conflictOf("custom.timeout", "30", 5));
            } else {
                response.send(404, null, "");
            }
        });

        int code = executeWithTyped("k\n", "config", "set", "custom.timeout", "60");
        var text = out.toString();

        assertAll(
                            () -> assertEquals(0, code, text),
                            () -> assertTrue(text.contains("No setting changed."), text),
                            () -> assertEquals(1, bodies.size(), bodies.toString()));
    }

    @Test
    @DisplayName("a second conflict on retry prints the conflict line again and allows retrying")
    void secondConflictPrintsConflictLineAgain() throws Exception {
        var key = "custom." + Generators.letterStrings(4, 8).next();
        var bodies = new ArrayList<String>();
        fixture.start((request, response) -> {
            if ("/api/v1/config".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, "[" + valueOf(key, "30", 4) + "]");
            } else if ("PUT".equals(request.method())) {
                bodies.add(request.bodyText());
                if (bodies.size() == 1) {
                    response.json(409, conflictOf(key, "30", 5));
                } else if (bodies.size() == 2) {
                    response.json(409, conflictOf(key, "45", 6));
                } else {
                    response.json(200, valueOf(key, "60", 7));
                }
            } else {
                response.send(404, null, "");
            }
        });

        int code = executeWithTyped("\n\n", "config", "set", key, "60");
        var text = out.toString();
        var errors = err.toString();

        assertAll(
                            () -> assertEquals(0, code, text),
                            () -> assertFalse(text.contains("Changed meanwhile"), text),
                            () -> assertTrue(errors.contains("Changed meanwhile: it is now 30. Yours was not applied."), errors),
                            () -> assertTrue(errors.contains("Changed meanwhile: it is now 45. Yours was not applied."), errors),
                            () -> assertFalse(errors.contains("HTTP 409"), errors),
                            () -> assertEquals(3, bodies.size(), bodies.toString()),
                            () -> assertTrue(bodies.get(2).contains("\"revision\":6"), bodies.get(2)));
    }

    @Test
    @DisplayName("a conflict with --no-input leaves with 3")
    void configSetConflictWithNoInputLeavesWithThree() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/config".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, "[" + valueOf("custom.timeout", "30", 4) + "]");
            } else if ("PUT".equals(request.method())) {
                response.json(409, conflictOf("custom.timeout", "30", 5));
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("config", "set", "custom.timeout", "60", "--no-input");
        var text = out.toString();

        assertAll(
                            () -> assertEquals(3, code, text),
                            () -> assertEquals(List.of(
                                                                    "Changed meanwhile: it is now 30. Yours was not applied.",
                                                                    "Changed meanwhile: it is now 30; --no-input stops here."),
                                                text.lines().toList(),
                                                "the conflict line, then the --no-input line, both on stdout"),
                            () -> assertEquals("", err.toString(), "no refusal line on stderr"));
    }

    @Test
    @DisplayName("config unset applies again against the revision the conflict named")
    void configUnsetConflictAppliesAgain() throws Exception {
        var bodies = new ArrayList<String>();
        fixture.start((request, response) -> {
            if ("/api/v1/config".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, "[" + valueOf("custom.flag", "on", 4) + "]");
            } else if ("DELETE".equals(request.method())) {
                bodies.add(request.bodyText());
                if (bodies.size() == 1) {
                    response.json(409, conflictOf("custom.flag", "off", 5));
                } else {
                    response.send(204, null, "");
                }
            } else {
                response.send(404, null, "");
            }
        });

        int code = executeWithTyped("\n", "config", "unset", "custom.flag");

        assertAll(
                            () -> assertEquals(0, code, out.toString()),
                            () -> assertEquals(2, bodies.size(), bodies.toString()),
                            () -> assertTrue(bodies.get(1).contains("\"revision\":5"), bodies.get(1)));
    }

    @Test
    @DisplayName("config set names a refused revision read and writes nothing")
    void configSetNamesARefusedRevisionRead() throws Exception {
        var writes = new ArrayList<String>();
        fixture.start((request, response) -> {
            if ("/api/v1/config".equals(request.target()) && "GET".equals(request.method())) {
                response.json(500, "{\"error\":\"refused\"}");
            } else if ("PUT".equals(request.method())) {
                writes.add(request.target());
                response.json(200, valueOf("custom.timeout", "60", 5));
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("config", "set", "custom.timeout", "60");

        assertAll(
                            () -> assertEquals(PmOperator.EXIT_FAILURE, code, out.toString()),
                            () -> assertTrue(err.toString().contains("Its code is refused (status 500); this client does not know it."),
                                                err.toString()),
                            () -> assertFalse(err.toString().contains("HTTP"), err.toString()),
                            () -> assertFalse(out.toString().contains("The runtime refused"), out.toString()),
                            () -> assertTrue(writes.isEmpty(), writes.toString()));
    }

    @Test
    @DisplayName("config unset removes one key at one level")
    void configUnsetRemovesTheLevelRoute() throws Exception {
        var requests = new ArrayList<String>();
        fixture.start((request, response) -> {
            requests.add(request.method() + " " + request.target());
            if ("GET".equals(request.method()) && "/api/v1/config".equals(request.target())) {
                response.json(200, "[" + valueOf("custom.flag", "on", 4) + "]");
            } else if ("DELETE".equals(request.method())
                                && "/api/v1/config/machine/custom.flag".equals(request.target())) {
                response.send(204, null, "");
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("config", "unset", "custom.flag");
        assertAll(
                            () -> assertEquals(0, code, out.toString()),
                            () -> assertTrue(TestText.plain(out.toString()).contains("✓ Config custom.flag unset"), out.toString()),
                            () -> assertTrue(requests.contains("DELETE /api/v1/config/machine/custom.flag"),
                                                requests.toString()));
    }

    @Test
    @DisplayName("config set --plan \"\" refuses on stderr before any request")
    void configSetRefusesABlankPlan() throws Exception {
        var requests = new ArrayList<String>();
        fixture.start((request, response) -> {
            requests.add(request.method() + " " + request.target());
            response.send(404, null, "");
        });
        var key = "custom." + Generators.letterStrings(4, 8).next().toLowerCase(Locale.ROOT);

        int code = execute("config", "set", key, Generators.letterStrings(4, 8).next(), "--plan", "");

        assertAll(
                            () -> assertEquals(1, code, out.toString() + err),
                            () -> assertTrue(err.toString().contains("--plan needs a plan id."), err.toString()),
                            () -> assertEquals("", out.toString()),
                            () -> assertTrue(requests.isEmpty(), requests.toString()));
    }

    @Test
    @DisplayName("config unset --plan \"\" refuses on stderr before any request")
    void configUnsetRefusesABlankPlan() throws Exception {
        var requests = new ArrayList<String>();
        fixture.start((request, response) -> {
            requests.add(request.method() + " " + request.target());
            response.send(404, null, "");
        });
        var key = "custom." + Generators.letterStrings(4, 8).next().toLowerCase(Locale.ROOT);

        int code = execute("config", "unset", key, "--plan", "");

        assertAll(
                            () -> assertEquals(1, code, out.toString() + err),
                            () -> assertTrue(err.toString().contains("--plan needs a plan id."), err.toString()),
                            () -> assertEquals("", out.toString()),
                            () -> assertTrue(requests.isEmpty(), requests.toString()));
    }

    @Test
    @DisplayName("a refused settings read names the refusal and leaves with 1")
    void aRefusedSettingsReadLeavesWithOne() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/config".equals(request.target())) {
                response.json(500, "{\"error\":\"refused\"}");
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("config", "show");
        assertAll(
                            () -> assertEquals(1, code),
                            () -> assertTrue(err.toString().contains("\u2717"), err.toString()),
                            () -> assertFalse((out.toString() + err).contains("HTTP 500"), out + " " + err)
        );
    }


    @Test
    @DisplayName("config set refuses only the keys the one table owns")
    void configSetOwnsOnlyTheSpecifiedKeys() throws Exception {
        var requests = new ArrayList<String>();
        fixture.start((request, response) -> {
            requests.add(request.method() + " " + request.target());
            if ("GET".equals(request.method())) {
                response.json(200, "[]");
            } else if ("PUT".equals(request.method())) {
                response.json(200, "{\"key\":\"x\",\"value\":\"1\",\"origin\":\"machine\",\"revision\":1}");
            } else {
                response.send(404, null, "");
            }
        });

        int store = execute("config", "set", "credentials.store", "file");
        var refused = err.toString();
        err.getBuffer().setLength(0);
        int credential = execute("config", "set", "credentials.github", "anything");
        int roleish = execute("config", "set", "roleset", "1");

        assertAll(
                            () -> assertEquals(1, store, refused),
                            () -> assertTrue(refused.contains("pm-operator config credentials"), refused),
                            () -> assertEquals(0, credential, out.toString()),
                            () -> assertTrue(requests.contains("PUT /api/v1/config/machine/credentials.github"),
                                                requests.toString()),
                            () -> assertEquals(0, roleish, out.toString()),
                            () -> assertTrue(requests.contains("PUT /api/v1/config/machine/roleset"),
                                                requests.toString()));
    }

    @Test
    @DisplayName("config set refuses an aspect-owned key and names its verb")
    void configSetRefusesTheNewAspects() {
        int code = execute("config", "set", "models.allowed", "anthropic:claude");
        var plain = TestText.plain(err.toString());
        assertAll(
                            () -> assertEquals(1, code),
                            () -> assertTrue(plain.contains("models.allowed cannot be set directly"), err.toString()),
                            () -> assertTrue(plain.contains("owned by 'models'"), err.toString()),
                            () -> assertTrue(plain.contains("pm-operator config models"), err.toString()),
                            () -> assertFalse(err.toString().contains("409"), err.toString())
        );
    }

    @Test
    @DisplayName("config set refuses aspect-owned keys with 409 aspect_owned")
    void configSetRefusesAspectOwned() {
        int code = execute("config", "set", "language.interface", "de");
        var plain = TestText.plain(err.toString());
        assertAll(
                            () -> assertEquals(1, code),
                            () -> assertTrue(plain.contains("language.interface cannot be set directly")),
                            () -> assertTrue(plain.contains("owned by 'language'")),
                            () -> assertTrue(plain.contains("pm-operator config language"))
        );

        err.getBuffer().setLength(0);
        int code2 = execute("config", "set", "plan_defaults.method", "test-first");
        var plain2 = TestText.plain(err.toString());
        assertAll(
                            () -> assertEquals(1, code2),
                            () -> assertTrue(plain2.contains("plan_defaults.method cannot be set directly")),
                            () -> assertTrue(plain2.contains("owned by 'plan-defaults'")),
                            () -> assertTrue(plain2.contains("pm-operator config plan-defaults"))
        );
    }

    @Test
    @DisplayName("config harnesses stops with code 3 when --no-input meets the scan consent")
    void configHarnessesNoInputNeedsConsent() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/onboarding/state".equals(request.target())) {
                response.json(200, ONBOARD_COMPLETED);
            } else if ("/api/v1/onboarding/step".equals(request.target())) {
                response.json(200, request.bodyText().contains("reconfigure:harnesses")
                                    ? HARNESS_CONSENT : SETTINGS_CHOOSE);
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("config", "harnesses", "--add", "codex", "--no-input");
        assertAll(
                            () -> assertEquals(3, code, out.toString()),
                            () -> assertTrue(out.toString().contains("The run stopped at a choice it was not given"),
                                                out.toString())
        );
    }

    @Test
    @DisplayName("config language runs the aspect's later run with its arguments as answers")
    void configLanguageRunsTheAspect() throws Exception {
        var steps = new ArrayList<String>();
        fixture.start((request, response) -> {
            if ("/api/v1/onboarding/state".equals(request.target())) {
                response.json(200, ONBOARD_COMPLETED);
            } else if ("/api/v1/onboarding/step".equals(request.target())) {
                var body = request.bodyText() == null ? "" : request.bodyText();
                steps.add(body);
                if (body.contains("reconfigure:language")) {
                    response.json(200, LANGUAGE_RECONFIGURE);
                } else if (body.contains("\"set\"")) {
                    response.json(200, SETTINGS_CHOOSE);
                } else {
                    response.json(200, SETTINGS_CHOOSE);
                }
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("config", "language", "--interface", "de");
        var text = out.toString();
        assertAll(
                            () -> assertEquals(0, code, text),
                            () -> assertTrue(steps.get(0).contains("\"link\":\"settings\""), steps.toString()),
                            () -> assertTrue(steps.get(1).contains("\"link\":\"reconfigure:language\""),
                                                steps.toString()),
                            () -> assertTrue(steps.get(2).contains("\"link\":\"set\""), steps.toString()),
                            () -> assertTrue(steps.get(2).contains("\"interface\":\"de\""), steps.toString()),
                            () -> assertTrue(TestText.plain(text).contains("Interface   de"), text),
                            () -> assertTrue(TestText.plain(text).contains("✓ Languages recorded"), text));
    }

    @Test
    @DisplayName("a config aspect reports a step the runtime refuses")
    void configAspectReportsARefusedStep() throws Exception {
        PmOperatorTest.writeLiveRecord(fixture);
        var steps = new ArrayList<String>();
        fixture.start((request, response) -> {
            if ("/api/v1/onboarding/state".equals(request.target())) {
                response.json(200, ONBOARD_COMPLETED);
            } else if ("/api/v1/onboarding/step".equals(request.target())) {
                steps.add(request.bodyText() == null ? "" : request.bodyText());
                response.send(409, null, "");
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("config", "language", "--interface", "de");

        assertAll(
                            () -> assertEquals(1, code),
                            () -> assertFalse(steps.isEmpty(), "the refused request must be a step POST: " + steps),
                            () -> assertTrue(err.toString().contains("The runtime refused"), err.toString()));
    }

    @Test
    @DisplayName("a config aspect renders the refusal of the initial state read")
    void configAspectReportsARefusedStateRead() throws Exception {
        PmOperatorTest.writeLiveRecord(fixture);
        var requests = new ArrayList<String>();
        fixture.start((request, response) -> {
            requests.add(request.method() + " " + request.target());
            response.send(409, null, "{\"error\":\"onboarding_incomplete\"}");
        });

        int code = execute("config", "language", "--interface", "de");

        assertAll(
                            () -> assertEquals(1, code, out.toString() + err),
                            () -> assertTrue(requests.contains("GET /api/v1/onboarding/state"), requests.toString()),
                            () -> assertTrue(err.toString().contains("A setup step is still missing"), err.toString()),
                            () -> assertFalse(out.toString().contains("A setup step is still missing"), out.toString()));
    }

    @Test
    @DisplayName("a config aspect carries its consent and answers a consent state with yes")
    void configHarnessesRunsTheAspect() throws Exception {
        var steps = new ArrayList<String>();
        fixture.start((request, response) -> {
            if ("/api/v1/onboarding/state".equals(request.target())) {
                response.json(200, ONBOARD_COMPLETED);
            } else if ("/api/v1/onboarding/step".equals(request.target())) {
                var body = request.bodyText() == null ? "" : request.bodyText();
                steps.add(body);
                if (body.contains("reconfigure:harnesses")) {
                    response.json(200, HARNESS_CONSENT);
                } else {
                    response.json(200, SETTINGS_CHOOSE);
                }
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("config", "harnesses", "--consent", "scan_harnesses", "--no-icons");
        var text = out.toString();
        assertAll(
                            () -> assertEquals(0, code, text),
                            () -> assertTrue(steps.get(1).contains("\"link\":\"reconfigure:harnesses\""),
                                                steps.toString()),
                            () -> assertTrue(steps.get(2).contains("\"link\":\"yes\""), steps.toString()),
                            () -> assertTrue(TestText.plain(text).contains("✓ Harnesses recorded"), text));
    }

    @Test
    @DisplayName("config consents shows remembered consents")
    void configConsents() throws Exception {
        fixture.start(sensibleSettings());

        int code = execute("config", "consents");
        assertEquals(3, code, out.toString());
        assertTrue(out.toString().contains("The consents you said not to ask again"), out.toString());
        assertTrue(out.toString().contains("scan_harnesses"), out.toString());
    }

    @Test
    @DisplayName("config consents names the failed settings read when there are none to list")
    void configConsentsWithoutSettings() throws Exception {
        fixture.start((request, response) -> response.send(500, null, ""));

        int code = execute("config", "consents");
        assertEquals(1, code, out.toString());
        assertTrue(err.toString().contains("\u2717"), err.toString());
        assertFalse((out.toString() + err).contains("HTTP"), out + " " + err);
    }

    @Test
    @DisplayName("an argument no state of the run asks for is reported, never dropped")
    void configReportsAnUnusedArgument() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/onboarding/state".equals(request.target())) {
                response.json(200, ONBOARD_COMPLETED);
            } else if ("/api/v1/onboarding/step".equals(request.target())) {
                var body = request.bodyText() == null ? "" : request.bodyText();
                response.json(200, body.contains("reconfigure:models") ? MODELS_RECONFIGURE : SETTINGS_CHOOSE);
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("config", "models", "--allow", "anthropic:claude");
        assertEquals(3, code, "out: " + out + " err: " + err);
        assertTrue(out.toString().contains("--allow was not used"), out.toString());
    }

    private void serveSettings() throws IOException {
        fixture.start((request, response) -> {
            if ("/api/v1/machine/settings".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, SETTINGS);
            } else if ("/api/v1/machine/settings".equals(request.target())) {
                response.json(200, "{\"applied\":true,\"conflict\":false,\"revision\":5}");
            } else {
                response.send(404, null, "");
            }
        });
    }

    /**
     * Runs the verb on a terminal whose {@code LANG} names the interface language and the alphabet:
     * one without UTF-8 is written in ASCII, where a sign and an umlaut take a cell more.
     */
    private int executeWithLang(String lang, String... args) {
        var environment = new HashMap<>(fixture.environment());
        environment.put("LANG", lang);
        var context = new OperatorContext(environment, tempDir, true, ClientEnvironment.capture(environment),
                            null, null);
        return PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), args);
    }

    /** The text of a catalogue key as a terminal of that {@code LANG} shows it. */
    private static String written(String lang, String key) {
        var environment = Map.of("LANG", lang);
        return AsciiOutput.text(environment,
                            MessageCatalogue.format(ClientEnvironment.capture(environment).locale(), key, Map.of()));
    }

    @ParameterizedTest(name = "LANG={0}")
    @ValueSource(strings = {"en_US.UTF-8", "de_DE.UTF-8", "C", "de_DE"})
    @DisplayName("the rows of config documents start their texts in one column, in ASCII too (CR2-044)")
    void documentsRowsAlign(String lang) throws Exception {
        serveSettings();

        int code = executeWithLang(lang, "config", "documents", "--mode", "copy", "--yes");
        var offsets = new ArrayList<Integer>();
        for (var mode : DocumentsMode.values()) {
            var text = written(lang, "onboard.settings.documents." + mode.wireValue() + "_text");
            offsets.add(out.toString().lines().filter(line -> line.contains(text)).findFirst()
                                .map(line -> line.indexOf(text)).orElse(-1));
        }

        assertAll(
                            () -> assertEquals(0, code, err.toString()),
                            () -> assertTrue(offsets.getFirst() > 0, out.toString()),
                            () -> assertEquals(1, offsets.stream().distinct().count(), out.toString()));
    }

    @ParameterizedTest(name = "LANG={0}")
    @ValueSource(strings = {"en_US.UTF-8", "de_DE.UTF-8", "C", "de_DE"})
    @DisplayName("every row of config cleanup starts its value in one column, in ASCII too (CR2-044)")
    void cleanupRowsAlign(String lang) throws Exception {
        serveSettings();

        int code = executeWithLang(lang, "config", "cleanup", "--no-input");
        var offsets = new ArrayList<Integer>();
        for (var kind : ConfigCleanupCommand.MACHINE_KINDS) {
            var row = Pattern.compile("\\s+\\d+\\) " + Pattern.quote(
                                written(lang, "operator.cleanup.durations.kind." + kind)) + " +");
            offsets.add(out.toString().lines().map(row::matcher).filter(Matcher::lookingAt).findFirst()
                                .map(Matcher::end).orElse(-1));
        }

        assertAll(
                            () -> assertEquals(0, code, err.toString()),
                            () -> assertTrue(offsets.stream().allMatch(offset -> offset > 0),
                                                "every kind has its row: " + offsets + "\n" + out),
                            () -> assertEquals(1, offsets.stream().distinct().count(), out.toString()));
    }

    @Test
    @DisplayName("config documents updates documents mode")
    void configDocuments() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/machine/settings".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, SETTINGS);
            } else if ("/api/v1/machine/settings".equals(request.target())) {
                response.json(200, "{\"applied\":true,\"conflict\":false,\"revision\":5}");
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("config", "documents", "--mode", "copy", "--yes");
        assertEquals(0, code, out.toString());
        assertTrue(out.toString().contains("Documents are copied into a plan; the start no longer asks."),
                            out.toString());
    }

    @Test
    @DisplayName("selecting the Cleanup row opens config cleanup")
    void cleanupRowOpensTheDurations() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/machine/settings".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, SETTINGS);
            } else if ("/api/v1/machine/settings".equals(request.target())) {
                response.json(200, "{\"applied\":true,\"conflict\":false,\"revision\":5}");
            } else {
                response.send(404, null, "");
            }
        });
        execute("config");
        var index = rowIndex(out.toString(), "Cleanup");
        out.getBuffer().setLength(0);

        int code = executeWithTyped(index + "\n", "config");

        assertAll(
                            () -> assertEquals(3, code, err.toString()),
                            () -> assertTrue(out.toString().contains("How long should ended work be kept?"),
                                                out.toString()),
                            () -> assertTrue(out.toString().contains("Archived plans"), out.toString()));
    }

    @Test
    @DisplayName("config cleanup refuses a value under the minimum and writes nothing")
    void cleanupRefusesAValueUnderTheMinimum() throws Exception {
        var writes = new AtomicInteger();
        fixture.start((request, response) -> {
            if ("/api/v1/machine/settings".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, SETTINGS);
            } else if ("/api/v1/machine/settings".equals(request.target())) {
                writes.incrementAndGet();
                response.json(200, "{\"applied\":true,\"conflict\":false,\"revision\":5}");
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("config", "cleanup", "--plans", "3", "--yes");

        assertAll(
                            () -> assertEquals(2, code, out.toString()),
                            () -> assertTrue(err.toString().contains("--plans needs a number of days of at least 7, or never."),
                                                err.toString()),
                            () -> assertEquals(0, writes.get(), "no duration is written"));
    }

    @Test
    @DisplayName("config cleanup --yes records the machine's durations")
    void cleanupRecordsTheMachinesDurations() throws Exception {
        var posted = new AtomicReference<String>("");
        fixture.start((request, response) -> {
            if ("/api/v1/machine/settings".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, SETTINGS);
            } else if ("/api/v1/machine/settings".equals(request.target())) {
                posted.set(request.bodyText());
                response.json(200, "{\"applied\":true,\"conflict\":false,\"revision\":5}");
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("config", "cleanup", "--plans", "60", "--yes");

        var body = JsonTree.asObject(JsonTree.parse(posted.get()));
        var recorded = CleanupDurations.fromJson(
                            body != null ? String.valueOf(body.get("value")) : "{}");
        assertAll(
                            () -> assertEquals(0, code, out.toString()),
                            () -> assertTrue(TestText.plain(out.toString()).contains("\u2713 Durations recorded"), out.toString()),
                            () -> assertEquals(60, recorded.plansAfterDays()),
                            () -> assertEquals(30, recorded.epicsAfterDays()),
                            () -> assertEquals(3, recorded.remindAfterDays()));
    }

    @Test
    @DisplayName("config cleanup --project . writes the project's own value")
    void cleanupWritesAProjectsOwnValue() throws Exception {
        var written = new AtomicReference<String>("");
        var target = new AtomicReference<String>("");
        fixture.start((request, response) -> {
            if ("/api/v1/machine/settings".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, SETTINGS);
            } else if (request.target().startsWith("/api/v1/config") && "GET".equals(request.method())) {
                response.json(200, "[]");
            } else if (request.target().contains("/cleanup.plans_after_days")) {
                target.set(request.target());
                written.set(request.bodyText());
                response.json(200, "{\"key\":\"cleanup.plans_after_days\",\"revision\":1}");
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("config", "cleanup", "--project", "pm-mcp-clients", "--plans", "60", "--yes");

        assertAll(
                            () -> assertEquals(0, code, out.toString()),
                            () -> assertTrue(target.get().contains("/project/cleanup.plans_after_days"),
                                                target.get()),
                            () -> assertTrue(written.get().contains("\"value\":60"), written.get()),
                            () -> assertTrue(TestText.plain(out.toString()).contains("\u2713 Durations recorded: Archived plans after 60 days."),
                                                out.toString()));
    }

    @ParameterizedTest(name = "the second write answers {0}")
    @ValueSource(ints = {500, 409})
    @DisplayName("config cleanup --project names what it recorded before a second write that did not go through")
    void cleanupNamesWhatWasRecordedBeforeAFailure(int status) throws Exception {
        int days = Generators.integers(31, 90).next();
        fixture.start((request, response) -> {
            if ("/api/v1/machine/settings".equals(request.target())) {
                response.json(200, SETTINGS);
            } else if ("GET".equals(request.method())) {
                response.json(200, "[]");
            } else if (request.target().contains("/cleanup.plans_after_days")) {
                response.json(200, "{\"key\":\"cleanup.plans_after_days\",\"revision\":1}");
            } else {
                response.json(status, status == 409 ? conflictOf("cleanup.epics_after_days", "30", 5) : "{}");
            }
        });
        var args = new ArrayList<>(List.of("config", "cleanup", "--project", "pm-mcp-clients", "--plans",
                            String.valueOf(days), "--epics", "60"));
        args.add("--yes");

        int code = execute(args.toArray(String[]::new));

        var text = TestText.plain(out.toString());
        assertAll(
                            () -> assertNotEquals(0, code, text),
                            () -> assertTrue(text.contains("\u2713 Durations recorded: Archived plans after " + days + " days."), text),
                            () -> assertFalse(text.contains("Archived epics after 60 days."), text));
    }

    @Test
    @DisplayName("config cleanup --project names each duration it dropped, also where a later one is refused")
    void cleanupNamesWhatWasDroppedBeforeAFailure() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/machine/settings".equals(request.target())) {
                response.json(200, SETTINGS);
            } else if ("GET".equals(request.method())) {
                response.json(200, """
                                    [{"key":"cleanup.plans_after_days","value":"60","origin":"project","revision":1},
                                     {"key":"cleanup.epics_after_days","value":"60","origin":"project","revision":1}]""");
            } else if (request.target().contains("/cleanup.plans_after_days")) {
                response.json(200, "{}");
            } else {
                response.json(500, "{}");
            }
        });

        int code = executeWithTyped("d\n", "config", "cleanup", "--project", "pm-mcp-clients");

        var text = TestText.plain(out.toString());
        assertAll(
                            () -> assertEquals(1, code, text),
                            () -> assertTrue(text.contains("\u2713 The project no longer has its own duration: Archived plans"), text),
                            () -> assertFalse(text.contains("no longer has its own duration: Archived epics"), text));
    }

    @Test
    @DisplayName("config cleanup --project conflict kept with k reports durations kept")
    void cleanupProjectConflictKeptWithKReportsDurationsKept() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/machine/settings".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, SETTINGS);
            } else if (request.target().startsWith("/api/v1/config") && "GET".equals(request.method())) {
                response.json(200, "[]");
            } else if (request.target().contains("/cleanup.plans_after_days")) {
                response.json(409, conflictOf("cleanup.plans_after_days", "30", 5));
            } else {
                response.send(404, null, "");
            }
        });

        int code = executeWithTyped("\nk\n", "config", "cleanup", "--project", "pm-mcp-clients", "--plans", "60");
        var text = out.toString();
        assertAll(
                            () -> assertEquals(0, code, text),
                            () -> assertTrue(text.contains("The conflicting values were left as the runtime has them."), text),
                            () -> assertFalse(text.contains("Durations kept: Archived plans after 60 days."), text),
                            () -> assertFalse(text.contains("Durations recorded:"), text));
    }

    @Test
    @DisplayName("config cleanup machine conflict goes through conflict handling and retries")
    void cleanupMachineConflictGoesThroughConflictHandling() throws Exception {
        var bodies = new ArrayList<String>();
        fixture.start((request, response) -> {
            if ("/api/v1/machine/settings".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, SETTINGS);
            } else if ("/api/v1/machine/settings".equals(request.target()) && "PUT".equals(request.method())) {
                bodies.add(request.bodyText());
                if (bodies.size() == 1) {
                    response.json(409, "{\"applied\":false,\"conflict\":true,\"revision\":6,\"current_value\":\"30\"}");
                } else {
                    response.json(200, "{\"applied\":true,\"conflict\":false,\"revision\":7}");
                }
            } else {
                response.send(404, null, "");
            }
        });

        int code = executeWithTyped("\n\n", "config", "cleanup", "--plans", "60");
        var text = out.toString();
        assertAll(
                            () -> assertEquals(0, code, text),
                            () -> assertTrue(text.contains("Changed meanwhile: it is now 30. Yours was not applied."), text),
                            () -> assertFalse(text.contains("HTTP 409"), text),
                            () -> assertTrue(TestText.plain(text).contains("\u2713 Durations recorded: Archived plans after 60 days."), text),
                            () -> assertEquals(2, bodies.size(), bodies.toString()));
    }

    @Test
    @DisplayName("config cleanup keeps a concurrent edit of another duration when it retries the machine write")
    void cleanupMachineConflictKeepsAnotherClientsChange() throws Exception {
        var current = "{\"plans_after_days\":30,\"epics_after_days\":90,\"logs_after_days\":30,"
                            + "\"reports_after_days\":30,\"unenrolled_after_days\":30,\"remind_after_days\":3}";
        var bodies = new ArrayList<String>();
        var concurrent = SETTINGS.replace("\"epics_after_days\":30", "\"epics_after_days\":90");
        fixture.start((request, response) -> {
            if ("/api/v1/machine/settings".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, bodies.isEmpty() ? SETTINGS : concurrent);
            } else if ("/api/v1/machine/settings".equals(request.target()) && "PUT".equals(request.method())) {
                bodies.add(request.bodyText());
                if (bodies.size() == 1) {
                    response.json(409, JsonTree.write(Map.<String, Object>of(
                                        "applied", false, "conflict", true, "revision", 6,
                                        "current_value", current)));
                } else {
                    response.json(200, "{\"applied\":true,\"conflict\":false,\"revision\":7}");
                }
            } else {
                response.send(404, null, "");
            }
        });

        int code = executeWithTyped("\n\n", "config", "cleanup", "--plans", "60");

        var text = out.toString();
        var retry = bodies.size() > 1 ? bodies.get(1).replace("\\\"", "\"") : "";
        assertAll(
                            () -> assertEquals(0, code, text),
                            () -> assertEquals(2, bodies.size(), bodies.toString()),
                            () -> assertTrue(retry.contains("\"plans_after_days\":60"), "the requested change is applied: " + retry),
                            () -> assertTrue(retry.contains("\"epics_after_days\":90"), "the other client's edit stays: " + retry));
    }

    @Test
    @DisplayName("config cleanup --project editor d option removes project own values returning to inheritance")
    void cleanupProjectEditorRemovesOwnValues() throws Exception {
        var deleted = new ArrayList<String>();
        fixture.start((request, response) -> {
            if ("/api/v1/machine/settings".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, SETTINGS);
            } else if (request.target().startsWith("/api/v1/config") && "GET".equals(request.method())) {
                response.json(200, "[{\"key\":\"cleanup.plans_after_days\",\"origin\":\"project\",\"value\":90,\"revision\":3}]");
            } else if ("DELETE".equals(request.method())) {
                deleted.add(request.target());
                response.send(204, null, "");
            } else {
                response.send(404, null, "");
            }
        });

        int code = executeWithTyped("d\n", "config", "cleanup", "--project", "pm-mcp-core");
        var text = out.toString();
        assertAll(
                            () -> assertEquals(0, code, text),
                            () -> assertTrue(prompts().contains("d) drop the project's own durations"), prompts()),
                            () -> assertEquals(1, deleted.size(), deleted.toString()),
                            () -> assertTrue(deleted.get(0).contains("/project/cleanup.plans_after_days"), deleted.get(0)));
    }

    @Test
    @DisplayName("config cleanup --project d reports a refused config read and exits 1")
    void cleanupProjectEditorRefusedReadExitsOne() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/machine/settings".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, SETTINGS);
            } else if (request.target().startsWith("/api/v1/config") && "GET".equals(request.method())) {
                response.json(403, "{\"error\":\"permission_denied\"}");
            } else {
                response.send(404, null, "");
            }
        });

        int code = executeWithTyped("d\n", "config", "cleanup", "--project", "pm-mcp-core");

        var text = out.toString();
        assertAll(
                            () -> assertEquals(1, code, text + err),
                            () -> assertTrue(err.toString().contains("\u2717"), text + err),
                            () -> assertFalse((text + err.toString()).contains("HTTP 403"), text + err));
    }

    @Test
    @DisplayName("the editor takes a kind's number and refuses an unreadable day count")
    void cleanupEditorTakesAKindAndRefusesBadDays() throws Exception {
        serveSettings(body -> {
            // left before anything is written
        });

        int code = executeWithTyped("1\nabc\n60\n\n", "config", "cleanup");

        assertAll(
                            () -> assertEquals(0, code, err.toString()),
                            () -> assertTrue(out.toString().contains("At least 7 days, or never."), out.toString()),
                            () -> assertTrue(TestText.plain(out.toString()).contains("\u2713 Durations recorded: Archived plans after 60 days."),
                                                out.toString()));
    }

    @Test
    @DisplayName("config cleanup --reports is the machine's only")
    void cleanupReportsIsMachineOnly() throws Exception {
        fixture.start((request, response) -> response.json(200, SETTINGS));

        int code = execute("config", "cleanup", "--project", "pm", "--reports", "60");

        assertAll(
                            () -> assertEquals(2, code, out.toString()),
                            () -> assertTrue(err.toString().contains("--reports"), err.toString()));
    }

    @Test
    @DisplayName("config cleanup --no-input without --yes stops at the confirmation")
    void cleanupNoInputWithoutYesStops() throws Exception {
        var writes = new AtomicInteger();
        serveSettings(body -> writes.incrementAndGet());

        int code = execute("config", "cleanup", "--plans", "60", "--no-input");

        assertAll(
                            () -> assertEquals(3, code, out.toString()),
                            () -> assertTrue(out.toString().contains("Needs a choice: --yes"), out.toString()),
                            () -> assertEquals(0, writes.get()));
    }

    @Test
    @DisplayName("config cleanup --project refuses a machine-only option")
    void cleanupProjectRefusesAMachineOnlyOption() throws Exception {
        fixture.start((request, response) -> response.json(200, SETTINGS));

        int code = execute("config", "cleanup", "--project", "pm-mcp-clients", "--remind", "4");

        assertAll(
                            () -> assertEquals(2, code, out.toString()),
                            () -> assertTrue(err.toString().contains("is the machine's only"), err.toString()));
    }

    @Test
    @DisplayName("config cleanup --remind never is refused with the remind-specific text, its one day singular")
    void cleanupRemindNeverIsRefusedWithItsOwnText() throws Exception {
        fixture.start((request, response) -> response.json(200, SETTINGS));

        int code = execute("config", "cleanup", "--remind", "never", "--yes");

        assertAll(
                            () -> assertEquals(2, code, out.toString()),
                            () -> assertTrue(err.toString().contains("--remind needs a number of days of at least 1."),
                                                err.toString()),
                            () -> assertFalse(err.toString().contains("1 days"), err.toString()),
                            () -> assertFalse(err.toString().contains("or never"), err.toString()));
    }

    @Test
    @DisplayName("the editor's reminder prompt does not offer never")
    void cleanupEditorRemindPromptOffersNoNever() throws Exception {
        serveSettings(body -> {
            // left before anything is written
        });

        int code = executeWithTyped("6\n\n\n", "config", "cleanup");

        var dayPrompts = prompts().lines().filter(line -> line.contains("days, at least")).toList();
        assertAll(
                            () -> assertEquals(0, code, err.toString()),
                            () -> assertFalse(dayPrompts.isEmpty(), prompts()),
                            () -> assertTrue(dayPrompts.stream().noneMatch(line -> line.contains("never")),
                                                prompts()));
    }

    /** A settings server that records the machine-settings write, or {@code null} when none came. */
    private void serveSettings(Consumer<String> onWrite) throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/machine/settings".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, SETTINGS);
            } else if ("/api/v1/machine/settings".equals(request.target())) {
                onWrite.accept(request.bodyText());
                response.json(200, "{\"applied\":true,\"conflict\":false,\"revision\":5}");
            } else {
                response.send(404, null, "");
            }
        });
    }

    @Test
    @DisplayName("the editor keeps the durations on Enter and writes nothing")
    void cleanupEditorKeepsWhatIsThere() throws Exception {
        var writes = new AtomicInteger();
        serveSettings(body -> writes.incrementAndGet());

        int code = executeWithTyped("\n", "config", "cleanup");

        assertAll(
                            () -> assertEquals(0, code, err.toString()),
                            () -> assertEquals(0, writes.get(), "no duration is written"),
                            () -> assertTrue(out.toString().contains("How long should ended work be kept?"),
                                                out.toString()));
    }

    @Test
    @DisplayName("the editor changes one duration and records it on the confirmation")
    void cleanupEditorChangesADuration() throws Exception {
        var posted = new AtomicReference<String>("");
        serveSettings(posted::set);

        int code = executeWithTyped("1\n60\n\n\n", "config", "cleanup");

        var body = JsonTree.asObject(JsonTree.parse(posted.get()));
        var recorded = CleanupDurations.fromJson(body != null ? String.valueOf(body.get("value")) : "{}");
        assertAll(
                            () -> assertEquals(0, code, err.toString()),
                            () -> assertEquals(60, recorded.plansAfterDays()),
                            () -> assertTrue(TestText.plain(out.toString()).contains("\u2713 Durations recorded: Archived plans after 60 days."),
                                                out.toString()));
    }

    @Test
    @DisplayName("the editor explains with ? and reports an answer it does not offer")
    void cleanupEditorExplainsAndRejects() throws Exception {
        serveSettings(body -> {
            // the editor is left before anything is written
        });

        int code = executeWithTyped("?\nzz\n\n", "config", "cleanup");

        assertAll(
                            () -> assertEquals(0, code, err.toString()),
                            () -> assertTrue(out.toString().contains("An item is offered when its end is older"),
                                                out.toString()),
                            () -> assertTrue(out.toString().contains("is not offered"), out.toString()));
    }

    @Test
    @DisplayName("config cleanup --plans never records the never marker")
    void cleanupRecordsNever() throws Exception {
        var posted = new AtomicReference<String>("");
        serveSettings(posted::set);

        int code = execute("config", "cleanup", "--plans", "never", "--yes");

        var body = JsonTree.asObject(JsonTree.parse(posted.get()));
        var recorded = CleanupDurations.fromJson(body != null ? String.valueOf(body.get("value")) : "{}");
        assertAll(
                            () -> assertEquals(0, code, out.toString()),
                            () -> assertEquals(-1, recorded.plansAfterDays()),
                            () -> assertTrue(out.toString().contains("Archived plans never."), out.toString()));
    }

    @Test
    @DisplayName("the project view shows the project's own value over the machine's")
    void cleanupProjectShowsItsOwnValue() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/machine/settings".equals(request.target())) {
                response.json(200, SETTINGS);
            } else if (request.target().startsWith("/api/v1/config")) {
                response.json(200, """
                                    [{"key":"cleanup.plans_after_days","value":90,"origin":"project","revision":3},
                                     {"key":"custom.flag","value":"on","origin":"project","revision":4}]
                                    """);
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("config", "cleanup", "--project", "pm", "--no-input");

        assertAll(
                            () -> assertEquals(0, code, out.toString()),
                            () -> assertTrue(out.toString().contains("Archived plans       after 90 days"), out.toString()),
                            () -> assertTrue(out.toString().contains("project pm"), out.toString()));
    }

    @Test
    @DisplayName("the overview aligns every value in one column")
    void overviewAlignsTheValues() throws Exception {
        fixture.start(sensibleSettings());

        execute("config");
        var text = out.toString();
        var language = rowOfLabel(text, "Language");
        int column = language.indexOf("English, models English");
        assertAll(
                            () -> assertTrue(column > 0, text),
                            () -> assertEquals("English, models English", valueAt(text, "Language", column), text),
                            () -> assertEquals("Claude Code 2.4.1", valueAt(text, "Harnesses", column), text),
                            () -> assertEquals("2", valueAt(text, "Remembered consents", column), text),
                            () -> assertEquals("Ask each time", valueAt(text, "Documents", column), text)
        );
    }

    @Test
    @DisplayName("the overview prints its prompt on a line of its own and offers every row it shows")
    void overviewPrintsThePromptOnItsOwnLine() throws Exception {
        fixture.start(sensibleSettings());

        execute("config");
        var text = out.toString();
        var lines = text.split("\n");
        assertAll(
                            () -> assertEquals(7, rowsOf(text).size(), text),
                            () -> assertTrue(text.contains("\n") && prompts().contains("1-7"), prompts()),
                            () -> assertTrue(lines[lines.length - 2].stripLeading().matches("\\d+\\) .*"), text)
        );
    }

    private static FakeRuntimeServer.Handler sensibleSettings() {
        return (request, response) -> {
            if ("/api/v1/machine/settings".equals(request.target())) {
                response.json(200, SETTINGS);
            } else if ("/api/v1/web/devices".equals(request.target())) {
                response.json(200, DEVICES);
            } else if ("/api/v1/status".equals(request.target())) {
                response.json(200, "{\"web\":{\"lan\":false}}");
            } else {
                response.send(404, null, "");
            }
        };
    }

    @Test
    @DisplayName("the overview survives a status it cannot read")
    void overviewSurvivesAMalformedStatus() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/machine/settings".equals(request.target())) {
                response.json(200, SETTINGS);
            } else if ("/api/v1/web/devices".equals(request.target())) {
                response.json(200, DEVICES);
            } else if ("/api/v1/status".equals(request.target())) {
                response.json(200, "not a json object");
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("config");

        assertAll(
                            () -> assertEquals(3, code, out.toString()),
                            () -> assertTrue(out.toString().contains("Paired devices"), out.toString()));
    }

    @Test
    @DisplayName("the overview collapses the remembered consents into one row with their count")
    void overviewCollapsesTheConsents() throws Exception {
        fixture.start(sensibleSettings());

        execute("config");
        var text = out.toString();
        var consents = rowOfLabel(text, "Remembered consents");

        assertAll(
                            () -> assertNotNull(consents, text),
                            () -> assertTrue(consents.stripTrailing().endsWith("2"), consents),
                            () -> assertFalse(text.contains("look for harnesses"), text),
                            () -> assertFalse(text.contains("fetch the icons"), text));
    }

    @Test
    @DisplayName("the overview shows the documents mode as the catalogue names it")
    void overviewShowsTheDocumentsModeText() throws Exception {
        fixture.start(sensibleSettings());

        execute("config");
        var documents = rowOfLabel(out.toString(), "Documents");

        assertAll(
                            () -> assertNotNull(documents, out.toString()),
                            () -> assertTrue(documents.contains("Ask each time"), documents),
                            () -> assertFalse(documents.stripTrailing().endsWith("ask"), documents));
    }

    @Test
    @DisplayName("the overview names the paired devices and the listener")
    void overviewNamesThePairedDevices() throws Exception {
        fixture.start(sensibleSettings());

        execute("config");
        var devices = rowOfLabel(out.toString(), "Paired devices");

        assertAll(
                            () -> assertNotNull(devices, out.toString()),
                            () -> assertTrue(devices.contains("3 devices \u00b7 network listener off"), devices));
    }

    @Test
    @DisplayName("the overview names network listener unknown when status is unreadable")
    void overviewShowsUnknownForUnreadableListener() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/machine/settings".equals(request.target())) {
                response.json(200, SETTINGS);
            } else if ("/api/v1/web/devices".equals(request.target())) {
                response.json(200, "[{\"id\":\"dev-1\",\"label\":\"Terminal\"}]");
            } else if ("/api/v1/status".equals(request.target())) {
                response.send(500, null, "error");
            } else {
                response.send(404, null, "");
            }
        });

        execute("config");
        var devices = rowOfLabel(out.toString(), "Paired devices");

        assertAll(
                            () -> assertNotNull(devices, out.toString()),
                            () -> assertTrue(devices.contains("1 device \u00b7 network listener unknown"), devices));
    }

    @Test
    @DisplayName("the overview strips a control sequence from a runtime-served key")
    void overviewStripsAControlSequence() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/config".equals(request.target())) {
                response.json(200, "[{\"key\":\"custom.\\u001B[31mkey\",\"value\":\"v\","
                                    + "\"origin\":\"machine\",\"revision\":0}]");
            } else {
                response.send(404, null, "");
            }
        });

        execute("config");
        var text = out.toString();

        assertAll(
                            () -> assertFalse(text.contains("\u001B[31m"), text),
                            () -> assertTrue(text.contains("custom.key"), text));
    }

    @Test
    @DisplayName("the overview leaves the input on the prompt line")
    void overviewLeavesTheInputOnThePromptLine() throws Exception {
        fixture.start(sensibleSettings());

        execute("config");

        assertTrue(prompts().endsWith("?   \u203a "), prompts());
    }

    @Test
    @DisplayName("config show selects an aspect and renders a structured value")
    void configShowSelectsAnAspect() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/config".equals(request.target())) {
                response.json(200, "[" + PORT_VALUE + "," + OVERRIDDEN_VALUE + ","
                                    + "{\"key\":\"roles.assigned\",\"value\":{\"architect\":\"claude\"},\"origin\":\"machine\",\"revision\":1}]");
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("config", "show", "plan-defaults");
        var text = out.toString();
        assertAll(
                            () -> assertEquals(0, code, text),
                            () -> assertTrue(text.contains("  Landing   Pull request   team   overrides machine"), text),
                            () -> assertFalse(text.contains("web.port"), text));

        out.getBuffer().setLength(0);
        int structured = execute("config", "show", "roles");
        assertAll(
                            () -> assertEquals(0, structured, out.toString()),
                            () -> assertTrue(out.toString().contains("architect"), out.toString()));
    }

    @Test
    @DisplayName("config names a 200 body it cannot read as unreadable")
    void configNamesAnUnreadableBody() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/config".equals(request.target())) {
                response.json(200, "\"not a value list\"");
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("config");
        var error = TestText.plain(err.toString());
        assertAll(
                            () -> assertEquals(PmOperator.EXIT_FAILURE, code),
                            () -> assertTrue(error.contains(
                                                "✗ The runtime did not report its configuration values."), err.toString()),
                            () -> assertFalse(out.toString().contains("did not report"), out.toString()));
    }

    @Test
    @DisplayName("config set and unset write at the project and plan level")
    void configWritesAtTheProjectAndPlanLevel() throws Exception {
        var requests = new ArrayList<String>();
        fixture.start((request, response) -> {
            requests.add(request.method() + " " + request.target());
            if ("GET".equals(request.method()) && request.target().startsWith("/api/v1/config")) {
                response.json(200, "[" + valueOf("custom.timeout", "30", 4) + "]");
            } else {
                response.json(200, "{\"key\":\"custom.timeout\",\"value\":\"60\",\"origin\":\"project\"}");
            }
        });

        execute("config", "set", "custom.timeout", "60", "--project", "fix-relay");
        execute("config", "unset", "custom.timeout", "--plan", "p-7");

        assertAll(
                            () -> assertTrue(requests.contains(
                                                                    "PUT /api/v1/config/project/custom.timeout?project=fix-relay"),
                                                requests.toString()),
                            () -> assertTrue(requests.contains(
                                                                    "DELETE /api/v1/config/plan/custom.timeout?plan=p-7"),
                                                requests.toString()));
    }


    @Test
    @DisplayName("the overview keeps a long label whole and right-aligns a two-digit index")
    void overviewKeepsALongLabelWhole() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/machine/settings".equals(request.target())) {
                response.json(200, manyAspects());
            } else {
                response.send(404, null, "");
            }
        });

        execute("config");
        var text = out.toString();

        assertAll(
                            () -> assertFalse(text.contains("\u2026"), text),
                            () -> assertTrue(text.contains("a-very-long-credential-key-name"), text),
                            () -> assertTrue(text.contains("  10)"), text));
    }

    @Test
    @DisplayName("config documents names the failed settings read")
    void configDocumentsWithoutSettings() throws Exception {
        fixture.start((request, response) -> response.send(500, null, ""));

        int code = execute("config", "documents", "--mode", "copy");
        assertAll(
                            () -> assertEquals(PmOperator.EXIT_FAILURE, code),
                            () -> assertTrue(err.toString().contains(
                                                                    "Unable to load the documents mode, a machine setting: "
                                                                                        + ErrorTexts.title("en", (ApiErrorCode) null)),
                                                err.toString()),
                            () -> assertFalse(out.toString().contains("documents mode"), out.toString()));
    }

    @Test
    @DisplayName("config reports an unused consent and an unused confirmation")
    void configReportsAnUnusedConsentAndConfirmation() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/onboarding/state".equals(request.target())) {
                response.json(200, ONBOARD_COMPLETED);
            } else if ("/api/v1/onboarding/step".equals(request.target())) {
                var body = request.bodyText() == null ? "" : request.bodyText();
                response.json(200, body.contains("reconfigure:harnesses") ? HARNESS_CONSENT : SETTINGS_CHOOSE);
            } else {
                response.send(404, null, "");
            }
        });

        execute("config", "harnesses", "--consent", "unknown_kind", "--no-icons");
        var text = out.toString();
        assertAll(
                            () -> assertTrue(text.contains("--consent unknown_kind was not used"), text),
                            () -> assertTrue(text.contains("--no-icons was not used"), text));
    }

    @Test
    @DisplayName("a run that cannot reach the machine settings names the failure")
    void configAspectWithoutTheSettingsLink() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/onboarding/state".equals(request.target())) {
                response.json(200, "{\"state\":{\"state_id\":\"language.choose\",\"kind\":\"operator_wait\"},"
                                    + "\"links\":[{\"id\":\"set\",\"rel\":\"submit\",\"preselected\":true}]}");
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("config", "language");
        assertAll(
                            () -> assertEquals(PmOperator.EXIT_FAILURE, code, err.toString()),
                            () -> assertTrue(err.toString().contains("✗"), err.toString()),
                            () -> assertTrue(err.toString().contains("The machine settings are not reachable"), err.toString()),
                            () -> assertTrue(err.toString().contains("no settings link"), err.toString()));
    }

    @Test
    @DisplayName("config show reads a single value the runtime serves alone")
    void configShowReadsASingleValue() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/config".equals(request.target())) {
                response.json(200, PORT_VALUE);
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("config", "show");
        assertAll(
                            () -> assertEquals(0, code, out.toString()),
                            () -> assertTrue(out.toString().contains("web.port"), out.toString()));
    }

    private int executeAgainst(MockRuntime mock, String... args) {
        var input = new ByteArrayInputStream(new byte[0]);
        var context = new OperatorContext(mock.environment(), tempDir, true,
                            ClientEnvironment.capture(mock.environment()),
                            () -> new DumbTerminal(input, new ByteArrayOutputStream()), null);
        return PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), args);
    }

    private static Scenario emptyCheckScenario() {
        var base = new ScenarioRegistry().resolve(StandardScenarios.FULLY_ONBOARDED);
        var routes = new LinkedHashMap<>(base.routes());
        routes.put("POST /api/v1/config/check", RouteDefinition.of(Map.of("findings", List.of())));
        return new Scenario(base.formatVersion(), "config-check-clean", null, base.start(), base.pairingCode(),
                            routes, base.states());
    }

    private static MockRuntimeConfig mockConfig(Scenario scenario) {
        return MockRuntimeConfig.builder().initialScenario(scenario).timing(MockTiming.ORDERED).build();
    }

    @Test
    @DisplayName("config check against the mock scenario prints the findings refusing first and exits 1")
    void configCheckAgainstMockPrintsFindingsRefusingFirst() throws Exception {
        var scenario = new ScenarioRegistry().resolve(StandardScenarios.FULLY_ONBOARDED);
        try (var mock = MockRuntime.start(mockConfig(scenario))) {
            int code = executeAgainst(mock, "config", "check", tempDir.toString());
            var lines = out.toString().lines().filter(line -> !line.isBlank()).toList();
            assertAll(
                                () -> assertEquals(1, code, out + err.toString()),
                                () -> assertTrue(lines.size() >= 4, out.toString()),
                                () -> assertTrue(lines.get(0).contains("team/marshall.yaml:12  unknown lifecycle  refuse_lifecycle"),
                                                    lines.get(0)),
                                () -> assertTrue(lines.get(1).contains(
                                                                        "team/marshall.yaml:/providers/0  provider unavailable  refuse_use"),
                                                    lines.get(1)),
                                () -> assertTrue(lines.get(2).contains(
                                                                        "team/marshall.yaml:/roles/0/model  unknown model  degrade"),
                                                    lines.get(2)),
                                () -> assertTrue(lines.get(3).contains("1 refuse_lifecycle, 1 refuse_use, 1 degrade"),
                                                    lines.get(3)));
        }
    }

    @Test
    @DisplayName("config check --json prints the route's document")
    void configCheckJsonPrintsTheRouteDocument() throws Exception {
        var scenario = new ScenarioRegistry().resolve(StandardScenarios.FULLY_ONBOARDED);
        try (var mock = MockRuntime.start(mockConfig(scenario))) {
            int code = executeAgainst(mock, "config", "check", tempDir.toString(), "--json");

            var result = ConfigCheckResult.fromJson(out.toString().strip());
            assertAll(
                                () -> assertEquals(1, code, out + err.toString()),
                                () -> assertEquals(3, result.findings().size()),
                                () -> assertTrue(out.toString().contains("refuse_lifecycle"), out.toString()));
        }
    }

    @Test
    @DisplayName("config check with no findings says the configuration is valid and exits 0")
    void configCheckValidConfigurationExitsZero() throws Exception {
        try (var mock = MockRuntime.start(mockConfig(emptyCheckScenario()))) {
            int code = executeAgainst(mock, "config", "check", tempDir.toString());

            assertAll(
                                () -> assertEquals(0, code, out + err.toString()),
                                () -> assertTrue(out.toString().contains("is valid"), out.toString()));
        }
    }

    @Test
    @DisplayName("config check with an unreadable root exits 2")
    void configCheckUnreadableRootExitsTwo() {
        int code = execute("config", "check", tempDir.resolve("missing-root").toString());

        assertAll(
                            () -> assertEquals(2, code, out + err.toString()),
                            () -> assertTrue(err.toString().contains("not a readable directory"), err.toString()));
    }

    @Test
    @DisplayName("every aspect's verb is a registered config subcommand")
    void everyAspectVerbIsRegistered() {
        var declared = ConfigCommand.class.getAnnotation(Command.class);
        var subcommands = new HashSet<String>();
        for (var type : declared.subcommands()) {
            subcommands.add(type.getAnnotation(Command.class).name());
        }

        for (var aspect : OnboardingAspect.values()) {
            var verb = ConfigCommand.verbOf(aspect);
            assertTrue(subcommands.contains(verb), aspect + " runs '" + verb + "', which is not a subcommand");
        }
    }

    private static String valueOf(String key, String value, int revision) {
        return "{\"key\":\"" + key + "\",\"value\":\"" + value + "\",\"origin\":\"machine\",\"revision\":"
                            + revision + "}";
    }

    private static String conflictOf(String key, String value, int revision) {
        return "{\"key\":\"" + key + "\",\"value\":\"" + value + "\",\"origin\":\"machine\",\"revision\":"
                            + revision + ",\"error\":\"conflict\"}";
    }

    private static String manyAspects() {
        var aspects = new StringBuilder();
        for (int index = 1; index <= 10; index++) {
            if (index > 1) {
                aspects.append(',');
            }
            aspects.append("{\"aspect\":\"language\",\"step\":").append(index)
                                .append(",\"summary\":\"A summary of the aspect\"}");
        }
        return "{\"revision\":4,\"aspects\":[" + aspects + "],"
                            + "\"credentials\":[{\"key\":\"a-very-long-credential-key-name\",\"provider\":\"GitHub\","
                            + "\"kind\":\"fine-grained\",\"expires_in_days\":9,\"expired\":false}],"
                            + "\"cleanup_durations\":{\"plans_after_days\":30,\"epics_after_days\":30,"
                            + "\"logs_after_days\":30,\"reports_after_days\":30,\"unenrolled_after_days\":30,"
                            + "\"remind_after_days\":3},\"documents_mode\":\"ask\"}";
    }

    private static List<String> rowsOf(String text) {
        var rows = new ArrayList<String>();
        for (var line : text.split("\n")) {
            if (line.stripLeading().matches("\\d+\\) .*")) {
                rows.add(line);
            }
        }
        return rows;
    }

    private static String rowOfLabel(String text, String label) {
        for (var line : text.split("\n")) {
            if (line.stripLeading().matches("\\d+\\) " + Pattern.quote(label) + "\\s+.*")) {
                return line;
            }
        }
        return null;
    }

    /**
     * @param text  the printed overview
     * @param label the row's label
     * @return the number the row is offered under, or {@code -1} when no row names the label
     */
    private static int rowIndex(String text, String label) {
        for (var line : text.split("\n")) {
            var stripped = line.stripLeading();
            if (stripped.matches("\\d+\\) " + Pattern.quote(label) + "\\s+.*")) {
                return Integer.parseInt(stripped.substring(0, stripped.indexOf(')')));
            }
        }
        return -1;
    }

    private static String rowOf(String text, String key) {
        for (var line : text.split("\n")) {
            if (line.stripLeading().startsWith(key + " ")) {
                return line;
            }
        }
        return null;
    }

    private static String valueAt(String text, String label, int column) {
        for (var line : text.split("\n")) {
            var stripped = line.stripLeading();
            if (stripped.matches("\\d+\\) " + Pattern.quote(label) + "\\s+.*")) {
                return line.substring(Math.min(column, line.length())).stripTrailing();
            }
        }
        return null;
    }

    private static final String SETTINGS = """
                        {"revision":4,
                         "aspects":[{"aspect":"language","step":1,"summary":"English, models English"},
                                    {"aspect":"harness","step":2,"summary":"Claude Code 2.4.1"}],
                         "language_interface":"de","language_model":"en","documents_mode":"ask",
                         "cleanup_durations":{"plans_after_days":30,"epics_after_days":30,"logs_after_days":30,"reports_after_days":30,"unenrolled_after_days":30,"remind_after_days":3},
                         "plan_defaults":{"landing":"landing.pull-request","method":"method.test-first","asking":"ask.key-points"},
                         "consents":[{"kind":"scan_harnesses","status":"remembered","remember":true,"channel":"terminal"},
                                     {"kind":"fetch_icons","status":"remembered","remember":true,"channel":"terminal"}],
                         "credentials":[{"key":"github","provider":"GitHub","kind":"fine-grained","expires_in_days":9,"expired":false}]}
                        """;

    private static final String PORT_VALUE =
                        "{\"key\":\"web.port\",\"value\":7420,\"origin\":\"machine\",\"revision\":4}";
    private static final String DEVICES = """
                        [{"id":"d-1","label":"mbp-oliver"},{"id":"d-2","label":"iPad"},{"id":"d-3","label":"Firefox"}]
                        """;
    private static final String FLAG_VALUE =
                        "{\"key\":\"console.full_screen\",\"value\":true,\"origin\":\"default\",\"revision\":0}";
    private static final String OVERRIDDEN_VALUE = "{\"key\":\"plan_defaults.landing\","
                        + "\"value\":\"landing.pull-request\",\"origin\":\"team\",\"overrides\":\"machine\",\"revision\":0}";

    private static final String ONBOARD_COMPLETED = """
                        {"state":{"state_id":"onboard.completed","kind":"completed","level":"machine"},
                         "links":[{"id":"settings","rel":"next","method":"POST","href":"/api/v1/onboarding/settings"}]}
                        """;
    private static final String SETTINGS_CHOOSE = """
                        {"state":{"state_id":"settings.choose","kind":"operator_wait","level":"machine"},
                         "links":[{"id":"reconfigure:language","rel":"alt","method":"POST","href":"/api/v1/onboarding/settings/reconfigure/language"},
                                  {"id":"reconfigure:harnesses","rel":"alt","method":"POST","href":"/api/v1/onboarding/settings/reconfigure/harnesses"},
                                  {"id":"reconfigure:models","rel":"alt","method":"POST","href":"/api/v1/onboarding/settings/reconfigure/models"},
                                  {"id":"done","rel":"next","method":"POST","href":"/api/v1/onboarding/settings/done","preselected":true}]}
                        """;
    private static final String LANGUAGE_RECONFIGURE = """
                        {"state":{"state_id":"language.choose","kind":"operator_wait","level":"machine"},
                         "facts":{"summary":"The languages run again","aspect":"language","interface":"en","model":"same"},
                         "links":[{"id":"set","rel":"submit","method":"POST","href":"/api/v1/onboarding/language/set","preselected":true}]}
                        """;
    private static final String MODELS_RECONFIGURE = """
                        {"state":{"state_id":"catalogue.select","kind":"operator_wait","level":"machine"},
                         "facts":{"summary":"The models run again","aspect":"catalogue"},
                         "links":[{"id":"set","rel":"submit","method":"POST","href":"/api/v1/onboarding/catalogue/set","preselected":true}]}
                        """;

    @Test
    @DisplayName("config set at a conflict asks an answer it does not offer again and keeps the other client's value")
    void conflictAnswerNotOfferedIsAskedAgain() throws Exception {
        var key = "z" + Generators.letterStrings(4, 8).next().toLowerCase(Locale.ROOT);
        var current = Generators.letterStrings(4, 8).next();
        var typo = "z" + Generators.letterStrings(2, 5).next();
        var puts = new AtomicInteger();
        fixture.start((request, response) -> {
            if ("GET".equals(request.method())) {
                response.json(200, "[{\"key\":\"" + key + "\",\"value\":\"" + current
                                    + "\",\"origin\":\"machine\",\"revision\":1}]");
            } else if ("PUT".equals(request.method())) {
                puts.incrementAndGet();
                response.json(409, "{\"error\":\"conflict\",\"key\":\"" + key + "\",\"value\":\"" + current
                                    + "\",\"origin\":\"machine\",\"revision\":2}");
            } else {
                response.send(404, null, "");
            }
        });

        int code = executeWithTyped(typo + "\nk\n", "config", "set", key, Generators.letterStrings(4, 8).next());
        var text = out.toString();
        assertAll(
                            () -> assertEquals(0, code, text + err),
                            () -> assertEquals(1, puts.get(), "a typo never applies the value again"),
                            () -> assertTrue(text.contains(typo), text),
                            () -> assertTrue(text.contains("No setting changed"), text)
        );
    }

    @Test
    @DisplayName("config set at a conflict asks again after a typo, then Enter applies the value again against the new revision")
    void conflictTypoThenEnterAppliesAgainOnTheNewRevision() throws Exception {
        var key = "z" + Generators.letterStrings(4, 8).next().toLowerCase(Locale.ROOT);
        var current = Generators.letterStrings(4, 8).next();
        var typo = "z" + Generators.letterStrings(2, 5).next();
        var bodies = new CopyOnWriteArrayList<String>();
        fixture.start((request, response) -> {
            if ("GET".equals(request.method())) {
                response.json(200, "[{\"key\":\"" + key + "\",\"value\":\"" + current
                                    + "\",\"origin\":\"machine\",\"revision\":1}]");
            } else if ("PUT".equals(request.method())) {
                bodies.add(request.bodyText());
                if (bodies.size() == 1) {
                    response.json(409, "{\"error\":\"conflict\",\"key\":\"" + key + "\",\"value\":\"" + current
                                        + "\",\"origin\":\"machine\",\"revision\":2}");
                } else {
                    response.json(200, "{}");
                }
            } else {
                response.send(404, null, "");
            }
        });

        int code = executeWithTyped(typo + "\n\n", "config", "set", key, Generators.letterStrings(4, 8).next());

        assertAll(
                            () -> assertEquals(0, code, out.toString() + err),
                            () -> assertEquals(2, bodies.size(), "the typo asks again, Enter applies once more"),
                            () -> assertTrue(bodies.get(1).contains("\"revision\":2"), bodies.get(1))
        );
    }

    private static final String HARNESS_CONSENT = """
                        {"state":{"state_id":"harness.consent","kind":"operator_wait","level":"machine"},
                         "facts":{"summary":"Look for harnesses?","kind":"scan_harnesses"},
                         "links":[{"id":"no","rel":"alt","method":"POST","href":"/api/v1/onboarding/harness/decline"},
                                  {"id":"yes","rel":"next","method":"POST","href":"/api/v1/onboarding/harness/scan","preselected":true}]}
                        """;

    @Test
    @DisplayName("an unreachable aspect run prints the refusal to err and exits 1")
    void unreachableAspectRunPrintsRefusal() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/onboarding/state".equals(request.target())) {
                response.json(200, """
                                    {
                                      "state": {
                                        "state_id": "unrelated.state",
                                        "kind": "operator_wait"
                                      },
                                      "total_steps": 1,
                                      "links": []
                                    }
                                    """);
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("config", "language");
        assertEquals(1, code);
        assertTrue(err.toString().contains("✗"), err.toString());
        assertFalse(err.toString().contains("reported no state"), err.toString());
    }

    @Test
    @DisplayName("cleanup value renders singular for 1 day in en and de")
    void cleanupValueSingular() {
        assertEquals("1 day, reminder 1 day",
                            MessageCatalogue.format("en", "operator.settings.cleanup.value", Map.of("days", 1, "remind", 1)));
        assertEquals("1 Tag, Erinnerung 1 Tag",
                            MessageCatalogue.format("de", "operator.settings.cleanup.value", Map.of("days", 1, "remind", 1)));
    }

    @Test
    @DisplayName("parseDays accepts nie for never in German")
    void parseDaysAcceptsNie() {
        assertEquals(Integer.valueOf(-1), ConfigCleanupCommand.parseDays("nie"));
        assertEquals(Integer.valueOf(-1), ConfigCleanupCommand.parseDays("never"));
    }
}
