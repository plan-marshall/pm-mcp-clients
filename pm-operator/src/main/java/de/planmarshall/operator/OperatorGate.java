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

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.host.HostDetection;
import de.planmarshall.api.host.ProfileDocumentReader;
import de.planmarshall.api.message.MessageCatalogue;

/**
 * Gate for operator acts (PM-SEC-3): verifies that the process is attached to an interactive
 * terminal ({@code System.console() != null && System.console().isTerminal()}) and that no
 * coding-agent environment signal from the Harness Integration Table (the effective machine
 * profile set) is present.
 *
 * <p>The gate guards acts only: the read-only verbs and the console entry run without it, and an
 * act calls {@link #verify()} before it sends anything. The refusal comes from the catalogue and
 * names the marker that was set, so the operator learns what refused the act and where to run it.
 */
public final class OperatorGate {

    /** Exit code of a verb refused by the operator checks. */
    public static final int EXIT_OPERATOR_CHECKS = 4;

    /** The catalogue key of the refusal when a coding-agent marker is set. */
    public static final String AGENT_REFUSED_KEY = "operator.gate.agent.refused";

    /** The catalogue key of the refusal when no interactive terminal is attached. */
    public static final String TERMINAL_REFUSED_KEY = "operator.gate.terminal.refused";

    private static final String AGENT_PARTS_KEY = "operator.gate.agent";
    private static final String TERMINAL_PARTS_KEY = "operator.gate.terminal";

    /** The catalogue parameter naming the marker that was set. */
    public static final String MARKER_PARAM = "marker";

    private static final String CODEX = "codex";

    /** The marker of a coding-agent environment that names no harness. */
    private static final String UNMAPPED_MARKER = "AI_AGENT";

    /** The prefix of every Codex variable: any of them marks the Codex CLI. */
    static final String CODEX_PREFIX = "CODEX_";

    /** The signals the gate knows beside the Harness Integration Table, per client id. */
    private static final Map<String, List<String>> EXTRA_SIGNALS = Map.of(
                        "antigravity", List.of("GEMINI_CLI", "ANTIGRAVITY_AGENT"),
                        "opencode", List.of("OPENCODE_CLIENT", "OPENCODE", "OPENCODE_PID"),
                        "claude", List.of("CLAUDE_CODE", "CLAUDE_PROJECT_ROOT", "CLAUDECODE", "CLAUDE_CODE_SESSION_ID"),
                        CODEX, List.of());

    /** One detected coding-agent environment: the harness it belongs to and the marker that was set. */
    private record Marker(String harness, String variable) {
    }

    private final OperatorContext context;

    /**
     * @param context the operator context
     */
    public OperatorGate(OperatorContext context) {
        this.context = Objects.requireNonNull(context, "context");
    }

    /**
     * Verifies the operator preconditions of an act.
     *
     * @throws OperatorSecurityException if an agent environment is detected or no interactive terminal is attached
     */
    public void verify() throws OperatorSecurityException {
        var marker = detectMarker(context.environment());
        if (marker != null) {
            var params = Map.<String, Object>of(MARKER_PARAM, marker.variable());
            throw new OperatorSecurityException(
                                MessageCatalogue.format(context.clientEnvironment().locale(), AGENT_REFUSED_KEY,
                                                    params),
                                EXIT_OPERATOR_CHECKS, AGENT_PARTS_KEY, params);
        }

        if (!context.isInteractiveTerminal()) {
            throw new OperatorSecurityException(
                                MessageCatalogue.format(context.clientEnvironment().locale(), TERMINAL_REFUSED_KEY,
                                                    Map.of()),
                                EXIT_OPERATOR_CHECKS, TERMINAL_PARTS_KEY, Map.of());
        }
    }

    /**
     * Tells whether an act may run, for a caller that keeps going without it: the console's entry
     * flow offers the web app and a pairing code, which are acts, and a refused act leaves the
     * console a read-only view instead of closing it.
     *
     * @return {@code true} when {@link #verify()} would pass
     */
    public boolean permits() {
        try {
            verify();
            return true;
        } catch (OperatorSecurityException _) {
            return false;
        }
    }

    /**
     * Verifies the gate for a caller whose contract is an {@link java.io.IOException}: the
     * full-screen views and their dialogues send their acts through such a seam, and they show the
     * refusal the way they show any other refusal of the runtime.
     *
     * @throws OperatorRefusedException carrying the catalogue text, when the act is refused
     */
    public void verifyAct() throws OperatorRefusedException {
        try {
            verify();
        } catch (OperatorSecurityException e) {
            throw new OperatorRefusedException(e.getMessage());
        }
    }

    /**
     * Detects a coding-agent harness from the environment variables according to the effective
     * machine profile set and its precedence.
     *
     * @param environment the process environment
     * @return the detected harness id, {@link HostDetection#UNKNOWN} if unmapped, or empty if none
     */
    public static Optional<String> detectHarness(Map<String, String> environment) {
        var harnesses = harnessesFor(environment);
        var marker = detectMarker(environment, harnesses);
        return marker == null ? Optional.empty() : Optional.of(marker.harness());
    }

    /**
     * Names the first coding-agent marker of an environment, in the effective precedence.
     *
     * @param environment the process environment
     * @return the marker, or {@code null} when the environment carries none
     */
    private static @Nullable Marker detectMarker(Map<String, String> environment) {
        return detectMarker(environment, harnessesFor(environment));
    }

    private static @Nullable Marker detectMarker(Map<String, String> environment,
                        List<HostDetection.Harness> harnesses) {
        for (var harness : harnesses) {
            var variable = matchedSignal(harness.client(), environment, harnesses);
            if (variable != null) {
                return new Marker(harness.client(), variable);
            }
        }

        if (HostDetection.agentSignalPresent(environment, harnesses)) {
            return new Marker(HostDetection.UNKNOWN, UNMAPPED_MARKER);
        }

        return null;
    }

    /**
     * @param environment the environment that names the machine root
     * @return the effective profile rows
     */
    static List<HostDetection.Harness> harnessesFor(Map<String, String> environment) {
        return HostDetection.fromProfiles(ProfileDocumentReader.readEffectiveProfiles(environment));
    }

    /**
     * @param harnessId   the client id of the Harness Integration Table
     * @param environment the process environment
     * @param harnesses   the effective profile rows
     * @return the variable of the first matching signal of that harness, or {@code null}
     */
    private static @Nullable String matchedSignal(String harnessId, Map<String, String> environment,
                        List<HostDetection.Harness> harnesses) {
        for (var signal : signalsOf(harnessId, harnesses)) {
            if (signal.matches(environment)) {
                return signal.variable();
            }
        }
        if (CODEX.equals(harnessId)) {
            return environment.keySet().stream().filter(key -> key.startsWith(CODEX_PREFIX)).sorted().findFirst()
                                .orElse(null);
        }
        return null;
    }

    /**
     * @param harnessId the client id of the Harness Integration Table
     * @param harnesses the effective profile rows
     * @return its signals, primary first, then the ones the table does not carry
     */
    static List<HostDetection.Signal> signalsOf(String harnessId, List<HostDetection.Harness> harnesses) {
        var signals = new ArrayList<HostDetection.Signal>();
        HostDetection.harness(harnessId, harnesses).ifPresent(harness -> {
            signals.addAll(harness.primarySignals());
            signals.addAll(harness.secondarySignals());
        });
        for (var variable : EXTRA_SIGNALS.getOrDefault(harnessId, List.of())) {
            signals.add(HostDetection.Signal.present(variable));
        }
        return signals;
    }
}
