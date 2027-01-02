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

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import org.jline.terminal.impl.DumbTerminal;

import de.planmarshall.api.testsupport.RuntimeFixture;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

@DisplayName("runtime upgrade --check asks the consent and names both versions (TE-204)")
class RuntimeUpgradeCheckTest {

    @TempDir
    Path tempDir;

    private RuntimeFixture fixture;
    private StringWriter out;
    private StringWriter err;
    private final AtomicInteger checks = new AtomicInteger();
    private final List<String> settingsWrites = new CopyOnWriteArrayList<>();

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

    private void stubCheck(String consents) throws IOException {
        fixture.start((request, response) -> {
            if ("/api/v1/status".equals(request.target())) {
                response.json(200, "{\"version\":\"0.9.1\"}");
            } else if ("/api/v1/machine/settings".equals(request.target())) {
                if ("PUT".equals(request.method())) {
                    settingsWrites.add(request.bodyText());
                    response.json(200, "{\"applied\":true,\"revision\":2}");
                } else {
                    response.json(200, "{\"revision\":1,\"consents\":" + consents + "}");
                }
            } else if ("/api/v1/operator/runtime/upgrade/check".equals(request.target())) {
                checks.incrementAndGet();
                response.json(200, """
                                    {"version":"0.10.0","available":true,"release_date":"2026-10-11",
                                     "release_notes_url":"/api/v1/system/release-notes?version=0.10.0"}
                                    """);
            } else {
                response.send(404, null, "");
            }
        });
    }

