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
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.ResourceBundle;
import java.util.concurrent.Callable;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.MachineApiPaths;
import de.planmarshall.api.control.EpicResource;
import de.planmarshall.api.display.Display;
import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.http.HttpResponse;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.overview.NeedsOperatorItem;
import de.planmarshall.api.overview.NeedsOperatorPage;
import de.planmarshall.api.process.EpicProcess;
import de.planmarshall.api.process.EpicProcessPlan;
import de.planmarshall.api.runtime.RuntimeClient;
import de.planmarshall.api.start.EntryKind;
import de.planmarshall.operator.epicview.EpicViewFormatting;
import de.planmarshall.operator.overview.OverviewFormatting;
import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.Style;
import de.planmarshall.operator.tui.TuiLayout;

import picocli.CommandLine.Command;
import picocli.CommandLine.Mixin;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;
import picocli.CommandLine.Spec;

/**
 * {@code pm-operator epic}: inspects, adds, steps, archives, decomposes, watches, or cancels epics
 * (01-commands.adoc, 19-actions.adoc).
 */
@Command(name = "epic", description = "Inspects or controls epics.",
                    subcommands = {
                                        EpicCommand.AddCommand.class,
                                        EpicCommand.NextCommand.class,
                                        EpicCommand.AutoCommand.class,
                                        DecomposeCommand.class,
                                        ReviewCommand.class,
                                        InstructCommand.class,
                                        EpicCommand.ArchiveCommand.class,
                                        EpicCommand.FindingsCommand.class,
                                        EpicCommand.WatchesCommand.class,
                                        EpicCommand.ChatCommand.class,
                                        EpicCommand.CancelCommand.class
                    })
@OperatorVerb
@ReadVerb
public final class EpicCommand implements Callable<Integer> {

    private static final String KIND = "epic";
    private static final String RUNNING = "running";
    private static final String STAGED = "staged";
    private static final String STATE_UNKNOWN = "state.unknown";
    private static final String EPICS_API = "/api/v1/epics/";
    private static final String KEY_PROJECT = "project";
    private static final String KEY_TOKENS = "operator.epic.tokens";
    private static final String GLYPH_CHECK = Glyphs.CHECK + " ";
    private static final String DOT_SEPARATOR = Glyphs.SEP;
    private static final String FMT_LABEL_ROW = "  %-14s %s%n";

    private final OperatorContext context;

    @Spec
    CommandSpec spec = CommandSpec.create();

    @Parameters(index = "0", arity = "0..1", description = "Epic ID")
    @Nullable
    String epicId;

    @Option(names = "--all", description = "Show all details")
    boolean all;

    @Option(names = "--tokens", description = "Show the epic's tokens per plan and its own tasks")
    boolean tokens;

    @Option(names = "--json", descriptionKey = "operator.json.option.epic",
                        description = "Prints the epic as JSON; never opens a view.")
    boolean json;

    EpicCommand(OperatorContext context) {
        this.context = Objects.requireNonNull(context, "context");
    }

    @Override
    public Integer call() throws IOException {
        var out = spec.commandLine().getOut();
        var runtime = context.runtime(true);

        if (json) {
            return epicId != null && !epicId.isBlank() ? showEpicJson(out, runtime) : listJson(out, runtime);
        }
        if (epicId != null && !epicId.isBlank()) {
            var buffer = new StringWriter();
            var code = showEpic(new PrintWriter(buffer), runtime);
            printFitted(out, buffer.toString());
            return code;
        }
        return listRunning(out, runtime);
    }

    /**
     * Prints the epic's rendered lines fitted to 80 columns, so a long title never wraps inside a
     * printed line ({@code 15-overview.adoc#status-tree}).
     *
     * @param out  the command's writer
     * @param text the rendered text
     */
    private void printFitted(PrintWriter out, String text) {
        var ascii = Glyphs.asciiMode(context.clientEnvironment().buildEnvironment());
        for (var line : text.lines().toList()) {
            out.println(OverviewFormatting.fitPrintedLine(line, 80, ascii));
        }
        out.flush();
    }

    /**
     * Prints the needs of the epic (items that name the epic or one of its plans), each with its
     * command, fitted to the 78 columns that leave room for the two-cell indent.
     *
     * @param out     the writer of the tree
     * @param locale  the interface locale
     * @param epicId  the epic
     * @param planIds the epic's plan ids
     */
    private void printNeeds(PrintWriter out, String locale, String epicId, HashSet<String> planIds) {
        var result = collectEpicNeeds(epicId, planIds);
        var ascii = Glyphs.asciiMode(context.clientEnvironment().buildEnvironment());
        for (var row : OverviewFormatting.printedNeedsRows(result.items(), 1, locale, context.clock(), 78, ascii)) {
            out.println("  " + row);
        }
        if (result.failedPage() > 0) {
            out.println("  " + MessageCatalogue.format(locale, "operator.needs.partial",
                                Map.of("loaded", result.items().size(), "page", result.failedPage())));
        }
    }

    private record EpicNeeds(List<NeedsOperatorItem> items, int failedPage) {
    }

