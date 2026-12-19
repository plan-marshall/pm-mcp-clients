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
import java.util.LinkedHashMap;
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
                case Command.SelfCheck selfCheck -> selfCheck(selfCheck);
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

    private int selfCheck(Command.SelfCheck check) throws UsageException {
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
            var filesystem = Outcome.NOT_APPLICABLE;
            Path probeRoot = null;
            if (confinement.appliesRuleset()) {
                Path allowed;
                Path inside;
                Path outside;
                if (!check.writePaths().isEmpty()) {
                    allowed = check.writePaths().getFirst();
                    Files.createDirectories(allowed);
                    inside = allowed.resolve("pm-exec-self-check-write");
                    outside = Path.of("").toAbsolutePath().resolve("pm-exec-self-check-outside");
                } else {
                    probeRoot = Files.createTempDirectory("pm-exec-self-check-");
                    allowed = Files.createDirectories(probeRoot.resolve("allowed"));
                    inside = allowed.resolve("write-probe");
                    outside = probeRoot.resolve("write-outside-probe");
                }
                int ruleset = kernel.createRuleset(Landlock.handledAccess(abi));
                try {
                    if (check.writePaths().isEmpty()) {
                        addRule(ruleset, allowed, abi, true);
                    } else {
                        for (var path : check.writePaths()) {
                            addRule(ruleset, path, abi, true);
                        }
                        var readSet = new ArrayList<Path>();
                        if (check.listedRead()) {
                            readSet.addAll(check.readPaths());
                        } else {
                            if (!check.deniedPaths().isEmpty()) {
                                readSet.addAll(ReadSet.enumerate(root, check.deniedPaths()));
                            }
                            readSet.addAll(check.readPaths());
                        }
                        for (var path : readSet) {
                            if (check.listedRead() || !ReadSet.reopensDenied(path, check.deniedPaths())) {
                                addRule(ruleset, path, abi, false);
                            }
                        }
                    }
                    kernel.restrictSelf(ruleset);
                } finally {
                    kernel.close(ruleset);
                }
                boolean insideOk = kernel.attemptWrite(inside);
                boolean outsideRefused = !kernel.attemptWrite(outside);
                if (!insideOk) {
                    filesystem = Outcome.CONTROL_FAILED;
                } else if (!outsideRefused) {
                    filesystem = Outcome.NOT_REFUSING;
                } else {
                    filesystem = Outcome.ENFORCED;
                }
                deleteQuietly(inside);
                deleteQuietly(outside);
                if (probeRoot != null) {
                    deleteQuietly(probeRoot);
                }
            }
            var checks = new LinkedHashMap<String, Outcome>();
            checks.put("filesystem", filesystem);
            checks.put("egress", Outcome.NOT_APPLICABLE);
            checks.put("resolver", Outcome.NOT_APPLICABLE);
            checks.put("seccomp", Outcome.NOT_APPLICABLE);
            checks.put("signal", Outcome.NOT_APPLICABLE);
            var json = new StringBuilder("{\"pm_exec\":\"self_check\",\"checks\":{");
            boolean first = true;
            for (var entry : checks.entrySet()) {
                if (!first) {
                    json.append(',');
                }
                first = false;
                json.append(Json.quote(entry.getKey())).append(':').append(Json.quote(entry.getValue().wire()));
            }
            json.append("}}");
            out.println(json);
            out.flush();
            return 0;
        } catch (NativeCallException e) {
            return error(e.stage(), e.errno(), e.getMessage(), EXIT_SETUP);
        } catch (IOException e) {
            return error("self-check", 0, "cannot prepare self-check: " + e.getMessage(), EXIT_SETUP);
        }
    }

    private void addRule(int ruleset, Path path, int abi, boolean write) throws NativeCallException {
        var fd = kernel.openPath(path);
        if (fd.isEmpty()) {
            return;
        }
        try {
            boolean directory = Files.isDirectory(path);
            long access = write ? Landlock.writeAccess(abi, directory) : Landlock.readAccess(abi, directory);
            kernel.addPathBeneath(ruleset, fd.getAsInt(), access);
        } finally {
            kernel.close(fd.getAsInt());
        }
    }

    private enum Outcome {
        ENFORCED("enforced"), NOT_REFUSING("not_refusing"), CONTROL_FAILED("control_failed"),
        NOT_APPLICABLE("not_applicable");

        private final String wire;

        Outcome(String wire) {
            this.wire = wire;
        }

        String wire() {
            return wire;
        }
    }

    private static void deleteQuietly(Path path) {
        if (path == null || !Files.exists(path)) {
            return;
        }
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
                + confinement.abiJson() + ",\"no_new_privs\":" + confinement.noNewPrivs()
                + ",\"seccomp\":\"unavailable\",\"egress\":\"unenforced\",\"git_metadata\":\"unenforced\"}");
        err.flush();
        int errno = kernel.execve(launch.argv());
        return error("execve", errno, "cannot execute " + launch.program(), EXIT_EXEC);
    }

    private int error(String stage, int errno, String message, int exitCode) {
        err.println("{\"pm_exec\":\"error\",\"stage\":" + Json.quote(stage) + ",\"errno\":" + errno
                + ",\"message\":" + Json.quote(message) + "}");
        err.flush();
        return exitCode;
    }
}
