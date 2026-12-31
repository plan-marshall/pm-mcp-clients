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
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;
import org.jline.terminal.impl.DumbTerminal;

import de.planmarshall.api.resource.ApiErrorCode;
import de.planmarshall.api.resource.ErrorTexts;
import de.planmarshall.api.resource.RoleDetailResource;
import de.planmarshall.api.resource.RoleQualificationState;
import de.planmarshall.api.testsupport.RuntimeFixture;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.api.parallel.Resources;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * One stream rule: a refusal of a verb run as one shell command goes to stderr, and the verbs that
 * already printed there keep doing so. The interactive console keeps its one stream and is covered
 * by its own transcript tests.
 */
@DisplayName("a refusal of a one-shot verb goes to stderr")
@EnabledOnOs({OS.MAC, OS.LINUX})
@EnableGeneratorController
@ResourceLock(Resources.SYSTEM_PROPERTIES)
class RefusalStreamTest {

    @TempDir
    Path tempDir;

    private RuntimeFixture fixture;
    private StringWriter out;
    private StringWriter err;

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
        fixture.close();
    }

    private int execute(String... args) {
        var context = new OperatorContext(
                            fixture.environment(),
                            tempDir,
                            true,
                            ClientEnvironment.capture(fixture.environment()),
                            null,
                            _ -> {
                            }
        );
        return PmOperator.execute(context, new PrintWriter(out, true), new PrintWriter(err, true), args);
    }

    private int executeWithInput(String locale, Map<String, String> extraEnv, String input, String... args) {
        var environment = new HashMap<>(fixture.environment());
        environment.put("LANG", "de".equals(locale) ? "de_DE.UTF-8" : "en_US.UTF-8");
        environment.putAll(extraEnv);
        var context = new OperatorContext(
                            environment,
                            tempDir,
                            true,
                            ClientEnvironment.capture(environment),
                            () -> new DumbTerminal(
                                                new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)),
                                                new ByteArrayOutputStream()),
                            _ -> {
                            }
        );
        return PmOperator.execute(context, new PrintWriter(out, true), new PrintWriter(err, true), args);
    }

    private void refuseEverything() throws IOException {
        PmOperatorTest.writeLiveRecord(fixture);
        var detail = Generators.letterStrings(6, 20).next();
        fixture.start((request, response) -> response.send(404, null,
                            "{\"error\":\"scope_not_found\",\"message\":\"" + detail + "\"}"));
    }

    @Test
    @DisplayName("plan <unknown id> prints its refusal on stderr and nothing on stdout")
    void planRefusalIsOnStderr() throws Exception {
        refuseEverything();
        var id = Generators.letterStrings(4, 10).next();
        assertEquals(1, execute("plan", id));
        assertTrue(err.toString().contains("\u2717"), err.toString());
        assertTrue(TestText.plain(err.toString()).contains("No plan called " + id), err.toString());
        assertTrue(TestText.plain(err.toString()).contains("list the plans with pm-operator plans or pm-operator needs"), err.toString());
        assertFalse(out.toString().contains("\u2717"), out.toString());
    }

    @Test
    @DisplayName("epic <unknown id> prints its refusal on stderr and nothing on stdout")
    void epicRefusalIsOnStderr() throws Exception {
        refuseEverything();
        var id = Generators.letterStrings(4, 10).next();
        assertEquals(1, execute("epic", id));
        assertTrue(err.toString().contains("\u2717"), err.toString());
        assertTrue(TestText.plain(err.toString()).contains("No epic called " + id), err.toString());
        assertFalse(out.toString().contains("\u2717"), out.toString());
    }

    @Test
    @DisplayName("config cleanup prints its refusal on stderr and nothing on stdout")
    void configCleanupRefusalIsOnStderr() throws Exception {
        PmOperatorTest.writeLiveRecord(fixture);
        fixture.start((request, response) -> response.send(500, null, ""));

        assertEquals(1, execute("config", "cleanup"));
        assertTrue(err.toString().contains("\u2717"), err.toString());
        assertFalse(out.toString().contains("\u2717"), out.toString());
    }

    /**
     * @return one refused runtime read or act per one-shot site, the printers of the cause-less
     *         failure family among them; every site prints the three-line refusal, or its own kept
     *         line with the refusal's text as the cause, on stderr
     */
    static Stream<Arguments> refusedSites() {
        var key = "pm.refusal." + Generators.letterStrings(4, 10).next();
        var id = Generators.letterStrings(4, 10).next();
        return Stream.of(
                            Arguments.of("client install", List.of("client", "install")),
                            Arguments.of("config", List.of("config")),
                            Arguments.of("config set", List.of("config", "set", key, id)),
                            Arguments.of("config unset", List.of("config", "unset", key)),
                            Arguments.of("config consents", List.of("config", "consents")),
                            Arguments.of("config documents", List.of("config", "documents", "--mode", "copy", "--yes")),
                            Arguments.of("roles show", List.of("roles", "show", id)),
                            Arguments.of("roles qualify", List.of("roles", "qualify", id, "--yes")),
                            Arguments.of("credentials status", List.of("credentials", "status", id)),
                            Arguments.of("credentials remove", List.of("credentials", "remove", id, "--yes")),
                            Arguments.of("web devices", List.of("web", "devices")),
                            Arguments.of("accept-edit", List.of("accept-edit", "workspace", id, "--project", id)),
                            Arguments.of("epic decompose", List.of("epic", "decompose", id, "--project", id)));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("refusedSites")
    @DisplayName("a refused runtime answer prints its cause on stderr, nothing on stdout, and exits 1")
    void refusedSiteNamesItsCauseOnStderr(String site, List<String> args) throws Exception {
        PmOperatorTest.writeLiveRecord(fixture);
        fixture.start((request, response) -> response.send(500, null, "{\"error\":\"internal_fault\"}"));
        var cause = ErrorTexts.title("en", ApiErrorCode.INTERNAL_FAULT);

        assertEquals(1, execute(args.toArray(new String[0])), site + ": " + err);
        assertTrue(err.toString().contains(cause), site + " must name the refusal on stderr: " + err);
        assertFalse(err.toString().contains("HTTP"), site + " must not name an HTTP status: " + err);
        assertFalse(out.toString().contains(cause), site + " must print no refusal on stdout: " + out);
        assertFalse(out.toString().contains("✗"), site + " must print no refusal on stdout: " + out);
    }

    /**
     * The mock's empty-body 404 stands in for the real daemon's here: what the daemon answers for an
     * unknown plan or epic is not tested against the daemon itself.
     */
    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"plan", "epic", "epic decompose"})
    @DisplayName("an empty-body 404 renders the same refusal for plan <id>, epic <id> and epic decompose")
    void emptyBodyNotFoundRendersTheSameRefusal(String verb) throws Exception {
        PmOperatorTest.writeLiveRecord(fixture);
        fixture.start((request, response) -> response.send(404, null, ""));
        var id = Generators.letterStrings(4, 10).next();
        var args = "epic decompose".equals(verb)
                            ? new String[]{"epic", "decompose", id, "--project", id}
                            : new String[]{verb, id};

        assertEquals(1, execute(args));
        var refusal = TestText.plain(err.toString());
        assertTrue(refusal.contains("✗ This runtime does not know the request"), err.toString());
        assertFalse(refusal.contains("No plan, epic, decision, report or entry carries this id."), err.toString());
        assertFalse(out.toString().contains("✗"), out.toString());
    }

    @Test
    @DisplayName("answer <unknown id> prints its not-found line on stderr")
    void answerUnknownIdIsOnStderr() throws Exception {
        PmOperatorTest.writeLiveRecord(fixture);
        fixture.start((request, response) -> response.send(404, null, ""));
        var id = "Q-" + Generators.letterStrings(4, 10).next();

        assertEquals(1, execute("answer", id));
        assertTrue(err.toString().contains(id), err.toString());
        assertFalse(out.toString().contains(id), out.toString());
    }

    @Test
    @DisplayName("plan settings --set without a value prints its line on stderr")
    void planSettingsValueRequiredIsOnStderr() throws Exception {
        PmOperatorTest.writeLiveRecord(fixture);
        fixture.start((request, response) -> response.json(200, "{\"plan_id\":\"p\",\"revision\":1,\"values\":[]}"));
        var plan = Generators.letterStrings(4, 10).next();

        assertEquals(2, execute("plan", "settings", plan, "--set", Generators.letterStrings(4, 10).next()));
        assertTrue(err.toString().contains("Give the value as --set aspect=value."), err.toString());
        assertFalse(out.toString().contains("Give the value"), out.toString());
    }

    @Test
    @DisplayName("reports read without ids prints its local refusal on stderr")
    void reportsReadWithoutIdsIsOnStderr() throws Exception {
        PmOperatorTest.writeLiveRecord(fixture);
        fixture.start((request, response) -> response.send(500, null, ""));

        assertEquals(2, execute("reports", "read"));
        assertTrue(TestText.plain(err.toString()).contains("✗ Give the report ids, or --all."), err.toString());
        assertFalse(out.toString().contains("Give the report ids"), out.toString());
    }

    @Test
    @DisplayName("a verb that already printed its refusal on stderr keeps doing so (the positive control)")
    void refusalThatAlreadyWentToStderrStays() throws Exception {
        PmOperatorTest.writeLiveRecord(fixture);
        fixture.start((request, response) -> response.send(500, null,
                            "{\"error\":\"internal_error\",\"message\":\"the runtime failed\"}"));

        assertEquals(1, execute("roles", "list"));
        assertTrue(err.toString().contains("the runtime failed"), err.toString());
        assertFalse(out.toString().contains("the runtime failed"), out.toString());
    }

    /** The machine settings of a runtime that remembers one consent. */
    private static final String SETTINGS_WITH_CONSENT = "{\"revision\":1,\"consents\":[{\"consent_id\":\"con-verify\",\"kind\":\"verify_providers\","
                        + "\"status\":\"remembered\",\"remember\":true}]}";

    private static final String INTERNAL_FAULT_BODY = "{\"error\":\"internal_fault\"}";

    private void assertAnswered(int code, String expected) {
        assertAll(
                            () -> assertEquals(0, code, out.toString() + err),
                            () -> assertTrue(out.toString().contains(expected), out.toString()),
                            () -> assertEquals("", err.toString()));
    }

    private void assertRefusedWithCause(int code, String cause) {
        assertEquals(1, code, out + "\n" + err);
        var refusal = TestText.plain(err.toString());
        assertTrue(refusal.contains(cause), "the refusal names its cause on stderr: " + err);
        assertFalse(TestText.plain(out.toString()).contains(cause), "stdout carries none of it: " + out);
        assertFalse(out.toString().contains("✗"), "stdout carries none of it: " + out);
    }

    @Test
    @DisplayName("config consents --withdraw whose withdrawal the runtime refuses names the cause on stderr")
    void refusedWithdrawalIsOnStderr() throws Exception {
        PmOperatorTest.writeLiveRecord(fixture);
        fixture.start((request, response) -> {
            if ("GET".equals(request.method())) {
                response.json(200, SETTINGS_WITH_CONSENT);
            } else {
                response.send(500, null, INTERNAL_FAULT_BODY);
            }
        });

        int code = execute("config", "consents", "--withdraw", "verify_providers", "--yes");

        assertRefusedWithCause(code, ErrorTexts.title("en", ApiErrorCode.INTERNAL_FAULT));
    }

    @Test
    @DisplayName("config documents whose update the runtime refuses names the cause on stderr")
    void refusedDocumentsUpdateIsOnStderr() throws Exception {
        PmOperatorTest.writeLiveRecord(fixture);
        fixture.start((request, response) -> {
            if ("GET".equals(request.method())) {
                response.json(200, SETTINGS_WITH_CONSENT);
            } else {
                response.send(500, null, INTERNAL_FAULT_BODY);
            }
        });

        int code = execute("config", "documents", "--mode", "copy", "--yes");

        assertRefusedWithCause(code, ErrorTexts.title("en", ApiErrorCode.INTERNAL_FAULT));
    }

    @Test
    @DisplayName("bare config of a runtime without machine settings whose value read is refused names the cause on stderr")
    void refusedValueReadOfBareConfigIsOnStderr() throws Exception {
        PmOperatorTest.writeLiveRecord(fixture);
        fixture.start((request, response) -> {
            if ("/api/v1/config".equals(request.target())) {
                response.send(500, null, INTERNAL_FAULT_BODY);
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("config");

        assertRefusedWithCause(code, ErrorTexts.title("en", ApiErrorCode.INTERNAL_FAULT));
    }

    @Test
    @DisplayName("bare config whose values the runtime serves unreadable refuses on stderr")
    void unreadableValuesOfBareConfigAreOnStderr() throws Exception {
        PmOperatorTest.writeLiveRecord(fixture);
        var body = Generators.letterStrings(6, 20).next();
        fixture.start((request, response) -> {
            if ("/api/v1/config".equals(request.target())) {
                response.send(200, "application/json", body);
            } else {
                response.send(404, null, "");
            }
        });

        int code = execute("config");

        assertRefusedWithCause(code, "The runtime did not report its configuration values.");
    }

    @Test
    @DisplayName("config consents of a runtime that serves no machine settings renders that refusal on stderr")
    void consentsWithoutMachineSettingsIsOnStderr() throws Exception {
        PmOperatorTest.writeLiveRecord(fixture);
        fixture.start((request, response) -> response.send(404, null, ""));

        int code = execute("config", "consents");

        assertRefusedWithCause(code, "✗ This runtime does not know the request");
    }

    @Test
    @DisplayName("roles show refused with a 4xx code names the code's text as the cause, never the status")
    void refusedRoleReadNamesTheCodeText() throws Exception {
        PmOperatorTest.writeLiveRecord(fixture);
        fixture.start((request, response) -> response.send(409, null, "{\"error\":\"conflict\"}"));
        var role = Generators.letterStrings(4, 10).next();

        int code = execute("roles", "show", role);

        assertRefusedWithCause(code, "Failed to read role " + role + ": "
                            + ErrorTexts.title("en", ApiErrorCode.CONFLICT));
        assertFalse(err.toString().contains("409"), err.toString());
    }

    @Test
    @DisplayName("epic decompose of an epic that names no project refuses in the operator's locale")
    void epicWithoutProjectIsRefusedInTheLocale() throws Exception {
        PmOperatorTest.writeLiveRecord(fixture);
        fixture.start((request, response) -> response.json(200, "{}"));
        var epic = Generators.letterStrings(4, 10).next();
        var environment = new HashMap<>(fixture.environment());
        environment.put("LANG", "de_DE.UTF-8");
        var context = new OperatorContext(environment, tempDir, true, ClientEnvironment.capture(environment), null,
                            _ -> {
                            });

        int code = PmOperator.execute(context, new PrintWriter(out, true), new PrintWriter(err, true),
                            "epic", "decompose", epic);

        assertRefusedWithCause(code, "Epic " + epic + ": das Epic der Runtime nennt kein Projekt");
    }

    @ParameterizedTest(name = "in {0}: {1}")
    @CsvSource(delimiter = '|', value = {
                        "en | The harness was not enrolled",
                        "de | Der Harness wurde nicht eingetragen"})
    @DisplayName("enrol-harness declined at its confirmation is an answer: 0, and on stdout, in English and German")
    void enrolHarnessDeclinedIsAnAnswer(String locale, String expected) throws Exception {
        PmOperatorTest.writeLiveRecord(fixture);
        var bin = Files.createDirectories(tempDir.resolve("bin"));
        var claude = bin.resolve("claude");
        Files.writeString(claude, "#!/bin/sh\nprintf '%s\\n' \"2.4.1 (Claude Code)\"\n");
        Files.setPosixFilePermissions(claude, PosixFilePermissions.fromString("rwx------"));
        fixture.start((request, response) -> response.send(404, null, ""));

        int code = executeWithInput(locale, Map.of("PATH", bin.toString()), "n\n", "enrol-harness", "claude");

        assertAnswered(code, expected);
    }

    @ParameterizedTest(name = "in {0}: {1}")
    @CsvSource(delimiter = '|', value = {
                        "en | No setting changed.",
                        "de | Keine Einstellung geändert."})
    @DisplayName("config cleanup unreadable conflict fallback prints its refusal on stderr in English and German")
    void configCleanupUnreadableConflictIsOnStderr(String locale, String expected) throws Exception {
        PmOperatorTest.writeLiveRecord(fixture);
        var gets = new AtomicInteger();
        fixture.start((request, response) -> {
            if ("/api/v1/machine/settings".equals(request.target()) && "GET".equals(request.method())) {
                if (gets.getAndIncrement() == 0) {
                    response.json(200, "{\"revision\":4,\"aspects\":[],\"language_interface\":\"en\","
                                        + "\"language_model\":\"en\",\"documents_mode\":\"ask\","
                                        + "\"cleanup_durations\":{\"plans_after_days\":30,\"epics_after_days\":30,"
                                        + "\"logs_after_days\":30,\"reports_after_days\":30,"
                                        + "\"unenrolled_after_days\":30,\"remind_after_days\":3},"
                                        + "\"plan_defaults\":{\"landing\":\"landing.pull-request\","
                                        + "\"method\":\"method.test-first\",\"asking\":\"ask.key-points\"},"
                                        + "\"consents\":[],\"credentials\":[]}");
                } else {
                    response.send(500, null, "");
                }
            } else if ("PUT".equals(request.method())) {
                response.json(409, "{\"revision\":5,\"current_value\":\"\"}");
            } else {
                response.send(404, null, "");
            }
        });

        int code = executeWithInput(locale, Map.of(), "\n", "config", "cleanup", "--plans", "10", "--yes");

        assertRefusedWithCause(code, expected);
    }

    @ParameterizedTest(name = "in {0}: {1}")
    @CsvSource(delimiter = '|', value = {
                        "en | Qualification was not run.",
                        "de | Die Qualifizierung wurde nicht ausgeführt."})
    @DisplayName("roles qualify declined at its confirmation is an answer: 0, and on stdout, in English and German")
    void rolesQualifyDeclinedIsAnAnswer(String locale, String expected) throws Exception {
        PmOperatorTest.writeLiveRecord(fixture);
        var role = Generators.letterStrings(4, 10).next().toLowerCase(Locale.ROOT);
        var detail = new RoleDetailResource(role, role, role, List.of("edit"), null,
                            new RoleDetailResource.Qualification(RoleQualificationState.QUALIFIED, "ok", List.of()),
                            Map.of()).toJson();
        fixture.start((request, response) -> response.json(200, detail));

        int code = executeWithInput(locale, Map.of(), "n\n", "roles", "qualify", role);

        assertAnswered(code, expected);
    }

    static Stream<Arguments> bodyWorded404Sites() {
        var id = Generators.letterStrings(5, 10).next().toLowerCase(Locale.ROOT);
        var reason = Generators.letterStrings(4, 10).next();
        var verbs = List.of(
                            Arguments.of("answer", List.of("answer", "Q-" + id)),
                            Arguments.of("project", List.of("project", id)),
                            Arguments.of("project release", List.of("project", "release", id, "--yes", "--reason", reason)),
                            Arguments.of("project unenrol", List.of("project", "unenrol", id, "--yes")));
        return Stream.of("en", "de").flatMap(locale -> verbs.stream()
                            .map(args -> Arguments.of(args.get()[0], locale, args.get()[1])));
    }

    @ParameterizedTest(name = "{0} ({1})")
    @MethodSource("bodyWorded404Sites")
    @DisplayName("a 404 carrying an error code in answer and project verbs renders that code on stderr in English and German")
    void bodyWorded404RendersCode(String site, String locale, List<String> args) throws Exception {
        PmOperatorTest.writeLiveRecord(fixture);
        fixture.start(OpenDecisions.listing((request, response) -> response.json(404, "{\"error\":\"project_not_enrolled\"}"),
                            "/api/v1/plans/fix-relay/decisions/" + args.getLast()));
        var expected = ErrorTexts.title(locale, ApiErrorCode.PROJECT_NOT_ENROLLED);

        int code = executeWithInput(locale, Map.of(), "", args.toArray(String[]::new));

        assertEquals(1, code, site + " (" + locale + "): " + err);
        assertTrue(err.toString().contains(expected), site + " (" + locale + "): " + err);
        assertFalse(err.toString().contains("not found"), site + " (" + locale + "): " + err);
        assertFalse(err.toString().contains("nicht gefunden"), site + " (" + locale + "): " + err);
        assertFalse(out.toString().contains(expected), out.toString());
    }

    @ParameterizedTest(name = "{0} ({1})")
    @MethodSource("bodyWorded404Sites")
    @DisplayName("a 404 carrying a message in answer and project verbs renders that message on stderr in English and German")
    void bodyWorded404RendersMessage(String site, String locale, List<String> args) throws Exception {
        PmOperatorTest.writeLiveRecord(fixture);
        var message = Generators.letterStrings(8, 20).next();
        fixture.start(OpenDecisions.listing((request, response) -> response.json(404, "{\"message\":\"" + message + "\"}"),
                            "/api/v1/plans/fix-relay/decisions/" + args.getLast()));

        int code = executeWithInput(locale, Map.of(), "", args.toArray(String[]::new));

        assertEquals(1, code, site + " (" + locale + "): " + err);
        assertTrue(err.toString().contains(message), site + " (" + locale + "): " + err);
        assertFalse(err.toString().contains("not found"), site + " (" + locale + "): " + err);
        assertFalse(err.toString().contains("nicht gefunden"), site + " (" + locale + "): " + err);
        assertFalse(out.toString().contains(message), out.toString());
    }
}
