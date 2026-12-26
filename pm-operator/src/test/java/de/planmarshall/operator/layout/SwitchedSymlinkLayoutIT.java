/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator.layout;

import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.nayuki.qrcodegen.QrCode;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.PosixFilePermissions;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.jline.reader.LineReader;
import org.jline.terminal.Terminal;

import de.planmarshall.api.MachinePaths;
import de.planmarshall.api.layout.InstallationLayout;
import de.planmarshall.api.layout.InstallationLayoutException;
import de.planmarshall.api.testsupport.BinaryUnderTest;
import de.planmarshall.api.testsupport.CliProcess;
import de.planmarshall.api.testsupport.RuntimeFixture;
import de.planmarshall.operator.PmOperator;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;

import com.fasterxml.jackson.core.JsonFactory;

import picocli.CommandLine;

/**
 * The installation layout as {@code pm-operator} sees it, staged as two versioned installation
 * directories below one installation root with the operator's two {@code PATH} links (PM-ARCH-1,
 * PM-ARCH-7): the links resolve to the {@code pm-mcpd} of the linked version, before and after they
 * are switched atomically to the new release.
 *
 * <p>The guard of PM-WATCH-CLI-10 (a sibling looked up through {@code PATH} lets any earlier
 * executable run as the runtime) runs {@code pm-operator runtime start} itself with a lookalike
 * earlier on {@code PATH}. The native image is copied into both versions and started through its
 * {@code PATH} link; the JVM has no binary to resolve the installation from and is told it with
 * {@code PM_MCP_HOME}. A planted launcher that does look its sibling up through {@code PATH} proves
 * that the check sees the lookalike.
 */
@DisplayName("Switched symlink installation layout")
@EnabledOnOs({OS.MAC, OS.LINUX})
class SwitchedSymlinkLayoutIT {

    private static final String OLD = "0.1.0";
    private static final String NEW = "0.2.0";
    private static final List<String> ENTRY_BINARIES = List.of(InstallationLayout.CLIENT_BINARY,
                        InstallationLayout.OPERATOR_BINARY);
    private static final Duration WAIT = Duration.ofSeconds(30);

    private final BinaryUnderTest binary = BinaryUnderTest.locate(InstallationLayout.OPERATOR_BINARY,
                        PmOperator.class, MachinePaths.class, CommandLine.class, JsonFactory.class, Terminal.class,
                        LineReader.class, QrCode.class);

    @TempDir
    Path temporary;

    private RuntimeFixture fixture;
    private Path installRoot;
    private Path userBin;
    private Path poison;
    private Path sentinel;

    @BeforeEach
    void setUp() throws IOException {
        fixture = RuntimeFixture.create();
        var root = temporary.toRealPath();
        installRoot = Files.createDirectories(root.resolve("install"));
        userBin = Files.createDirectories(root.resolve("local/bin"));
        poison = Files.createDirectories(root.resolve("poison"));
        sentinel = root.resolve("sibling-started");
        for (var name : List.of(InstallationLayout.DAEMON_BINARY, InstallationLayout.LAUNCHER_BINARY)) {
            writeScript(poison.resolve(name), recordStart());
        }
        stage(OLD);
        stage(NEW);
        switchLinksTo(OLD);
    }

    @AfterEach
    void tearDown() throws IOException {
        fixture.close();
    }

    @Test
    @DisplayName("resolves the installation of the linked binary")
    void resolvesLinkedInstallation() throws Exception {
        var operator = OperatorLayout.resolve(Map.of(), Optional.of(userBin.resolve(
                            InstallationLayout.OPERATOR_BINARY)));

        assertEquals(installRoot.resolve(OLD), operator.installation().home());
        assertEquals(Optional.of(OLD), operator.version());
        assertEquals(daemonOf(OLD), operator.runtimeExecutable());
        assertTrue(operator.runtimeUpgradable());
    }

    @Test
    @DisplayName("resolves the new installation after the links are switched")
    void resolvesNewInstallationAfterSwitch() throws Exception {
        switchLinksTo(NEW);

        var operator = OperatorLayout.resolve(Map.of(), Optional.of(userBin.resolve(
                            InstallationLayout.OPERATOR_BINARY)));

        assertEquals(installRoot.resolve(NEW), operator.installation().home());
        assertEquals(Optional.of(NEW), operator.version());
        assertEquals(daemonOf(NEW), operator.runtimeExecutable());
    }

    @Test
    @DisplayName("refuses an unversioned installation")
    void unversioned() throws Exception {
        var unversioned = Files.createDirectories(installRoot.resolve("latest").resolve("bin"));
        writeScript(unversioned.resolve(InstallationLayout.OPERATOR_BINARY), recordStart());

        var operator = OperatorLayout.resolve(Map.of(),
                            Optional.of(unversioned.resolve(InstallationLayout.OPERATOR_BINARY)));

        assertFalse(operator.installed());
        assertFalse(operator.runtimeUpgradable());
        assertTrue(operator.upgradabilityRefusal().orElseThrow().contains("not named by a version"));
    }

