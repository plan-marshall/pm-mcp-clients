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
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import org.jline.terminal.impl.DumbTerminal;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.testsupport.RuntimeFixture;
import de.planmarshall.operator.tui.VirtualScreenTerminal;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

@EnableGeneratorController
@DisplayName("credentials verbs: confirmation, header, remove, kind, verify, migrate")
class CredentialsVerbsTest {

    @TempDir
    Path tempDir;

    private RuntimeFixture fixture;
    private StringWriter out;
    private StringWriter err;
    private final ByteArrayOutputStream terminalOutput = new ByteArrayOutputStream();
    private final List<String> requests = new ArrayList<>();
    private final List<String> steps = new ArrayList<>();
    private @Nullable String reportedKey;
    private final String removedKey = Generators.letterStrings(4, 12).next();

    @BeforeEach
    void setUp() throws IOException {
        fixture = RuntimeFixture.create();
        PmOperatorTest.writeLiveRecord(fixture);
        out = new StringWriter();
        err = new StringWriter();
        requests.clear();
        steps.clear();
        reportedKey = null;
    }

    @AfterEach
    void tearDown() throws Exception {
        if (fixture != null) {
            fixture.close();
        }
    }

    private OperatorContext context(String typed) {
        return new OperatorContext(fixture.environment(), tempDir, true,
                            ClientEnvironment.capture(fixture.environment()),
                            () -> new DumbTerminal(new ByteArrayInputStream(typed.getBytes(StandardCharsets.UTF_8)),
                                                terminalOutput),
                            null);
    }

    private int run(String typed, String... args) {
        return PmOperator.execute(context(typed), new PrintWriter(out, true), new PrintWriter(err, true), args);
    }

