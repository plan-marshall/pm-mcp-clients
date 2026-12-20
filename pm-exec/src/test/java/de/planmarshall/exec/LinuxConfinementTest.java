/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.exec;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;

@DisplayName("LinuxConfinement: no-new-privileges and the Landlock ruleset")
@EnableGeneratorController
class LinuxConfinementTest {

    @TempDir
    Path temp;

    private Path root;
    private Path base;
    private Path project;
    private Path cacheFile;
    private Path jobDir;
    private Path bus;
    private Path userDir;
    private Path runtimeDir;
    private Path systemd;

    @BeforeEach
    void tree() throws IOException {
        root = temp.toRealPath();
        Files.createDirectories(root.resolve("usr"));
        var user = Generators.letterStrings(3, 8).next();
        userDir = Files.createDirectories(root.resolve("home/" + user));
        project = Files.createDirectories(userDir.resolve(Generators.letterStrings(4, 10).next()));
        cacheFile = Files.writeString(userDir.resolve(".netrc-like"), "x");
        base = Files.createDirectories(userDir.resolve(".plan-marshall-mcp"));
        jobDir = Files.createDirectories(base.resolve("run/jobs/l1"));
        runtimeDir = Files.createDirectories(root.resolve("run/user/" + Generators.letterStrings(3, 8).next()));
        bus = Files.writeString(runtimeDir.resolve("bus"), "socket");
        systemd = Files.createDirectories(runtimeDir.resolve("systemd"));
    }

    private Command.Launch launch(List<Path> denied, List<Path> writes) {
        return launch(denied, writes, List.of(jobDir));
    }

    private Command.Launch launch(List<Path> denied, List<Path> writes, List<Path> reads) {
        return new Command.Launch(writes, reads, denied, List.of("/usr/bin/true"));
    }

    @Test
    @DisplayName("ABI 3: write set with all rights, read set read-only, files restricted to file rights")
    void confined() throws Exception {
        var kernel = new FakeKernel(3);
        var confinement = new LinuxConfinement(kernel, root).apply(launch(List.of(base), List.of(project, cacheFile)));

        assertEquals(new Confinement("confined", 3, true), confinement);
        assertEquals(List.of("prctl", "abi", "create:7fff", "restrict:100"), kernel.calls);
        assertEquals(0x7fffL, kernel.accessOf(project));
        assertEquals(0x4007L, kernel.accessOf(cacheFile));
        assertEquals(0xdL, kernel.accessOf(root.resolve("usr")));
        assertEquals(0xdL, kernel.accessOf(jobDir));
        assertEquals(-1L, kernel.accessOf(base));
        assertEquals(-1L, kernel.accessOf(root.resolve("home")));
        assertEquals(-1L, kernel.accessOf(userDir));
        assertTrue(kernel.closed.contains(100));
        assertEquals(kernel.rules.size() + 1, kernel.closed.size());
    }

    @Test
    @DisplayName("a read-only path overlapping a write path is refused")
    void readOnlyOverlapRefused() throws Exception {
        var protectedDir = Files.createDirectories(project.resolve("protected"));
        var launch = new Command.Launch(List.of(project), List.of(), List.of(protectedDir), List.of(base),
                            false, List.of("/usr/bin/true"));

        var e = assertThrows(UsageException.class, () -> new LinuxConfinement(new FakeKernel(3), root).apply(launch));
        assertTrue(e.getMessage().contains("read-only"));
    }

    @Test
    @DisplayName("a listed read set grants only the listed read paths and needs no --deny-read")
    void listedReadSet() throws Exception {
        var kernel = new FakeKernel(3);
        var launch = new Command.Launch(List.of(project), List.of(jobDir), List.of(), true, List.of("/usr/bin/true"));

        var confinement = new LinuxConfinement(kernel, root).apply(launch);

        assertEquals(new Confinement("confined", 3, true), confinement);
        assertEquals(0x7fffL, kernel.accessOf(project));
        assertEquals(0xdL, kernel.accessOf(jobDir));
        assertEquals(-1L, kernel.accessOf(root.resolve("usr")));
    }