    @Test
    @DisplayName("refuses an installation root writable by group or others")
    void insecure() throws Exception {
        Files.setPosixFilePermissions(installRoot, PosixFilePermissions.fromString("rwxrwxrwx"));

        assertThrows(InstallationLayoutException.class, () -> OperatorLayout.resolve(Map.of(),
                            Optional.of(installRoot.resolve(OLD).resolve("bin/pm-mcpd"))));
        assertThrows(InstallationLayoutException.class, () -> OperatorLayout.resolve(Map.of(),
                            Optional.of(userBin.resolve(InstallationLayout.OPERATOR_BINARY))));
    }

    @Test
    @DisplayName("pm-operator starts the pm-mcpd of the linked version, never a same-named executable earlier on PATH")
    void ignoresExecutablesEarlierOnPath() throws Exception {
        assertEquals(daemonOf(OLD), startedSibling(operatorOf(OLD), environmentOf(OLD)));

        switchLinksTo(NEW);

        assertEquals(daemonOf(NEW), startedSibling(operatorOf(NEW), environmentOf(NEW)));
    }

    @Test
    @DisplayName("control: a launcher that looks its sibling up through PATH is seen to start the lookalike")
    void seesASiblingStartedThroughPath() throws Exception {
        var planted = installRoot.resolve(OLD).resolve("bin").resolve(InstallationLayout.CLIENT_BINARY);
        writeScript(planted, """
                            #!/bin/sh
                            exec pm-mcpd
                            """);

        assertEquals(poison.resolve(InstallationLayout.DAEMON_BINARY),
                            startedSibling(List.of(planted.toString()), environmentOf(OLD)));
    }

    private Path daemonOf(String version) {
        return installRoot.resolve(version).resolve("bin").resolve(InstallationLayout.DAEMON_BINARY);
    }

    private void stage(String version) throws IOException {
        var bin = Files.createDirectories(installRoot.resolve(version).resolve("bin"));
        for (var name : ENTRY_BINARIES) {
            writeScript(bin.resolve(name), recordStart());
        }
        if (binary.nativeImage()) {
            Files.copy(Path.of(binary.command().getFirst()), bin.resolve(InstallationLayout.OPERATOR_BINARY),
                                StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.COPY_ATTRIBUTES);
        }
        writeScript(bin.resolve(InstallationLayout.DAEMON_BINARY), recordStart());
    }

    private void switchLinksTo(String version) throws IOException {
        for (var name : ENTRY_BINARIES) {
            var next = userBin.resolve(name + ".new");
            Files.deleteIfExists(next);
            Files.createSymbolicLink(next, installRoot.resolve(version).resolve("bin").resolve(name));
            Files.move(next, userBin.resolve(name), StandardCopyOption.ATOMIC_MOVE);
        }
    }

    /**
     * @param version the version the links name, which the JVM is told in its environment
     * @return the command line of {@code pm-operator runtime start}
     */
    private List<String> operatorOf(String version) throws IOException {
        var link = userBin.resolve(InstallationLayout.OPERATOR_BINARY);
        assertEquals(installRoot.resolve(version).resolve("bin").resolve(InstallationLayout.OPERATOR_BINARY),
                            Files.readSymbolicLink(link));
        return binary.nativeImage() ? List.of(link.toString(), "runtime", "start") : binary.with("runtime", "start");
    }

    private Map<String, String> environmentOf(String version) {
        var environment = new HashMap<>(fixture.environment());
        environment.put("PATH", poison + ":/usr/bin:/bin");
        if (!binary.nativeImage()) {
            environment.put(InstallationLayout.ENV_HOME, installRoot.resolve(version).toString());
        }
        return environment;
    }

    /**
     * Runs a command until it started a {@code pm-mcpd} or a {@code pm-exec}.
     *
     * @param command     the command line
     * @param environment the whole environment of the process
     * @return the path the started executable was started by
     */
    private Path startedSibling(List<String> command, Map<String, String> environment) throws IOException {
        Files.deleteIfExists(sentinel);
        try (var process = CliProcess.start(command, environment, fixture.base().getParent())) {
            await("the start of a sibling").atMost(WAIT)
                                .until(() -> Files.exists(sentinel) && Files.readString(sentinel).endsWith("\n"));
            var started = Files.readAllLines(sentinel);
            assertEquals(1, started.size(), started + " stderr: " + process.stderr());
            return Path.of(started.getFirst());
        }
    }

    /** @return a script that records the path it was started by */
    private String recordStart() {
        return """
                            #!/bin/sh
                            printf '%%s\\n' "$0" >> '%s'
                            """.formatted(sentinel);
    }

    private static void writeScript(Path path, String body) throws IOException {
        Files.writeString(path, body);
        Files.setPosixFilePermissions(path, PosixFilePermissions.fromString("rwxr-xr-x"));
    }
}
