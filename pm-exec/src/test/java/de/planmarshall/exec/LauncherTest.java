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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;

@DisplayName("Launcher: probe and launch")
@EnableGeneratorController
class LauncherTest {

    private final ByteArrayOutputStream out = new ByteArrayOutputStream();
    private final ByteArrayOutputStream err = new ByteArrayOutputStream();

    @TempDir
    Path temp;

    private Launcher launcher(Os os, FakeKernel kernel) throws IOException {
        return new Launcher(os, kernel, temp.toRealPath(), new PrintStream(out, true, StandardCharsets.UTF_8),
                new PrintStream(err, true, StandardCharsets.UTF_8));
    }

    private String out() {
        return out.toString(StandardCharsets.UTF_8).strip();
    }

    private String err() {
        return err.toString(StandardCharsets.UTF_8).strip();
    }

    @Nested
    @DisplayName("--probe")
    class Probe {

        @Test
        @DisplayName("macOS: no Landlock, no no-new-privileges, no native call")
        void macos() throws Exception {
            var kernel = new FakeKernel(5);

            int exit = launcher(Os.MACOS, kernel).run(List.of("--probe"));

            assertEquals(0, exit);
            assertEquals("{\"os\":\"macos\",\"landlock_abi\":0,\"no_new_privs\":false,\"confinement\":\"unavailable\"}",
                    out());
            assertTrue(kernel.calls.isEmpty());
        }

        @Test
        @DisplayName("Linux with ABI 4")
        void linux() throws Exception {
            int exit = launcher(Os.LINUX, new FakeKernel(4)).run(List.of("--probe"));

            assertEquals(0, exit);
            assertEquals("{\"os\":\"linux\",\"landlock_abi\":4,\"no_new_privs\":true,\"confinement\":\"confined\"}",
                    out());
        }

        @Test
        @DisplayName("Linux refusing no-new-privileges, ABI 1 is unavailable")
        void linuxAbi1Unavailable() throws Exception {
            var kernel = new FakeKernel(1);
            kernel.refuseNoNewPrivs = true;

            launcher(Os.LINUX, kernel).run(List.of("--probe"));

            assertEquals(
                    "{\"os\":\"linux\",\"landlock_abi\":1,\"no_new_privs\":false,\"confinement\":\"unavailable\"}",
                    out());
        }

        @Test
        @DisplayName("Linux ABI 2 is partial(abi=2)")
        void linuxAbi2Partial() throws Exception {
            launcher(Os.LINUX, new FakeKernel(2)).run(List.of("--probe"));

            assertEquals(
                    "{\"os\":\"linux\",\"landlock_abi\":2,\"no_new_privs\":true,\"confinement\":\"partial(abi=2)\"}",
                    out());
        }
    }

    @Nested
    @DisplayName("--self-check")
    class SelfCheck {

        @Test
        @DisplayName("macOS reports the checks not applicable")
        void macos() throws Exception {
            var kernel = new FakeKernel(0);

            int exit = launcher(Os.MACOS, kernel).run(List.of("--self-check"));

            assertEquals(0, exit);
            assertEquals(
                    "{\"pm_exec\":\"self_check\",\"checks\":{\"filesystem\":\"not_applicable\","
                            + "\"egress\":\"not_applicable\",\"resolver\":\"not_applicable\","
                            + "\"seccomp\":\"not_applicable\",\"signal\":\"not_applicable\"}}",
                    out());
            assertTrue(kernel.calls.isEmpty());
        }

        @Test
        @DisplayName("Linux without a fixture write set reports filesystem not applicable")
        void linuxWithoutFixture() throws Exception {
            int exit = launcher(Os.LINUX, new FakeKernel(3)).run(List.of("--self-check"));

            assertEquals(0, exit, err());
            assertEquals(
                    "{\"pm_exec\":\"self_check\",\"checks\":{\"filesystem\":\"not_applicable\","
                            + "\"egress\":\"not_applicable\",\"resolver\":\"not_applicable\","
                            + "\"seccomp\":\"not_applicable\",\"signal\":\"not_applicable\"}}",
                    out());
        }