    private EpicNeeds collectEpicNeeds(String epicId, HashSet<String> planIds) {
        var matched = new ArrayList<NeedsOperatorItem>();
        int failedPage = 0;
        try {
            var runtime = context.runtime(false);
            int pageNumber = 1;
            boolean more = true;
            while (more) {
                var page = readEpicNeedsPage(runtime, pageNumber);
                if (page == null) {
                    failedPage = pageNumber > 1 ? pageNumber : 0;
                    more = false;
                } else {
                    addEpicNeeds(matched, page, epicId, planIds);
                    if (hasOlderPage(page, pageNumber)) {
                        pageNumber++;
                    } else {
                        more = false;
                    }
                }
            }
        } catch (IOException _) {
            // A runtime without the needs list prints the epic alone.
        }
        return new EpicNeeds(matched, failedPage);
    }

    private static @Nullable NeedsOperatorPage readEpicNeedsPage(RuntimeClient runtime, int pageNumber) {
        var path = pageNumber <= 1 ? MachineApiPaths.NEEDS_OPERATOR
                            : MachineApiPaths.NEEDS_OPERATOR + "?page=" + pageNumber;
        try {
            var response = runtime.send(HttpRequest.get(path));
            if (response.status() != 200) {
                return null;
            }
            return NeedsOperatorPage.fromJson(response.bodyText());
        } catch (IOException | IllegalArgumentException _) {
            return null;
        }
    }

    private static void addEpicNeeds(List<NeedsOperatorItem> matched, NeedsOperatorPage page, String epicId,
                        HashSet<String> planIds) {
        for (var item : page.items()) {
            if (belongsToEpic(item, epicId, planIds)) {
                matched.add(item);
            }
        }
    }

    private static boolean belongsToEpic(NeedsOperatorItem item, String epicId, HashSet<String> planIds) {
        return item.epic() != null && epicId.equals(item.epic().id())
                            || item.plan() != null && planIds.contains(item.plan().id());
    }

    private static boolean hasOlderPage(NeedsOperatorPage page, int pageNumber) {
        return page.hasOlder() && !page.items().isEmpty() && pageNumber < page.totalPages();
    }

    /**
     * Prints the runtime's epic document, passed through (Q-26 of 2026-12-08): the epic resource
     * when the runtime serves one, else its process.
     *
     * @param out     the command's output
     * @param runtime the runtime client
     * @return the exit code
     */
    private int showEpicJson(PrintWriter out, RuntimeClient runtime) throws IOException {
        var response = runtime.send(HttpRequest.get(EPICS_API + OperatorUrlUtil.encodePathSegment(epicId)));
        if (response.status() == 404) {
            response = runtime.send(HttpRequest.get(
                                EPICS_API + OperatorUrlUtil.encodePathSegment(epicId) + "/process"));
        }
        if (response.status() == 200) {
            return printEpicJson(out, response);
        }
        // The body decides what a 404 is, exactly as the human path reads it: the resource is read
        // again so a scope's own refusal is never reported as a missing route. The handler renders
        // a machine-readable run's refusal as the error document, the body-worded 404 included.
        if (response.status() == 404) {
            var resource = runtime.send(HttpRequest.get(EPICS_API + OperatorUrlUtil.encodePathSegment(epicId)));
            if (resource.status() == 200) {
                // The epic appeared between the two reads: it is the document, not a refusal.
                return printEpicJson(out, resource);
            }
            if (new OperatorRefusedException("epic " + epicId, resource).kind()
                                != OperatorRefusedException.Kind.ROUTE_MISSING) {
                // The resource names a refusal of its own; a re-read that is only a missing route
                // keeps the process's coded refusal, which is the one that says what happened.
                response = resource;
            }
        }
        throw new OperatorRefusedException("epic " + epicId, response);
    }

    /**
     * @param out      the command's output
     * @param response the runtime's 200 answer
     * @return the exit code of a document that was printed
     */
    private static int printEpicJson(PrintWriter out, HttpResponse response) {
        out.println(response.bodyText());
        out.flush();
        return 0;
    }

    /**
     * Prints the runtime's running epics document, passed through.
     *
     * @param out     the command's output
     * @param runtime the runtime client
     * @return the exit code
     */
    private static int listJson(PrintWriter out, RuntimeClient runtime) throws IOException {
        var response = runtime.send(HttpRequest.get("/api/v1/epics"));
        if (response.status() != 200) {
            throw new OperatorRefusedException("epic list", response);
        }
        out.println(response.bodyText());
        out.flush();
        return 0;
    }

    private int showEpic(PrintWriter out, RuntimeClient runtime) throws IOException {
        var resource = fetchResource(runtime, epicId);
        if (resource != null) {
            printResource(out, resource, tokens);
            return 0;
        }
        var path = EPICS_API + OperatorUrlUtil.encodePathSegment(epicId) + "/process";
        var response = runtime.send(HttpRequest.get(path));
        if (response.status() == 404) {
            response = runtime.send(HttpRequest.get(EPICS_API + OperatorUrlUtil.encodePathSegment(epicId)));
        }
        if (response.status() == 200) {
            var body = response.bodyText();
            if (body.contains("\"running_plans\"") || body.contains("\"epic_id\"")) {
                try {
                    var epic = EpicProcess.fromJson(body);
                    printEpicProcess(out, epic);
                    return 0;
                } catch (IOException _) {
                    // Not an epic process the parser can read: fall through to print bodyText
                }
            }
            out.println(body);
            out.flush();
            return 0;
        }
        if (response.status() == 404) {
            // The body decides what the 404 is, exactly as for plan <id>.
            return PlanCommand.refuseRead(spec.commandLine().getErr(), context.locale(), KIND, response);
        }
        throw new OperatorRefusedException("epic " + epicId, response);
    }

