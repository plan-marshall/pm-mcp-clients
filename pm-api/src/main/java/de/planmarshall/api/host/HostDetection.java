/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.host;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import lombok.experimental.UtilityClass;
import org.jspecify.annotations.Nullable;

/**
 * The harness-detection table (Harness Integration Specification, Harness Integration Table): per
 * harness its environment signals in detection precedence, its session ID variable, and its version
 * probe. The table holds no harness by name; it is read from the {@code detection} and
 * {@code identity} objects of the shipped profile documents ({@link ProfileDocumentReader}). The
 * operator checks read the effective machine profile set, shipped profiles plus verified machine
 * profiles, through {@link ProfileDocumentReader#readEffectiveProfiles(java.nio.file.Path)} and
 * {@link #fromProfiles(java.util.List)}. Profile overrides never touch it.
 * <p>
 * Most values are <em>provisional</em> until they are verified against a live harness (verification
 * gate 14); each row records whether it carries a provisional value.
 */
@UtilityClass
public class HostDetection {

    /** The detected harness when no signal matched. */
    public static final String UNKNOWN = "unknown";

    /**
     * One environment signal.
     *
     * @param variable      the environment variable
     * @param requiredValue the value it must have, {@code null} if presence suffices
     */
    public record Signal(String variable, @Nullable String requiredValue) {

        /**
         * @param variable      the variable
         * @param requiredValue the required value
         */
        public Signal {
            Objects.requireNonNull(variable, "variable");
        }

        /**
         * @param variable the variable
         * @return a signal matched by the variable's presence
         */
        public static Signal present(String variable) {
            return new Signal(variable, null);
        }

        /**
         * @param environment an environment
         * @return {@code true} if the signal is present in it
         */
        public boolean matches(Map<String, String> environment) {
            var value = environment.get(variable);
            return value != null && (requiredValue == null || requiredValue.equals(value));
        }
    }

    /**
     * One harness of the table.
     *
     * @param client            the client id
     * @param primarySignals    the primary detection signals, any one matches
     * @param secondarySignals  signals consulted only when no primary signal of any harness matched
     * @param sessionIdVariable the variable holding the harness session identifier, {@code null} if none
     * @param versionProbe      the argument vector printing the harness build, empty if none
     * @param versionPattern    the pattern over the probe's output, {@code null} without a probe
     * @param modelSource       where the model identity comes from
     * @param provisional       {@code true} if any value of the row is provisional
     */
    public record Harness(String client, List<Signal> primarySignals, List<Signal> secondarySignals,
                          @Nullable String sessionIdVariable, List<String> versionProbe,
                          @Nullable String versionPattern, String modelSource,
                          boolean provisional) {

        /**
         * Copies the lists.
         *
         * @param client            the client id
         * @param primarySignals    the primary signals
         * @param secondarySignals  the secondary signals
         * @param sessionIdVariable the session ID variable
         * @param versionProbe      the version probe
         * @param versionPattern    the version pattern
         * @param modelSource       the model source
         * @param provisional       whether a value is provisional
         */
        public Harness(String client, List<Signal> primarySignals, List<Signal> secondarySignals,
                       @Nullable String sessionIdVariable, @Nullable List<String> versionProbe,
                       @Nullable String versionPattern, String modelSource,
                       boolean provisional) {
            this.client = Objects.requireNonNull(client, "client");
            this.primarySignals = List.copyOf(primarySignals);
            this.secondarySignals = List.copyOf(secondarySignals);
            this.sessionIdVariable = sessionIdVariable;
            this.versionProbe = versionProbe == null ? List.of() : List.copyOf(versionProbe);
            this.versionPattern = versionPattern;
            this.modelSource = modelSource;
            this.provisional = provisional;
        }

        /**
         * @param environment an environment
         * @return the harness session identifier, if the harness provides one
         */
        public Optional<String> sessionId(Map<String, String> environment) {
            return sessionIdVariable == null ? Optional.empty()
                    : Optional.ofNullable(environment.get(sessionIdVariable)).filter(id -> !id.isBlank());
        }
    }

