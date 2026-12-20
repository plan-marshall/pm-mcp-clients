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

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * A parsed {@code pm-exec} argument vector (see the package documentation for the protocol).
 */
sealed interface Command {

    /** Option printing the platform probe. */
    String PROBE = "--probe";
    /** Option running the confinement self-check. */
    String SELF_CHECK = "--self-check";
    /** Option adding a path to the write set. */
    String WRITE = "--write";
    /** Option adding a path to the read set. */
    String READ = "--read";
    /** Option making a path read-only. */
    String READ_ONLY = "--read-only";
    /** Option listing the read set without enumerating the root. */
    String LISTED_READ = "--listed-read";
    /**
     * Option naming a path excluded from the read set: {@code <PM_MCP_BASE>} and, without the
     * container-engine opt-in, the session-bus socket and the container engine's sockets. Repeatable.
     */
    String DENY_READ = "--deny-read";
    /** Option adding a pathname socket or a directory of sockets to the socket list. */
    String SOCKET = "--socket";
    /** End of the options. */
    String END_OF_OPTIONS = "--";

    /** {@code pm-exec --probe}. */
    record Probe() implements Command {
    }

    /**
     * {@code pm-exec --self-check} with the confinement options of the fixture it runs under.
     *
     * @param writePaths  the fixture write set
     * @param readPaths   the fixture read paths
     * @param deniedPaths the fixture paths excluded from the read set
     * @param listedRead  whether the read set is the listed set only
     */
    record SelfCheck(List<Path> writePaths, List<Path> readPaths, List<Path> readOnlyPaths, List<Path> deniedPaths,
            boolean listedRead) implements Command {

        /**
         * Copies the lists.
         *
         * @param writePaths    the write set
         * @param readPaths     the read paths
         * @param readOnlyPaths the read-only paths
         * @param deniedPaths   the paths excluded from the read set
         * @param listedRead    whether the read set is listed only
         */
        public SelfCheck {
            writePaths = List.copyOf(writePaths);
            readPaths = List.copyOf(readPaths);
            readOnlyPaths = List.copyOf(readOnlyPaths);
            deniedPaths = List.copyOf(deniedPaths);
        }

        /**
         * @param writePaths  the write set
         * @param readPaths   the read paths
         * @param deniedPaths the paths excluded from the read set
         * @param listedRead  whether the read set is listed only
         */
        public SelfCheck(List<Path> writePaths, List<Path> readPaths, List<Path> deniedPaths, boolean listedRead) {
            this(writePaths, readPaths, List.of(), deniedPaths, listedRead);
        }
    }

    /**
     * A job launch.
     *
     * @param writePaths  the write set
     * @param readPaths   the read paths beyond the enumerated read set
     * @param deniedPaths the paths excluded from the read set, in the order given, when any
     * @param listedRead  whether the read set is the listed set only
     * @param argv        the program (absolute path) followed by its arguments
     */
    record Launch(List<Path> writePaths, List<Path> readPaths, List<Path> readOnlyPaths, List<Path> deniedPaths,
            boolean listedRead, List<String> argv) implements Command {

        /**
         * Copies the lists.
         *
         * @param writePaths    the write set
         * @param readPaths     the extra read paths
         * @param readOnlyPaths the read-only paths
         * @param deniedPaths   the paths excluded from the read set
         * @param listedRead    whether the read set is listed only
         * @param argv          program and arguments
         */
        public Launch {
            writePaths = List.copyOf(writePaths);
            readPaths = List.copyOf(readPaths);
            readOnlyPaths = List.copyOf(readOnlyPaths);
            deniedPaths = List.copyOf(deniedPaths);
            argv = List.copyOf(argv);
        }

        /**
         * @param writePaths  the write set
         * @param readPaths   the extra read paths
         * @param deniedPaths the paths excluded from the read set
         * @param argv        program and arguments
         */
        public Launch(List<Path> writePaths, List<Path> readPaths, List<Path> deniedPaths, List<String> argv) {
            this(writePaths, readPaths, List.of(), deniedPaths, false, argv);
        }

        /**
         * @param writePaths  the write set
         * @param readPaths   the extra read paths
         * @param deniedPaths the paths excluded from the read set
         * @param listedRead  whether the read set is listed only
         * @param argv        program and arguments
         */
        public Launch(List<Path> writePaths, List<Path> readPaths, List<Path> deniedPaths, boolean listedRead,
                List<String> argv) {
            this(writePaths, readPaths, List.of(), deniedPaths, listedRead, argv);
        }

        /** @return the absolute path of the program */
        String program() {
            return argv.getFirst();
        }

        /**
         * The first read-denied path, {@code <PM_MCP_BASE>} by convention.
         *
         * @return that path, or empty if none was given
         */
        Optional<Path> deniedBase() {
            return deniedPaths.isEmpty() ? Optional.empty() : Optional.of(deniedPaths.getFirst());
        }
    }