    private int listRunning(PrintWriter out, RuntimeClient runtime) throws IOException {
        // List running epics
        var response = runtime.send(HttpRequest.get("/api/v1/epics"));
        if (response.status() == 200) {
            var parsed = JsonTree.parse(response.body());
            if (parsed instanceof List<?> list && !list.isEmpty()) {
                ActionSupport.printWorkList(out, MessageCatalogue.format(context.locale(),
                                                        "operator.epic.running_title", Map.of()), "state", list,
                                    OperatorStyle.of(context));
            } else {
                out.println(MessageCatalogue.format(context.clientEnvironment().locale(),
                                    "operator.epic.none_running", Map.of()));
            }
            out.flush();
            return 0;
        }
        throw new OperatorRefusedException("epic list", response);
    }

    private @Nullable EpicResource fetchResource(RuntimeClient runtime, String epicId) {
        try {
            var response = runtime.send(HttpRequest.get(EPICS_API + OperatorUrlUtil.encodePathSegment(epicId)));
            if (response.status() != 200 || !response.bodyText().contains("\"workstreams\"")) {
                return null;
            }
            return EpicResource.fromJson(response.bodyText());
        } catch (IOException | IllegalArgumentException _) {
            return null;
        }
    }

    private void printResource(PrintWriter out, EpicResource epic, boolean tokens) {
        var locale = context.clientEnvironment().locale();
        var style = OperatorStyle.of(context);
        var state = EpicViewFormatting.stateText(locale, epic);
        var stateRole = OperatorStyle.stateRole(epic.state());
        var titlePart = style.paint(Style.Role.PLACE,
                            OverviewFormatting.marked(epic.mark(), OutputSafety.stripControlSequences(epic.epicId()))
                                                + Glyphs.SEP + "epic");
        var head = new StringBuilder(titlePart)
                            .append(Glyphs.SEP).append(stateRole == null ? state : style.paint(stateRole, state))
                            .append(DOT_SEPARATOR).append(EpicViewFormatting.modeText(locale, epic))
                            .append(DOT_SEPARATOR)
                            .append(EpicViewFormatting.atOnce(locale, epic.running(), epic.scope()));
        if (epic.findings().newCount() > 0) {
            var needs = MessageCatalogue.format(locale, "operator.actions.epic.needs_you", Map.of())
                                + ": " + epic.findings().newCount();
            head.append(DOT_SEPARATOR).append(style.paint(Style.Role.ATTENTION, needs));
        }
        out.println(head);
        var ctxLabel = MessageCatalogue.format(locale, "operator.plan.tree.context",
                            Map.of(KEY_PROJECT, OverviewFormatting.marked(epic.projectMark(),
                                                OutputSafety.stripControlSequences(epic.projectId()))));
        var hintLabel = MessageCatalogue.format(locale, "operator.plan.tree.hint_project",
                            Map.of(KEY_PROJECT, OutputSafety.stripControlSequences(epic.projectId())));
        var ctxLine = String.format("  %-44s %s", ctxLabel, hintLabel);
        ctxLine = OperatorStyle.highlight(ctxLine, ctxLabel, Style.Role.MUTED, style, 0);
        out.println(OperatorStyle.highlight(ctxLine, hintLabel, Style.Role.MUTED, style,
                            ctxLine.lastIndexOf(hintLabel)));
        var planIds = new HashSet<String>();
        for (var workstream : epic.workstreams()) {
            for (var row : workstream.rows()) {
                planIds.add(row.planId());
            }
        }
        printNeeds(out, locale, epic.epicId(), planIds);
        printWorkstreams(out, locale, epic, style);
        printSources(out, locale, epic, style);
        printLandings(out, locale, epic, style);
        printRegisters(out, locale, epic, style);
        var tokensLabel = MessageCatalogue.format(locale, KEY_TOKENS, Map.of());
        var tokensRow = String.format("  %s %s%n", tokensLabel,
                            EpicViewFormatting.tokensText(locale, epic.tokens(), planCount(epic)));
        out.print(OperatorStyle.highlight(tokensRow, tokensLabel, Style.Role.PLACE, style, 0));
        printEvents(out, locale, epic, style);
        if (tokens) {
            printTokens(out, locale, epic, style);
        }
        out.flush();
    }