        @Test
        @DisplayName("Linux enforces the filesystem refusal and its positive control")
        void linux() throws Exception {
            var kernel = new FakeKernel(3);
            var write = Files.createDirectories(temp.resolve("allowed"));

            int exit = launcher(Os.LINUX, kernel).run(List.of("--self-check", "--write", write.toString()));

            assertEquals(0, exit, err());
            assertEquals(
                    "{\"pm_exec\":\"self_check\",\"checks\":{\"filesystem\":\"enforced\","
                            + "\"egress\":\"not_applicable\",\"resolver\":\"not_applicable\","
                            + "\"seccomp\":\"not_applicable\",\"signal\":\"not_applicable\"}}",
                    out());
        }

        @Test
        @DisplayName("a kernel that lets the forbidden act through reports filesystem not_refusing")
        void forbiddenActLetThrough() throws Exception {
            var kernel = new FakeKernel(3);
            kernel.letForbiddenThrough = true;
            var write = Files.createDirectories(temp.resolve("allowed"));

            int exit = launcher(Os.LINUX, kernel).run(List.of("--self-check", "--write", write.toString()));

            assertEquals(0, exit);
            assertEquals(
                    "{\"pm_exec\":\"self_check\",\"checks\":{\"filesystem\":\"not_refusing\","
                            + "\"egress\":\"not_applicable\",\"resolver\":\"not_applicable\","
                            + "\"seccomp\":\"not_applicable\",\"signal\":\"not_applicable\"}}",
                    out());
        }

        @Test
        @DisplayName("a kernel that lets the forbidden outside read through reports filesystem not_refusing")
        void forbiddenReadLetThrough() throws Exception {
            var kernel = new FakeKernel(3);
            kernel.letForbiddenReadThrough = true;
            var write = Files.createDirectories(temp.resolve("allowed"));

            int exit = launcher(Os.LINUX, kernel).run(List.of("--self-check", "--write", write.toString()));

            assertEquals(0, exit);
            assertTrue(out().contains("\"filesystem\":\"not_refusing\""), out());
        }

        @Test
        @DisplayName("an outside path that cannot be written reports filesystem control_failed")
        void outsideNotWritable() throws Exception {
            var kernel = new FakeKernel(3);
            kernel.outsideUnwritable = true;
            var write = Files.createDirectories(temp.resolve("allowed"));

            int exit = launcher(Os.LINUX, kernel).run(List.of("--self-check", "--write", write.toString()));

            assertEquals(0, exit);
            assertEquals(
                    "{\"pm_exec\":\"self_check\",\"checks\":{\"filesystem\":\"control_failed\","
                            + "\"egress\":\"not_applicable\",\"resolver\":\"not_applicable\","
                            + "\"seccomp\":\"not_applicable\",\"signal\":\"not_applicable\"}}",
                    out());
        }

        @Test
        @DisplayName("a failing inside read positive control reports control_failed")
        void insideReadControlFails() throws Exception {
            var kernel = new FakeKernel(3);
            kernel.refuseReadsAfterConfinement = true;
            var write = Files.createDirectories(temp.resolve("allowed"));

            int exit = launcher(Os.LINUX, kernel).run(List.of("--self-check", "--write", write.toString()));

            assertEquals(0, exit);
            assertTrue(out().contains("\"filesystem\":\"control_failed\""), out());
        }

        @Test
        @DisplayName("a failing positive control reports filesystem control_failed")
        void positiveControlFailed() throws Exception {
            var kernel = new FakeKernel(3) {
                @Override
                public boolean attemptWrite(Path path) {
                    return false;
                }
            };
            var write = Files.createDirectories(temp.resolve("allowed"));

            int exit = launcher(Os.LINUX, kernel).run(List.of("--self-check", "--write", write.toString()));

            assertEquals(0, exit);
            assertTrue(out().contains("\"filesystem\":\"control_failed\""), out());
        }