    /**
     * Parses an argument vector.
     *
     * @param args the arguments without the binary name
     * @return the command
     * @throws UsageException for an argument vector outside the protocol
     */
    static Command parse(List<String> args) throws UsageException {
        if (args.size() == 1 && PROBE.equals(args.getFirst())) {
            return new Probe();
        }
        var parsed = parseOptions(args);
        if (parsed.selfCheck()) {
            if (parsed.next() < args.size()) {
                throw new UsageException(SELF_CHECK + " cannot be combined with a launch argument");
            }
            return new SelfCheck(parsed.writes(), parsed.reads(), parsed.readOnly(), parsed.denied(),
                                parsed.listedRead());
        }
        if (parsed.next() >= args.size() - 1) {
            throw new UsageException("missing '-- <program>'");
        }
        var argv = args.subList(parsed.next() + 1, args.size());
        absolute("program", argv.getFirst());
        if (parsed.listedRead() && !parsed.denied().isEmpty()) {
            throw new UsageException(LISTED_READ + " cannot be combined with " + DENY_READ);
        }
        return new Launch(parsed.writes(), parsed.reads(), parsed.readOnly(), parsed.denied(), parsed.listedRead(),
                            argv);
    }

    record ParsedOptions(boolean selfCheck, boolean listedRead, List<Path> writes, List<Path> reads,
                         List<Path> readOnly, List<Path> denied, int next) {
    }

    private static ParsedOptions parseOptions(List<String> args) throws UsageException {
        var writes = new ArrayList<Path>();
        var reads = new ArrayList<Path>();
        var readOnly = new ArrayList<Path>();
        var denied = new ArrayList<Path>();
        boolean selfCheck = false;
        boolean listedRead = false;
        int i = 0;
        while (i < args.size() && !END_OF_OPTIONS.equals(args.get(i))) {
            var option = args.get(i);
            if (SELF_CHECK.equals(option)) {
                selfCheck = true;
                i++;
            } else if (LISTED_READ.equals(option)) {
                listedRead = true;
                i++;
            } else {
                if (i + 1 >= args.size()) {
                    throw new UsageException("option " + option + " needs a value");
                }
                var value = absolute(option, args.get(i + 1));
                switch (option) {
                    case WRITE -> writes.add(value);
                    case READ, SOCKET -> reads.add(value);
                    case READ_ONLY -> readOnly.add(value);
                    case DENY_READ -> denied.add(value);
                    default -> throw new UsageException("unknown option " + option);
                }
                i += 2;
            }
        }
        return new ParsedOptions(selfCheck, listedRead, writes, reads, readOnly, denied, i);
    }

    private static Path absolute(String what, String value) throws UsageException {
        if (value.isEmpty() || value.charAt(0) != '/' || value.indexOf('\0') >= 0) {
            throw new UsageException(what + " needs an absolute path: '" + value + "'");
        }
        return Path.of(value).normalize();
    }
}