    private void printWorkstreams(PrintWriter out, String locale, EpicResource epic, Style style) {
        for (var workstream : epic.workstreams()) {
            var wsHeader = OutputSafety.stripControlSequences(workstream.id()) + " "
                                + OutputSafety.stripControlSequences(workstream.name());
            out.println("  " + style.paint(Style.Role.PLACE, wsHeader) + "   "
                                + style.paint(Style.Role.MUTED,
                                EpicViewFormatting.countsText(locale, workstream.rows())));
            for (var row : workstream.rows()) {
                var status = EpicViewFormatting.statusText(locale, row);
                var statusRole = OperatorStyle.stateRole(EpicViewFormatting.statusKey(row.status()));
                var statusWidth = AsciiOutput.text(context, status).length();
                var line = new StringBuilder("    ")
                                    .append(status)
                                    .append(" ".repeat(Math.max(1, 19 - statusWidth)))
                                    .append(OutputSafety.stripControlSequences(row.planId()));
                if (row.pullRequestNumber() != null) {
                    line.append("   ").append(style.paint(Style.Role.MUTED, "#" + row.pullRequestNumber()));
                }
                if (STAGED.equals(EpicViewFormatting.statusKey(row.status()))) {
                    line.append("   ").append(style.paint(Style.Role.MUTED,
                                        EpicViewFormatting.waitText(locale, row, epic.running(), epic.scope())));
                }
                out.println(OperatorStyle.highlight(line.toString(), status, statusRole, style, 0));
            }
        }
    }

    private void printSources(PrintWriter out, String locale, EpicResource epic, Style style) {
        if (!epic.sources().isEmpty()) {
            var label = MessageCatalogue.format(locale, "operator.epic.sources", Map.of());
            var row = String.format(FMT_LABEL_ROW, label,
                                String.join(", ", epic.sources().stream()
                                                    .map(OutputSafety::stripControlSequences).toList()));
            out.print(OperatorStyle.highlight(row, label, Style.Role.PLACE, style, 0));
        }
    }

    private void printLandings(PrintWriter out, String locale, EpicResource epic, Style style) {
        if (epic.landings() == 0) {
            return;
        }
        var label = MessageCatalogue.format(locale, "operator.epic.landings", Map.of());
        var header = String.format("  %-14s %d%n", label, epic.landings());
        out.print(OperatorStyle.highlight(header, label, Style.Role.PLACE, style, 0));
        for (var workstream : epic.workstreams()) {
            for (var row : workstream.rows()) {
                if (row.pullRequestNumber() != null) {
                    out.println("    " + OutputSafety.stripControlSequences(row.planId()) + "   "
                                        + style.paint(Style.Role.MUTED, "#" + row.pullRequestNumber()));
                }
            }
        }
    }

    private void printRegisters(PrintWriter out, String locale, EpicResource epic, Style style) {
        var findingsLabel = MessageCatalogue.format(locale, "operator.epic.findings", Map.of());
        var findingsRow = String.format(FMT_LABEL_ROW, findingsLabel,
                            MessageCatalogue.format(locale, "operator.epic.findings_line", Map.of(
                                                "counts", EpicViewFormatting.registerCounts(locale, epic.findings(), "findings"),
                                                "epic", OutputSafety.stripControlSequences(epic.epicId()))));
        var paintedFindings = OperatorStyle.highlight(findingsRow, findingsLabel, Style.Role.PLACE, style, 0);
        if (epic.findings().newCount() > 0) {
            paintedFindings = OperatorStyle.highlight(paintedFindings,
                                String.valueOf(epic.findings().newCount()), Style.Role.ATTENTION, style,
                                findingsLabel.length());
        }
        out.print(paintedFindings);
        var watchesLabel = MessageCatalogue.format(locale, "operator.epic.watches", Map.of());
        var watchesRow = String.format(FMT_LABEL_ROW, watchesLabel,
                            MessageCatalogue.format(locale, "operator.epic.watches_line", Map.of(
                                                "counts", EpicViewFormatting.registerCounts(locale, epic.watches(), "watches"),
                                                "epic", OutputSafety.stripControlSequences(epic.epicId()))));
        out.print(OperatorStyle.highlight(watchesRow, watchesLabel, Style.Role.PLACE, style, 0));
    }

    private void printEvents(PrintWriter out, String locale, EpicResource epic, Style style) {
        if (epic.events().isEmpty()) {
            return;
        }
        var label = MessageCatalogue.format(locale, "operator.epic.events", Map.of());
        var header = String.format(FMT_LABEL_ROW, label,
                            MessageCatalogue.format(locale, "operator.actions.epic.events", Map.of()));
        out.print(OperatorStyle.highlight(header, label, Style.Role.PLACE, style, 0));
        int shown = 0;
        for (var event : epic.events()) {
            if (shown++ == 10) {
                out.println("    " + style.paint(Style.Role.MUTED, MessageCatalogue.format(locale,
                                    "operator.epic.event_more", Map.of("count", epic.events().size() - 10))));
                break;
            }
            var time = OutputSafety.stripControlSequences(Display.eventTime(event.at(), context.clock()));
            out.println("    " + style.paint(Style.Role.MUTED, time) + "  "
                                + OutputSafety.stripControlSequences(event.text()));
        }
    }

    private void printTokens(PrintWriter out, String locale, EpicResource epic, Style style) {
        out.println("  " + style.paint(Style.Role.PLACE, MessageCatalogue.format(locale, KEY_TOKENS, Map.of())));
        for (var plan : epic.tokens().plans()) {
            var planWord = MessageCatalogue.format(locale, "common.kind.plan", Map.of());
            out.printf("    %s %s  %s%n", planWord,
                                OutputSafety.stripControlSequences(plan.planId()),
                                EpicViewFormatting.tokenFigure(locale, plan.figure()));
        }
        out.printf("    %-34s %s%n", MessageCatalogue.format(locale, "overview.epic.tokens_own", Map.of()),
                            EpicViewFormatting.tokenFigure(locale, epic.tokens().own()));
        out.printf("    %-34s %s%n", MessageCatalogue.format(locale, KEY_TOKENS, Map.of()),
                            EpicViewFormatting.tokenFigure(locale, epic.tokens().total()));
    }

