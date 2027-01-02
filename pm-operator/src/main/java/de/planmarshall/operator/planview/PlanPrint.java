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

import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.process.ProcessTree;
import de.planmarshall.operator.AsciiOutput;
import de.planmarshall.operator.ChatRevisionText;
import de.planmarshall.operator.EpicCommand;
import de.planmarshall.operator.OperatorContext;
import de.planmarshall.operator.OperatorStyle;
import de.planmarshall.operator.PlanCommand;
import de.planmarshall.operator.overview.OverviewFormatting;
import de.planmarshall.operator.planview.PlanRoute.Kind;
import de.planmarshall.operator.planview.PlanRoute.Part;

import picocli.CommandLine.Command;

/**
 * Prints a plan into the scrollback: its head, its route with a word beside each sign, and the commands that
 * lead on ({@code doc/design/shared/plan-route.adoc#terminal}). No line is cut: a long one goes on below
 * itself, and its time keeps the right end.
 *
 * @param context    the operator context
 * @param tree       the plan's process
 * @param facts      what is known beside it
 * @param everyStep  whether every step of the process is printed in the place of the route
 * @param depth      how many levels of the route are open, or {@code null} for what is open at first
 * @param tokens     whether the tokens by phase and role follow
 * @param components whether the raw components of the tokens follow
 */
