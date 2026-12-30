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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;

import de.planmarshall.api.message.MessageCatalogue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("OperatorGate")
@EnableGeneratorController
class OperatorGateTest {

    private final Path home = Path.of("/tmp/test-home");

    private static String agentRefusal(String locale, String marker) {
        return MessageCatalogue.format(locale, OperatorGate.AGENT_REFUSED_KEY,
                            Map.of(OperatorGate.MARKER_PARAM, marker));
    }

    private static String terminalRefusal(String locale) {
        return MessageCatalogue.format(locale, OperatorGate.TERMINAL_REFUSED_KEY, Map.of());
    }

    @Nested
    @DisplayName("interactive terminal verification")
    class TerminalGate {

        @Test
        @DisplayName("passes when interactive terminal is attached and no agent signals exist")
        void passesInteractiveTerminal() {
            var context = new OperatorContext(Map.of(), home, true);
            var gate = new OperatorGate(context);

            gate.verify();
        }

        @Test
        @DisplayName("refuses with exit code 4 when terminal is non-interactive")
        void refusesNonInteractiveTerminal() {
            var context = new OperatorContext(Map.of(), home, false);
            var gate = new OperatorGate(context);

            var ex = assertThrows(OperatorSecurityException.class, gate::verify);
            assertAll(
                                () -> assertEquals(OperatorGate.EXIT_OPERATOR_CHECKS, ex.exitCode()),
                                () -> assertEquals(terminalRefusal("en"), ex.getMessage()),
                                () -> assertTrue(ex.getMessage().contains("not attached to an interactive terminal")),
                                () -> assertTrue(ex.getMessage().contains("terminal of your own"))
            );
        }
    }

    @Nested
    @DisplayName("coding-agent host detection and refusal (PM-SEC-3)")
    class HostDetectionGate {

        @ParameterizedTest
        @ValueSource(strings = {
                            "CLAUDE_CODE_SESSION_ID", "CLAUDECODE", "CLAUDE_CODE", "CLAUDE_PROJECT_ROOT",
                            "ANTIGRAVITY_AGENT", "GEMINI_CLI",
                            "OPENCODE", "OPENCODE_PID", "OPENCODE_CLIENT",
                            "CODEX_SANDBOX", "CODEX_CI", "CODEX_THREAD_ID", "CODEX_ENV"})
        @DisplayName("detects and refuses the marker of every host")
        void detectsEveryHostMarker(String varName) {
            var env = Map.of(varName, "1");
            var context = new OperatorContext(env, home, true);
            var gate = new OperatorGate(context);

            var ex = assertThrows(OperatorSecurityException.class, gate::verify);
            assertAll(
                                () -> assertEquals(OperatorGate.EXIT_OPERATOR_CHECKS, ex.exitCode()),
                                () -> assertEquals(agentRefusal("en", varName), ex.getMessage())
            );
        }

        @Test
        @DisplayName("detects and refuses unmapped AI agent signal")
        void detectsUnmappedAgent() {
            var env = Map.of("AI_AGENT", "generic");
            var context = new OperatorContext(env, home, true);
            var gate = new OperatorGate(context);

            var ex = assertThrows(OperatorSecurityException.class, gate::verify);
            assertAll(
                                () -> assertEquals(OperatorGate.EXIT_OPERATOR_CHECKS, ex.exitCode()),
                                () -> assertEquals(agentRefusal("en", "AI_AGENT"), ex.getMessage())
            );
        }

        @Test
        @DisplayName("a refused act of a view keeps the gate: exit code 4 and the code operator_checks (CC-085)")
        void verifyActKeepsTheGate() {
            var env = Map.of("CLAUDECODE", "1", "LANG", "en_US.UTF-8");
            var gate = new OperatorGate(new OperatorContext(env, home, true));

            var refusal = assertThrows(OperatorRefusedException.class, gate::verifyAct);

            assertAll(
                                () -> assertEquals(4, refusal.exitCode()),
                                () -> assertEquals("operator_checks", RefusalRenderer.errorCode(refusal)),
                                () -> assertEquals(List.of("\u2717 Operator acts are refused here: this terminal belongs to a"
                                                                        + " coding agent (CLAUDECODE is set). Run pm-operator in a terminal of your own."),
                                                    RefusalRenderer.linesOf("en", refusal)));
        }