    private static int planCount(EpicResource epic) {
        var plans = new HashSet<String>();
        for (var workstream : epic.workstreams()) {
            for (var row : workstream.rows()) {
                plans.add(row.planId());
            }
        }
        return plans.size();
    }

    private void printEpicProcess(PrintWriter out, EpicProcess epic) {
        var locale = context.clientEnvironment().locale();
        var style = OperatorStyle.of(context);
        var project = OutputSafety.stripControlSequences(epic.project());
        var cleanEpicId = OutputSafety.stripControlSequences(epic.epicId());
        var epicTitle = OutputSafety.stripControlSequences(Display.title(locale, epic.title(), epic.epicId()));
        var projectName = OverviewFormatting.marked(epic.projectMark(), project);
        out.println(style.paint(Style.Role.PLACE, projectName + " " + Glyphs.CHEVRON + " "
                            + OverviewFormatting.marked(epic.mark(), epicTitle)));

        var state = OutputSafety.stripControlSequences(epicStateWord(locale, epic.state()));
        var stateRole = OperatorStyle.stateRole(epic.state());
        var counts = MessageCatalogue.format(locale, "overview.epic.plans",
                            Map.of(RUNNING, epic.runningPlans().size(), STAGED, epic.stagedPlans().size()));
        var epicKind = MessageCatalogue.format(locale, "common.kind.epic", Map.of());
        out.printf("%s" + Glyphs.SEP + "%s" + Glyphs.SEP + "%s" + Glyphs.SEP + "%s%n", cleanEpicId, epicKind,
                            stateRole == null ? state : style.paint(stateRole, state), counts);

        var ctxLabel = MessageCatalogue.format(locale, "operator.plan.tree.context", Map.of(KEY_PROJECT, projectName));
        var hintLabel = MessageCatalogue.format(locale, "operator.plan.tree.hint_project",
                            Map.of(KEY_PROJECT, project));
        var ctxLine = String.format("  %-48s %s", ctxLabel, hintLabel);
        ctxLine = OperatorStyle.highlight(ctxLine, ctxLabel, Style.Role.MUTED, style, 0);
        out.println(OperatorStyle.highlight(ctxLine, hintLabel, Style.Role.MUTED, style,
                            ctxLine.lastIndexOf(hintLabel)));

        var planIds = new HashSet<String>();
        for (var plan : epic.runningPlans()) {
            planIds.add(plan.planId());
        }
        for (var plan : epic.stagedPlans()) {
            planIds.add(plan.planId());
        }
        printNeeds(out, locale, cleanEpicId, planIds);
        printPlanGroup(out, locale, style, epic.runningPlans(), true);
        printPlanGroup(out, locale, style, epic.stagedPlans(), false);

        var reviewTitle = MessageCatalogue.format(locale, "epic.review.title", Map.of());
        var reviewStatus = MessageCatalogue.format(locale,
                            epic.reviewReady() ? "epic.review.ready" : "epic.review.not_ready", Map.of());
        out.printf("  %s: %s%n", reviewTitle,
                            style.paint(epic.reviewReady() ? Style.Role.DONE : Style.Role.ATTENTION, reviewStatus));

        printAlongsideLandings(out, locale, style, epic.alongsideLandings());

        out.flush();
    }

    private void printPlanGroup(PrintWriter out, String locale, Style style,
                        List<EpicProcessPlan> plans, boolean running) {
        var titleKey = running ? "epic.plans.running" : "epic.plans.staged";
        var noneText = MessageCatalogue.format(locale, "epic.plans.none", Map.of());
        out.println("  " + style.paint(Style.Role.PLACE,
                            MessageCatalogue.format(locale, titleKey, Map.of()) + ":"));
        if (plans.isEmpty()) {
            out.println("    " + style.paint(Style.Role.MUTED, noneText));
            return;
        }
        var ascii = Glyphs.asciiMode(context.clientEnvironment().buildEnvironment());
        var stateWord = encoded(Display.word(locale, "plan", running ? RUNNING : STAGED), ascii);
        var glyph = running ? Glyphs.RUNNING : Glyphs.PLANNED;
        var glyphText = encoded(glyph, ascii);
        for (var plan : plans) {
            var rawTitle = OutputSafety.stripControlSequences(
                                Display.title(locale, plan.title(), plan.planId()));
            var phase = encoded(OutputSafety.stripControlSequences(
                                phaseWord(locale, plan.currentPhase())), ascii);
            var pState = encoded(OutputSafety.stripControlSequences(
                                planStateWord(locale, plan.phaseState())), ascii);
            var pRole = OperatorStyle.stateRole(plan.phaseState());
            int fixed = 4 + TuiLayout.displayWidth(glyphText) + 1
                                + Math.max(9, TuiLayout.displayWidth(stateWord)) + 1 + 1
                                + TuiLayout.displayWidth(phase) + TuiLayout.displayWidth(Glyphs.SEP)
                                + TuiLayout.displayWidth(pState);
            int titleWidth = Math.max(1, 80 - fixed);
            var planTitle = OverviewFormatting.fitPrintedLine(rawTitle, titleWidth, ascii);
            int fieldWidth = Math.min(25, titleWidth);
            var titleField = planTitle + " ".repeat(Math.max(0, fieldWidth - TuiLayout.displayWidth(planTitle)));
            var row = String.format("    %s %-9s %s %s%s%s",
                                glyphText, stateWord, titleField, phase, Glyphs.SEP,
                                pRole == null ? pState : style.paint(pRole, pState));
            out.println(running
                                ? OperatorStyle.highlight(row, glyphText, Style.Role.RUNNING, style, 0)
                                : row);
        }
    }