        @Test
        @DisplayName("Linux accepts the fixture confinement options of the runtime")
        void linuxFixtureOptions() throws Exception {
            var kernel = new FakeKernel(3);
            var write = Files.createDirectories(temp.resolve("fixture-write"));
            var read = Files.createDirectories(temp.resolve("fixture-read"));
            var denied = Files.createDirectories(temp.resolve("fixture-denied"));

            int exit = launcher(Os.LINUX, kernel).run(List.of("--self-check", "--write", write.toString(),
                    "--read", read.toString(), "--deny-read", denied.toString(), "--listed-read"));

            assertEquals(0, exit, err());
            assertTrue(out().contains("\"filesystem\":\"enforced\""), out());
            assertTrue(kernel.rules.stream().anyMatch(rule -> rule.path().equals(write)), kernel.rules.toString());
            assertTrue(kernel.rules.stream().anyMatch(rule -> rule.path().equals(read)), kernel.rules.toString());
        }
    }

    @Nested
    @DisplayName("launch")
    class Launch {

        @Test
        @DisplayName("macOS: process group, report line, execve with the argument vector")
        void macos() throws Exception {
            var kernel = new FakeKernel(0);
            var argument = Generators.letterStrings(1, 5).next() + " " + Generators.letterStrings(1, 5).next();

            int exit = launcher(Os.MACOS, kernel).run(List.of("--", "/bin/echo", argument));

            assertEquals(Launcher.EXIT_EXEC, exit);
            assertEquals(List.of("setpgid", "execve"), kernel.calls);
            assertEquals(List.of("/bin/echo", argument), kernel.executed);
            var lines = err().lines().toList();
            assertEquals(2, lines.size());
            assertTrue(lines.getFirst().startsWith("{\"pm_exec\":\"launched\",\"pid\":" + ProcessHandle.current().pid()
                    + ",\"process_started_at\":\""), lines.getFirst());
            assertTrue(lines.getFirst().endsWith(
                    ",\"confinement\":\"unavailable\",\"landlock_abi\":null,\"no_new_privs\":false,"
                            + "\"seccomp\":\"unavailable\",\"egress\":\"unenforced\","
                            + "\"git_metadata\":\"unenforced\"}"), lines.getFirst());
            assertEquals("{\"pm_exec\":\"error\",\"stage\":\"execve\",\"errno\":2,"
                    + "\"message\":\"cannot execute /bin/echo\"}", lines.get(1));
        }

        @Test
        @DisplayName("Linux: confinement before the process group, reported with its ABI")
        void linux() throws Exception {
            var base = Files.createDirectories(temp.toRealPath().resolve(Generators.letterStrings(4, 10).next()));
            var kernel = new FakeKernel(3);

            launcher(Os.LINUX, kernel).run(List.of("--deny-read", base.toString(), "--", "/bin/true"));

            assertEquals(List.of("prctl", "abi", "create:7fff", "restrict:100", "setpgid", "execve"), kernel.calls);
            assertTrue(err().lines().findFirst().orElseThrow().endsWith(
                    ",\"confinement\":\"confined\",\"landlock_abi\":3,\"no_new_privs\":true,"
                            + "\"seccomp\":\"unavailable\",\"egress\":\"unenforced\","
                            + "\"git_metadata\":\"unenforced\"}"));
        }

