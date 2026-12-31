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
import java.nio.charset.StandardCharsets;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Callable;

import de.planmarshall.api.MachineApiPaths;
import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.http.HttpResponse;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.overview.NeedsOperatorItem;
import de.planmarshall.api.overview.NeedsOperatorPage;
import de.planmarshall.operator.overview.OverviewFormatting;
import de.planmarshall.operator.overview.OverviewGroup;
import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.Style;

import picocli.CommandLine.Command;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Option;
import picocli.CommandLine.Spec;

/**
 * {@code pm-operator needs}: prints the list of what waits across projects in the order the runtime
 * serves it (UC-PLN-7, CLI-UX-S-04, CLI-UX-P-01).
 */
@Command(name = "needs", description = "Shows what needs operator attention across projects.")
@OperatorVerb
@ReadVerb
public final class NeedsCommand implements Callable<Integer> {

    private final OperatorContext context;

    @Spec
    CommandSpec spec = CommandSpec.create();

    @Option(names = "--json", descriptionKey = "operator.json.option.needs",
                        description = "Prints the needs list as JSON.")
    boolean json;

    @Option(names = "--page", description = "The page of the list to print, 1-based.")
    int page = 1;

    @Option(names = "--all", descriptionKey = "operator.needs.option.all",
                        description = "Prints every page of the list.")
    boolean all;

    NeedsCommand(OperatorContext context) {
        this.context = Objects.requireNonNull(context, "context");
    }

    @Override
    public Integer call() throws IOException {
        var out = spec.commandLine().getOut();
        var client = context.runtime(true);
        var locale = context.clientEnvironment().locale();
        return executeNeeds(client::send, out, locale);
    }

    Integer executeNeeds(RuntimeSender sender, PrintWriter out, String locale) throws IOException {
        if (all && !json) {
            return executeAllPages(sender, out, locale);
        }
        var response = sender.send(HttpRequest.get(pagePath()));
        if (response.status() != 200) {
            throw new OperatorRefusedException("needs", response);
        }

        if (json) {
            out.println(new String(response.body(), StandardCharsets.UTF_8));
            out.flush();
            return 0;
        }

        var list = NeedsOperatorPage.fromJson(response.bodyText());

        if (list.items().isEmpty() && list.total() > 0) {
            // A page past the last one is empty while things still wait: saying that nothing waits
            // would be false, so the line names the page and how much waits.
            out.println(MessageCatalogue.format(locale, "operator.needs.page_beyond",
                                Map.of("page", page, "pages", list.totalPages(), "total", list.total())));
            out.flush();
            return 0;
        }

        printPage(out, list, locale, ordered(list.items()), 1);
        return 0;
    }

    /**
     * Orders the needs in the group order of the overview, so a number names the same need in both
     * lists ({@code CR2-064}).
     *
     * @param items the served items
     * @return the items in group order, stable within a group
     */
    private static List<NeedsOperatorItem> ordered(List<NeedsOperatorItem> items) {
        var order = List.of(OverviewGroup.DECIDE, OverviewGroup.REVIEW, OverviewGroup.UNBLOCK,
                            OverviewGroup.MACHINE);
        var sorted = new ArrayList<>(items);
        sorted.sort(Comparator.comparingInt(item -> order.indexOf(OverviewGroup.of(item.kind()))));
        return sorted;
    }

    private int executeAllPages(RuntimeSender sender, PrintWriter out, String locale) throws IOException {
        var items = new ArrayList<NeedsOperatorItem>();
        var first = readPage(sender, 1);
        items.addAll(first.items());
        var current = first;
        int pageNumber = 1;
        while (current.hasOlder() && !current.items().isEmpty() && pageNumber < current.totalPages()) {
            pageNumber++;
            current = readPage(sender, pageNumber);
            items.addAll(current.items());
        }
        var combined = new NeedsOperatorPage(1, 1, false, false, first.total(), items);
        printPage(out, combined, locale, ordered(items), 1);
        return 0;
    }

    private static NeedsOperatorPage readPage(RuntimeSender sender, int pageNumber) throws IOException {
        var path = pageNumber <= 1 ? MachineApiPaths.NEEDS_OPERATOR
                            : MachineApiPaths.NEEDS_OPERATOR + "?page=" + pageNumber;
        var response = sender.send(HttpRequest.get(path));
        if (response.status() != 200) {
            throw new OperatorRefusedException("needs", response);
        }
        return NeedsOperatorPage.fromJson(response.bodyText());
    }

    private void printPage(PrintWriter out, NeedsOperatorPage list, String locale,
                        List<NeedsOperatorItem> items, int startNumber) {
        var style = OperatorStyle.of(context);
        if (items.isEmpty()) {
            var emptyKey = MessageCatalogue.hasKey(locale, "operator.needs.empty")
                                ? "operator.needs.empty"
                                : "overview.needs.empty";
            out.println(MessageCatalogue.format(locale, emptyKey, Map.of()));
            out.flush();
            context.needsListSession().remember(items, LocalTime.now(context.clock()), all ? 1 : page, all);
            return;
        }

        out.println(style.paint(Style.Role.PLACE,
                            MessageCatalogue.format(locale, "operator.needs.title", Map.of("total", list.total()))));

        var ascii = Glyphs.asciiMode(context.clientEnvironment().buildEnvironment());
        for (var row : OverviewFormatting.printedNeedsRows(items, startNumber, locale, context.clock(),
                            AsciiOutput.room(out), ascii)) {
            out.println(row);
        }
        context.needsListSession().remember(items, LocalTime.now(context.clock()), all ? 1 : page, all);
        if (!all) {
            printShowMore(out, list, locale, style);
        }
        if (context.isConsoleActive()) {
            if (list.hasOlder() && !all) {
                out.println(MessageCatalogue.format(locale, "operator.needs.more_numbered",
                                    Map.of("count", Math.max(1, list.total() - items.size()))));
            } else {
                out.println(MessageCatalogue.format(locale, "operator.needs.numbers_hint", Map.of()));
            }
        } else if (list.hasOlder() && !all) {
            out.println(MessageCatalogue.format(locale, "operator.needs.more_all",
                                Map.of("count", Math.max(1, list.total() - items.size()))));
        }
        out.flush();
    }

    /**
     * Names the end of the loaded pages as one step when the runtime has more
     * ({@code doc/design/shared/needs-and-find.adoc#waits}): a page is never a silent cut.
     *
     * @param out    the command's writer
     * @param page   the page the runtime served
     * @param locale the interface locale
     */
    private static void printShowMore(PrintWriter out, NeedsOperatorPage page, String locale, Style style) {
        if (page.hasOlder()) {
            // The step is actionable: the next page is one option away, never a silent cut.
            out.println(style.paint(Style.Role.MUTED,
                                MessageCatalogue.format(locale, "overview.needs.more", Map.of()) + " "
                                                    + MessageCatalogue.format(locale, "operator.needs.more_hint",
                                                    Map.of("page", page.page() + 1))));
        }
    }

    /**
     * @return the path of the page this run prints, the base endpoint for page 1
     */
    private String pagePath() {
        return page <= 1 ? MachineApiPaths.NEEDS_OPERATOR : MachineApiPaths.NEEDS_OPERATOR + "?page=" + page;
    }

    @FunctionalInterface
    interface RuntimeSender {
        HttpResponse send(HttpRequest request) throws IOException;
    }
}
