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
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.system.CleanupResidue;
import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.Style;

import picocli.CommandLine.Command;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;
import picocli.CommandLine.Spec;

/**
 * {@code pm-operator sweep}: lists the technical residue the next automatic pass would remove, or
 * runs that pass now with {@code --apply} ({@code 26-cleanup.adoc#t-sweep}).
 */
@Command(name = "sweep", description = "Lists or runs the periodic technical residue sweep.")
public final class SweepCommand implements Callable<Integer> {

    private static final String SWEEP_API = "/api/v1/operator/sweep";
    private static final String KEY_CANDIDATES = "items";
    private static final String KEY_RESIDUE = "residue";
    private static final String KEY_NEXT_CHECK = "next_check_at";

    @Spec
    CommandSpec spec = CommandSpec.create();

    @Option(names = "--apply", description = "Runs the sweep now")
    boolean apply;

    @Option(names = "--machine", description = "Adds the machine categories to the sweep")
    boolean machine;

    @Parameters(index = "0", arity = "0..1", description = "Project ID scope")
    @Nullable
    String project;

    private final OperatorContext context;

    SweepCommand(OperatorContext context) {
        this.context = context;
    }

    @Override
    public Integer call() throws IOException {
        if (apply) {
            context.gate().verify();
        }
        var out = spec.commandLine().getOut();
        var locale = context.clientEnvironment().locale();
        var query = scopeQuery();
        return apply ? applySweep(out, locale, query) : listSweep(out, locale, query);
    }

    private String scopeQuery() {
        var parts = new ArrayList<String>();
        if (project != null && !project.isBlank() && !".".equals(project)) {
            parts.add("project=" + OperatorUrlUtil.encodeQueryValue(project));
        }
        if (machine) {
            parts.add("machine=true");
        }
        return parts.isEmpty() ? "" : "?" + String.join("&", parts);
    }

    private int listSweep(PrintWriter out, String locale, String query) throws IOException {
        var response = context.runtime(true).send(HttpRequest.get(SWEEP_API + query));
        if (response.status() != 200) {
            throw new OperatorRefusedException("sweep", response);
        }
        var body = response.bodyText().isBlank() ? null : JsonTree.asObject(JsonTree.parse(response.bodyText()));
        if (body == null || !body.containsKey(KEY_CANDIDATES) && !body.containsKey(KEY_RESIDUE)) {
            // An answer without candidates is a refusal of the verb: its line goes to stderr.
            throw new OperatorRefusedException(MessageCatalogue.get(locale, "operator.cleanup.sweep_unavailable"));
        }
        var nextCheck = JsonTree.string(body, KEY_NEXT_CHECK);
        out.println(MessageCatalogue.format(locale, "operator.cleanup.sweep_would",
                            Map.of("time", nextCheck != null ? OutputSafety.stripControlSequences(nextCheck) : "")));
        // The step and the count are columns as wide as their longest cell; the count ends in one column.
        var residues = parseItems(body, KEY_CANDIDATES, KEY_RESIDUE);
        var labels = residues.stream().map(residue -> stepLabel(locale, residue.step())).toList();
        int labelWidth = PrintedColumns.width(out, labels);
        int countWidth = PrintedColumns.width(out,
                            residues.stream().map(residue -> String.valueOf(residue.count())).toList());
        int row = 0;
        for (var residue : residues) {
            var line = new StringBuilder("  ").append(AsciiOutput.pad(out, labels.get(row++), labelWidth)).append("  ")
                                .append(AsciiOutput.padLeft(out, String.valueOf(residue.count()), countWidth));
            if (residue.bytes() > 0) {
                line.append(Glyphs.SEP).append(SystemCommand.formatBytes(locale, residue.bytes()));
            }
            out.println(line);
        }
        out.println("  " + MessageCatalogue.format(locale, "operator.cleanup.sweep_apply_hint",
                            Map.of("options", applyArguments())));
        out.flush();
        return 0;
    }

    private String applyArguments() {
        var parts = new ArrayList<String>();
        if (project != null && !project.isBlank() && !".".equals(project)) {
            parts.add(OutputSafety.shellQuote(OutputSafety.stripControlSequences(project)));
        }
        if (machine) {
            parts.add("--machine");
        }
        parts.add("--apply");
        return String.join(" ", parts);
    }

    private int applySweep(PrintWriter out, String locale, String query) throws IOException {
        var response = context.runtime(true).send(HttpRequest.json("POST", SWEEP_API + query, "{}"));
        if (response.status() != 200 && response.status() != 202 && response.status() != 204) {
            throw new OperatorRefusedException("sweep --apply", response);
        }
        var body = response.status() == 200 && !response.bodyText().isBlank()
                            ? JsonTree.asObject(JsonTree.parse(response.bodyText())) : null;
        var items = body == null ? List.<CleanupResidue>of() : parseItems(body, KEY_CANDIDATES, KEY_RESIDUE);
        var freed = parseFreed(body);
        if (response.status() != 200 || freed == null && items.isEmpty()) {
            out.println(MessageCatalogue.get(locale, "operator.cleanup.sweep_accepted"));
            out.flush();
            return 0;
        }
        var freedBytes = freed != null ? freed
                            : items.stream().mapToLong(CleanupResidue::bytes).sum();
        var what = new ArrayList<String>(items.size());
        for (var item : items) {
            what.add(item.count() + " " + stepLabel(locale, item.step()));
        }
        var line = MessageCatalogue.format(locale, "operator.cleanup.sweep_done",
                            Map.of("what", String.join(", ", what),
                                                "size", SystemCommand.formatBytes(locale, freedBytes)));
        out.println(OperatorStyle.of(context).paint(Style.Role.DONE, Glyphs.CHECK + " " + line));
        out.flush();
        return 0;
    }

    private static List<CleanupResidue> parseItems(@Nullable Map<String, Object> body, String firstKey,
                        String secondKey) throws IOException {
        var items = new ArrayList<CleanupResidue>();
        if (body == null) {
            return items;
        }
        var array = JsonTree.asArray(body.get(firstKey));
        if (array == null) {
            array = JsonTree.asArray(body.get(secondKey));
        }
        if (array != null) {
            for (var element : array) {
                var map = JsonTree.asObject(element);
                if (map != null) {
                    items.add(CleanupResidue.fromMap(map));
                }
            }
        }
        return items;
    }

    private static @Nullable Long parseFreed(@Nullable Map<String, Object> body) {
        if (body == null) {
            return null;
        }
        var number = JsonTree.number(body, "freed_bytes");
        if (number == null) {
            number = JsonTree.number(body, "bytes_freed");
        }
        return number != null ? number.longValue() : null;
    }

    static String stepLabel(String locale, String step) {
        return MessageCatalogue.format(locale, "system.cleanup.residue.step", Map.of("step", step));
    }
}
