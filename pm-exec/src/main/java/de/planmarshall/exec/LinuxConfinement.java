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

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Confines the launcher on Linux before {@code execve} (PM-SEC-5, pm-mcp-core/doc/specification/job-runtime/
 * 02-confinement-and-environment.adoc): {@code PR_SET_NO_NEW_PRIVS}, then, from Landlock ABI 2, a
 * ruleset with the write set and the enumerated read set. ABI 2 records {@code partial(abi=2)},
 * ABI 3 and higher {@code confined}; ABI 1 and ABI 0 apply no ruleset and record
 * {@code unavailable}.
 * <p>
 * A rule whose path cannot be opened is skipped, which only withholds access; a rule that would
 * reopen a denied path other than {@code <PM_MCP_BASE>} is withheld the same way (see
 * {@link ReadSet#reopensDenied}). Any other failure after the ABI probe aborts the launch: a job
 * never runs unconfined where Landlock is available.
 *
 * @param kernel the native calls
 * @param root   the filesystem root the read set is enumerated from, {@code /} in production
 */
record LinuxConfinement(Kernel kernel, Path root) {

    /**
     * Applies the confinement to the calling process.
     *
     * @param launch the launch
     * @return the applied confinement
     * @throws UsageException      if {@code --deny-read} is missing or invalid
     * @throws NativeCallException if a native call fails
     */
    Confinement apply(Command.Launch launch) throws UsageException, NativeCallException {
        var deniedPaths = launch.deniedPaths();
        if (!launch.listedRead() && deniedPaths.isEmpty()) {
            throw new UsageException(Command.DENY_READ + " is mandatory on Linux");
        }
        rejectOverlappingReadOnly(launch.writePaths(), launch.readOnlyPaths());
        var readSet = new ArrayList<Path>();
        if (launch.listedRead()) {
            readSet.addAll(launch.readPaths());
        } else {
            readSet.addAll(ReadSet.enumerate(root, deniedPaths));
            readSet.addAll(launch.readPaths());
        }
        readSet.addAll(launch.readOnlyPaths());

        kernel.setNoNewPrivs();
        var confinement = Confinement.forAbi(kernel.landlockAbi(), true);
        if (!confinement.appliesRuleset()) {
            return confinement;
        }
        int abi = confinement.landlockAbi();
        int ruleset = kernel.createRuleset(Landlock.handledAccess(abi));
        try {
            addRules(ruleset, launch.writePaths(), abi, true, deniedPaths);
            addRules(ruleset, readSet, abi, false, deniedPaths);
            kernel.restrictSelf(ruleset);
        } finally {
            kernel.close(ruleset);
        }
        return confinement;
    }

    static void rejectOverlappingReadOnly(List<Path> writePaths, List<Path> readOnlyPaths) throws UsageException {
        for (var readOnly : readOnlyPaths) {
            for (var write : writePaths) {
                if (readOnly.startsWith(write) || write.startsWith(readOnly)) {
                    throw new UsageException("read-only path " + readOnly + " overlaps write path " + write);
                }
            }
        }
    }

    private void addRules(int ruleset, List<Path> paths, int abi, boolean write, List<Path> deniedPaths)
            throws NativeCallException {
        for (var path : paths) {
            // An explicit --read/--write inside <PM_MCP_BASE> is how the runtime names the
            // job-private directory and the daemon store; any other denied path stays withheld.
            if (!ReadSet.reopensDenied(path, deniedPaths)) {
                addRule(ruleset, path, abi, write);
            }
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
}