    private static String encoded(String text, boolean ascii) {
        return ascii ? Glyphs.ascii(text) : text;
    }

    private void printAlongsideLandings(PrintWriter out, String locale, Style style, List<String> landings) {
        if (landings.isEmpty()) {
            return;
        }
        out.println("  " + style.paint(Style.Role.PLACE,
                            MessageCatalogue.format(locale, "overview.group.alongside", Map.of()) + ":"));
        for (var landing : landings) {
            out.println("    " + style.paint(Style.Role.DONE,
                                Glyphs.CHECK + " " + OutputSafety.stripControlSequences(landingTitle(locale, landing))));
        }
    }

    private static String epicStateWord(String locale, @Nullable String state) {
        if (state == null || state.isBlank()) {
            return MessageCatalogue.format(locale, STATE_UNKNOWN, Map.of());
        }
        try {
            return Display.word(locale, "epic", state);
        } catch (IllegalArgumentException _) {
            return MessageCatalogue.format(locale, STATE_UNKNOWN, Map.of());
        }
    }

    private static String phaseWord(String locale, @Nullable String phase) {
        if (phase == null || phase.isBlank()) {
            return MessageCatalogue.format(locale, STATE_UNKNOWN, Map.of());
        }
        try {
            return Display.word(locale, "phase", phase);
        } catch (IllegalArgumentException _) {
            return MessageCatalogue.format(locale, STATE_UNKNOWN, Map.of());
        }
    }

    private static String planStateWord(String locale, @Nullable String state) {
        if (state == null || state.isBlank()) {
            return MessageCatalogue.format(locale, STATE_UNKNOWN, Map.of());
        }
        try {
            return Display.word(locale, "plan", state);
        } catch (IllegalArgumentException _) {
            return MessageCatalogue.format(locale, STATE_UNKNOWN, Map.of());
        }
    }

    static String landingTitle(String locale, @Nullable String landing) {
        if (landing == null || landing.isBlank()) {
            return Display.title(locale, null, null);
        }
        var parts = landing.split(DOT_SEPARATOR, 2);
        var title = Display.title(locale, null, parts[0]);
        if (parts.length > 1) {
            var state = landingStateWord(locale, parts[1]);
            return title + DOT_SEPARATOR + state;
        }
        return title;
    }

    private static String landingStateWord(String locale, String state) {
        if (MessageCatalogue.hasKey(locale, "state.landing." + state)) {
            return Display.word(locale, "landing", state);
        }
        if (MessageCatalogue.hasKey(locale, "state.task." + state)) {
            return Display.word(locale, "task", state);
        }
        return Display.word(locale, "landing", state);
    }

    @Command(name = "add", description = "Starts an epic from its sources or adopts one.")
    @OperatorVerb
    static final class AddCommand implements Callable<Integer> {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        @Mixin
        ActionSupport.CommonAddOptions common = new ActionSupport.CommonAddOptions();

        @Option(names = "--adopt", description = "Adopt an existing epic from the ledger")
        @Nullable
        String adopt;

        @Option(names = "--document", description = "Input documents")
        List<String> documents = new ArrayList<>();

        @Option(names = "--by-others", description = "The documents are written by others")
        boolean byOthers;

        @Option(names = "--issue", description = "Input issue URL or number")
        List<String> issues = new ArrayList<>();

        @Option(names = "--copy", description = "Copy input documents")
        boolean copy;

        @Option(names = "--move", description = "Move input documents")
        boolean move;

        @Option(names = "--no-input", description = "Stop on missing required input")
        boolean noInput;

        @Option(names = "--entry", description = "Continue starting an open entry")
        @Nullable
        String entryId;

        @Option(names = "--instruction", description = "The words of 'draft again' for the decomposition")
        @Nullable
        String instruction;

        AddCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public Integer call() throws IOException {
            context.gate().verify();
            var answers = new StartAnswers()
                                .withProject(common.project)
                                .withDescription(common.description);
            answers.title = common.title;
            answers.id = common.id;
            answers.adopt = adopt;
            answers.documents.addAll(documents);
            answers.byOthers = byOthers;
            answers.issues.addAll(issues);
            answers.copy = copy;
            answers.move = move;
            answers.noInput = noInput;
            answers.entryId = entryId;
            answers.instruction = instruction;
            return StartDialogue.run(context, spec.commandLine().getOut(), spec.commandLine().getErr(),
                                EntryKind.EPIC, answers);
        }
    }