    private void present() throws IOException {
        var current = new AtomicReference<>("settings.choose");
        fixture.start((request, response) -> {
            requests.add(request.method() + " " + request.target());
            if ("/api/v1/credentials/github".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, "{\"status\":\"present\",\"provider\":\"GitHub (gh)\",\"kind\":\"fine-grained\","
                                    + "\"expires_in_days\":9,\"store\":\"keychain\"}");
            } else if ("/api/v1/credentials/github".equals(request.target()) && "PUT".equals(request.method())) {
                requests.add("BODY " + request.bodyText());
                response.json(200, "{\"derived_tokens_dropped\":0}");
            } else if (("/api/v1/credentials/" + removedKey).equals(request.target())
                                && "DELETE".equals(request.method())) {
                response.send(204, null, "");
            } else if ("/api/v1/machine/settings".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, "{\"revision\":1,\"consents\":[{\"kind\":\"verify_providers\","
                                    + "\"status\":\"remembered\",\"remember\":true}]}");
            } else if ("/api/v1/onboarding/state".equals(request.target())) {
                response.json(200, state(current.get()));
            } else if ("/api/v1/onboarding/step".equals(request.target())) {
                steps.add(request.bodyText());
                current.set(nextOf(current.get(), request.bodyText()));
                response.json(200, state(current.get()));
            } else {
                response.send(404, null, "");
            }
        });
    }

    @ParameterizedTest(name = "answer ''{0}'' stores nothing")
    @CsvSource({"n, 0", "q, 3", "?, 3", "'', 3"})
    @DisplayName("the confirmation stores only on y: n answers it with nothing stored, q, ? and an empty answer end it unfinished")
    void confirmationStoresOnlyOnYes(String answer, int expected) throws Exception {
        present();

        int code = run("s3cret\n" + answer + "\n", "credentials", "rotate", "github");

        assertAll(
                            () -> assertEquals(expected, code, out.toString() + err),
                            () -> assertFalse(requests.stream().anyMatch(request -> request.startsWith("PUT ")),
                                                requests.toString()));
    }

    @Test
    @DisplayName("the confirmation stores on y")
    void confirmationStoresOnYes() throws Exception {
        present();

        int code = run("s3cret\ny\n", "credentials", "rotate", "github");

        assertAll(
                            () -> assertEquals(0, code, out.toString() + err),
                            () -> assertTrue(requests.contains("PUT /api/v1/credentials/github"), requests.toString()));
    }

    @Test
    @DisplayName("the end of input at the confirmation stores nothing and leaves with the missing-input exit")
    void confirmationAtEndOfInputStoresNothing() throws Exception {
        present();

        int code = run("s3cret\n", "credentials", "rotate", "github");

        assertAll(
                            () -> assertEquals(ConfigAspectRun.EXIT_MISSING_INPUT, code, out.toString() + err),
                            () -> assertFalse(requests.stream().anyMatch(request -> request.startsWith("PUT ")),
                                                requests.toString()));
    }

    @Test
    @DisplayName("end of input at the secret prompt stores nothing and exits with the missing-input code")
    void secretEndOfInputStoresNothing() throws Exception {
        present();

        int code = run("", "credentials", "rotate", "github", "--yes");

        assertAll(
                            () -> assertEquals(ConfigAspectRun.EXIT_MISSING_INPUT, code, out.toString() + err),
                            () -> assertTrue(out.toString().contains("Nothing was stored"), out.toString()),
                            () -> assertFalse(requests.stream().anyMatch(request -> request.startsWith("PUT ")),
                                                requests.toString()));
    }

    private boolean deleteSent() {
        return requests.contains("DELETE /api/v1/credentials/" + removedKey);
    }

    @ParameterizedTest(name = "answer ''{0}'' removes nothing")
    @CsvSource({"n, 0", "q, 3", "?, 3", "'', 3"})
    @DisplayName("remove asks first: n answers it with nothing removed, q, ? and an empty answer end it unfinished")
    void removeKeepsTheEntryUnlessYes(String answer, int expected) throws Exception {
        present();

        int code = run(answer + "\n", "credentials", "remove", removedKey);

        assertAll(
                            () -> assertEquals(expected, code, out.toString() + err),
                            () -> assertFalse(deleteSent(), requests.toString()),
                            () -> assertTrue(terminalOutput.toString(StandardCharsets.UTF_8)
                                                .contains("Remove the token " + removedKey + "?"), terminalOutput.toString(StandardCharsets.UTF_8)),
                            () -> assertTrue(out.toString().contains("n".equals(answer) ? "Nothing was removed." : "Left the credential entry. Nothing was sent."), out.toString()),
                            () -> assertFalse(out.toString().contains("Token " + removedKey + " removed"), out.toString()));
    }

    @Test
    @DisplayName("the end of input at the question removes nothing and leaves with the missing-input exit")
    void removeAtEndOfInputRemovesNothing() throws Exception {
        present();

        int code = run("", "credentials", "remove", removedKey);

        assertAll(
                            () -> assertEquals(ConfigAspectRun.EXIT_MISSING_INPUT, code, out.toString() + err),
                            () -> assertFalse(deleteSent(), requests.toString()),
                            () -> assertTrue(out.toString().contains("Left the credential entry. Nothing was sent."), out.toString()));
    }

    @Test
    @DisplayName("--no-input asks nothing, removes nothing and leaves with the missing-input exit")
    void removeWithoutInputRemovesNothing() throws Exception {
        present();

        int code = run("y\n", "credentials", "remove", removedKey, "--no-input");

        assertAll(
                            () -> assertEquals(ConfigAspectRun.EXIT_MISSING_INPUT, code, out.toString() + err),
                            () -> assertFalse(deleteSent(), requests.toString()),
                            () -> assertFalse(terminalOutput.toString(StandardCharsets.UTF_8).contains("Remove the token")),
                            () -> assertTrue(out.toString().contains("Nothing was removed."), out.toString()));
    }

    @Test
    @DisplayName("remove deletes on y and says the token was removed, never stored")
    void removeSaysRemoved() throws Exception {
        present();

        int code = run("y\n", "credentials", "remove", removedKey);

        var text = out.toString();
        assertAll(
                            () -> assertEquals(0, code, text + err),
                            () -> assertTrue(deleteSent(), requests.toString()),
                            () -> assertTrue(text.contains("Token " + removedKey + " removed"), text),
                            () -> assertFalse(text.contains("stored"), text));
    }

    @Test
    @DisplayName("--yes removes without the question")
    void removeWithYesAsksNothing() throws Exception {
        present();

        int code = run("", "credentials", "remove", removedKey, "--yes");

        assertAll(
                            () -> assertEquals(0, code, out.toString() + err),
                            () -> assertTrue(deleteSent(), requests.toString()),
                            () -> assertFalse(terminalOutput.toString(StandardCharsets.UTF_8).contains("Remove the token")));
    }

    @Test
    @DisplayName("the credentials header is framed and puts each label and its value on one line")
    void credentialsHeaderIsFramed() throws Exception {
        present();

        int code = run("s3cret\ny\n", "credentials", "rotate", "github");

        var lines = out.toString().lines().toList();
        assertAll(
                            () -> assertEquals(0, code, out.toString() + err),
                            () -> assertTrue(lines.stream().anyMatch(
                                                line -> line.startsWith("Credentials \u00b7 A new token for github")), lines.toString()),
                            () -> assertTrue(lines.stream().anyMatch(
                                                line -> line.contains("entry") && line.contains("github, used by GitHub (gh)")), lines.toString()),
                            () -> assertTrue(lines.stream().anyMatch(
                                                line -> line.contains("now") && line.contains("fine-grained")), lines.toString()),
                            () -> assertFalse(lines.stream().anyMatch(line -> "now".equals(line.strip())), lines.toString()));
    }

    @Test
    @DisplayName("regression guard (passes at the plan's starting head): the credentials path shows no length echo")
    void noLengthEchoOnTheCredentialsPath() throws Exception {
        present();

        int code = run("s3cret\ny\n", "credentials", "rotate", "github");

        var text = out.toString();
        assertAll(
                            () -> assertEquals(0, code, text + err),
                            () -> assertFalse(text.contains("s3cret"), text),
                            () -> assertFalse(text.contains("******"), text));
    }

    @ParameterizedTest(name = "credentials {0}")
    @ValueSource(strings = {"rotate", "set"})
    @DisplayName("a typed secret is in the one request that stores it and in nothing else (PM-CRED-5)")
    void typedSecretReachesTheStoreRequestOnly(String verb) throws Exception {
        present();
        var secret = Generators.letterStrings(24, 32).next();
        var kind = "set".equals(verb) ? "1\n" : "";

        int code = run(kind + secret + "\ny\n", "credentials", verb, "github");

        var carrying = requests.stream().filter(request -> request.contains(secret)).toList();
        assertAll(
                            () -> assertEquals(0, code, out.toString() + err),
                            () -> assertEquals(1, carrying.size(), requests.toString()),
                            () -> assertTrue(carrying.getFirst().startsWith("BODY "), carrying.toString()),
                            () -> assertFalse(steps.toString().contains(secret), steps.toString()),
                            () -> assertFalse(out.toString().contains(secret), out.toString()),
                            () -> assertFalse(err.toString().contains(secret), err.toString()),
                            () -> assertFalse(terminalOutput.toString(StandardCharsets.UTF_8).contains(secret),
                                                "the terminal shows the secret"));
    }

    @Test
    @DisplayName("credentials set asks the token's kind when --kind is not given")
    void setAsksTheKind() throws Exception {
        present();

        int code = run("1\ns3cret\n", "credentials", "set", "github", "--yes");

        var text = out.toString();
        assertAll(
                            () -> assertEquals(0, code, text + err),
                            () -> assertTrue(text.toLowerCase().contains("kind"), text),
                            () -> assertTrue(text.contains("fine-grained"), text),
                            () -> assertTrue(requests.stream().anyMatch(request -> request.startsWith("BODY ")
                                                && request.contains("\"kind\":\"fine-grained\"")), requests.toString()));
    }

    @Test
    @DisplayName("a line refused at the question of the kind is not repeated: it may be the token")
    void refusedKindIsNotRepeated() throws Exception {
        present();
        var token = Generators.letterStrings(20, 30).next();

        int code = run(token + "\n1\ns3cret\n", "credentials", "set", "github", "--yes");

        var text = out.toString();
        assertAll(
                            () -> assertEquals(0, code, text + err),
                            () -> assertTrue(text.contains("That is not offered here:"), text),
                            () -> assertFalse(text.contains(token), "the refused line is not repeated"));
    }

    @Test
    @DisplayName("credentials verify runs the provider check for the entry's key")
    void verifyRunsTheProviderCheck() throws Exception {
        verificationFixture();

        int code = run("", "credentials", "verify", "github");

        var text = out.toString();
        assertAll(
                            () -> assertEquals(0, code, text + err),
                            () -> assertTrue(text.contains("github verified"), text),
                            () -> assertTrue(steps.stream().noneMatch(step -> step.contains("\"current\"")),
                                                steps.toString()),
                            () -> assertTrue(steps.stream().anyMatch(step -> step.contains("\"key\":\"github\"")),
                                                steps.toString()));
    }

    @Test
    @DisplayName("credentials verify refuses when the runtime reported a different key")
    void verifyRefusesWrongReportedKey() throws Exception {
        reportedKey = "sonar";
        verificationFixture();

        int code = run("", "credentials", "verify", "github");

        assertAll(
                            () -> assertEquals(1, code, out.toString() + err),
                            () -> assertTrue(err.toString().contains(
                                                                    "The check failed: the check reported sonar, not github. The hold stays."),
                                                err.toString()),
                            () -> assertFalse(out.toString().contains("github verified"), out.toString()));
    }

    @Test
    @DisplayName("credentials verify refuses when the run returns to settings without a verification result")
    void verifyRequiresAPositiveResult() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/credentials/github".equals(request.target())) {
                response.json(200, "{\"status\":\"present\",\"provider\":\"GitHub (gh)\",\"kind\":\"fine-grained\","
                                    + "\"store\":\"keychain\"}");
            } else if ("/api/v1/machine/settings".equals(request.target())) {
                response.json(200, "{\"revision\":1,\"consents\":[]}");
            } else if (request.target().startsWith("/api/v1/onboarding/state")) {
                response.json(200, settingsChoose());
            } else if (request.target().startsWith("/api/v1/onboarding/step")) {
                response.json(200, settingsChoose());
            } else {
                response.send(404, null, "");
            }
        });

        int code = run("", "credentials", "verify", "github");

        assertAll(
                            () -> assertEquals(1, code, out.toString() + err),
                            () -> assertTrue(err.toString().contains(
                                                                    "The check failed: the check reported no verification result. The hold stays."),
                                                err.toString()),
                            () -> assertFalse(out.toString().contains("github verified"), out.toString()));
    }

    @Test
    @DisplayName("credentials rotate sends the named project scope")
    void rotateSendsTheProjectScope() throws Exception {
        present();

        int code = run("s3cret\ny\n", "credentials", "rotate", "github", "--project", "fix-relay");

        assertAll(
                            () -> assertEquals(0, code, out.toString() + err),
                            () -> assertTrue(requests.stream().anyMatch(request -> request.startsWith("BODY ")
                                                && request.contains("\"project\":\"fix-relay\"")), requests.toString()));
    }

    @Test
    @DisplayName("credentials verify runs in the named project scope")
    void verifyUsesTheProjectScope() throws Exception {
        verificationFixture();

        int code = run("", "credentials", "verify", "github", "--project", "fix-relay");

        assertAll(
                            () -> assertEquals(0, code, out.toString() + err),
                            () -> assertTrue(requests.stream().anyMatch(request -> request.contains("project=fix-relay")),
                                                requests.toString()));
    }

    @Test
    @DisplayName("credentials migrate file runs the credential store aspect with the target store")
    void migrateRunsTheStoreAsp() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/onboarding/state".equals(request.target())) {
                response.json(200, settingsChoose());
            } else if ("/api/v1/onboarding/step".equals(request.target())) {
                steps.add(request.bodyText());
                if (request.bodyText().contains("reconfigure:credentials")) {
                    response.json(200, "{\"state\":{\"state_id\":\"store.choose\",\"kind\":\"operator_wait\"},"
                                        + "\"facts\":{\"current\":\"os\"},"
                                        + "\"links\":[{\"id\":\"set\",\"preselected\":true}]}");
                } else if (request.bodyText().contains("\"link\":\"set\"")) {
                    response.json(200, state("store.confirm-move"));
                } else {
                    response.json(200, settingsChoose());
                }
            } else {
                response.send(404, null, "");
            }
        });

        int code = run("\n", "credentials", "migrate", "file", "--consent", "scan_harnesses");

        assertAll(
                            () -> assertEquals(0, code, out.toString() + err),
                            () -> assertTrue(out.toString().contains(
                                                                    "Tokens moved from the operating system's store to files on this machine"),
                                                out.toString()),
                            () -> assertTrue(steps.stream().anyMatch(step -> step.contains("\"current\":\"file\"")),
                                                steps.toString()));
    }

    @Test
    @DisplayName("CR2-331: q at a question of the migration leaves with 3")
    void migrateLeft() throws Exception {
        verificationFixture();

        int code = run("q\n", "credentials", "migrate", "file");

        assertEquals(3, code, out.toString() + err + terminalOutput);
    }

    @Test
    @DisplayName("CR2-259: Ctrl+C at a question of the migration ends with 130")
    void migrateInterrupted() throws Exception {
        verificationFixture();
        try (var screen = VirtualScreenTerminal.create(160, 40)) {
            screen.typeEachOncePrompted(screen::rawOutput, "\u203a ", "\u0003");
            var context = new OperatorContext(fixture.environment(), tempDir, true,
                                ClientEnvironment.capture(fixture.environment()), screen::terminal, null);

            int code = PmOperator.execute(context, new PrintWriter(out, true), new PrintWriter(err, true),
                                "credentials", "migrate", "file");

            assertEquals(130, code, out.toString() + err + screen.rawOutput());
        }
    }

    private void verificationFixture() throws IOException {
        var current = new AtomicReference<>("settings.choose");
        fixture.start((request, response) -> {
            requests.add(request.method() + " " + request.target());
            if ("/api/v1/credentials/github".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, "{\"status\":\"present\",\"provider\":\"GitHub (gh)\",\"kind\":\"fine-grained\","
                                    + "\"store\":\"keychain\"}");
            } else if ("/api/v1/machine/settings".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, "{\"revision\":1,\"consents\":[{\"kind\":\"verify_providers\","
                                    + "\"status\":\"remembered\",\"remember\":true}]}");
            } else if (request.target().startsWith("/api/v1/onboarding/state")) {
                response.json(200, state(current.get()));
            } else if (request.target().startsWith("/api/v1/onboarding/step")) {
                steps.add(request.bodyText());
                current.set(nextOf(current.get(), request.bodyText()));
                response.json(200, state(current.get()));
            } else {
                response.send(404, null, "");
            }
        });
    }

    private static String nextOf(String state, String body) {
        return switch (state) {
            case "settings.choose" -> body.contains("reconfigure:credentials") ? "store.choose" : "settings.verify-providers";
            case "store.choose" -> "store.confirm-move";
            case "settings.verify-providers" -> "providers.verified";
            default -> "settings.choose";
        };
    }

    private String state(String stateId) {
        return switch (stateId) {
            case "store.choose" -> "{\"state\":{\"state_id\":\"store.choose\",\"kind\":\"operator_wait\"},"
                                + "\"facts\":{\"current\":\"os\"},"
                                + "\"links\":[{\"id\":\"set\",\"preselected\":true}]}";
            case "store.confirm-move" -> "{\"state\":{\"state_id\":\"store.confirm-move\",\"kind\":\"operator_wait\"},"
                                + "\"facts\":{\"from\":\"os\",\"to\":\"file\",\"count\":1},"
                                + "\"links\":[{\"id\":\"move\",\"preselected\":true}]}";
            case "settings.verify-providers" -> "{\"state\":{\"state_id\":\"settings.verify-providers\","
                                + "\"kind\":\"operator_wait\"},"
                                + "\"facts\":{\"kind\":\"verify_providers\","
                                + "\"key\":\"github\"},"
                                + "\"links\":[{\"id\":\"yes\",\"preselected\":true}]}";
            case "providers.verified" -> "{\"state\":{\"state_id\":\"providers.verified\","
                                + "\"kind\":\"operator_wait\"},"
                                + "\"facts\":{\"summary\":\"The provider check is done\""
                                + (reportedKey != null ? ",\"key\":\"" + reportedKey + "\"" : "")
                                + ",\"plans\":\"fix-relay\"},"
                                + "\"links\":[{\"id\":\"done\",\"preselected\":true}]}";
            default -> settingsChoose();
        };
    }

    private static String settingsChoose() {
        return "{\"state\":{\"state_id\":\"settings.choose\",\"kind\":\"operator_wait\"},"
                            + "\"facts\":{\"summary\":\"Machine settings\"},"
                            + "\"links\":[{\"id\":\"verify_providers\",\"rel\":\"alt\"},{\"id\":\"reconfigure:credentials\",\"rel\":\"alt\","
                            + "\"preselected\":true}]}";
    }

    @Test
    @DisplayName("credential status renders expiry, expired states and a reported hold count")
    void credentialHeaderExpiryBranches() throws Exception {
        var status = new AtomicReference<String>();
        fixture.start((request, response) -> {
            if ("/api/v1/credentials/github".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, status.get());
            } else if ("/api/v1/credentials/github".equals(request.target())
                                && "PUT".equals(request.method())) {
                response.json(200, "{\"derived_tokens_dropped\":0}");
            } else {
                response.send(404, null, "");
            }
        });
        var cases = Map.of(
                            "{\"status\":\"present\",\"provider\":\"GitHub\",\"kind\":\"fine-grained\","
                                                + "\"store\":\"keychain\",\"expiry\":\"2099-01-01T00:00:00Z\"}",
                            "expires in",
                            "{\"status\":\"present\",\"provider\":\"GitHub\",\"kind\":\"fine-grained\","
                                                + "\"store\":\"keychain\",\"expired\":true}",
                            "\u001B[33m\u26a0\u001B[0m expired",
                            "{\"status\":\"present\",\"provider\":\"GitHub\",\"kind\":\"fine-grained\","
                                                + "\"store\":\"keychain\",\"expired\":true,\"held_plans\":2}",
                            "expired: holds 2 plans",
                            "{\"status\":\"present\",\"provider\":\"GitHub\",\"kind\":\"fine-grained\","
                                                + "\"store\":\"keychain\",\"expiry\":\"not-a-date\"}",
                            "no expiry known");
        for (var entry : cases.entrySet()) {
            status.set(entry.getKey());
            out.getBuffer().setLength(0);
            err.getBuffer().setLength(0);

            int code = run("s3cret\nb\n", "credentials", "rotate", "github");

            var text = out.toString();
            assertAll(
                                () -> assertEquals(3, code, text + err),
                                () -> assertTrue(text.contains(entry.getValue()), text),
                                () -> assertFalse(text.contains("holds 0 plans"), text));
        }
    }

    @Test
    @DisplayName("credentials set exits with the missing-input code when the kind prompt ends")
    void setKindEndOfInputExitsMissingInput() throws Exception {
        present();

        int code = run("", "credentials", "set", "github");

        assertAll(
                            () -> assertEquals(3, code, out.toString() + err),
                            () -> assertTrue(out.toString().contains("Left the credential entry. Nothing was sent."), out.toString()),
                            () -> assertTrue(requests.stream().noneMatch(request -> request.startsWith("PUT ")),
                                                requests.toString()));
    }

    @Test
    @DisplayName("an expired token is marked with the warning glyph")
    void expiredTokenIsMarkedWithWarning() throws Exception {
        fixture.start((request, response) -> {
            if ("/api/v1/machine/settings".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, "{\"revision\":4,\"aspects\":[],\"language_interface\":\"en\","
                                    + "\"language_model\":\"en\",\"documents_mode\":\"ask\","
                                    + "\"cleanup_durations\":{\"plans_after_days\":30,\"epics_after_days\":30,"
                                    + "\"logs_after_days\":30,\"reports_after_days\":30,\"unenrolled_after_days\":30,"
                                    + "\"remind_after_days\":3},"
                                    + "\"plan_defaults\":{\"landing\":\"landing.pull-request\","
                                    + "\"method\":\"method.test-first\",\"asking\":\"ask.key-points\"},"
                                    + "\"consents\":[],"
                                    + "\"credentials\":[{\"key\":\"github\",\"provider\":\"GitHub\","
                                    + "\"kind\":\"fine-grained\",\"expired\":true}]}");
            } else if ("/api/v1/config".equals(request.target())) {
                response.json(200, "[]");
            } else {
                response.send(404, null, "");
            }
        });

        int code = run("q\n", "config");

        var text = out.toString();
        assertAll(
                            () -> assertEquals(3, code, text + err),
                            () -> assertTrue(text.contains("\u001B[33m\u26a0\u001B[0m expired"), text));
    }
}
