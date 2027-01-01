/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator.planview;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.process.LeafTask;
import de.planmarshall.api.process.ProcessNode;
import de.planmarshall.api.process.ProcessTree;
import de.planmarshall.api.report.TokenFormat;
import lombok.experimental.UtilityClass;

/**
 * A plan's tokens by phase and by role, as {@code t} shows and {@code plan --tokens} prints them
 * ({@code doc/design/shared/plan-view.adoc#tokens}).
 */
@UtilityClass
final class PlanTokens {

    private static final String INDENT = "  ";

    /**
     * @param tree       the plan's process
     * @param locale     the interface locale
     * @param ended      whether the plan has ended
     * @param components whether the raw components of the total are written too
     * @return the lines: the total, then by phase and by role, or that no breakdown is known yet (CR2-001)
     */
    List<String> lines(ProcessTree tree, String locale, boolean ended, boolean components) {
        var tokens = tree.tokensSoFar();
        var lines = new ArrayList<String>();
        lines.add(text(locale, ended ? "plan.view.tokens_ended" : "plan.view.tokens") + " " + PlanViewFormatting.split(locale, tokens));
        var coverage = PlanViewFormatting.coverage(locale, tokens);
        if (!coverage.isEmpty()) {
            lines.add(coverage);
        }
        var byRole = new TreeMap<String, Long>();
        var byPhase = new ArrayList<String>();
        for (var node : RouteNode.of(tree.nodes())) {
            var served = new LinkedHashMap<String, LeafTask>();
            tree.nodes().stream().filter(entry -> node.is(entry.nodeId())).forEach(entry -> collect(entry, served));
            var tasks = served.values();
            long total = tasks.stream().mapToLong(LeafTask::tokensSoFar).sum();
            if (total > 0) {
                byPhase.add(figure(node.name(), total, tokens.floor(), locale));
            }
            tasks.stream().filter(task -> task.tokensSoFar() > 0)
                                .forEach(task -> byRole.merge(PlanViewFormatting.clean(task.role()), task.tokensSoFar(), Long::sum));
        }
        if (byPhase.isEmpty()) {
            lines.add(text(locale, "plan.view.tokens_detail_waiting"));
        } else {
            lines.add(text(locale, "operator.plan.tokens.by_phase"));
            lines.addAll(byPhase);
            lines.add(text(locale, "operator.plan.tokens.by_role"));
            byRole.forEach((role, total) -> lines.add(figure(role, total, tokens.floor(), locale)));
        }
        if (components && !tokens.noneYet() && !tokens.notMeasured()) {
            lines.add(MessageCatalogue.format(locale, "operator.plan.tokens.components", Map.of(
                                "input", TokenFormat.formatTokens(tokens.input(), tokens.floor(), locale),
                                "output", TokenFormat.formatTokens(tokens.output(), tokens.floor(), locale))));
        }
        return lines;
    }

    /** A phase and its re-entry can name the same task, which has used its tokens once. */
    private static void collect(ProcessNode node, Map<String, LeafTask> tasks) {
        node.leafTasks().forEach(task -> tasks.putIfAbsent(task.taskId(), task));
        node.subNodes().forEach(sub -> collect(sub, tasks));
    }

    private static String figure(String name, long total, boolean floor, String locale) {
        return INDENT + name + INDENT + TokenFormat.formatTokens(total, floor, locale);
    }

    private static String text(String locale, String key) {
        return MessageCatalogue.format(locale, key, Map.of());
    }
}
