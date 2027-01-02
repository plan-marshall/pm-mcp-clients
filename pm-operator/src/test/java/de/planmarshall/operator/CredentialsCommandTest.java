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
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;
import org.jline.terminal.impl.DumbTerminal;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.resource.ApiErrorCode;
import de.planmarshall.api.resource.ErrorTexts;
import de.planmarshall.api.testsupport.RuntimeFixture;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * The credential verbs (02-operator-channel.adoc#operator-credential-cli): a secret is read with the
 * echo off into a {@code char[]} and sent in one request; nothing of it is printed.
 */
@EnableGeneratorController
@DisplayName("CredentialsCommand")
class CredentialsCommandTest {

    @TempDir
    Path tempDir;

    private RuntimeFixture fixture;
    private StringWriter out;
    private StringWriter err;
    private final List<String> requests = new ArrayList<>();
    private final List<String> steps = new ArrayList<>();

    @BeforeEach
    void setUp() throws Exception {
        fixture = RuntimeFixture.create();
        PmOperatorTest.writeLiveRecord(fixture);
        out = new StringWriter();
        err = new StringWriter();
        requests.clear();
        steps.clear();
    }

    @AfterEach
    void tearDown() throws Exception {
        if (fixture != null) {
            fixture.close();
        }
    }

    private OperatorContext context(String typed) {
        return context(typed, "en");
    }

    private OperatorContext context(String typed, String language) {
        var first = new AtomicBoolean(true);
        var rendered = new ByteArrayOutputStream();
        var environment = fixture.environment();
        return new OperatorContext(environment, tempDir, true,
                            new ClientEnvironment(language, false, List.of(), Map.of()),
                            () -> new DumbTerminal(new ByteArrayInputStream(
                                                                    (first.getAndSet(false) ? typed : "").getBytes(StandardCharsets.UTF_8)),
                                                rendered),
                            null);
    }

    private int run(OperatorContext context, String... args) {
        return PmOperator.execute(context, new PrintWriter(out, true), new PrintWriter(err, true), args);
    }

    private void present() throws Exception {
        stub("keychain", 2, false);
    }

    /**
     * Serves the credential entry, its store, and the machine settings' later run of the
     * credentials aspect with the provider check it leads to, as the mock fixture models it.
     *
     * @param failed whether the check reports a failure instead of the plans it released
     */
    private void verification(boolean failed) throws Exception {
        verification(failed, true);
    }

    private void verification(boolean failed, boolean rememberedConsent) throws Exception {
        stub("keychain", 1, failed, rememberedConsent);
    }

    private void stub(String store, int dropped, boolean failed) throws Exception {
        stub(store, dropped, failed, true);
    }

    private void stub(String store, int dropped, boolean failed, boolean rememberedConsent) throws Exception {
        var current = new AtomicReference<>("settings.choose");
        fixture.start((request, response) -> {
            requests.add(request.method() + " " + request.target());
            if ("/api/v1/credentials/github".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, "{\"status\":\"present\",\"store\":\"" + store + "\"}");
            } else if ("/api/v1/credentials/github".equals(request.target()) && "PUT".equals(request.method())) {
                response.json(200, "{\"derived_tokens_dropped\":" + dropped + "}");
            } else if ("/api/v1/credentials/github".equals(request.target()) && "DELETE".equals(request.method())) {
                response.send(204, null, "");
            } else if ("/api/v1/machine/settings".equals(request.target()) && "GET".equals(request.method())) {
                if (rememberedConsent) {
                    response.json(200, "{\"revision\":1,\"consents\":[{\"kind\":\"verify_providers\",\"status\":\"remembered\",\"remember\":true}]}");
                } else {
                    response.json(200, "{\"revision\":1,\"consents\":[]}");
                }
            } else if ("/api/v1/onboarding/state".equals(request.target())) {
                response.json(200, state(current.get(), failed));
            } else if ("/api/v1/onboarding/step".equals(request.target())) {
                steps.add(request.bodyText());
                current.set(nextOf(current.get()));
                response.json(200, state(current.get(), failed));
            } else {
                response.send(404, null, "");
            }
        });
    }

    private static String nextOf(String state) {
        return switch (state) {
            case "settings.choose" -> "settings.verify-providers";
            case "settings.verify-providers" -> "providers.verified";
            default -> "settings.choose";
        };
    }

    /** The cause a failed check reports, or {@code null} for a check that names none. */
    private @Nullable String failureCause = "401 Invalid token";
    /** The provider rows of a finished check, as a member of its facts; none as a rule. */
    private String checkedProviders = "";

    private String state(String stateId, boolean failed) {
        return switch (stateId) {
            case "settings.verify-providers" -> "{\"state\":{\"state_id\":\"settings.verify-providers\","
                                + "\"kind\":\"operator_wait\"},"
                                + "\"facts\":{\"summary\":\"Providers \u00b7 Checking the providers that use github\","
                                + "\"kind\":\"verify_providers\","
                                + "\"providers\":[{\"provider\":\"github\",\"ready\":true}]},"
                                + "\"links\":[{\"id\":\"yes\",\"preselected\":true}]}";
            case "providers.verified" -> failed
                                ? "{\"state\":{\"state_id\":\"providers.verified\",\"kind\":\"operator_wait\"},"
                                + "\"facts\":{\"summary\":\"The provider check is done\","
                                + "\"failed\":true" + (failureCause != null ? ",\"cause\":\"" + failureCause + "\"" : "")
                                + "},"
                                + "\"links\":[{\"id\":\"done\",\"preselected\":true}]}"
                                : "{\"state\":{\"state_id\":\"providers.verified\",\"kind\":\"operator_wait\"},"
                                + "\"facts\":{\"summary\":\"The provider check is done\","
                                + checkedProviders + "\"plans\":\"fix-relay\"},"
                                + "\"links\":[{\"id\":\"done\",\"preselected\":true}]}";
            default -> "{\"state\":{\"state_id\":\"settings.choose\",\"kind\":\"operator_wait\"},"
                                + "\"facts\":{\"summary\":\"Machine settings\"},"
                                + "\"links\":[{\"id\":\"verify_providers\",\"rel\":\"alt\","
                                + "\"preselected\":true}]}";
        };
    }

    @Test
    @DisplayName("a failed check that names no cause refuses on stderr with the catalogue's cause, never an empty one")
    void failedCheckWithoutCauseNamesTheCatalogueCause() throws Exception {
        failureCause = null;
        verification(true);

        var code = run(context("s3cret\n"), "credentials", "rotate", "github", "--yes");

        assertAll(
                            () -> assertEquals(1, code, out.toString() + err),
                            () -> assertTrue(err.toString().contains(
                                                "The check failed: the check named no cause. The hold stays."), err.toString()),
                            () -> assertFalse(err.toString().contains("The check failed: . "), err.toString()),
                            () -> assertFalse(out.toString().contains("The check failed"), out.toString())
        );
    }

    @Test
    @DisplayName("rotate reads the secret with the echo off and reports what was dropped")
    void rotate() throws Exception {
        present();
        var code = run(context("s3cret\n"), "credentials", "rotate", "github", "--yes");
        var text = out.toString();
        assertEquals(0, code);
        assertTrue(text.contains("A new token for github"), text);
        assertTrue(text.contains("Token github stored"), text);
        assertTrue(text.contains("2 tokens derived from the old one dropped"), text);
        assertTrue(requests.stream().noneMatch(request -> request.contains("/api/v1/config/")),
                            requests.toString());
    }

    @Test
    @DisplayName("rotate checks the providers that use the key and names the plans that go on")
    void rotateChecksTheProviders() throws Exception {
        verification(false);

        var code = run(context("s3cret\n"), "credentials", "rotate", "github", "--yes");
        var text = out.toString();

        assertEquals(0, code, text + " | " + err);
        assertTrue(text.contains("Consent remembered: check the providers with their tokens"), text);
        assertTrue(TestText.plain(text).contains("\u2713 github verified. 1 plan that waited for it goes on: fix-relay"), text);
        assertAll(
                            () -> assertEquals(3, steps.size(), steps.toString()),
                            () -> assertTrue(steps.get(0).contains("\"link\":\"verify_providers\""),
                                                steps.get(0)),
                            () -> assertTrue(steps.get(1).contains("\"link\":\"yes\""), steps.get(1)),
                            () -> assertTrue(steps.get(2).contains("\"link\":\"done\""), steps.get(2)));
    }

    @Test
    @DisplayName("a failed provider check prints the failure with its cause on stderr and keeps the hold")
    void rotateReportsAFailedCheck() throws Exception {
        verification(true);

        var code = run(context("s3cret\n"), "credentials", "rotate", "github", "--yes");
        var text = out.toString();
        var refusal = err.toString();

        assertAll(
                            () -> assertEquals(1, code, text + " | " + refusal),
                            () -> assertTrue(refusal.contains("✗ The check failed: 401 Invalid token. The hold stays."),
                                                refusal),
                            () -> assertFalse(text.contains("The check failed"), text),
                            () -> assertTrue(text.contains("Token github stored"), text));
    }

    @Test
    @DisplayName("CR2-225: a provider that is not ready refuses the key with its cause, and no line of it has the mark of a success")
    void providerThatIsNotReadyIsNoSuccess() throws Exception {
        var cause = "refused " + Generators.letterStrings(4, 9).next();
        var fix = "enter " + Generators.letterStrings(4, 9).next();
        checkedProviders = "\"providers\":[{\"provider\":\"github\",\"name\":\"GitHub\",\"ready\":false,\"checks\":["
                            + "{\"check\":\"token\",\"result\":\"failed\",\"cause\":\"" + cause + "\",\"fix\":\"" + fix + "\"}]}],";
        verification(false);

        var code = run(context("s3cret\n"), "credentials", "rotate", "github", "--yes");

        var text = TestText.plain(out.toString());
        assertAll(
                            () -> assertEquals(1, code, text + " | " + err),
                            () -> assertTrue(text.lines().anyMatch(("    \u2717  " + cause)::equals), text),
                            () -> assertTrue(text.lines().anyMatch(("       \u2192 " + fix)::equals), text),
                            () -> assertFalse(text.contains("github verified"), text),
                            () -> assertTrue(err.toString().contains("The check failed: " + cause), err.toString()));
    }

    @Test
    @DisplayName("rotate without recorded consent asks and exits 3 when the consent is left")
    void rotateWithoutRecordedConsentNeedsConsent() throws Exception {
        verification(false, false);

        var code = run(context("s3cret\nb\n"), "credentials", "rotate", "github", "--yes");
        var text = out.toString();

        assertAll(
                            () -> assertEquals(3, code, text + " | " + err),
                            () -> assertFalse(text.contains("Consent remembered"), text),
                            () -> assertFalse(text.contains("verified"), text),
                            () -> assertFalse(steps.isEmpty(), "the run reached the settings steps: " + steps));
    }

    @Test
    @DisplayName("set on a project stores without the machine check")
    void setOnAProjectStoresWithoutTheMachineCheck() throws Exception {
        present();

        var code = run(context("1\ns3cret\n"), "credentials", "set", "github", "--project", "fix-relay", "--yes");

        assertAll(
                            () -> assertEquals(0, code, out.toString()),
                            () -> assertTrue(out.toString().contains("Token github stored"), out.toString()),
                            () -> assertTrue(steps.isEmpty(), steps.toString()));
    }

    @Test
    @DisplayName("set writes another kind under the same key")
    void set() throws Exception {
        present();
        var code = run(context("s3cret\n"), "credentials", "set", "github", "--kind", "classic", "--yes");
        assertEquals(0, code);
        assertTrue(out.toString().contains("Another kind of token for github"), out.toString());
        assertTrue(out.toString().contains("classic"), out.toString());
    }

    @Test
    @DisplayName("rotate of an unknown key names the set verb on stderr, nothing of it on stdout, and exits non-zero")
    void rotateUnknown() throws Exception {
        fixture.start((request, response) -> response.send(404, null, ""));
        var code = run(context(""), "credentials", "rotate", "github", "--yes");
        assertAll(
                            () -> assertEquals(PmOperator.EXIT_FAILURE, code),
                            () -> assertTrue(TestText.plain(err.toString()).contains("✗ No entry called github\n"
                                                + "→ pm-operator credentials set github enters a new token."), err.toString()),
                            () -> assertFalse(out.toString().contains("No entry called"), out.toString()),
                            () -> assertFalse(out.toString().contains("credentials set github"), out.toString()));
    }

    @Test
    @DisplayName("set and rotate stop at the secret prompt under --no-input, and store nothing")
    void noInputStopsBeforeTheSecretPrompt() throws Exception {
        present();

        var set = run(context("s3cret\n"), "credentials", "set", "github", "--yes", "--no-input");
        var setText = out.toString();
        out.getBuffer().setLength(0);
        var rotate = run(context("s3cret\n"), "credentials", "rotate", "github", "--yes", "--no-input");
        var rotateText = out.toString();

        assertAll(
                            () -> assertEquals(ConfigAspectRun.EXIT_MISSING_INPUT, set, setText),
                            () -> assertTrue(setText.contains("run it without --no-input"), setText),
                            () -> assertFalse(setText.contains("Token github stored"), setText),
                            () -> assertEquals(ConfigAspectRun.EXIT_MISSING_INPUT, rotate, rotateText),
                            () -> assertFalse(rotateText.contains("Token github stored"), rotateText));
    }

    @Test
    @DisplayName("status reports a present entry")
    void status() throws Exception {
        present();
        var code = run(context(""), "credentials", "status", "github");
        assertEquals(0, code);
        assertTrue(out.toString().contains("entry"), out.toString());
        assertTrue(out.toString().contains("github"), out.toString());
    }

    @Test
    @DisplayName("CR2-032: status shows the state, kind, expiry and store of the entry")
    void statusShowsStateKindExpiryAndStore() throws Exception {
        var expiry = Generators.integers(1, 30).next();
        fixture.start((request, response) -> {
            if ("/api/v1/credentials/github".equals(request.target())) {
                response.json(200, """
                                    {"status":"present","provider":"GitHub","kind":"fine-grained",
                                     "expires_in_days":%d,"expired":false,"store":"keychain"}
                                    """.formatted(expiry));
            } else {
                response.send(404, null, "");
            }
        });

        var code = run(context(""), "credentials", "status", "github");

        var text = TestText.plain(out.toString());
        assertAll(
                            () -> assertEquals(0, code, text + err),
                            () -> assertTrue(text.contains("State"), text),
                            () -> assertTrue(text.contains("stored"), text),
                            () -> assertTrue(text.contains("fine-grained"), text),
                            () -> assertTrue(text.contains(expiryPhrase(expiry)), text),
                            () -> assertTrue(text.contains("macOS Keychain"), text));
    }

    @Test
    @DisplayName("status of a missing entry refuses on stderr, nothing of it on stdout, and exits non-zero")
    void statusMissing() throws Exception {
        fixture.start((request, response) -> response.send(404, null, ""));
        var code = run(context(""), "credentials", "status", "github");
        assertAll(
                            () -> assertEquals(PmOperator.EXIT_FAILURE, code),
                            () -> assertTrue(TestText.plain(err.toString()).contains("✗ No entry called github\n"
                                                + "→ pm-operator credentials set github enters a new token."), err.toString()),
                            () -> assertFalse(out.toString().contains("No entry called"), out.toString()),
                            () -> assertFalse(out.toString().contains("credentials set github"), out.toString()));
    }

    @Test
    @DisplayName("remove retires the entry")
    void remove() throws Exception {
        present();
        var code = run(context(""), "credentials", "remove", "github", "--yes");
        assertEquals(0, code);
        assertTrue(out.toString().contains("github"), out.toString());
    }

    @Test
    @DisplayName("remove reports a failing runtime")
    void removeFailed() throws Exception {
        fixture.start((request, response) -> response.send(500, null, ""));
        var code = run(context(""), "credentials", "remove", "github", "--yes");
        assertEquals(PmOperator.EXIT_FAILURE, code);
        assertTrue(err.toString().contains("Failed to remove github: " + ErrorTexts.title("en", (ApiErrorCode) null)),
                            err.toString());
        assertFalse(out.toString().contains("Failed to remove github"), out.toString());
        assertFalse(err.toString().contains("HTTP"), err.toString());
    }

    @Test
    @DisplayName("an empty secret stores nothing, refuses on stderr with the catalogue's cause, and exits non-zero")
    void emptySecret() throws Exception {
        present();
        var code = run(context("\n"), "credentials", "rotate", "github", "--yes");
        assertAll(
                            () -> assertEquals(PmOperator.EXIT_FAILURE, code),
                            () -> assertTrue(err.toString().contains(
                                                "Failed to read the secret: no secret was typed"), err.toString()),
                            () -> assertFalse(out.toString().contains("Failed to read the secret"), out.toString()),
                            () -> assertFalse(requests.contains("PUT /api/v1/credentials/github"),
                                                requests.toString()));
    }

    @Test
    @DisplayName("the confirmation's back is an answer: nothing is stored")
    void back() throws Exception {
        present();
        var code = run(context("s3cret\nn\n"), "credentials", "rotate", "github");
        assertEquals(0, code, out.toString() + err);
        assertTrue(out.toString().contains("Token (not shown while you type)"), out.toString());
        assertFalse(requests.contains("PUT /api/v1/credentials/github"), requests.toString());
    }

    @Test
    @DisplayName("a failing store reports the status")
    void storeFailed() throws Exception {
        fixture.start((request, response) -> {
            if ("GET".equals(request.method())) {
                response.json(200, "{\"status\":\"present\"}");
            } else {
                response.send(500, null, "");
            }
        });
        var code = run(context("s3cret\n"), "credentials", "rotate", "github", "--yes");
        assertEquals(PmOperator.EXIT_FAILURE, code);
        assertTrue(err.toString().contains("Failed to store github: " + ErrorTexts.title("en", (ApiErrorCode) null)),
                            err.toString());
        assertFalse(out.toString().contains("Failed to store github"), out.toString());
        assertFalse(err.toString().contains("HTTP"), err.toString());
    }

    /** Fails the read of the entry's status with a server error and records every request. */
    private void failStatusRead() throws Exception {
        fixture.start((request, response) -> {
            requests.add(request.method() + " " + request.target());
            response.send(500, null, "");
        });
    }

    /**
     * Asserts the refused status read: exit 1, the refusal on stderr and not the absent entry's,
     * no header on stdout and no write of the entry.
     *
     * @param code the verb's exit code
     */
    private void assertStatusReadRefused(int code) {
        var refusal = "Failed to read github: " + ErrorTexts.title("en", (ApiErrorCode) null);
        assertAll(
                            () -> assertEquals(PmOperator.EXIT_FAILURE, code, out.toString() + err),
                            () -> assertTrue(err.toString().contains(refusal), err.toString()),
                            // the failed read is not taken for an absent entry
                            () -> assertFalse(err.toString().contains("No entry github exists"), err.toString()),
                            () -> assertFalse(out.toString().contains("github"), out.toString()),
                            () -> assertTrue(requests.contains("GET /api/v1/credentials/github"), requests.toString()),
                            () -> assertTrue(requests.stream().noneMatch(request -> request.startsWith("PUT ")),
                                                requests.toString()));
    }

    @Test
    @DisplayName("rotate stops when the entry's status cannot be read: exit 1, refusal on stderr, nothing stored")
    void rotateStopsOnAFailedStatusRead() throws Exception {
        failStatusRead();

        var code = run(context("s3cret\n"), "credentials", "rotate", "github", "--yes");

        assertStatusReadRefused(code);
    }

    @Test
    @DisplayName("set stops when the entry's status cannot be read: exit 1, refusal on stderr, nothing stored")
    void setStopsOnAFailedStatusRead() throws Exception {
        failStatusRead();

        var code = run(context("s3cret\n"), "credentials", "set", "github", "--yes");

        assertStatusReadRefused(code);
    }

    @Test
    @DisplayName("the German store confirmation accepts the j it prints and stores the token")
    void germanStoreConfirmationAcceptsJ() throws Exception {
        present();
        var code = run(context("s3cret\nj\n", "de"), "credentials", "rotate", "github");
        assertAll(
                            () -> assertEquals(0, code, out.toString() + err),
                            () -> assertTrue(out.toString().contains("Token github gespeichert"), out.toString()),
                            () -> assertTrue(requests.contains("PUT /api/v1/credentials/github"), requests.toString())
        );
    }

    @Test
    @DisplayName("the verb without a subcommand lists the credentials with their state, store, expiry and renew command")
    void usage() throws Exception {
        var expiry = Generators.integers(1, 30).next();
        PmOperatorTest.writeLiveRecord(fixture);
        fixture.start((request, response) -> {
            if ("/api/v1/machine/settings".equals(request.target())) {
                response.json(200, """
                                    {"revision":1,"aspects":[],"consents":[],"credentials":[
                                      {"key":"github","provider":"GitHub","kind":"fine-grained",
                                       "expires_in_days":%d,"expired":false}]}
                                    """.formatted(expiry));
            } else if ("/api/v1/credentials/github".equals(request.target())) {
                response.json(200, """
                                    {"status":"present","provider":"GitHub","kind":"fine-grained",
                                     "expires_in_days":%d,"expired":false,"store":"keychain"}
                                    """.formatted(expiry));
            } else {
                response.send(404, null, "");
            }
        });

        var code = run(context(""), "credentials");

        var text = TestText.plain(out.toString());
        assertAll(
                            () -> assertEquals(0, code, text + err),
                            () -> assertTrue(text.contains("github"), text),
                            () -> assertTrue(text.contains("GitHub"), text),
                            () -> assertTrue(text.contains("fine-grained"), text),
                            () -> assertTrue(text.contains("stored"), text),
                            () -> assertTrue(text.contains("macOS Keychain"), text),
                            () -> assertTrue(text.contains(expiryPhrase(expiry)), text),
                            () -> assertTrue(text.contains("credentials rotate github"), text),
                            () -> assertEquals("", err.toString()));
    }

    @Test
    @DisplayName("a credential whose status says not_found is omitted from the list")
    void usageSkipsACredentialTheStatusReportsAbsent() throws Exception {
        var key = Generators.letterStrings(4, 8).next();
        PmOperatorTest.writeLiveRecord(fixture);
        fixture.start((request, response) -> {
            if ("/api/v1/machine/settings".equals(request.target())) {
                response.json(200, """
                                    {"revision":1,"aspects":[],"consents":[],"credentials":[
                                      {"key":"%s","provider":"GitHub","kind":"fine-grained",
                                       "expires_in_days":9,"expired":false}]}
                                    """.formatted(key));
            } else if (("/api/v1/credentials/" + key).equals(request.target())) {
                response.json(200, "{\"status\":\"not_found\"}");
            } else {
                response.send(404, null, "");
            }
        });

        var code = run(context(""), "credentials");

        var text = TestText.plain(out.toString());
        assertAll(
                            () -> assertEquals(0, code, text + err),
                            () -> assertTrue(text.contains("No credential entry is kept."), text),
                            () -> assertFalse(text.contains(key), text));
    }

    @Test
    @DisplayName("a status answer that is not a credential record fails the list and leaves its row unknown")
    void usageFailsOnAMalformedStatusAnswer() throws Exception {
        var key = Generators.letterStrings(4, 8).next();
        PmOperatorTest.writeLiveRecord(fixture);
        fixture.start((request, response) -> {
            if ("/api/v1/machine/settings".equals(request.target())) {
                response.json(200, """
                                    {"revision":1,"aspects":[],"consents":[],"credentials":[
                                      {"key":"%s","provider":"GitHub","kind":"fine-grained",
                                       "expires_in_days":9,"expired":false}]}
                                    """.formatted(key));
            } else if (("/api/v1/credentials/" + key).equals(request.target())) {
                response.json(200, "[]");
            } else {
                response.send(404, null, "");
            }
        });

        var code = run(context(""), "credentials");

        var text = TestText.plain(err.toString());
        assertAll(
                            () -> assertNotEquals(0, code, text),
                            () -> assertTrue(text.contains("no credential record"), text),
                            () -> assertTrue(out.toString().contains(key), out.toString()));
    }

    @Test
    @DisplayName("a status expiry timestamp shows its remaining days")
    void usageReadsAnExpiryTimestampFromTheStatus() throws Exception {
        var key = Generators.letterStrings(4, 8).next();
        var days = Generators.integers(2, 30).next();
        var expiry = Instant.now().plus(Duration.ofDays(days)).toString();
        PmOperatorTest.writeLiveRecord(fixture);
        fixture.start((request, response) -> {
            if ("/api/v1/machine/settings".equals(request.target())) {
                response.json(200, """
                                    {"revision":1,"aspects":[],"consents":[],"credentials":[
                                      {"key":"%s","provider":"GitHub","kind":"fine-grained",
                                       "expires_in_days":9,"expired":false}]}
                                    """.formatted(key));
            } else if (("/api/v1/credentials/" + key).equals(request.target())) {
                response.json(200, """
                                    {"status":"present","provider":"GitHub","kind":"fine-grained",
                                     "expiry":"%s","store":"keychain"}
                                    """.formatted(expiry));
            } else {
                response.send(404, null, "");
            }
        });

        var code = run(context(""), "credentials");

        var text = TestText.plain(out.toString());
        assertAll(
                            () -> assertEquals(0, code, text + err),
                            () -> assertTrue(text.contains("expires in " + days + " days"), text));
    }

    @Test
    @DisplayName("a credential key is shell-safe in copied commands")
    void shellQuoteKeepsSafeKeysAndQuotesOthers() {
        var safe = Generators.letterStrings(4, 8).next();
        var spaced = safe + " " + Generators.letterStrings(4, 8).next();
        assertAll(
                            () -> assertEquals(safe, CredentialsCommand.shellQuote(safe)),
                            () -> assertEquals("\"" + spaced + "\"", CredentialsCommand.shellQuote(spaced)));
    }

    @ParameterizedTest(name = "{0} in {1}: {2}")
    @CsvSource(delimiter = '|', nullValues = "-", textBlock = """
                        keychain       | en | macOS Keychain
                        keychain       | de | macOS Keychain
                        secret-service | en | Linux Secret Service
                        secret-service | de | Linux Secret Service
                        file           | en | files on this machine
                        file           | de | Dateien auf dieser Maschine
                        -              | en | unknown
                        -              | de | unbekannt
                        """)
    @DisplayName("the store is the one the contract's status names, in the list and in the status")
    void storeIsTheOneTheContractNames(@Nullable String store, String language, String words) throws Exception {
        var key = Generators.letterStrings(4, 8).next();
        serveCredentials(Map.of(key, "{\"status\":\"present\"" + (store == null ? "" : ",\"store\":\"" + store + "\"") + "}"),
                            null);

        var listed = run(context("", language), "credentials");
        var list = TestText.plain(out.toString());
        out.getBuffer().setLength(0);
        var asked = run(context("", language), "credentials", "status", key);
        var status = TestText.plain(out.toString());

        var label = "de".equals(language) ? "Speicher" : "Store";
        assertAll(
                            () -> assertEquals(0, listed, list + err),
                            () -> assertEquals(0, asked, status + err),
                            () -> assertTrue(list.contains("   " + words + "   "), list),
                            () -> assertTrue(status.lines().anyMatch(line -> line.strip().matches(label + " +" + words)), status));
    }

    @Test
    @DisplayName("the status of an expired token names the plan it holds, as the list does")
    void statusNamesThePlanAnExpiredTokenHolds() throws Exception {
        var plan = Generators.letterStrings(4, 8).next();
        var key = Generators.letterStrings(4, 8).next();
        serveCredentials(Map.of(key, "{\"status\":\"present\",\"store\":\"file\"}"), plan);

        var code = run(context(""), "credentials", "status", key);

        var text = TestText.plain(out.toString());
        assertAll(
                            () -> assertEquals(0, code, text + err),
                            () -> assertTrue(text.contains("expired: holds " + plan), text));
    }

    @Test
    @DisplayName("a renewed token holds as its status says, although the last check found it expired")
    void renewedTokenHolds() throws Exception {
        var days = Generators.integers(2, 90).next();
        var expiry = Instant.now().plus(Duration.ofDays(days)).minus(Duration.ofHours(1));

        var text = statusAfterAnExpiry("\"status\":\"present\",\"expiry\":\"" + expiry + "\"");

        assertAll(
                            () -> assertTrue(text.contains(expiryPhrase(days)), text),
                            () -> assertFalse(text.contains("expired"), text));
    }

    @Test
    @DisplayName("a token that passed its check holds, although the row still calls it expired")
    void verifiedTokenHolds() throws Exception {
        var text = statusAfterAnExpiry("\"status\":\"verified\"");

        assertFalse(text.contains("expired"), text);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -3})
    @DisplayName("a token with no day left is expired, also where only the days say so")
    void noDayLeftIsExpired(int days) throws Exception {
        var text = statusAfterAnExpiry("\"status\":\"present\",\"expires_in_days\":" + days);

        assertAll(
                            () -> assertTrue(text.contains("expired: holds "), text),
                            () -> assertFalse(text.contains("expires in"), text));
    }

    /** The status of a token whose row in the settings calls it expired. */
    private String statusAfterAnExpiry(String answer) throws Exception {
        var key = Generators.letterStrings(4, 8).next();
        serveCredentials(Map.of(key, "{\"store\":\"file\"," + answer + "}"), Generators.letterStrings(4, 8).next());

        assertEquals(0, run(context(""), "credentials", "status", key), out + "" + err);

        return TestText.plain(out.toString());
    }

    @Test
    @DisplayName("an entry that cannot be read is unknown in its row, and the list goes on")
    void listGoesOnPastAnUnreadableEntry() throws Exception {
        var name = Generators.letterStrings(4, 8).next().toLowerCase(Locale.ROOT);
        var unreadable = "a" + name;
        serveCredentials(new TreeMap<>(Map.of(unreadable, "[]", "b" + name, "{\"status\":\"present\",\"store\":\"file\"}")), null);

        var code = run(context(""), "credentials");

        var rows = TestText.plain(out.toString()).lines().filter(line -> line.startsWith("  ")).toList();
        assertAll(
                            () -> assertEquals(1, code, out.toString()),
                            () -> assertEquals(2, rows.size(), rows.toString()),
                            () -> assertTrue(rows.getFirst().startsWith("  " + unreadable + "   ")
                                                && rows.getFirst().contains("   unknown   unknown   "), rows.toString()),
                            () -> assertTrue(rows.getLast().contains("files on this machine"), rows.toString()),
                            () -> assertTrue(err.toString().contains("Failed to read " + unreadable), err.toString()));
    }

    /** Serves the settings with one row for each credential, and each credential's own status answer. */
    private void serveCredentials(Map<String, String> answers, @Nullable String heldPlan) throws Exception {
        var held = heldPlan == null ? "\"expired\":false" : "\"expired\":true,\"held_plan\":\"" + heldPlan + "\"";
        var rows = answers.keySet().stream()
                            .map(key -> "{\"key\":\"" + key + "\",\"provider\":\"GitHub\",\"kind\":\"fine-grained\"," + held + "}")
                            .collect(Collectors.joining(","));
        PmOperatorTest.writeLiveRecord(fixture);
        fixture.start((request, response) -> {
            var key = request.target().substring(request.target().lastIndexOf('/') + 1);
            if ("/api/v1/machine/settings".equals(request.target())) {
                response.json(200, "{\"revision\":1,\"aspects\":[],\"consents\":[],\"credentials\":[" + rows + "]}");
            } else if (answers.containsKey(key)) {
                response.json(200, answers.get(key));
            } else {
                response.send(404, null, "");
            }
        });
    }

    private static String expiryPhrase(int days) {
        return days == 1 ? "expires in 1 day" : "expires in " + days + " days";
    }

    @Test
    @DisplayName("a credential whose status is gone is omitted from the list")
    void usageSkipsACredentialThatIsNoLongerPresent() throws Exception {
        var key = Generators.letterStrings(4, 8).next();
        PmOperatorTest.writeLiveRecord(fixture);
        fixture.start((request, response) -> {
            if ("/api/v1/machine/settings".equals(request.target())) {
                response.json(200, """
                                    {"revision":1,"aspects":[],"consents":[],"credentials":[
                                      {"key":"%s","provider":"GitHub","kind":"fine-grained",
                                       "expires_in_days":9,"expired":false}]}
                                    """.formatted(key));
            } else {
                response.send(404, null, "");
            }
        });

        var code = run(context(""), "credentials");

        var text = TestText.plain(out.toString());
        assertAll(
                            () -> assertEquals(0, code, text + err),
                            () -> assertTrue(text.contains("No credential entry is kept."), text),
                            () -> assertFalse(text.contains(key), text));
    }

    @Test
    @DisplayName("an expired credential lists the plan it still holds")
    void usageNamesThePlanAnExpiredCredentialHolds() throws Exception {
        var key = Generators.letterStrings(4, 8).next();
        var plan = Generators.letterStrings(4, 8).next();
        PmOperatorTest.writeLiveRecord(fixture);
        fixture.start((request, response) -> {
            if ("/api/v1/machine/settings".equals(request.target())) {
                response.json(200, """
                                    {"revision":1,"aspects":[],"consents":[],"credentials":[
                                      {"key":"%s","provider":"GitHub","kind":"fine-grained",
                                       "expired":true,"held_plan":"%s"}]}
                                    """.formatted(key, plan));
            } else if (("/api/v1/credentials/" + key).equals(request.target())) {
                response.json(200, """
                                    {"status":"present","provider":"GitHub","kind":"fine-grained",
                                     "expired":true,"held_plan":"%s","store":"keychain"}
                                    """.formatted(plan));
            } else {
                response.send(404, null, "");
            }
        });

        var code = run(context(""), "credentials");

        var text = TestText.plain(out.toString());
        assertAll(
                            () -> assertEquals(0, code, text + err),
                            () -> assertTrue(text.contains("expired: holds " + plan), text),
                            () -> assertEquals("", err.toString()));
    }
}