public record PlanPrint(OperatorContext context, ProcessTree tree, PlanFacts facts, boolean everyStep,
@Nullable Integer depth, boolean tokens, boolean components) {

    /** The width of the lines where nothing breaks them, as in a pipe; the time stands at its end. */
    private static final int DEFAULT_COLUMNS = 80;
    /** On a wider terminal the time stays this near to what it belongs to. */
    private static final int MAX_COLUMNS = 100;
    private static final String INDENT = "  ";
    private static final String GAP = "  ";
    private static final String VERB = "plan";
    private static final String REPORT = "report";

    /**
     * @param out the writer of the verb
     */
    public void print(PrintWriter out) {
        var locale = context.clientEnvironment().locale();
        var ascii = AsciiOutput.isConverting(out);
        var ended = PlanEnd.of(tree, null);
        var route = new PlanRoute(tree, facts, ended, context.clock(), locale, ascii);
        printHead(out, PlanHead.of(tree, facts, route, ended, locale, context.clock(), ascii), locale);
        out.println();
        var lines = new ArrayList<Line>();
        (everyStep ? route.allSteps() : route.route()).forEach(part -> collect(lines, part, 1));
        printRoute(out, lines, locale);
        if (tokens || components) {
            out.println();
            PlanTokens.lines(tree, locale, ended != null, components).forEach(line -> out.println(INDENT + line));
        }
        out.println();
        printCommands(out, ended != null, locale);
        out.flush();
    }

    private void printHead(PrintWriter out, PlanHead head, String locale) {
        out.println(PlanViewFormatting.planLabel(tree.title(), tree.planId(), false));
        out.println(INDENT + painted(head.sign()) + " " + head.sentence());
        var below = INDENT.repeat(2);
        head.told().forEach(told -> out.println(below + told));
        if (!head.facts().isEmpty()) {
            out.println(below + String.join(PlanViewFormatting.DOT_SEPARATOR, head.facts()));
        }
        if (tree.pullRequestNumber() != null) {
            var url = tree.pullRequestUrl();
            out.println(below + OperatorStyle.link(context, url, "#" + tree.pullRequestNumber())
                                + (url == null ? "" : " " + PlanViewFormatting.clean(url)));
        }
        var project = PlanViewFormatting.clean(tree.project().displayName());
        out.println(below + (tree.epic() == null
                            ? MessageCatalogue.format(locale, "operator.plan.tree.context", Map.of("project", project))
                            : MessageCatalogue.format(locale, "operator.plan.tree.context_epic",
                            Map.of("project", project, "epic", PlanViewFormatting.clean(tree.epic().title())))));
        var revision = tree.queuedRevision();
        if (revision != null) {
            out.println(below + ChatRevisionText.line(locale, revision, tree.planId()));
        }
        if (!head.command().isEmpty()) {
            out.println(below + head.command());
        }
    }

    /**
     * A line of the route.
     *
     * @param part  what it shows
     * @param level its depth, from 1
     */
    private record Line(Part part, int level) {
    }

    private void collect(List<Line> lines, Part part, int level) {
        if (part.kind() == Kind.DETAIL || part.kind() == Kind.ALL_STEPS) {
            return;
        }
        lines.add(new Line(part, level));
        boolean open = everyStep || (depth == null ? part.open() : level < depth);
        if (open) {
            part.parts().forEach(below -> collect(lines, below, level + 1));
        }
    }

    private void printRoute(PrintWriter out, List<Line> lines, String locale) {
        int known = AsciiOutput.wrapColumns(out);
        int columns = known > 0 ? Math.min(known, MAX_COLUMNS) : DEFAULT_COLUMNS;
        int signs = lines.stream().mapToInt(line -> AsciiOutput.cells(out, line.part().sign().glyph())).max().orElse(1);
        int words = lines.stream().mapToInt(line -> AsciiOutput.cells(out, word(line.part().sign(), locale))).max().orElse(0);
        for (var line : lines) {
            var part = line.part();
            var sign = part.sign();
            var indent = INDENT.repeat(line.level());
            int start = indent.length() + signs + 1 + words + GAP.length();
            var time = part.time();
            int timeColumns = AsciiOutput.cells(out, time);
            int besides = start + (time.isEmpty() ? 0 : timeColumns + GAP.length());
            // Where no width is known a line stays whole, and only the times line up.
            int room = known > 0 ? Math.max(1, columns - besides) : Integer.MAX_VALUE;
            // The word of a step that did not run is its sign's word already.
            var facts = part.facts().equals(word(sign, locale)) ? "" : part.facts();
            var text = AsciiOutput.broken(out, facts.isEmpty() ? part.name() : part.name() + GAP + facts, room);
            var first = text.getFirst();
            out.println(indent + painted(sign) + " ".repeat(signs - AsciiOutput.cells(out, sign.glyph()) + 1)
                                + AsciiOutput.pad(out, word(sign, locale), words) + GAP
                                + (time.isEmpty() ? first
                                : AsciiOutput.pad(out, first, columns - start - timeColumns - GAP.length()) + GAP + time));
            text.subList(1, text.size()).forEach(more -> out.println(" ".repeat(start) + more));
        }
    }

    private void printCommands(PrintWriter out, boolean ended, String locale) {
        var commands = new ArrayList<List<String>>();
        commands.add(everyStep
                            ? List.of(opening(VERB, PlanCommand.class, tree.planId(), "--print"), text(locale, "operator.plan.print.route"))
                            : List.of(opening(VERB, PlanCommand.class, tree.planId(), "--all"), text(locale, "operator.plan.print.all")));
        if (!tokens && !components) {
            commands.add(List.of(opening(VERB, PlanCommand.class, tree.planId(), "--tokens"),
                                text(locale, ended ? "plan.view.tokens_ended" : "plan.view.tokens") + " "
                                                    + PlanViewFormatting.total(locale, tree.tokensSoFar())));
        }
        if (ended) {
            commands.add(List.of(tree.planId().startsWith("-") ? command(VERB, REPORT, "--", tree.planId())
                                : command(VERB, REPORT, tree.planId()), text(locale, "operator.plan.print.report")));
        }
        commands.add(List.of(command("status", "--project", tree.project().projectId()),
                            text(locale, "operator.plan.print.project")));
        if (tree.epic() != null) {
            commands.add(List.of(opening("epic", EpicCommand.class, tree.epic().epicId()), text(locale, "operator.plan.print.epic")));
        }
        int width = commands.stream().mapToInt(row -> AsciiOutput.cells(out, row.getFirst())).max().orElse(0);
        commands.forEach(row -> AsciiOutput.printHanging(out, INDENT + AsciiOutput.pad(out, row.getFirst(), width) + GAP
                            + row.getLast(), INDENT.length() + width + GAP.length()));
    }

    /**
     * The command that opens a plan or an epic. Ids are free: one that equals a subcommand of its verb, or
     * begins with a dash, stands after {@code --}, behind the options, so that it is read as the id
     * ({@code 01-commands.adoc}, {@code find}).
     *
     * @param verb    the verb
     * @param command the class that declares the verb and its subcommands
     * @param id      the id of the plan or the epic
     * @param options the options of the command
     * @return the command as it must be typed
     */
    private static String opening(String verb, Class<?> command, String id, String... options) {
        var words = new ArrayList<String>(List.of(verb));
        if (id.startsWith("-") || isSubcommand(command, id)) {
            words.addAll(List.of(options));
            words.add("--");
            words.add(id);
        } else {
            words.add(id);
            words.addAll(List.of(options));
        }
        return command(words.toArray(String[]::new));
    }

    /** Read from the declaration the parser reads. */
    private static boolean isSubcommand(Class<?> command, String id) {
        return Stream.of(command.getAnnotation(Command.class).subcommands()).map(sub -> sub.getAnnotation(Command.class))
                            .anyMatch(sub -> id.equals(sub.name()) || List.of(sub.aliases()).contains(id));
    }

    private static String command(String... words) {
        return PlanViewFormatting.clean(OverviewFormatting.commandLine(List.of(words)));
    }

    private String painted(RouteSign sign) {
        var role = sign.role();
        return role == null ? sign.glyph() : OperatorStyle.of(context).paint(role, sign.glyph());
    }

    private static String word(RouteSign sign, String locale) {
        var key = sign.wordKey();
        return key == null || key.isEmpty() ? "" : text(locale, key);
    }

    private static String text(String locale, String key) {
        return MessageCatalogue.format(locale, key, Map.of());
    }
}