    /**
     * The harnesses in detection precedence, read from the shipped profile documents.
     */
    public static final List<Harness> HARNESSES = Collections.unmodifiableList(loadHarnesses());

    /**
     * Secondary agent signals not yet mapped to a harness (provisional; the mapping is a harness
     * fact still to verify). They mark a coding-agent environment but name no client.
     */
    public static final List<Signal> UNMAPPED_AGENT_SIGNALS = List.of(Signal.present("AI_AGENT"));

    /**
     * Converts profile documents (the effective machine profile set) to table rows.
     *
     * @param profiles the profiles in detection precedence
     * @return the table rows
     */
    public static List<Harness> fromProfiles(List<ProfileDocumentReader.Profile> profiles) {
        return profiles.stream().map(HostDetection::toHarness).toList();
    }

    /**
     * Detects the harness from an environment: primary signals in the fixed precedence, then the
     * secondary signals; the first match wins.
     *
     * @param environment the environment
     * @return the detected client id, or {@link #UNKNOWN}
     */
    public static String detect(Map<String, String> environment) {
        return detect(environment, HARNESSES);
    }

    /**
     * Detects the harness from an environment against a given harness table.
     *
     * @param environment the environment
     * @param harnesses   the harnesses in precedence order
     * @return the detected client id, or {@link #UNKNOWN}
     */
    public static String detect(Map<String, String> environment, List<Harness> harnesses) {
        for (var harness : harnesses) {
            if (harness.primarySignals().stream().anyMatch(signal -> signal.matches(environment))) {
                return harness.client();
            }
        }
        for (var harness : harnesses) {
            if (harness.secondarySignals().stream().anyMatch(signal -> signal.matches(environment))) {
                return harness.client();
            }
        }
        return UNKNOWN;
    }

    /**
     * @param environment the environment
     * @return {@code true} if any coding-agent signal, mapped or not, is present
     */
    public static boolean agentSignalPresent(Map<String, String> environment) {
        return agentSignalPresent(environment, HARNESSES);
    }

    /**
     * @param environment the environment
     * @param harnesses   the harnesses in precedence order
     * @return {@code true} if any coding-agent signal, mapped or not, is present
     */
    public static boolean agentSignalPresent(Map<String, String> environment, List<Harness> harnesses) {
        return !UNKNOWN.equals(detect(environment, harnesses))
                || UNMAPPED_AGENT_SIGNALS.stream().anyMatch(signal -> signal.matches(environment));
    }

    /**
     * @param client a client id
     * @return its table row; empty for unknown ids
     */
    public static Optional<Harness> harness(String client) {
        return harness(client, HARNESSES);
    }

    /**
     * @param client   a client id
     * @param harnesses the harness table
     * @return its row; empty for unknown ids
     */
    public static Optional<Harness> harness(String client, List<Harness> harnesses) {
        return harnesses.stream().filter(harness -> harness.client().equals(client)).findFirst();
    }

    /** @return every shipped harness client id in detection precedence */
    public static List<String> clientIds() {
        return clientIds(HARNESSES);
    }

    /**
     * @param harnesses the harness table
     * @return every client id of the table in detection precedence
     */
    public static List<String> clientIds(List<Harness> harnesses) {
        return harnesses.stream().map(Harness::client).toList();
    }

    private static List<Harness> loadHarnesses() {
        return fromProfiles(ProfileDocumentReader.readShippedProfiles());
    }

    private static Harness toHarness(ProfileDocumentReader.Profile profile) {
        var identity = profile.identity();
        return new Harness(profile.clientId(), profile.detection().primarySignals(),
                profile.detection().secondarySignals(), identity.sessionIdVariable(), identity.versionProbe(),
                identity.versionPattern(), identity.modelSource(), identity.provisional());
    }
}