    @Test
    @DisplayName("several denied paths: each hole gets no rule, the siblings of the way stay readable")
    void severalDeniedPaths() throws Exception {
        var kernel = new FakeKernel(3);

        new LinuxConfinement(kernel, root).apply(launch(List.of(base, bus), List.of(project)));

        assertEquals(-1L, kernel.accessOf(base));
        assertEquals(-1L, kernel.accessOf(bus));
        assertEquals(-1L, kernel.accessOf(userDir));
        assertEquals(-1L, kernel.accessOf(runtimeDir));
        assertEquals(0xdL, kernel.accessOf(systemd));
        assertEquals(0xdL, kernel.accessOf(root.resolve("usr")));
    }

    @Test
    @DisplayName("withholds an explicit read or write that would reopen a denied path, keeps the base")
    void withholdsExplicitReopening() throws Exception {
        var kernel = new FakeKernel(3);

        new LinuxConfinement(kernel, root).apply(launch(List.of(base, bus), List.of(bus), List.of(bus, jobDir)));

        assertEquals(-1L, kernel.accessOf(bus));
        assertEquals(0xdL, kernel.accessOf(jobDir));
    }

    @Test
    @DisplayName("skips a rule whose path cannot be opened")
    void skipsUnopenable() throws Exception {
        var kernel = new FakeKernel(2);
        kernel.unopenable.add(project);

        new LinuxConfinement(kernel, root).apply(launch(List.of(base), List.of(project)));

        assertEquals(-1L, kernel.accessOf(project));
        assertEquals(0xdL, kernel.accessOf(root.resolve("usr")));
    }

    @ParameterizedTest(name = "ABI {0} -> {1}")
    @CsvSource({"0, unavailable", "1, unavailable", "2, partial(abi=2)", "3, confined", "4, confined",
            "5, confined", "6, confined"})
    @DisplayName("the ABI floor classifies ABI 0 to 6 by the specification")
    void abiFloor(int abi, String state) {
        assertEquals(state, Confinement.forAbi(abi, true).state());
    }

    @ParameterizedTest(name = "ABI {0} -> {1}")
    @CsvSource({"1, unavailable", "0, unavailable"})
    @DisplayName("applies no ruleset below ABI 2")
    void noRuleset(int abi, String state) throws Exception {
        var kernel = new FakeKernel(abi);

        var confinement = new LinuxConfinement(kernel, root).apply(launch(List.of(base), List.of(project)));

        assertEquals(state, confinement.state());
        assertFalse(confinement.appliesRuleset());
        assertEquals("null", confinement.abiJson());
        assertEquals(List.of("prctl", "abi"), kernel.calls);
    }

    @Test
    @DisplayName("ABI 2 applies the ruleset and records partial(abi=2) with landlock_abi 2")
    void abi2AppliesRuleset() throws Exception {
        var kernel = new FakeKernel(2);

        var confinement = new LinuxConfinement(kernel, root).apply(launch(List.of(base), List.of(project)));

        assertEquals(new Confinement("partial(abi=2)", 2, true), confinement);
        assertFalse(confinement.isConfined());
        assertTrue(confinement.appliesRuleset());
        assertEquals("2", confinement.abiJson());
        assertEquals(List.of("prctl", "abi", "create:3fff", "restrict:100"), kernel.calls);
    }

    @Test
    @DisplayName("refuses a launch without --deny-read before any native call")
    void requiresDeniedBase() {
        var kernel = new FakeKernel(3);
        var confinement = new LinuxConfinement(kernel, root);

        assertThrows(UsageException.class, () -> confinement.apply(launch(List.of(), List.of())));
        assertTrue(kernel.calls.isEmpty());
    }

    @Test
    @DisplayName("aborts when no-new-privileges is refused")
    void noNewPrivsRefused() {
        var kernel = new FakeKernel(3);
        kernel.refuseNoNewPrivs = true;
        var confinement = new LinuxConfinement(kernel, root);

        assertThrows(NativeCallException.class, () -> confinement.apply(launch(List.of(base), List.of())));
    }

    @Test
    @DisplayName("aborts on a refused rule and still closes the ruleset")
    void ruleRefused() {
        var kernel = new FakeKernel(3);
        kernel.refuseRule = true;
        var confinement = new LinuxConfinement(kernel, root);

        var e = assertThrows(NativeCallException.class,
                () -> confinement.apply(launch(List.of(base), List.of(project))));
        assertEquals("landlock_add_rule", e.stage());
        assertEquals(22, e.errno());
        assertTrue(kernel.closed.contains(100));
        assertFalse(kernel.calls.contains("restrict:100"));
    }
}