    /**
     * {@code epic next}: reads the epic and starts its next plan, asking to raise the scope by one
     * when no plan is launchable and the scope is full or the count of running plans is unknown
     * (19-actions.adoc). It takes the one decision path of the menu's {@code next}; the flags answer
     * the question, and the option descriptions come from the catalogue.
     */
    @Command(name = "next", description = "Advances or plans the next workstream/plan.")
    @OperatorVerb
    static final class NextCommand implements Callable<Integer> {
        private static final String OPTION_KEY = "control.epic.next.option.";

        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        @Parameters(index = "0", description = "Epic ID")
        String epicId = "";

        @Option(names = "--raise-scope", descriptionKey = OPTION_KEY + "raise_scope",
                            description = "When the scope is full, answer yes")
        boolean raiseScope;

        @Option(names = "--no-raise", descriptionKey = OPTION_KEY + "no_raise",
                            description = "When the scope is full, answer no")
        boolean noRaise;

        @Option(names = "--no-input", descriptionKey = OPTION_KEY + "no_input",
                            description = "Ask nothing")
        boolean noInput;

        NextCommand(OperatorContext context) {
            this.context = context;
        }

        /**
         * Takes the verb's specification and gives its options their descriptions from the catalogue,
         * in the operator's locale.
         *
         * @param built the specification picocli built for the verb
         */
        @Spec
        void bindSpec(CommandSpec built) {
            this.spec = built;
            built.resourceBundle(new CatalogueBundle(context.clientEnvironment().locale(), optionKeys()));
        }

        /**
         * The catalogue keys of the option descriptions, read from the verb's {@code @Option}
         * declarations, so an option added with a description key enters the catalogue bundle
         * without a second list to keep in step.
         *
         * @return the description keys of the options, in declaration order
         */
        static List<String> optionKeys() {
            return Arrays.stream(NextCommand.class.getDeclaredFields())
                                .map(field -> field.getAnnotation(Option.class))
                                .filter(Objects::nonNull)
                                .map(Option::descriptionKey)
                                .filter(key -> !key.isEmpty())
                                .toList();
        }

        @Override
        public Integer call() throws IOException {
            context.gate().verify();
            if (ActionSupport.contradicts(context, spec, raiseScope, noRaise, ActionSupport.FlagPair.RAISE)) {
                return ActionSupport.EXIT_USAGE;
            }
            return WorkActionDialogue.next(context, spec.commandLine().getOut(), epicId, answer(), noInput);
        }

        /** The answer the flags give to raising the scope: yes, no, or {@code null} to ask. */
        private @Nullable Boolean answer() {
            if (raiseScope) {
                return Boolean.TRUE;
            }
            return noRaise ? Boolean.FALSE : null;
        }
    }

    /**
     * The texts of a verb's options, read from the message catalogue in one locale, as the resource
     * bundle picocli renders the help from. It is a plain {@link ResourceBundle}, not a
     * {@link java.util.ListResourceBundle} that GraalVM would look up at run time.
     */
    static final class CatalogueBundle extends ResourceBundle {
        private final Map<String, String> contents;

        CatalogueBundle(String locale, List<String> keys) {
            var values = new LinkedHashMap<String, String>();
            for (var key : keys) {
                if (MessageCatalogue.hasKey(locale, key)) {
                    values.put(key, MessageCatalogue.format(locale, key, Map.of()));
                }
            }
            contents = Map.copyOf(values);
        }

        @Override
        protected Object handleGetObject(String key) {
            return contents.get(key);
        }

        @Override
        public Enumeration<String> getKeys() {
            return Collections.enumeration(contents.keySet());
        }
    }

    @Command(name = "auto", description = "Configures epic automatic execution.")
    @OperatorVerb
    static final class AutoCommand implements Callable<Integer> {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        @Parameters(index = "0", description = "Epic ID")
        String epicId = "";

        @Parameters(index = "1", arity = "0..1", description = "on|off")
        @Nullable
        String mode;

        @Option(names = "--common-files", description = "Max common files allowed")
        @Nullable
        Integer commonFiles;

        AutoCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public Integer call() throws IOException {
            context.gate().verify();
            var out = spec.commandLine().getOut();
            var payload = new LinkedHashMap<String, Object>();
            if (mode != null) {
                payload.put("enabled", "on".equalsIgnoreCase(mode));
            }
            if (commonFiles != null) {
                payload.put("common_files", commonFiles);
            }
            var path = EPICS_API + OperatorUrlUtil.encodePathSegment(epicId) + "/auto";
            var response = context.runtime(true).send(
                                HttpRequest.json("POST", path, JsonTree.write(payload)));
            if (response.status() == 200 || response.status() == 202) {
                var style = OperatorStyle.of(context);
                if (commonFiles != null) {
                    out.println(style.paint(Style.Role.DONE, GLYPH_CHECK + MessageCatalogue.format(
                                        context.clientEnvironment().locale(), "operator.epic.auto_common_files",
                                        Map.of("epic", OutputSafety.stripControlSequences(epicId),
                                                            "count", commonFiles))));
                } else {
                    out.println(style.paint(Style.Role.DONE, GLYPH_CHECK + MessageCatalogue.format(
                                        context.clientEnvironment().locale(), "operator.epic.auto_mode",
                                        Map.of("epic", OutputSafety.stripControlSequences(epicId),
                                                            "mode", OutputSafety.stripControlSequences(mode)))));
                }
                out.flush();
                return 0;
            }
            throw new OperatorRefusedException("epic auto", response);
        }
    }

