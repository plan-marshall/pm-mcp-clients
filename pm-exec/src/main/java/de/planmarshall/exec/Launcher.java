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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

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
        // Load every launcher class needed for the result before the Landlock ruleset can deny
        // reading the class path on a kernel that does not allow the read set inside the launcher.
        selfCheckJson(Outcome.NOT_APPLICABLE);
        try {
            var probe = probeConfinement();
            var filesystem = checkFilesystem(check, probe);
            out.println(selfCheckJson(filesystem));
            out.flush();
            return 0;
        } catch (NativeCallException e) {
            return error(e.stage(), e.errno(), e.getMessage(), EXIT_SETUP);
        } catch (IOException e) {
            return error("self-check", 0, "cannot prepare self-check: " + e.getMessage(), EXIT_SETUP);
        }
    }

    private ProbeConfinement probeConfinement() throws NativeCallException {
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
        return new ProbeConfinement(Confinement.forAbi(abi, noNewPrivs), abi);
    }

    private Outcome checkFilesystem(Command.SelfCheck check, ProbeConfinement probe)
            throws UsageException, NativeCallException, IOException {
        if (!probe.confinement().appliesRuleset() || check.writePaths().isEmpty()) {
            return Outcome.NOT_APPLICABLE;
        }
        var allowed = check.writePaths().stream().filter(Files::isDirectory).findFirst().orElse(null);
        if (allowed == null) {
            return Outcome.NOT_APPLICABLE;
        }
        var outside = outsideProbe(check);
        if (outside == null) {
            return Outcome.NOT_APPLICABLE;
        }
        var inside = Files.createFile(allowed.resolve("pm-exec-self-check-" + UUID.randomUUID()));
        var outsideRead = readOutside(check);
        try {
            // Establish both outside probes before confinement, so a later refusal is the
            // confinement's and never a path that was missing or unwritable: the write probe
            // creates and removes the file (the post-confinement write creates it again if the
            // confinement is not holding), the read probe is a directory that exists. A probe
            // that cannot be established fails the control: the check then proves no refusal.
            if (!kernel.establishOutsideWritable(outside) || !kernel.attemptRead(outsideRead)) {
                return Outcome.CONTROL_FAILED;
            }
            if (!deleteVerified(outside)) {
                return Outcome.CONTROL_FAILED;
            }
            applyConfinement(check, probe.abi());
            boolean insideOk = kernel.attemptWrite(inside);
            boolean insideReadOk = kernel.attemptRead(inside);
            boolean outsideWriteRefused = !kernel.attemptWrite(outside);
            boolean outsideReadRefused = !kernel.attemptRead(outsideRead);
            if (!insideOk || !insideReadOk) {
                return Outcome.CONTROL_FAILED;
            }
            return outsideWriteRefused && outsideReadRefused ? Outcome.ENFORCED : Outcome.NOT_REFUSING;
        } finally {
            deleteQuietly(inside);
            deleteQuietly(outside);
        }
    }

    private static Path readOutside(Command.SelfCheck check) {
        if (!check.deniedPaths().isEmpty()) {
            // With an enumerated read set everything else is readable; the read-denied first
            // path (<PM_MCP_BASE> by convention) is the one the confinement protects.
            return check.deniedPaths().getFirst();
        }
        // Without read rules nothing outside the listed paths is readable; the root directory
        // exists on every host and its listing is refused once the ruleset is applied.
        return Path.of("/");
    }

    private static @Nullable Path outsideProbe(Command.SelfCheck check) {
        var candidates = List.of(Path.of(System.getProperty("java.io.tmpdir")).toAbsolutePath(),
                Path.of("").toAbsolutePath());
        for (var base : candidates) {
            var candidate = base.resolve("pm-exec-self-check-outside-" + UUID.randomUUID());
            if (check.writePaths().stream().noneMatch(candidate::startsWith)) {
                return candidate;
            }
        }
        return null;
    }

    private void applyConfinement(Command.SelfCheck check, int abi)
            throws UsageException, NativeCallException {
        LinuxConfinement.rejectOverlappingReadOnly(check.writePaths(), check.readOnlyPaths());
        int ruleset = kernel.createRuleset(Landlock.handledAccess(abi));
        try {
            for (var path : check.writePaths()) {
                if (!ReadSet.reopensDenied(path, check.deniedPaths())) {
                    addRule(ruleset, path, abi, true);
                }
            }
            for (var path : readSet(check)) {
                if (check.listedRead() || !ReadSet.reopensDenied(path, check.deniedPaths())) {
                    addRule(ruleset, path, abi, false);
                }
            }
            kernel.restrictSelf(ruleset);
        } finally {
            kernel.close(ruleset);
        }
    }

    private List<Path> readSet(Command.SelfCheck check) throws UsageException {
        var readSet = new ArrayList<Path>();
        if (!check.listedRead() && !check.deniedPaths().isEmpty()) {
            readSet.addAll(ReadSet.enumerate(root, check.deniedPaths()));
        }
        readSet.addAll(check.readPaths());
        readSet.addAll(check.readOnlyPaths());
        return readSet;
    }

    private static String selfCheckJson(Outcome filesystem) {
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
        return json.append("}}").toString();
    }

    private record ProbeConfinement(Confinement confinement, int abi) {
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

    private static boolean deleteVerified(Path path) {
        try {
            Files.deleteIfExists(path);
            return !Files.exists(path);
        } catch (IOException _) {
            return false;
        }
    }

    private static void deleteQuietly(Path path) {
        try {
            Files.deleteIfExists(path);
        } catch (IOException _) {
            // best effort cleanup of the owned probe file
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
