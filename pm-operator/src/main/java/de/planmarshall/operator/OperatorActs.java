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
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import picocli.CommandLine;

/**
 * Which typed console line is an operator act (PM-SEC-3, CLI-CC-S-02).
 *
 * <p>The console is entered without the operator gate, so its dispatcher asks this class before it
 * runs a verb the operator typed and checks the gate for an act. A read-only verb is not an act;
 * neither is a verb whose act lives in a subcommand that reads. The act verbs themselves verify the
 * gate before they send anything, so a verb this class under-reports still refuses at the command.
 */
final class OperatorActs {

    private static final String FINDINGS = "findings";

    private static final String WATCHES = "watches";

    private static final String REPORT = "report";

    private static final String DEVICES = "devices";

    private static final String LIST = "list";

    private static final String COPY = "copy";

    private static final String SETTINGS = "settings";

    private static final String WEB = "web";

    /** The plan subcommands that read; every other subcommand of the tree is an act. */
    private static final Set<String> PLAN_READ_SUBCOMMANDS = Set.of(FINDINGS, WATCHES, REPORT);

    /** The epic subcommands that read; every other subcommand of the tree is an act. */
    private static final Set<String> EPIC_READ_SUBCOMMANDS = Set.of(FINDINGS, WATCHES);

    /** The project subcommands that read; every other subcommand of the tree is an act. */
    private static final Set<String> PROJECT_READ_SUBCOMMANDS = Set.of();

    /** The client subcommands that read; every other subcommand of the tree is an act. */
    private static final Set<String> CLIENT_READ_SUBCOMMANDS = Set.of("status");

    private static final Set<String> WEB_READ_ACTIONS = Set.of(LIST);

    /** The runtime subcommands that are acts whatever their options; {@code start} needs no operator. */
    private static final Set<String> RUNTIME_ACTS = Set.of("stop", "restart", "install", "uninstall");

    private static final Set<String> CONFIG_READ_SUBCOMMANDS = Set.of("show", "check");

    /**
     * The verbs of the command tree that are acts as a whole (01-commands.adoc#command-tree). A
     * project's enrolment and its removal are subcommands of {@code project} ({@code project add},
     * {@code project unenrol}); a verb the tree does not declare is no act, so picocli reports it
     * as unknown before any gate is asked.
     */
    private static final Set<String> ACT_VERBS = Set.of(
                        "answer", "cleanup", "enrol-harness", "accept-edit", "recipe", WEB);

    private OperatorActs() {
        // Utility class
    }

    /**
     * @param command a command whose subcommands the classifier reads
     * @return the names the {@code @Command} annotation declares, so the classifier follows the tree
     */
    private static Set<String> subcommandsOf(Class<?> command) {
        var declared = command.getAnnotation(CommandLine.Command.class);
        if (declared == null) {
            return Set.of();
        }
        var names = new LinkedHashSet<String>();
        for (var type : declared.subcommands()) {
            var subcommand = type.getAnnotation(CommandLine.Command.class);
            if (subcommand != null && !subcommand.name().isBlank()) {
                names.add(subcommand.name());
            }
        }
        return Set.copyOf(names);
    }

    /**
     * @param command the command whose subcommands are classified
     * @param reads   the subcommands that read
     * @param args    the arguments after the verb
     * @return {@code true} when the line dispatches an act, {@code false} for a view, a read, or a
     *         subcommand the tree does not declare
     */
    private static boolean subcommandAct(Class<?> command, Set<String> reads, List<String> args) {
        if (args.isEmpty()) {
            return false;
        }
        var subcommand = args.get(0);
        return subcommandsOf(command).contains(subcommand) && !reads.contains(subcommand);
    }

    /**
     * @param line the line the operator typed at the console prompt
     * @return {@code true} when the line dispatches an act
     */
    static boolean isAct(String line) {
        return isAct(PmConsole.parseArgs(line));
    }

    /**
     * @param args the verb and its arguments
     * @return {@code true} when they dispatch an act
     */
    static boolean isAct(List<String> args) {
        if (args.isEmpty()) {
            return false;
        }
        var verb = args.get(0);
        var rest = args.subList(1, args.size());
        return switch (verb) {
            case "plan" -> planAct(rest);
            case "epic" -> epicAct(rest);
            case "config" -> !rest.isEmpty() && !CONFIG_READ_SUBCOMMANDS.contains(rest.get(0));
            case "catalogue" -> catalogueAct(rest);
            case "credentials" -> !rest.isEmpty() && !"status".equals(rest.get(0));
            case "roles" -> !rest.isEmpty() && "qualify".equals(rest.get(0));
            case "runtime" -> runtimeAct(rest);
            case "sweep" -> rest.contains("--apply");
            case "lesson" -> !rest.isEmpty() && "release".equals(rest.get(0));
            case "reports" -> !rest.isEmpty() && !rest.get(0).startsWith("-");
            case "project" -> subcommandAct(ProjectCommand.class, PROJECT_READ_SUBCOMMANDS, rest);
            case "client" -> subcommandAct(ClientCommand.class, CLIENT_READ_SUBCOMMANDS, rest);
            case WEB -> webAct(rest);
            default -> ACT_VERBS.contains(verb);
        };
    }

    private static boolean catalogueAct(List<String> rest) {
        var positional = new ArrayList<String>();
        boolean skipNext = false;
        for (var arg : rest) {
            if (skipNext) {
                skipNext = false;
            } else if ("--project".equals(arg)) {
                skipNext = true;
            } else if (!arg.startsWith("-")) {
                positional.add(arg);
            }
        }
        return positional.size() >= 2 && !"show".equals(positional.get(1));
    }

    private static boolean webAct(List<String> rest) {
        // The verb alone prints the ways into the web app.
        if (rest.isEmpty() || COPY.equals(rest.get(0))) {
            return false;
        }
        if (!DEVICES.equals(rest.get(0))) {
            return true;
        }
        return rest.size() > 1 && WEB_READ_ACTIONS.stream().noneMatch(rest.get(1)::equalsIgnoreCase);
    }

    private static boolean planAct(List<String> rest) {
        if (!subcommandAct(PlanCommand.class, PLAN_READ_SUBCOMMANDS, rest)) {
            return false;
        }
        if (SETTINGS.equals(rest.get(0))) {
            return hasAny(rest, "--set", "--remove");
        }
        return true;
    }

    private static boolean epicAct(List<String> rest) {
        return subcommandAct(EpicCommand.class, EPIC_READ_SUBCOMMANDS, rest);
    }

    private static boolean runtimeAct(List<String> rest) {
        if (rest.isEmpty()) {
            return false;
        }
        var subcommand = rest.get(0);
        if ("upgrade".equals(subcommand)) {
            return !hasAny(rest, "--check", "--notes");
        }
        return RUNTIME_ACTS.contains(subcommand);
    }

    private static boolean hasAny(List<String> args, String... flags) {
        for (var flag : flags) {
            if (args.contains(flag)) {
                return true;
            }
        }
        return false;
    }
}
