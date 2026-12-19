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

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Runs one {@code pm-exec} invocation: the probe, the self-check, or a launch that ends in
 * {@code execve}.
 *
 * @param os     the operating system
 * @param kernel the native calls
 * @param root   the filesystem root of the read set enumeration
 * @param out    {@code stdout}, for the probe
 * @param err    {@code stderr}, for the launch report and errors
 */
record Launcher(Os os, Kernel kernel, Path root, PrintStream out, PrintStream err) {

    /** Exit code for an argument vector outside the protocol ({@code EX_USAGE}). */
    static final int EXIT_USAGE = 64;
    /** Exit code when confinement or the process group could not be applied. */
    static final int EXIT_SETUP = 126;
    /** Exit code when {@code execve} failed. */
    static final int EXIT_EXEC = 127;

    /**
     * Runs the invocation. Returns only if no {@code execve} replaced the process.
     *
     * @param args the arguments without the binary name
     * @return the exit code
     */
    int run(List<String> args) {
        try {
            return switch (Command.parse(args)) {
                case Command.Probe _ -> probe();
                case Command.SelfCheck _ -> selfCheck();
                case Command.Launch launch -> launch(launch);
            };
        } catch (UsageException e) {
            return error("usage", 0, e.getMessage(), EXIT_USAGE);
        } catch (NativeCallException e) {
            return error(e.stage(), e.errno(), e.getMessage(), EXIT_SETUP);
        }
    }

    private int probe() {
        int abi = 0;
        boolean noNewPrivs = false;
        if (os == Os.LINUX) {
            try {
                kernel.setNoNewPrivs();
                noNewPrivs = true;
            } catch (NativeCallException _) {
                // reported as no_new_privs: false
            }
            abi = kernel.landlockAbi();
        }
        var confinement = Confinement.forAbi(abi, noNewPrivs);
        out.println("{\"os\":" + Json.quote(os.jsonName()) + ",\"landlock_abi\":" + abi + ",\"no_new_privs\":"
                + confinement.noNewPrivs() + ",\"confinement\":" + Json.quote(confinement.state()) + "}");
        out.flush();
        return 0;
    }

    private int selfCheck() {
        try {
            int abi = 0;
            boolean noNewPrivs = false;
            if (os == Os.LINUX) {
                try {
                    kernel.setNoNewPrivs();
                    noNewPrivs = true;
                } catch (NativeCallException _) {
                    // reported as no_new_privs: false
                }
                abi = kernel.landlockAbi();
            }
            var confinement = Confinement.forAbi(abi, noNewPrivs);
            if (!confinement.appliesRuleset()) {
                out.println("{\"pm_exec\":\"self-check\",\"os\":" + Json.quote(os.jsonName()) + ",\"confinement\":"
                        + Json.quote(confinement.state()) + ",\"landlock_abi\":" + abi
                        + ",\"checks\":[],\"result\":\"unavailable\"}");
                out.flush();
                return 0;
            }
            var probe = Files.createTempDirectory("pm-exec-self-check-");
            var allowed = Files.createDirectories(probe.resolve("allowed"));
            var denied = Files.createDirectories(probe.resolve("denied"));
            Files.writeString(denied.resolve("read-probe"), "denied");
            Files.writeString(allowed.resolve("read-probe"), "allowed");
            int ruleset = kernel.createRuleset(Landlock.handledAccess(abi));
            try {
                var fd = kernel.openPath(allowed);
                if (fd.isPresent()) {
                    try {
                        kernel.addPathBeneath(ruleset, fd.getAsInt(), Landlock.writeAccess(abi, true));
                    } finally {
                        kernel.close(fd.getAsInt());
                    }
                }
                kernel.restrictSelf(ruleset);
            } finally {
                kernel.close(ruleset);
            }
            var checks = new ArrayList<Check>();
            checks.add(new Check("write_outside_refused",
                    !kernel.attemptWrite(denied.resolve("write-probe"))));
            checks.add(new Check("write_inside_allowed",
                    kernel.attemptWrite(allowed.resolve("write-probe"))));
            checks.add(new Check("read_denied_refused",
                    !kernel.attemptRead(denied.resolve("read-probe"))));
            checks.add(new Check("read_allowed_allowed",
                    kernel.attemptRead(allowed.resolve("read-probe"))));
            boolean allPassed = checks.stream().allMatch(Check::passed);
            // Remove the writable tree; the denied probe stays behind on a real kernel, since the
            // launcher cannot touch it after the ruleset is enforced.
            deleteQuietly(allowed.resolve("write-probe"));
            var json = new StringBuilder();
            json.append("{\"pm_exec\":\"self-check\",\"os\":").append(Json.quote(os.jsonName()))
                    .append(",\"confinement\":").append(Json.quote(confinement.state()))
                    .append(",\"landlock_abi\":").append(abi).append(",\"checks\":[");
            for (int i = 0; i < checks.size(); i++) {
                if (i > 0) {
                    json.append(',');
                }
                json.append("{\"name\":").append(Json.quote(checks.get(i).name())).append(",\"status\":")
                        .append(Json.quote(checks.get(i).passed() ? "passed" : "failed")).append('}');
            }
            json.append("],\"result\":").append(Json.quote(allPassed ? "passed" : "failed")).append('}');
            out.println(json);
            out.flush();
            return allPassed ? 0 : 1;
        } catch (NativeCallException e) {
            return error(e.stage(), e.errno(), e.getMessage(), EXIT_SETUP);
        } catch (IOException e) {
            return error("self-check", 0, "cannot prepare self-check: " + e.getMessage(), EXIT_SETUP);
        }
    }

    private record Check(String name, boolean passed) {
    }

    private static void deleteQuietly(Path path) {
        try (var walk = Files.walk(path)) {
            walk.sorted(Comparator.reverseOrder()).forEach(entry -> {
                try {
                    Files.deleteIfExists(entry);
                } catch (IOException _) {
                    // best effort cleanup of the self-check probe
                }
            });
        } catch (IOException _) {
            // best effort cleanup, the probe lives in the system temporary directory
        }
    }

    private int launch(Command.Launch launch) throws UsageException, NativeCallException {
        var confinement = os == Os.LINUX ? new LinuxConfinement(kernel, root).apply(launch)
                : Confinement.forAbi(0, false);
        kernel.setProcessGroup();
        var self = ProcessHandle.current();
        var started = self.info().startInstant().map(Instant::toString).map(Json::quote).orElse("null");
        err.println("{\"pm_exec\":\"launched\",\"pid\":" + self.pid() + ",\"process_started_at\":" + started
                + ",\"confinement\":" + Json.quote(confinement.state()) + ",\"landlock_abi\":"
                + confinement.abiJson() + ",\"no_new_privs\":" + confinement.noNewPrivs() + ",\"seccomp\":"
                + Json.quote(seccomp()) + ",\"egress\":\"not_enforced\",\"git_metadata\":\"not_enforced\"}");
        err.flush();
        int errno = kernel.execve(launch.argv());
        return error("execve", errno, "cannot execute " + launch.program(), EXIT_EXEC);
    }

    private String seccomp() {
        return os == Os.LINUX ? "not_enforced" : "unavailable";
    }

    private int error(String stage, int errno, String message, int exitCode) {
        err.println("{\"pm_exec\":\"error\",\"stage\":" + Json.quote(stage) + ",\"errno\":" + errno
                + ",\"message\":" + Json.quote(message) + "}");
        err.flush();
        return exitCode;
    }
}