        @Test
        @DisplayName("Linux ABI 2: the report says partial(abi=2) and still applies the ruleset")
        void linuxAbi2Partial() throws Exception {
            var base = Files.createDirectories(temp.toRealPath().resolve(Generators.letterStrings(4, 10).next()));
            var kernel = new FakeKernel(2);

            launcher(Os.LINUX, kernel).run(List.of("--deny-read", base.toString(), "--", "/bin/true"));

            assertTrue(kernel.calls.contains("restrict:100"), kernel.calls.toString());
            assertTrue(err().lines().findFirst().orElseThrow().endsWith(
                    ",\"confinement\":\"partial(abi=2)\",\"landlock_abi\":2,\"no_new_privs\":true,"
                            + "\"seccomp\":\"unavailable\",\"egress\":\"unenforced\","
                            + "\"git_metadata\":\"unenforced\"}"));
        }

        @Test
        @DisplayName("Linux: every --deny-read path is carved out, the siblings of the way stay readable")
        void linuxSeveralDeniedPaths() throws Exception {
            var root = temp.toRealPath();
            var user = Generators.letterStrings(3, 8).next();
            var base = Files.createDirectories(root.resolve("home/" + user + "/.plan-marshall-mcp"));
            var sibling = Files.createDirectories(
                    root.resolve("home/" + user + "/" + Generators.letterStrings(4, 10).next()));
            var runtimeDir = root.resolve("run/user/" + Generators.letterStrings(3, 8).next());
            var bus = Files.writeString(
                    Files.createDirectories(runtimeDir).resolve("bus"), "socket");
            var systemd = Files.createDirectories(runtimeDir.resolve("systemd"));
            var kernel = new FakeKernel(3);

            launcher(Os.LINUX, kernel).run(List.of(
                    "--deny-read", base.toString(), "--deny-read", bus.toString(), "--", "/bin/true"));

            assertEquals(-1L, kernel.accessOf(base));
            assertEquals(-1L, kernel.accessOf(bus));
            assertEquals(-1L, kernel.accessOf(root.resolve("home/" + user)));
            assertEquals(-1L, kernel.accessOf(runtimeDir));
            assertEquals(0xdL, kernel.accessOf(sibling));
            assertEquals(0xdL, kernel.accessOf(systemd));
            assertTrue(err().lines().findFirst().orElseThrow().endsWith(
                    ",\"confinement\":\"confined\",\"landlock_abi\":3,\"no_new_privs\":true,"
                            + "\"seccomp\":\"unavailable\",\"egress\":\"unenforced\","
                            + "\"git_metadata\":\"unenforced\"}"));
        }

        @Test
        @DisplayName("usage error: exit 64, nothing executed")
        void usage() throws Exception {
            var kernel = new FakeKernel(3);

            int exit = launcher(Os.MACOS, kernel).run(List.of("--", "bin/echo"));

            assertEquals(Launcher.EXIT_USAGE, exit);
            assertTrue(kernel.calls.isEmpty());
            assertTrue(err().startsWith("{\"pm_exec\":\"error\",\"stage\":\"usage\",\"errno\":0,"));
        }

        @Test
        @DisplayName("refused process group: exit 126, nothing executed")
        void processGroupRefused() throws Exception {
            var kernel = new FakeKernel(0);
            kernel.refuseProcessGroup = true;

            int exit = launcher(Os.MACOS, kernel).run(List.of("--", "/bin/true"));

            assertEquals(Launcher.EXIT_SETUP, exit);
            assertEquals(List.of("setpgid"), kernel.calls);
            assertEquals("{\"pm_exec\":\"error\",\"stage\":\"setpgid\",\"errno\":1,\"message\":\"refused\"}", err());
        }
    }

    @Test
    @DisplayName("Json.quote escapes quotes, backslashes and control characters")
    void quote() {
        assertEquals("\"a\\\"b\\\\c\\n\\r\\t\\u0001\"", Json.quote("a\"b\\c\n\r\t\u0001"));
    }

    @Test
    @DisplayName("Os.of maps os.name")
    void os() {
        assertEquals(Os.LINUX, Os.of("Linux"));
        assertEquals(Os.MACOS, Os.of("Mac OS X"));
    }
}
