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

import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Callable;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.message.MessageCatalogue;

import picocli.CommandLine.Command;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Parameters;
import picocli.CommandLine.Spec;

/**
 * {@code pm-operator client}: manages client bundle installations into coding agent harnesses
 * (01-commands.adoc#commands, 02-credentials-and-operator.adoc).
 */
@Command(name = "client", description = "Manages client bundle installations for coding agent harnesses.",
                    subcommands = {
                                        ClientCommand.StatusCommand.class,
                                        ClientCommand.InstallCommand.class,
                                        ClientCommand.UpdateCommand.class,
                                        ClientCommand.RemoveCommand.class
                    })
public final class ClientCommand implements Callable<Integer> {

    private static final String HARNESSES = "harnesses";

    @Spec
    CommandSpec spec = CommandSpec.create();

    ClientCommand(OperatorContext context) {
        Objects.requireNonNull(context, "context");
    }

    @Override
    public Integer call() {
        // A group verb without its sub-verb is a usage error: the usage on stderr, exit code 2.
        return Usage.missingSubcommand(spec);
    }

    @Command(name = "status", description = "Shows installation status of client bundles. Never starts runtime.")
    static final class StatusCommand implements Callable<Integer> {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        StatusCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public Integer call() {
            var out = spec.commandLine().getOut();
            var locale = context.clientEnvironment().locale();
            var files = new DirectFileAccess(context.paths());
            var bundles = new ArrayList<Map<?, ?>>();
            try {
                var raw = files.readInstallRecords().orElse("");
                if (!raw.isBlank()) {
                    collectBundles(JsonTree.parse(raw), bundles);
                }
            } catch (IOException _) {
                // A file nobody can read says nothing of the bundles, not that there are none; the runtime
                // is not asked instead.
                var err = spec.commandLine().getErr();
                err.println(OperatorStyle.refused(MessageCatalogue.format(locale, "operator.client.unreadable",
                                    Map.of("file", files.installRecordsPath()))));
                err.flush();
                return PmOperator.EXIT_FAILURE;
            }
            if (!bundles.isEmpty()) {
                printBundles(out, locale, bundles);
            } else {
                out.println(MessageCatalogue.format(locale, "operator.client.none", Map.of()));
            }
            out.flush();
            return 0;
        }

        private static void collectBundles(@Nullable Object parsed, List<Map<?, ?>> bundles) {
            if (parsed instanceof List<?> list) {
                for (var item : list) {
                    if (item instanceof Map<?, ?> map) {
                        bundles.add(map);
                    }
                }
            } else if (parsed instanceof Map<?, ?> root) {
                if (root.get("bundles") instanceof List<?> list) {
                    collectBundles(list, bundles);
                } else if (root.get("bundles") instanceof Map<?, ?> map) {
                    collectNamed(map, bundles);
                } else if (root.get("install_records") instanceof List<?> list) {
                    collectBundles(list, bundles);
                } else {
                    collectNamed(root, bundles);
                }
            }
        }

        private static void collectNamed(Map<?, ?> map, List<Map<?, ?>> bundles) {
            for (var entry : map.entrySet()) {
                if (entry.getValue() instanceof Map<?, ?> recordMap) {
                    var copy = new LinkedHashMap<String, Object>();
                    copy.put("name", entry.getKey());
                    copy.putAll(stringKeys(recordMap));
                    bundles.add(copy);
                }
            }
        }

        private static Map<String, Object> stringKeys(Map<?, ?> recordMap) {
            var copy = new LinkedHashMap<String, Object>();
            for (var entry : recordMap.entrySet()) {
                copy.put(String.valueOf(entry.getKey()), entry.getValue());
            }
            return copy;
        }

        private void printBundles(PrintWriter out, String locale, List<Map<?, ?>> list) {
            out.println(MessageCatalogue.format(locale, "operator.client.title", Map.of()));
            for (var bundle : list) {
                var name = bundle.get("name") != null ? bundle.get("name") : bundle.get("harness_id");
                var status = bundle.get("status") != null ? bundle.get("status") : "installed";
                var version = bundle.get("version") != null ? bundle.get("version") : bundle.get("bundle_version");
                out.println("  " + AsciiOutput.pad(out, String.valueOf(name != null ? name : ""), 16) + " "
                                    + AsciiOutput.pad(out, String.valueOf(status), 10) + " "
                                    + (version != null ? version : ""));
            }
        }
    }

    /**
     * Sends one harness action and prints its outcome.
     *
     * @param context    the process context
     * @param spec       the command's spec, whose writers the outcome goes to
     * @param action     the wire name of the action
     * @param harnesses  the harnesses the action names, or {@code null} for all
     * @param successKey the catalogue key of the action's own success line
     * @param failedKey  the catalogue key of the action's own failure line, which names the action and
     *                   takes the refusal's text as {@code reason}
     * @return the exit code
     * @throws IOException when the runtime cannot be reached
     */
    static int executeHarnessAction(OperatorContext context, CommandSpec spec, String action,
                        @Nullable List<String> harnesses, String successKey, String failedKey) throws IOException {
        context.gate().verify();
        var body = new LinkedHashMap<String, Object>();
        body.put(HARNESSES, harnesses != null ? harnesses : List.of());
        var response = context.runtime(true).send(
                            HttpRequest.json("POST", "/api/v1/client/" + action, JsonTree.write(body)));
        var locale = context.clientEnvironment().locale();
        var out = spec.commandLine().getOut();
        if (response.status() == 200 || response.status() == 201 || response.status() == 204) {
            out.println(OperatorStyle.done(MessageCatalogue.format(locale, successKey, Map.of()), OperatorStyle.of(context)));
            out.flush();
            return 0;
        }
        var err = spec.commandLine().getErr();
        var refusal = new OperatorRefusedException("client", response);
        err.println(OperatorStyle.refused(MessageCatalogue.format(locale, failedKey, Map.of("reason", refusal.message(locale)))));
        err.flush();
        return refusal.exitCode();
    }

    @Command(name = "install", description = "Installs client bundles for the specified harnesses.")
    @OperatorVerb
    static final class InstallCommand implements Callable<Integer> {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        @Parameters(index = "0..*", description = "Harness IDs to install")
        @Nullable
        List<String> harnesses;

        InstallCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public Integer call() throws IOException {
            return executeHarnessAction(context, spec, "install", harnesses,
                                "operator.client.install_done", "operator.client.install_failed");
        }
    }

    @Command(name = "update", description = "Updates client bundles for the specified harnesses.")
    @OperatorVerb
    static final class UpdateCommand implements Callable<Integer> {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        @Parameters(index = "0..*", description = "Harness IDs to update")
        @Nullable
        List<String> harnesses;

        UpdateCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public Integer call() throws IOException {
            return executeHarnessAction(context, spec, "update", harnesses,
                                "operator.client.update_done", "operator.client.update_failed");
        }
    }

    @Command(name = "remove", description = "Removes client bundles for the specified harnesses.")
    @OperatorVerb
    static final class RemoveCommand implements Callable<Integer> {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        @Parameters(index = "0..*", description = "Harness IDs to remove")
        @Nullable
        List<String> harnesses;

        RemoveCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public Integer call() throws IOException {
            return executeHarnessAction(context, spec, "remove", harnesses,
                                "operator.client.remove_done", "operator.client.remove_failed");
        }
    }
}