        @Test
        @DisplayName("the English refusal names the act, the marker, and the way back")
        void englishRefusalText() {
            var env = Map.of("CLAUDECODE", "1", "LANG", "en_US.UTF-8");
            var gate = new OperatorGate(new OperatorContext(env, home, true));

            var ex = assertThrows(OperatorSecurityException.class, gate::verify);

            assertEquals("Operator acts are refused here: this terminal belongs to a coding agent"
                                + " (CLAUDECODE is set). Run pm-operator in a terminal of your own.",
                                ex.getMessage());
        }

        @Test
        @DisplayName("the German refusal names the act, the marker, and the way back")
        void germanRefusalText() {
            var env = Map.of("CLAUDECODE", "1", "LANG", "de_DE.UTF-8");
            var gate = new OperatorGate(new OperatorContext(env, home, true));

            var ex = assertThrows(OperatorSecurityException.class, gate::verify);

            assertEquals("Hier werden keine Bedienhandlungen angenommen: Dieses Terminal gehört zu einem"
                                + " Coding-Agenten (CLAUDECODE ist gesetzt). Führe pm-operator in einem eigenen"
                                + " Terminal aus.", ex.getMessage());
        }

        @ParameterizedTest(name = "{1} marks {0}")
        @CsvSource({"antigravity,ANTIGRAVITY_AGENT", "opencode,OPENCODE", "claude,CLAUDE_CODE", "codex,CODEX_CI"})
        @DisplayName("attributes the marker of a single host to its harness")
        void detectsTheHarnessOfASingleHost(String harness, String varName) {
            assertEquals(harness, OperatorGate.detectHarness(Map.of(varName, "1")).orElseThrow());
        }

        @Test
        @DisplayName("an environment without a marker names no harness")
        void detectsNoHarness() {
            assertFalse(OperatorGate.detectHarness(Map.of(
                                Generators.letterStrings(6, 12).next(), "1")).isPresent());
        }

        /**
         * Which of two nested hosts is named is no contract: the nearest one is the right answer,
         * and the environment alone cannot tell it (PM-WATCH-CLIENT-4).
         */
        @Test
        @DisplayName("refuses nested hosts and names one of the markers that are set")
        void refusesNestedHosts() {
            var env = Map.of("ANTIGRAVITY_AGENT", "1", "OPENCODE", "1", "CLAUDE_CODE", "1", "CODEX_CI", "1");
            var gate = new OperatorGate(new OperatorContext(env, home, true));

            var ex = assertThrows(OperatorSecurityException.class, gate::verify);

            assertAll(
                                () -> assertEquals(OperatorGate.EXIT_OPERATOR_CHECKS, ex.exitCode()),
                                () -> assertTrue(env.keySet().stream()
                                                                        .anyMatch(marker -> agentRefusal("en", marker).equals(ex.getMessage())),
                                                    ex.getMessage())
            );
        }
    }

    @Nested
    @DisplayName("machine profile set (PM-WATCH-CLIENT-24)")
    class MachineProfileSet {

        @Test
        @DisplayName("a verified machine profile adds a signal; without it the environment is accepted")
        void machineProfileSignal(@TempDir Path temp) throws Exception {
            var profiles = Files.createDirectories(temp.resolve("profiles"));
            Files.writeString(profiles.resolve("fixture.json"), """
                                {"client_id":"fixture","detection":{"precedence":60,
                                 "primary_signals":[{"variable":"FIXTURE_HARNESS_SIGNAL","equals":null}],
                                 "secondary_signals":[]},
                                 "identity":{"version_probe":null,"version_pattern":null}}
                                """);
            var canonical = """
                                {"client_id":"fixture","detection":{"precedence":60,"primary_signals":[{"equals":null,"variable":"FIXTURE_HARNESS_SIGNAL"}],"secondary_signals":[]},"identity":{"version_pattern":null,"version_probe":null}}""";
            var digest = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                                .digest(canonical.getBytes(StandardCharsets.UTF_8)));
            var verification = Files.createDirectories(profiles.resolve("verification"));
            Files.writeString(verification.resolve("fixture.json"),
                                "{\"profile_digest\":\"" + digest + "\"}");

