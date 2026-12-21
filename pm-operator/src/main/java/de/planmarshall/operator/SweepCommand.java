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
import picocli.CommandLine.Spec;

/**
 * {@code pm-operator sweep}: lists the technical residue the next automatic pass would remove, or
 * runs that pass now with {@code --apply} ({@code 26-cleanup.adoc#t-sweep}).
 */
@Command(name = "sweep", description = "Lists or runs the periodic technical residue sweep.")
public final class SweepCommand implements Callable<Integer> {

    private static final String CLEANUP_API = "/api/v1/system/cleanup";
    private static final String SWEEP_ACTION = "/api/v1/system/actions/sweep";

    @Spec
    CommandSpec spec = CommandSpec.create();

    @Option(names = "--apply", description = "Runs the sweep now")
    boolean apply;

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
        var state = readCleanup(locale);
        return apply ? applySweep(out, locale) : listSweep(out, locale, state);
    }

    private Map<String, Object> readCleanup(String locale) throws IOException {
        var response = context.runtime(true).send(HttpRequest.get(CLEANUP_API));
        if (response.status() != 200) {
            throw new OperatorRefusedException("sweep", response);
        }
        var parsed = JsonTree.asObject(JsonTree.parse(response.bodyText()));
        if (parsed == null) {
            throw new OperatorRefusedException(MessageCatalogue.format(locale,
                                "operator.cleanup.state_no_object", Map.of("verb", "sweep")));
        }
        return parsed;
    }

    private int listSweep(PrintWriter out, String locale, Map<String, Object> state) throws IOException {
        var nextCheck = JsonTree.string(state, "next_check_at");
        out.println(MessageCatalogue.format(locale, "operator.cleanup.sweep_would",
                            Map.of("time", nextCheck != null ? OutputSafety.stripControlSequences(nextCheck) : "")));
        for (var residue : residues(state)) {
            var label = stepLabel(locale, residue.step());
            var figures = new StringBuilder().append(residue.count());
            if (residue.bytes() > 0) {
                figures.append(Glyphs.SEP).append(SystemCommand.formatBytes(locale, residue.bytes()));
            }
            var padding = Math.max(1, 37 - label.length());
            out.println("  " + label + " ".repeat(padding) + figures);
        }
        out.println("  " + MessageCatalogue.format(locale, "operator.cleanup.sweep_apply_hint", Map.of()));
        out.flush();
        return 0;
    }

    private int applySweep(PrintWriter out, String locale) throws IOException {
        var response = context.runtime(true).send(HttpRequest.json("POST", SWEEP_ACTION, "{}"));
        if (response.status() != 200 && response.status() != 202 && response.status() != 204) {
            throw new OperatorRefusedException("sweep --apply", response);
        }
        var body = response.bodyText().isBlank() ? null : JsonTree.asObject(JsonTree.parse(response.bodyText()));
        var items = parseItems(body);
        var freed = parseFreed(body, items);
        var what = new ArrayList<String>(items.size());
        for (var item : items) {
            what.add(item.count() + " " + stepLabel(locale, item.step()));
        }
        var line = MessageCatalogue.format(locale, "operator.cleanup.sweep_done",
                            Map.of("what", String.join(", ", what),
                                                "size", SystemCommand.formatBytes(locale, freed)));
        out.println(OperatorStyle.of(context).paint(Style.Role.DONE, Glyphs.CHECK + " " + line));
        out.flush();
        return 0;
    }

    private static List<CleanupResidue> parseItems(@Nullable Map<String, Object> body) throws IOException {
        var items = new ArrayList<CleanupResidue>();
        if (body == null) {
            return items;
        }
        var array = JsonTree.asArray(body.get("items"));
        if (array == null) {
            array = JsonTree.asArray(body.get("removed"));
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

    private static long parseFreed(@Nullable Map<String, Object> body, List<CleanupResidue> items) {
        long freed = 0L;
        if (body != null) {
            var number = JsonTree.number(body, "freed_bytes");
            if (number == null) {
                number = JsonTree.number(body, "bytes_freed");
            }
            if (number != null) {
                freed = number.longValue();
            }
        }
        if (freed == 0L) {
            freed = items.stream().mapToLong(CleanupResidue::bytes).sum();
        }
        return freed;
    }

    private static List<CleanupResidue> residues(Map<String, Object> state) throws IOException {
        var entries = JsonTree.asArray(state.get("residue"));
        var residues = new ArrayList<CleanupResidue>();
        if (entries != null) {
            for (var entry : entries) {
                var object = JsonTree.asObject(entry);
                if (object != null) {
                    residues.add(CleanupResidue.fromMap(object));
                }
            }
        }
        return residues;
    }

    static String stepLabel(String locale, String step) {
        return MessageCatalogue.format(locale, "system.cleanup.residue.step", Map.of("step", step));
    }

    private static @Nullable String unused() {
        return null;
    }
}