    private int execute(String... args) {
        var context = new OperatorContext(fixture.environment(), tempDir, true);
        return PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), args);
    }

    private int executeWithInput(String input, String... args) throws IOException {
        stubCheck("[]");
        var terminal = new DumbTerminal(new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)),
                            new ByteArrayOutputStream());
        var context = new OperatorContext(fixture.environment(), tempDir, true,
                            ClientEnvironment.capture(fixture.environment()),
                            new OperatorContext.Seams(() -> terminal, null, null));
        return PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), args);
    }

    @Test
    @DisplayName("asks the check_updates consent and prints the newer version, the date, the installed one and the notes hint")
    void asksConsentAndPrintsBothVersions() throws Exception {
        var code = executeWithInput("y\n", "runtime", "upgrade", "--check");

        assertAll(
                            () -> assertEquals(0, code, out.toString() + err.toString()),
                            () -> assertEquals(1, checks.get(), "the check is sent after the consent"),
                            () -> assertTrue(out.toString().contains("Check for a newer version?"), out.toString()),
                            () -> assertTrue(out.toString().contains("0.10.0 available (2026-10-11)"), out.toString()),
                            () -> assertTrue(out.toString().contains("installed 0.9.1"), out.toString()),
                            () -> assertTrue(out.toString().contains("runtime upgrade --notes"), out.toString()));
    }

    @Test
    @DisplayName("--consent check_updates answers the consent for this run without asking")
    void consentOptionAnswersWithoutAsking() throws Exception {
        var code = executeWithInput("", "runtime", "upgrade", "--check", "--consent", "check_updates");

        assertAll(
                            () -> assertEquals(0, code, out.toString() + err.toString()),
                            () -> assertEquals(1, checks.get()),
                            () -> assertTrue(out.toString().contains("0.10.0 available (2026-10-11)"), out.toString()),
                            () -> assertTrue(out.toString().contains("installed 0.9.1"), out.toString()));
    }

    @Test
    @DisplayName("r offers and remembers the consent, persists it and still prints both versions")
    void rememberAnswerProceeds() throws Exception {
        var code = executeWithInput("r\n", "runtime", "upgrade", "--check");

        assertAll(
                            () -> assertEquals(0, code, out.toString() + err.toString()),
                            () -> assertEquals(1, checks.get()),
                            () -> assertTrue(out.toString().contains("0.10.0 available"), out.toString()),
                            () -> assertEquals(1, settingsWrites.size(), settingsWrites.toString()),
                            () -> assertTrue(settingsWrites.getFirst().contains("consent:check_updates"),
                                                settingsWrites.getFirst()),
                            () -> assertTrue(settingsWrites.getFirst().contains("\"revision\":1"),
                                                settingsWrites.getFirst()));
    }

    @Test
    @DisplayName("a response without an availability result is reported as a completed check, never as newest")
    void missingAvailabilityIsNotNewest() throws Exception {
        stubCheck("[]");
        fixture.close();
        fixture = RuntimeFixture.create();
        PmOperatorTest.writeLiveRecord(fixture);
        fixture.start((request, response) -> {
            if ("/api/v1/operator/runtime/upgrade/check".equals(request.target())) {
                response.json(200, "{\"checked\":true}");
            } else if ("/api/v1/status".equals(request.target())) {
                response.json(200, "{\"version\":\"0.9.1\"}");
            } else {
                response.send(404, null, "");
            }
        });
        var code = execute("runtime", "upgrade", "--check", "--consent", "check_updates");

        assertAll(
                            () -> assertEquals(0, code, out.toString() + err.toString()),
                            () -> assertTrue(out.toString().contains("Version check completed"), out.toString()),
                            () -> assertFalse(out.toString().contains("is the newest version"), out.toString()));
    }

    @Test
    @DisplayName("a non-boolean availability string is not read as the newest version")
    void stringAvailabilityIsNotNewest() throws Exception {
        stubCheckWith("""
                            {"version":"0.10.0","available":"false","release_date":"2026-10-11"}
                            """);
        var code = execute("runtime", "upgrade", "--check", "--consent", "check_updates");

        assertAll(
                            () -> assertEquals(0, code, out.toString() + err.toString()),
                            () -> assertTrue(out.toString().contains("Version check completed"), out.toString()),
                            () -> assertFalse(out.toString().contains("is the newest version"), out.toString()));
    }

    @Test
    @DisplayName("release values with control sequences are sanitized before printing")
    void releaseValuesAreSanitized() throws Exception {
        stubCheckWith("""
                            {"version":"0.10.0\\u001b[31m","available":true,
                             "release_date":"2026-10-11\\u001b]0;title\\u0007"}
                            """);
        var code = execute("runtime", "upgrade", "--check", "--consent", "check_updates");
        var raw = out.toString();

        assertAll(
                            () -> assertEquals(0, code, raw + err.toString()),
                            () -> assertFalse(raw.contains("\u001b[31m"), raw),
                            () -> assertFalse(raw.contains("\u001b]"), raw),
                            () -> assertFalse(raw.contains("\u0007"), raw),
                            () -> assertTrue(raw.contains("0.10.0"), raw),
                            () -> assertTrue(raw.contains("2026-10-11"), raw));
    }

    private void stubCheckWith(String checkResponse) throws IOException {
        fixture.close();
        fixture = RuntimeFixture.create();
        PmOperatorTest.writeLiveRecord(fixture);
        fixture.start((request, response) -> {
            if ("/api/v1/operator/runtime/upgrade/check".equals(request.target())) {
                checks.incrementAndGet();
                response.json(200, checkResponse);
            } else if ("/api/v1/status".equals(request.target())) {
                response.json(200, "{\"version\":\"0.9.1\"}");
            } else if ("/api/v1/machine/settings".equals(request.target())) {
                response.json(200, "{\"revision\":1,\"consents\":[]}");
            } else {
                response.send(404, null, "");
            }
        });
    }

    @Test
    @DisplayName("German invalid input lists the displayed remember key m (TE-204)")
    void germanInvalidFeedbackListsRememberKey() throws Exception {
        var code = executeWithLocale("de_DE.UTF-8", "x\nm\n", "runtime", "upgrade", "--check");

        assertAll(
                            () -> assertEquals(0, code, out.toString() + err.toString()),
                            () -> assertEquals(1, checks.get()),
                            () -> assertTrue(out.toString().contains("j, m, n, v, ?"), out.toString()),
                            () -> assertTrue(out.toString().contains("0.10.0 verf\u00fcgbar"), out.toString()));
    }

    private int executeWithLocale(String language, String input, String... args) throws IOException {
        stubCheck("[]");
        var env = new HashMap<>(fixture.environment());
        env.put("LANG", language);
        var terminal = new DumbTerminal(new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)),
                            new ByteArrayOutputStream());
        var context = new OperatorContext(env, tempDir, true, ClientEnvironment.capture(env),
                            new OperatorContext.Seams(() -> terminal, null, null));
        return PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), args);
    }

    @Test
    @DisplayName("a status read failure still reports the completed check with installed unknown")
    void statusFailureKeepsCheckResult() throws Exception {
        fixture.close();
        fixture = RuntimeFixture.create();
        PmOperatorTest.writeLiveRecord(fixture);
        fixture.start((request, response) -> {
            if ("/api/v1/operator/runtime/upgrade/check".equals(request.target())) {
                checks.incrementAndGet();
                response.json(200, """
                                    {"version":"0.10.0","available":true,"release_date":"2026-10-11"}
                                    """);
            } else if ("/api/v1/status".equals(request.target())) {
                response.send(503, null, "unavailable");
            } else if ("/api/v1/machine/settings".equals(request.target())) {
                response.json(200, "{\"revision\":1,\"consents\":[]}");
            } else {
                response.send(404, null, "");
            }
        });
        var code = execute("runtime", "upgrade", "--check", "--consent", "check_updates");
        var text = TestText.plain(out.toString());

        assertAll(
                            () -> assertEquals(0, code, text + err.toString()),
                            () -> assertTrue(text.contains("0.10.0 available (2026-10-11)"), text),
                            () -> assertTrue(text.contains("installed unknown"), text));
    }

    @Test
    @DisplayName("a remembered check_updates consent prints the remembered line and runs the check without a prompt")
    void rememberedConsentSkipsPrompt() throws Exception {
        stubCheck("[{\"kind\":\"check_updates\",\"status\":\"remembered\",\"remember\":true}]");

        var code = execute("runtime", "upgrade", "--check");

        assertAll(
                            () -> assertEquals(0, code, out.toString() + err.toString()),
                            () -> assertEquals(1, checks.get()),
                            () -> assertTrue(out.toString().contains("Consent remembered"), out.toString()),
                            () -> assertTrue(out.toString().contains("0.10.0 available"), out.toString()),
                            () -> assertTrue(settingsWrites.isEmpty(), settingsWrites.toString()));
    }

    @Test
    @DisplayName("empty and unknown consent answers ask again and accept a valid answer")
    void emptyAndUnknownAnswersAskAgain() throws Exception {
        var code = executeWithInput("\nfoo\ny\n", "runtime", "upgrade", "--check");

        assertAll(
                            () -> assertEquals(0, code, out.toString() + err.toString()),
                            () -> assertEquals(1, checks.get()),
                            () -> assertTrue(out.toString().contains("Type y, r or n."), out.toString()),
                            () -> assertTrue(out.toString().contains("0.10.0 available"), out.toString()));
    }

    @Test
    @DisplayName("--no-input without a remembered consent stops and names --consent")
    void noInputWithoutConsentStops() throws Exception {
        var code = executeWithInput("", "runtime", "upgrade", "--check", "--no-input");

        assertAll(
                            () -> assertEquals(StartDialogue.EXIT_MISSING_INPUT, code,
                                                out.toString() + err.toString()),
                            () -> assertEquals(0, checks.get()),
                            () -> assertTrue(out.toString().contains("--consent check_updates"), out.toString()));
    }

    @Test
    @DisplayName("declining the consent sends no check and prints nothing found")
    void decliningSendsNoCheck() throws Exception {
        var code = executeWithInput("n\n", "runtime", "upgrade", "--check");

        assertAll(
                            () -> assertEquals(0, code, out.toString() + err.toString()),
                            () -> assertEquals(0, checks.get()),
                            () -> assertTrue(out.toString().contains("Nothing was done."), out.toString()));
    }

    @Test
    @DisplayName("the consent says who is asked, for what, and that nothing else is sent and no tokens are used (CR2-274)")
    void theConsentSaysWhoIsAskedAndWhatIsSent() throws Exception {
        executeWithInput("n\n", "runtime", "upgrade", "--check");

        var lines = TestText.plain(out.toString()).lines().toList();
        var question = lines.indexOf("Check for a newer version?");
        assertAll(
                            () -> assertTrue(question >= 0, lines.toString()),
                            () -> assertTrue(lines.get(question + 1).startsWith(
                                                "  asks    the organisation's registry, for the newest release of "), lines.toString()),
                            () -> assertEquals("  never   sends anything about this machine beyond the request itself",
                                                lines.get(question + 2)),
                            () -> assertEquals("  tokens  none", lines.get(question + 3)),
                            () -> assertEquals(0, checks.get(), "n sends nothing"));
    }

    @Test
    @DisplayName("the German consent says the same three things (CR2-274)")
    void theGermanConsentSaysTheSame() throws Exception {
        executeWithLocale("de_DE.UTF-8", "n\n", "runtime", "upgrade", "--check");

        var text = TestText.plain(out.toString());
        assertAll(
                            () -> assertTrue(text.contains("  fragt   die Registry der Organisation: neuestes Release für "), text),
                            () -> assertTrue(text.contains("  nie     etwas über diese Maschine außer der Anfrage selbst"), text),
                            () -> assertTrue(text.contains("  Tokens  keine"), text));
    }

    @Test
    @DisplayName("--consent without --check answers nothing and is refused before anything is sent")
    void consentWithoutCheckIsRefused() throws Exception {
        var code = executeWithInput("", "runtime", "upgrade", "--consent", "check_updates");

        assertAll(
                            () -> assertEquals(2, code, out + err.toString()),
                            () -> assertTrue(err.toString().contains("--consent goes with --check only."), err.toString()));
    }

    @Test
    @DisplayName("the command for the release notes is the one a shell takes")
    void theNotesCommandCarriesTheProgram() throws Exception {
        executeWithInput("", "runtime", "upgrade", "--check", "--consent", "check_updates");

        assertTrue(out.toString().contains("Release notes: pm-operator runtime upgrade --notes"), out.toString());
    }
}