            var refused = new OperatorGate(new OperatorContext(
                                Map.of("PM_MCP_BASE", temp.toString(), "FIXTURE_HARNESS_SIGNAL", "1"), home, true));
            var accepted = new OperatorGate(new OperatorContext(
                                Map.of("FIXTURE_HARNESS_SIGNAL", "1"), home, true));

            var ex = assertThrows(OperatorSecurityException.class, refused::verify);
            assertTrue(ex.getMessage().contains("FIXTURE_HARNESS_SIGNAL"), ex.getMessage());
            accepted.verify();
        }

        @Test
        @DisplayName("a machine profile with a changed digest is ignored")
        void changedDigestIgnored(@TempDir Path temp) throws Exception {
            var profiles = Files.createDirectories(temp.resolve("profiles"));
            Files.writeString(profiles.resolve("fixture.json"), """
                                {"client_id":"fixture","detection":{"precedence":60,
                                 "primary_signals":[{"variable":"FIXTURE_HARNESS_SIGNAL","equals":null}],
                                 "secondary_signals":[]},
                                 "identity":{"version_probe":null,"version_pattern":null}}
                                """);
            var verification = Files.createDirectories(profiles.resolve("verification"));
            Files.writeString(verification.resolve("fixture.json"),
                                "{\"profile_digest\":\"sha256:" + "0".repeat(64) + "\"}");

            var gate = new OperatorGate(new OperatorContext(
                                Map.of("PM_MCP_BASE", temp.toString(), "FIXTURE_HARNESS_SIGNAL", "1"), home, true));

            gate.verify();
        }
    }

    @Nested
    @DisplayName("CLI command execution integration")
    class CommandIntegration {

        @Test
        @DisplayName("web enable is refused when agent environment is present")
        void webEnableRefusedByAgent() {
            var out = new StringWriter();
            var err = new StringWriter();
            var context = new OperatorContext(Map.of("CLAUDE_CODE", "1"), home, true);

            var code = PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), "web", "enable");

            assertAll(
                                () -> assertEquals(OperatorGate.EXIT_OPERATOR_CHECKS, code),
                                () -> assertTrue(TestText.plain(err.toString()).contains("Operator acts are refused here")),
                                () -> assertTrue(TestText.plain(err.toString()).contains("CLAUDE_CODE is set"))
            );
        }

        @Test
        @DisplayName("web disable is refused when terminal is non-interactive")
        void webDisableRefusedByTerminal() {
            var out = new StringWriter();
            var err = new StringWriter();
            var context = new OperatorContext(Map.of(), home, false);

            var code = PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), "web", "disable");

            assertAll(
                                () -> assertEquals(OperatorGate.EXIT_OPERATOR_CHECKS, code),
                                () -> assertTrue(TestText.plain(err.toString()).contains("Operator acts are refused here")),
                                () -> assertTrue(TestText.plain(err.toString())
                                                    .contains("not attached to an interactive terminal"))
            );
        }

        @Test
        @DisplayName("runtime stop is refused when agent environment is present")
        void runtimeStopRefusedByAgent() {
            var out = new StringWriter();
            var err = new StringWriter();
            var context = new OperatorContext(Map.of("OPENCODE", "1"), home, true);

            var code = PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), "runtime", "stop");

            assertAll(
                                () -> assertEquals(OperatorGate.EXIT_OPERATOR_CHECKS, code),
                                () -> assertTrue(TestText.plain(err.toString()).contains("Operator acts are refused here")),
                                () -> assertTrue(TestText.plain(err.toString()).contains("OPENCODE is set"))
            );
        }

        @Test
        @DisplayName("a read-only verb is not an operator act and ignores agent presence")
        void statusPermittedInAgentEnvironment() {
            var out = new StringWriter();
            var err = new StringWriter();
            var context = new OperatorContext(Map.of("CLAUDE_CODE", "1"), home, false);

            var code = PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), "status");

            assertAll(
                                () -> assertEquals(0, code),
                                () -> assertEquals("runtime   not running\nThe runtime is not running. pm-operator runtime start"
                                                    + " starts it.", out.toString().strip())
            );
        }
    }
}