    @Command(name = "archive", description = "Archives an ended epic.")
    @OperatorVerb
    static final class ArchiveCommand implements Callable<Integer> {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        @Parameters(index = "0", description = "Epic ID")
        String epicId = "";

        ArchiveCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public Integer call() throws IOException {
            context.gate().verify();
            var out = spec.commandLine().getOut();
            var path = EPICS_API + OperatorUrlUtil.encodePathSegment(epicId) + "/archive";
            var response = context.runtime(true).send(HttpRequest.json("POST", path, "{}"));
            if (response.status() == 200 || response.status() == 204) {
                out.println(OperatorStyle.of(context).paint(Style.Role.DONE,
                                    GLYPH_CHECK + MessageCatalogue.format(context.clientEnvironment().locale(),
                                                        "operator.epic.archived",
                                                        Map.of("epic", OutputSafety.stripControlSequences(epicId)))));
                out.flush();
                return 0;
            }
            throw new OperatorRefusedException("epic archive", response);
        }
    }

    @Command(name = "findings", description = "Displays findings across the epic's plans.")
    @OperatorVerb
    @ReadVerb
    static final class FindingsCommand implements Callable<Integer> {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        @Parameters(index = "0", description = "Epic ID")
        String epicId = "";

        FindingsCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public Integer call() throws IOException {
            var out = spec.commandLine().getOut();
            if (context.isInteractiveTerminal()) {
                return ReviewDialogue.run(context, out, epicId, "findings", false);
            }
            var endpoint = EPICS_API + OperatorUrlUtil.encodePathSegment(epicId) + "/findings";
            var response = context.runtime(true).send(HttpRequest.get(endpoint));
            if (response.status() == 200) {
                out.println(response.bodyText());
                out.flush();
                return 0;
            }
            throw new OperatorRefusedException("epic findings", response);
        }
    }

    @Command(name = "watches", description = "Displays watches/listeners on an epic.")
    @OperatorVerb
    @ReadVerb
    static final class WatchesCommand implements Callable<Integer> {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        @Parameters(index = "0", description = "Epic ID")
        String epicId = "";

        WatchesCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public Integer call() throws IOException {
            var out = spec.commandLine().getOut();
            if (context.isInteractiveTerminal()) {
                return ReviewDialogue.run(context, out, epicId, "watches", false);
            }
            var endpoint = EPICS_API + OperatorUrlUtil.encodePathSegment(epicId) + "/watches";
            var response = context.runtime(true).send(HttpRequest.get(endpoint));
            if (response.status() == 200) {
                out.println(response.bodyText());
                out.flush();
                return 0;
            }
            throw new OperatorRefusedException("epic watches", response);
        }
    }

    @Command(name = "chat", description = "Chats with the epic's planning role.")
    @OperatorVerb
    static final class ChatCommand implements Callable<Integer> {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        @Parameters(index = "0", description = "Epic ID")
        String epicId = "";

        @Option(names = "--no-input", description = "Ask nothing")
        boolean noInput;

        ChatCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public Integer call() throws IOException {
            return ActionSupport.chat(context, spec, KIND, epicId, noInput);
        }
    }

    @Command(name = "cancel", description = "Cancels an epic.")
    @OperatorVerb
    static final class CancelCommand implements Callable<Integer> {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        @Mixin
        ActionSupport.TerminationOptions options = new ActionSupport.TerminationOptions();

        @Option(names = "--with-plans", description = "Cancel child plans as well")
        boolean withPlans;

        @Option(names = "--without-plans", description = "Leave child plans running")
        boolean withoutPlans;

        CancelCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public Integer call() throws IOException {
            context.gate().verify();
            if (ActionSupport.contradicts(context, spec, options.closePr, options.keepPr,
                                ActionSupport.FlagPair.PULL_REQUEST)
                                || ActionSupport.contradicts(context, spec, withPlans, withoutPlans,
                                ActionSupport.FlagPair.PLANS)) {
                return ActionSupport.EXIT_USAGE;
            }
            var out = spec.commandLine().getOut();
            var effectiveReason = options.reason;
            if (effectiveReason == null || effectiveReason.isBlank()) {
                if (options.noInput) {
                    out.println(MessageCatalogue.format(context.clientEnvironment().locale(),
                                        "operator.epic.cancel_reason_required", Map.of()));
                    out.flush();
                    return 3;
                }
                effectiveReason = "Cancelled by operator";
            }
            var payload = new LinkedHashMap<String, Object>();
            payload.put("reason", effectiveReason);
            payload.put("with_plans", !withoutPlans);

            var path = EPICS_API + OperatorUrlUtil.encodePathSegment(options.id != null ? options.id : "") + "/cancel";
            var response = context.runtime(true).send(HttpRequest.json("POST", path, JsonTree.write(payload)));
            if (response.status() == 200 || response.status() == 202) {
                out.println(OperatorStyle.of(context).paint(Style.Role.DONE,
                                    GLYPH_CHECK + MessageCatalogue.format(context.clientEnvironment().locale(),
                                                        "operator.epic.cancelled",
                                                        Map.of("epic", OutputSafety.stripControlSequences(
                                                                            options.id != null ? options.id : "")))));
                out.flush();
                return 0;
            }
            throw new OperatorRefusedException("epic cancel", response);
        }
    }
}
