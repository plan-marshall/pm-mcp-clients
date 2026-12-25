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

import java.util.Set;

import picocli.CommandLine.ParseResult;

/**
 * Which command line is an operator act (PM-SEC-3, CLI-CC-S-02).
 *
 * <p>The console is entered without the operator gate, so its dispatcher asks this class before it
 * runs a verb the operator typed and checks the gate for an act. A read-only verb is not an act;
 * neither is a verb whose act lives in a subcommand that reads. The act verbs themselves verify the
 * gate before they send anything, so a verb this class under-reports still refuses at the command.
 *
 * <p>The line is judged by what the parser matched, never by the place of a word in it: an option
 * before the subcommand, a value like {@code --apply=true} and everything behind a lone {@code --}
 * mean here what they mean to the verb.
 */
final class OperatorActs {

    private static final String LIST = "list";

    private static final String SETTINGS = "settings";

    /** The subcommands of {@code plan} and {@code epic} that read; every other one is an act. */
    private static final Set<String> WORK_READ_SUBCOMMANDS = Set.of("findings", "watches", "report");

    /** The runtime subcommands that are acts whatever their options; {@code start} needs no operator. */
    private static final Set<String> RUNTIME_ACTS = Set.of("stop", "restart", "install", "uninstall");

    private static final Set<String> CONFIG_READ_SUBCOMMANDS = Set.of("show", "check");

    /**
     * The verbs of the command tree that are acts as a whole (01-commands.adoc#command-tree). A
     * project's enrolment and its removal are subcommands of {@code project} ({@code project add},
     * {@code project unenrol}); a verb the tree does not declare is no act, so picocli reports it
     * as unknown before any gate is asked.
     */
    private static final Set<String> ACT_VERBS = Set.of("answer", "cleanup", "enrol-harness", "accept-edit", "recipe");

    private OperatorActs() {
        // Utility class
    }

    /**
     * @param parsed what the parser matched, as {@link PmOperator#readLine} returns it
     * @return {@code true} when the line dispatches an act, {@code false} for a view, a read, or a verb
     *         or subcommand the tree does not declare
     */
    static boolean isAct(ParseResult parsed) {
        if (!parsed.hasSubcommand()) {
            return false;
        }
        var verb = parsed.subcommand();
        var name = verb.commandSpec().name();
        return verb.hasSubcommand() ? subcommandAct(name, verb.subcommand()) : verbAct(name, verb);
    }

    private static boolean verbAct(String name, ParseResult verb) {
        return switch (name) {
            case "catalogue" -> catalogueAct(verb);
            case "sweep" -> isOn(verb, "--apply");
            default -> ACT_VERBS.contains(name);
        };
    }

    private static boolean subcommandAct(String verb, ParseResult parsed) {
        var subcommand = parsed.commandSpec().name();
        return switch (verb) {
            case "plan", "epic" -> workAct(subcommand, parsed);
            case "config" -> !CONFIG_READ_SUBCOMMANDS.contains(subcommand);
            case "credentials", "client" -> !"status".equals(subcommand);
            case "roles" -> "qualify".equals(subcommand);
            case "runtime" -> runtimeAct(subcommand, parsed);
            case "lesson" -> "release".equals(subcommand);
            case "reports", "project" -> true;
            case "web" -> !"devices".equals(subcommand) || devicesAct(parsed);
            default -> ACT_VERBS.contains(verb);
        };
    }

    private static boolean workAct(String subcommand, ParseResult parsed) {
        if (SETTINGS.equals(subcommand)) {
            return parsed.hasMatchedOption("--set") || parsed.hasMatchedOption("--remove");
        }
        return !WORK_READ_SUBCOMMANDS.contains(subcommand);
    }

    private static boolean runtimeAct(String subcommand, ParseResult parsed) {
        if ("upgrade".equals(subcommand)) {
            return !isOn(parsed, "--check") && !isOn(parsed, "--notes");
        }
        return RUNTIME_ACTS.contains(subcommand);
    }

    private static boolean catalogueAct(ParseResult verb) {
        return verb.hasMatchedPositional(1) && !"show".equals(verb.matchedPositionalValue(1, ""));
    }

    private static boolean devicesAct(ParseResult parsed) {
        // The verb alone lists the devices; --all and --others revoke, also without the action's name.
        return !LIST.equalsIgnoreCase(parsed.matchedPositionalValue(0, LIST))
                            || isOn(parsed, "--all") || isOn(parsed, "--others");
    }

    private static boolean isOn(ParseResult parsed, String option) {
        return parsed.matchedOptionValue(option, false);
    }
}
