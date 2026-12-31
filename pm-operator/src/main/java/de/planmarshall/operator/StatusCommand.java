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
import java.time.Clock;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Callable;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.MachineApiPaths;
import de.planmarshall.api.display.Display;
import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.http.HttpResponse;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.overview.ActiveEpicSummary;
import de.planmarshall.api.overview.ActivePlanSummary;
import de.planmarshall.api.overview.AlongsideLanding;
import de.planmarshall.api.overview.EndedWorkItem;
import de.planmarshall.api.overview.EndedWorkPage;
import de.planmarshall.api.overview.NeedsOperatorItem;
import de.planmarshall.api.overview.NeedsOperatorPage;
import de.planmarshall.api.overview.ProjectDetailResponse;
import de.planmarshall.api.overview.ProjectOverviewResponse;
import de.planmarshall.api.overview.ProjectSummary;
import de.planmarshall.api.runtime.RuntimeClient;
import de.planmarshall.api.runtime.RuntimeRecord;
import de.planmarshall.api.runtime.RuntimeUnavailableException;
import de.planmarshall.operator.overview.OverviewFormatting;
import de.planmarshall.operator.planview.PlanViewFormatting;
import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.Style;
import de.planmarshall.operator.tui.TuiLayout;

import picocli.CommandLine.Command;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Option;
import picocli.CommandLine.Spec;

/**
 * {@code pm-operator status}: prints the runtime status and overview tree of running projects,
 * plans, and epics from {@code GET /api/v1/status} and {@code GET /api/v1/projects}.
 * Never starts the runtime and writes nothing.
 * <p>
 * The class carried a class-wide {@code java:S2583} suppression for the keys
 * {@code AaJMMrflnXSA1tbH3ZNQ} and {@code AaJMMrflnXSA1tbH3ZNR}, whose conditions Sonar reported
 * without a line (PLAN-245). The null flow the declared types hid here is the project detail a node
 * may not get: the local that holds it now declares that null, so the guard that reads it stays a
 * guard, and the keys no longer rest on a class-wide suppression.
 */
@Command(name = "status", description = "Shows the runtime status; never starts the runtime.")
@ReadVerb
final class StatusCommand implements Callable<Integer>, ChecksItsLine {

    /** The option path the refusals of the ended read name. */
    private static final String ENDED_READ = "status --ended";

    /** The status key of the worker count, read by the overview tree and by its guard. */
    private static final String WORKERS_COUNT = "workers_count";

    /** The message parameter name of the project, shared by the ended lines. */
    private static final String PROJECT_PARAM = "project";

    /** The status key and message parameter name of the runtime's version. */
    private static final String VERSION = "version";

    /** The catalogue keys of the kind words of the printed status tree. */
    private static final String KEY_KIND_PLAN = "common.kind.plan";
    private static final String KEY_KIND_EPIC = "common.kind.epic";

    /** The blanks of a plan row's indent, also used where a row has no marker to show. */
    private static final String PLAN_INDENT = "     ";

    /** The document a machine-readable run prints when no runtime answers. */
    static final String NOT_RUNNING_JSON = "{\"running\":false}";

    /** The state word of what runs: a plan, a landing, the runtime itself. */
    private static final String RUNNING = "running";
    private static final String KEY_STATE = "state";
    private static final String TOTAL = "total";
    private static final String KEY_COUNT = "count";
    private static final String VERB = "status";

    /** The cells of the title column of the ended work; a longer title moves only its own row. */
    private static final int ENDED_TITLE_COLUMN = 30;

    private final OperatorContext context;

    /** The cells a row of the needs list may take on the writer the status is printed on. */
    private int room = Integer.MAX_VALUE;

    @Spec
    CommandSpec spec = CommandSpec.create();

    @Option(names = "--json", descriptionKey = "operator.json.option.status",
                        description = "Prints the status as JSON.")
    boolean json;

    @Option(names = "--project", descriptionKey = HelpTexts.PROJECT_OPTION_KEY,
                        description = HelpTexts.PROJECT_OPTION)
    @Nullable
    String project;

    @Option(names = {"--by"}, converter = ClosedSet.Grouping.class, completionCandidates = ClosedSet.Grouping.class,
                        description = "Group by ('plan' or 'epic')")
    @Nullable
    String by;

    @Option(names = {"--by-epic"}, description = "Group plans under their parent epics")
    boolean byEpic;

    @Option(names = "--ended", description = "Show ended work as a tree")
    boolean ended;

    @Option(names = "--watch", descriptionKey = HelpTexts.WATCH_VIEW_KEY, description = HelpTexts.WATCH_VIEW)
    boolean watch;

    StatusCommand(OperatorContext context) {
        this.context = context;
    }

    /**
     * Refuses {@code --watch} beside {@code --json}: a watch is a stream of frames, never one
     * document, so the two cannot both be asked for: a usage error, printed as the error document.
     */
    @Override
    public void refuseTheLine() {
        if (json && watch) {
            throw Usage.refuseDocument(spec, context.clientEnvironment().locale(), "operator.json.watch_conflict",
                                Map.of());
        }
    }

    @Override
    public Integer call() throws IOException {
        var out = spec.commandLine().getOut();
        refuseTheLine();
        var runtimeRecord = RuntimeRecord.read(context.paths().runtimeRecord());
        if (runtimeRecord.isEmpty() || !runtimeRecord.get().processAlive()) {
            return notRunning();
        }

        if (ended) {
            return handleEnded(out);
        }

        HttpResponse statusRead;
        try {
            statusRead = readProjectStatus();
        } catch (RuntimeUnavailableException _) {
            return notRunning();
        }
        var status = JsonTree.asObject(JsonTree.parse(statusRead.body()));
        if (status == null) {
            throw new OperatorRefusedException(VERB, statusRead);
        }

        if (json) {
            try {
                printStatusJson(out, statusRead);
            } catch (RuntimeUnavailableException _) {
                // The runtime dropped between the status read and the project's detail read: the run
                // answers the stopped runtime, exactly as the first read does.
                return notRunning();
            }
            return 0;
        }

        if (watch) {
            return PrintedWatch.follow(context, new PrintedWatch.Streams(out, spec.commandLine().getErr()), "status --watch", PrintedWatch::changesStatus,
                                () -> printWhole(out, null));
        }
        printWhole(out, status);
        return 0;
    }

    /**
     * Prints the status, every line whole: the one writer breaks a line at the terminal's width,
     * so no title, warning or URL is cut here ({@code 03-dialogues.adoc}, Width).
     *
     * @param out    the command's writer
     * @param status the status as read, or {@code null} to read it again
     * @throws IOException when the runtime cannot be read
     */
    private void printWhole(PrintWriter out, @Nullable Map<String, Object> status) throws IOException {
        var shown = status;
        if (shown == null) {
            var read = readProjectStatus();
            shown = JsonTree.asObject(JsonTree.parse(read.body()));
            if (shown == null) {
                throw new OperatorRefusedException(VERB, read);
            }
        }
        // The tree is composed in a buffer; the column that gives way needs the width of the writer
        // the rows are printed on.
        room = AsciiOutput.room(out);
        var buffer = new StringWriter();
        renderStatus(new PrintWriter(buffer), shown);
        for (var line : buffer.toString().lines().toList()) {
            out.println(line.stripTrailing());
        }
        out.flush();
    }

    /**
     * Prints the scrollback needs list: every need of the runtime's list, one numbered row each,
     * with its command ({@code 04-console.adoc#pushed}).
     *
     * @param out    the writer of the tree
     * @param locale the interface locale
     */
    private void renderNeedsList(PrintWriter out, String locale) {
        var load = loadNeedsPages();
        boolean scoped = project != null && !project.isBlank() && !".".equals(project);
        var items = scoped
                            ? load.items().stream()
                            .filter(item -> item.project() != null
                                                && project.equals(item.project().id()))
                            .toList()
                            : load.items();
        if (items.isEmpty() && load.failedPage() == 0) {
            return;
        }
        if (!items.isEmpty()) {
            out.println(MessageCatalogue.format(locale, "operator.needs.title",
                                Map.of(TOTAL, scoped ? items.size() : load.total())));
            var ascii = Glyphs.asciiMode(context.clientEnvironment().buildEnvironment());
            for (var row : OverviewFormatting.printedNeedsRows(items, 1, locale, context.clock(),
                                room, ascii)) {
                out.println(row);
            }
        }
        if (load.failedPage() > 0) {
            out.println(MessageCatalogue.format(locale, "operator.needs.partial",
                                Map.of("loaded", items.size(), "page", load.failedPage())));
        }
        out.println();
    }

    private record NeedsLoad(List<NeedsOperatorItem> items, int total, int failedPage) {
    }

    private NeedsLoad loadNeedsPages() {
        var all = new ArrayList<NeedsOperatorItem>();
        int total = 0;
        int failedPage = 0;
        try {
            var runtime = context.runtime(false);
            int pageNumber = 1;
            boolean more = true;
            while (more) {
                var page = readNeedsPage(runtime, pageNumber);
                if (page == null) {
                    failedPage = pageNumber > 1 ? pageNumber : 0;
                    more = false;
                } else {
                    if (pageNumber == 1) {
                        total = page.total();
                    }
                    all.addAll(page.items());
                    if (hasOlderPage(page, pageNumber)) {
                        pageNumber++;
                    } else {
                        more = false;
                    }
                }
            }
        } catch (IOException _) {
            // A runtime without the needs list prints the tree alone.
        }
        return new NeedsLoad(all, total, failedPage);
    }

    private static @Nullable NeedsOperatorPage readNeedsPage(RuntimeClient runtime, int pageNumber) {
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

    private static boolean hasOlderPage(NeedsOperatorPage page, int pageNumber) {
        return page.hasOlder() && !page.items().isEmpty() && pageNumber < page.totalPages();
    }

    /**
     * @return the status read, or the refusal the runtime answered
     * @throws IOException when the runtime cannot be read
     */
    private HttpResponse readProjectStatus() throws IOException {
        var path = RuntimeClient.STATUS_PATH;
        if (project != null && !".".equals(project)) {
            path += "?project=" + OperatorUrlUtil.encodeQueryValue(project);
        }
        var response = context.runtime(false).send(HttpRequest.get(path));
        if (response.status() != 200) {
            throw new OperatorRefusedException(VERB, response);
        }
        return response;
    }

    /**
     * Prints the status as JSON: the runtime's own body, unchanged, or the project's own detail when
     * one was asked for. The document is the read's bytes, exactly as a pass-through prints them.
     *
     * @param out        the command's output
     * @param statusRead the status the run read
     */
    private void printStatusJson(PrintWriter out, HttpResponse statusRead) throws IOException {
        if (project != null && !".".equals(project)) {
            var detailRes = context.runtime(false).send(HttpRequest.get(projectPath(project)));
            if (detailRes.status() == 200) {
                out.println(detailRes.bodyText());
                out.flush();
                return;
            }
            var refusal = new OperatorRefusedException("status --project", detailRes);
            if (refusal.kind() != OperatorRefusedException.Kind.ROUTE_MISSING) {
                // A refused detail is the run's refusal, never a silent fall of the document back to
                // the status body: a script asked for one project and would be handed another. Only
                // a 404 that names no refusal at all is a runtime without the detail route.
                throw refusal;
            }
            // A 404 that names no code is a runtime without the detail route: the status body is the
            // document then.
        }
        out.println(statusRead.bodyText());
        out.flush();
    }

    /**
     * Renders the hierarchical overview tree when the runtime serves the projects, and the legacy
     * status lines when it does not.
     *
     * @param out    the command's output
     * @param status the status as read
     */
    private void renderStatus(PrintWriter out, Map<String, Object> status) throws IOException {
        // Try rendering hierarchical overview tree
        try {
            var projectsResponse = context.runtime(false).send(HttpRequest.get("/api/v1/projects"));
            if (projectsResponse.status() == 200) {
                var overview = ProjectOverviewResponse.fromJson(projectsResponse.bodyText());
                if (hasOverviewContent(overview, status)) {
                    renderOverviewTree(out, status, overview.projects());
                    out.flush();
                    return;
                }
            }
        } catch (IOException _) {
            // Fall through to legacy render
        }

        out.print(render(status, context.clientEnvironment().locale(), context.clock()));
        out.flush();
    }

    /**
     * @param overview the projects as the runtime lists them
     * @param status   the status as read
     * @return whether the overview tree has anything to draw
     */
    private boolean hasOverviewContent(ProjectOverviewResponse overview, Map<String, Object> status) {
        return !overview.projects().isEmpty() || status.containsKey("running_since")
                            || status.containsKey(WORKERS_COUNT) || project != null;
    }

    /**
     * @param projectId a project id as the operator or the runtime names it
     * @return the project's resource, its id one encoded path segment: an id is never read as
     *         path or query syntax
     */
    static String projectPath(String projectId) {
        return "/api/v1/projects/" + OperatorUrlUtil.encodePathSegment(projectId);
    }

    private int handleEnded(PrintWriter out) throws IOException {
        String locale = context.clientEnvironment().locale();
        if (json) {
            return handleEndedJson(out);
        }

        try {
            if (project != null && !".".equals(project)) {
                renderEndedPages(out, project, locale, true, true);
                out.flush();
                return 0;
            }

            var projectsRes = context.runtime(false).send(HttpRequest.get("/api/v1/projects"));
            if (projectsRes.status() == 200) {
                renderEndedOverview(out, ProjectOverviewResponse.fromJson(projectsRes.bodyText()), locale);
                out.flush();
                return 0;
            }
            throw new OperatorRefusedException(ENDED_READ, projectsRes);
        } catch (RuntimeUnavailableException _) {
            return notRunning();
        }
    }

    /**
     * Prints the ended work as the runtime serves it, for {@code --json}.
     *
     * @param out the command's output
     * @return the exit code
     */
    private int handleEndedJson(PrintWriter out) throws IOException {
        try {
            var path = project != null && !".".equals(project)
                                ? projectPath(project) + "/ended"
                                : "/api/v1/status?ended=true";
            var response = context.runtime(false).send(HttpRequest.get(path));
            if (response.status() == 200) {
                out.println(response.bodyText());
                out.flush();
                return 0;
            }
            throw new OperatorRefusedException(ENDED_READ, response);
        } catch (RuntimeUnavailableException _) {
            return notRunning();
        }
    }

    /**
     * Prints the ended work of every project, or the message that there is none.
     *
     * @param out      the command's output
     * @param overview the projects as the runtime lists them
     * @param locale   the interface locale
     */
    private void renderEndedOverview(PrintWriter out, ProjectOverviewResponse overview, String locale)
                        throws IOException {
        if (overview.projects().isEmpty()) {
            out.println(MessageCatalogue.format(locale, "overview.ended.empty", Map.of(PROJECT_PARAM, "all")));
            return;
        }
        for (var p : overview.projects()) {
            renderEndedPages(out, p.projectId(), locale, false, false);
        }
    }

    private void renderEndedPages(PrintWriter out, String projectId, String locale, boolean renderEmpty, boolean failHard) throws IOException {
        int pageNum = 1;
        boolean headerPrinted = false;
        var cleanProject = OutputSafety.stripControlSequences(projectId);
        var heading = cleanProject;

        boolean more = true;
        while (more) {
            var page = endedPage(projectId, pageNum, failHard);
            if (page == null) {
                more = false;
            } else {
                heading = OverviewFormatting.marked(page.mark(), cleanProject);
                headerPrinted = renderEndedPage(out, page, locale, heading, headerPrinted);
                more = page.hasOlder() && !page.items().isEmpty();
            }
            pageNum++;
        }

        if (!headerPrinted && renderEmpty) {
            out.println(MessageCatalogue.format(locale, "operator.status.ended_title", Map.of(PROJECT_PARAM, heading)));
            out.println("  " + MessageCatalogue.format(locale, "overview.ended.empty", Map.of(PROJECT_PARAM, cleanProject)));
        }
    }

    /**
     * Reads one page of a project's ended work.
     *
     * @param projectId the project whose ended work is read
     * @param pageNum   the page to read
     * @param failHard  whether a refused read is thrown instead of ending the walk
     * @return the page, or {@code null} when the walk ends here
     */
    private @Nullable EndedWorkPage endedPage(String projectId, int pageNum, boolean failHard) throws IOException {
        var res = context.runtime(false).send(HttpRequest.get(projectPath(projectId) + "/ended?page=" + pageNum));
        if (res.status() == 200) {
            return EndedWorkPage.fromJson(res.bodyText());
        }
        if (failHard) {
            throw new OperatorRefusedException(ENDED_READ, res);
        }
        return null;
    }

    /**
     * Prints one page of a project's ended work, the title first when no page printed it yet.
     *
     * @param out           the command's output
     * @param page          the page to print
     * @param locale        the interface locale
     * @param heading       the project as the title names it, its mark first
     * @param headerPrinted whether a title was printed before
     * @return whether a title is printed after this page
     */
    private boolean renderEndedPage(PrintWriter out, EndedWorkPage page, String locale, String heading,
                        boolean headerPrinted) {
        if (page.items().isEmpty()) {
            return headerPrinted;
        }
        if (!headerPrinted) {
            out.println(MessageCatalogue.format(locale, "operator.status.ended_title", Map.of(PROJECT_PARAM, heading)));
        }
        renderEndedItems(out, page.items(), locale);
        return true;
    }

    private void renderEndedItems(PrintWriter out, List<EndedWorkItem> items, String locale) {
        // The kind column is as wide as the longer of the two kind words, as the writer writes them.
        int kindWidth = Math.max(4, PrintedColumns.width(out, List.of(
                            MessageCatalogue.format(locale, KEY_KIND_EPIC, Map.of()),
                            MessageCatalogue.format(locale, KEY_KIND_PLAN, Map.of()))));
        for (var item : items) {
            var kindKey = "epic".equalsIgnoreCase(item.kind()) ? KEY_KIND_EPIC : KEY_KIND_PLAN;
            var kind = MessageCatalogue.format(locale, kindKey, Map.of());
            var title = OverviewFormatting.marked(item.mark(), OutputSafety.stripControlSequences(item.title()));
            var outcome = "epic".equalsIgnoreCase(item.kind())
                                ? MessageCatalogue.format(locale, "overview.ended.epic_end", Map.of("end", Objects.toString(item.terminalReason(), "ended")))
                                : MessageCatalogue.format(locale, "overview.ended.outcome", Map.of("outcome", Objects.toString(item.outcome(), "ended")));
            var time = formatRelativeTime(locale, item.endedAt(), context.clock());
            out.println("  " + AsciiOutput.pad(out, kind, kindWidth) + "  "
                                + AsciiOutput.pad(out, title, ENDED_TITLE_COLUMN) + "   " + outcome + Glyphs.SEP + time);

            if (item.pullRequestNumber() != null) {
                var prText = MessageCatalogue.format(locale, "operator.status.pull_request", Map.of(
                                    "number", OperatorStyle.link(context, item.pullRequestUrl(),
                                                        String.valueOf(item.pullRequestNumber())),
                                    "url", OutputSafety.stripControlSequences(Objects.toString(item.pullRequestUrl(), ""))
                ));
                out.printf("        %s%n", prText);
            }
            if (item.reason() != null && !item.reason().isBlank()) {
                var reasonText = MessageCatalogue.format(locale, "operator.status.reason", Map.of(
                                    "reason", OutputSafety.stripControlSequences(item.reason())
                ));
                out.printf("        %s%n", reasonText);
            }
        }
    }

    private static String runtimeHeader(String locale, Map<String, Object> status, String version,
                        String runningSince, Object workers, Object slots, Object total) {
        var rawState = JsonTree.string(status, KEY_STATE);
        if (rawState == null) {
            rawState = JsonTree.string(status, "lifecycle_state");
        }
        if (rawState != null && !RUNNING.equalsIgnoreCase(rawState)) {
            var stateKey = "system.lifecycle." + rawState.toLowerCase(Locale.ROOT);
            var stateWord = MessageCatalogue.hasKey(locale, stateKey)
                                ? MessageCatalogue.format(locale, stateKey, Map.of())
                                : TerminalSanitizer.sanitizeLine(rawState);
            var remaining = JsonTree.integer(status, "drain_remaining_count");
            return MessageCatalogue.format(locale, "operator.status.runtime_lifecycle", Map.of(
                                VERSION, version,
                                KEY_STATE, stateWord,
                                KEY_COUNT, remaining != null ? remaining.intValue() : 0));
        }
        return MessageCatalogue.format(locale, "operator.status.runtime", Map.of(
                            VERSION, version,
                            "time", runningSince,
                            "workers", workers))
                            + System.lineSeparator() + "  "
                            + MessageCatalogue.format(locale, "operator.status.build_slots", Map.of(
                            "slots", slots,
                            TOTAL, total));
    }

    private void renderOverviewTree(PrintWriter out, Map<String, Object> status, List<ProjectSummary> projects) {
        String locale = context.clientEnvironment().locale();

        // 1. Runtime summary line
        var version = Objects.toString(status.get(VERSION), "0.1");
        if (!version.startsWith("pm-mcpd")) {
            version = "pm-mcpd " + version;
        }
        var rawSince = status.get("running_since");
        var runningSince = rawSince != null
                            ? OutputSafety.stripControlSequences(Display.eventTime(rawSince.toString(), context.clock()))
                            : "";
        if (runningSince.isBlank()) {
            runningSince = MessageCatalogue.format(locale, "common.time.unknown", Map.of());
        }
        var workers = status.get(WORKERS_COUNT) != null ? status.get(WORKERS_COUNT) : 0;
        var slots = status.get("build_slots_used") != null ? status.get("build_slots_used") : 0;
        var total = status.get("build_slots_total") != null ? status.get("build_slots_total") : 0;

        out.println(runtimeHeader(locale, status, version, runningSince, workers, slots, total));
        out.println();
        renderNeedsList(out, locale);

        var filteredProjects = projects.stream()
                            .filter(p -> project == null || ".".equals(project) || project.equals(p.projectId()))
                            .toList();

        if (filteredProjects.isEmpty()) {
            if (project != null && !".".equals(project) && !project.isBlank()) {
                var known = projects.stream().anyMatch(candidate -> candidate.projectId().equals(project));
                var key = known ? "operator.overview.project.nothing_runs" : "operator.status.project_unknown";
                out.println(MessageCatalogue.format(locale, key, Map.of(PROJECT_PARAM,
                                    OutputSafety.stripControlSequences(project))));
            } else {
                out.println(MessageCatalogue.format(locale, "overview.projects.empty", Map.of()));
            }
            return;
        }

        boolean groupByEpic = byEpic || "epic".equalsIgnoreCase(by);
        var details = new LinkedHashMap<String, @Nullable ProjectDetailResponse>();
        for (var p : filteredProjects) {
            details.put(p.projectId(), fetchProjectDetail(p.projectId()));
        }
        var ascii = Glyphs.asciiMode(context.clientEnvironment().buildEnvironment());
        var columns = statusColumns(details, locale, ascii);
        for (var p : filteredProjects) {
            renderProjectNode(out, p, groupByEpic, locale, details.get(p.projectId()), columns, ascii);
        }
    }

    /**
     * Renders the project's plan rows for the layout tests of the printed columns.
     *
     * @param detail the project's detail
     * @param locale the interface locale
     * @param ascii  whether the output alphabet is ASCII
     * @return the rendered plan rows
     */
    String renderPlanRows(ProjectDetailResponse detail, String locale, boolean ascii) {
        var out = new StringWriter();
        var writer = new PrintWriter(out);
        var columns = statusColumns(Map.of(detail.projectId(), detail), locale, ascii);
        for (var plan : detail.plans()) {
            renderPlanRow(writer, plan, PLAN_INDENT, locale, columns, ascii);
        }
        writer.flush();
        return out.toString();
    }

    /**
     * @param projectId the project whose detail is read
     * @return the detail, or {@code null} when the read is refused or fails
     */
    private @Nullable ProjectDetailResponse fetchProjectDetail(String projectId) {
        try {
            var res = context.runtime(false).send(HttpRequest.get(projectPath(projectId)));
            if (res.status() == 200) {
                return ProjectDetailResponse.fromJson(res.bodyText());
            }
        } catch (IOException _) {
            // detail unavailable
        }
        return null;
    }

    /**
     * The widest label and value of each column of the printed status tree, so every later column
     * starts at the same cell offset on every row whatever the German kind label's width.
     *
     * @param details the details by project id
     * @param locale  the interface locale
     * @param ascii   whether the output alphabet is ASCII
     * @return the column widths
     */
    private StatusColumns statusColumns(Map<String, @Nullable ProjectDetailResponse> details, String locale,
                        boolean ascii) {
        int labelWidth = 8;
        int phaseWidth = 0;
        int stateWidth = 0;
        int titleWidth = 1;
        for (var detail : details.values()) {
            if (detail == null) {
                continue;
            }
            for (var plan : detail.plans()) {
                labelWidth = Math.max(labelWidth, needsLabelWidth(planNeeds(plan), plan.needsOperatorKind(), locale,
                                    ascii));
                var phase = printed(ascii, OutputSafety.stripControlSequences(plan.currentPhase()));
                phaseWidth = Math.max(phaseWidth, TuiLayout.displayWidth(phase));
                titleWidth = Math.max(titleWidth, TuiLayout.displayWidth(
                                    printed(ascii, OutputSafety.stripControlSequences(plan.title()))));
                var state = printed(ascii, OverviewFormatting.formatPhaseState(locale, plan.phaseState(),
                                    plan.pausingPoint()));
                stateWidth = Math.max(stateWidth, TuiLayout.displayWidth(state));
            }
            for (var epic : detail.epics()) {
                labelWidth = Math.max(labelWidth, needsLabelWidth(epicNeeds(epic), epic.needsOperatorKind(), locale,
                                    ascii));
                var mark = epic.mark() == null ? 0 : epic.mark().bracketed().length() + 1;
                titleWidth = Math.max(titleWidth, mark + TuiLayout.displayWidth(
                                    printed(ascii, OutputSafety.stripControlSequences(epic.title()))));
            }
        }
        int markerWidth = 2 + labelWidth + 1;
        // The title column is as wide as its longest title, and never wider than the 30 cells the
        // design draws: a longer title stands whole and moves only its own row.
        return new StatusColumns(labelWidth, markerWidth, phaseWidth, stateWidth, Math.min(30, titleWidth));
    }

    /** The cells the needs label of a row takes, none where the row needs nothing. */
    private static int needsLabelWidth(boolean needs, @Nullable String kind, String locale, boolean ascii) {
        return needs ? TuiLayout.displayWidth(printed(ascii, needsLabel(locale, kind))) : 0;
    }

    private record StatusColumns(int labelWidth, int markerWidth, int phaseWidth, int stateWidth,
    int titleWidth) {
    }

    private static boolean planNeeds(ActivePlanSummary plan) {
        return plan.needsOperatorCount() != null && plan.needsOperatorCount() > 0;
    }

    private static boolean epicNeeds(ActiveEpicSummary epic) {
        return epic.needsOperatorCount() != null && epic.needsOperatorCount() > 0;
    }

    private static int needsOf(ProjectSummary project) {
        if (project.needsOperatorCount() > 0) {
            return project.needsOperatorCount();
        }
        return project.setupNeedsOperator() ? 1 : 0;
    }

    private void renderProjectNode(PrintWriter out, ProjectSummary p, boolean groupByEpic, String locale,
                        @Nullable ProjectDetailResponse detail, StatusColumns columns, boolean ascii) {
        // What the count counts is said in words, as the explorer says it; a setup that needs the
        // operator is one need.
        int needs = needsOf(p);
        var facts = new ArrayList<String>();
        facts.add(OverviewFormatting.marked(p.mark(), OutputSafety.stripControlSequences(p.displayName())));
        if (needs > 0) {
            facts.add(MessageCatalogue.format(locale, "project.explorer.needs_you", Map.of(KEY_COUNT, needs)));
        }
        var counts = countsPart(p, locale);
        if (!counts.isEmpty()) {
            facts.add(counts);
        }
        // A separator stands only before a fact that follows it.
        out.println((needs > 0 ? "!    " : PLAN_INDENT) + String.join(" " + Glyphs.DOT + " ", facts));

        if (detail == null) {
            return;
        }

        if (groupByEpic) {
            renderProjectByEpic(out, detail, locale, columns, ascii);
        } else {
            renderProjectByPlan(out, detail, locale, columns, ascii);
        }

        renderAlongsideLandings(out, detail.alongsideLandings(), locale, OperatorStyle.of(context), ascii);
    }

    /**
     * The word a project's row says about its plans and epics.
     *
     * @param p      the project
     * @param locale the interface locale
     * @return the counts part of the row, empty when the project holds nothing
     */
    private static String countsPart(ProjectSummary p, String locale) {
        if (p.setupNeedsOperator() && p.activePlansCount() == 0) {
            return MessageCatalogue.format(locale, "overview.project.setup", Map.of());
        }
        if (p.activePlansCount() > 0 && p.activeEpicsCount() > 0) {
            return MessageCatalogue.format(locale, "overview.project.counts", Map.of(
                                "plans", p.activePlansCount(),
                                "epics", p.activeEpicsCount()
            ));
        }
        if (p.activePlansCount() > 0) {
            return MessageCatalogue.format(locale, "overview.project.plans_only", Map.of(
                                "plans", p.activePlansCount()
            ));
        }
        if (p.activeEpicsCount() > 0) {
            return MessageCatalogue.format(locale, "overview.project.epics_only", Map.of(
                                "epics", p.activeEpicsCount()
            ));
        }
        return "";
    }

    private void renderProjectByPlan(PrintWriter out, ProjectDetailResponse detail, String locale,
                        StatusColumns columns, boolean ascii) {
        for (var plan : detail.plans()) {
            renderPlanRow(out, plan, PLAN_INDENT, locale, columns, ascii);
        }
    }

    private void renderPlanRow(PrintWriter out, ActivePlanSummary plan, String baseIndent, String locale,
                        StatusColumns columns, boolean ascii) {
        var style = OperatorStyle.of(context);
        boolean needs = planNeeds(plan);
        var printedMarker = needs ? needsMarker(locale, plan.needsOperatorKind(), columns.labelWidth(), ascii)
                            : " ".repeat(columns.markerWidth());

        var phase = printed(ascii, OutputSafety.stripControlSequences(plan.currentPhase()));
        var phaseCell = padStatusCell(phase, columns.phaseWidth());
        var rawState = plan.phaseState();
        var stateKey = "waiting_for_you".equals(rawState) ? "waiting" : rawState;
        var timeInPhase = Display.duration(locale, plan.phaseEnteredAt(), context.clock());
        var timePart = timeInPhase.isEmpty() ? "" : printed(ascii, Glyphs.SEP + timeInPhase);
        var state = printed(ascii, OverviewFormatting.formatPhaseState(locale, rawState, plan.pausingPoint()));
        var stateCell = padStatusCell(state, columns.stateWidth());
        var role = stateRole(stateKey);
        var paintedState = role == null ? stateCell : style.paint(role, stateCell);
        var planWord = printed(ascii, MessageCatalogue.format(locale, KEY_KIND_PLAN, Map.of()));
        var indent = printed(ascii, baseIndent);
        var title = printed(ascii, OutputSafety.stripControlSequences(plan.title()));
        var titleField = title
                            + " ".repeat(Math.max(0, columns.titleWidth() - TuiLayout.displayWidth(title)));
        var prefix = String.format("%s%s%s  %s   %s" + Glyphs.SEP, indent, printedMarker, planWord, titleField,
                            phaseCell);
        var paintedPrefix = needs
                            ? OperatorStyle.highlight(prefix, printedMarker, Style.Role.ATTENTION, style, 0)
                            : prefix;
        // The state stands with its time in the phase on every row, whatever the row's width.
        out.printf("%s%s%s%n", paintedPrefix, paintedState, timePart);

        renderPlanDetails(out, plan, baseIndent, locale);
    }

    private static String padStatusCell(String value, int width) {
        return value + " ".repeat(Math.max(0, width - TuiLayout.displayWidth(value)));
    }

    private static String printed(boolean ascii, String text) {
        return ascii ? Glyphs.ascii(text) : text;
    }

    private void renderPlanDetails(PrintWriter out, ActivePlanSummary plan, String baseIndent, String locale) {
        var details = new ArrayList<String>();
        if (plan.epicTitle() != null || plan.epicId() != null) {
            var epTitle = plan.epicTitle() != null ? plan.epicTitle() : plan.epicId();
            details.add(MessageCatalogue.format(locale, "overview.plan.belongs_to", Map.of("epic",
                                "epic " + OverviewFormatting.marked(plan.epicMark(),
                                                    OutputSafety.stripControlSequences(epTitle)))));
        }
        if (plan.tasksTotal() > 0) {
            details.add(MessageCatalogue.format(locale, "overview.progress.tasks",
                                Map.of("done", plan.tasksDone(), TOTAL, plan.tasksTotal())));
        }
        if (plan.offTrackSignal() != null) {
            details.add(MessageCatalogue.format(locale, "overview.plan.off_track",
                                Map.of("signal", PlanViewFormatting.signal(locale, plan.offTrackSignal()))));
        }
        if (!details.isEmpty()) {
            out.printf("%s                       %s%n", baseIndent, String.join(Glyphs.SEP, details));
        }
        var number = plan.pullRequestNumber();
        if (number != null) {
            printPullRequest(out, baseIndent + "                       ", baseIndent + "        ",
                                OperatorStyle.link(context, plan.pullRequestUrl(), String.valueOf(number)),
                                Objects.toString(plan.pullRequestUrl(), ""), locale);
        }
    }

    private static void printPullRequest(PrintWriter out, String labelIndent, String urlIndent, String number,
                        String url, String locale) {
        out.println(labelIndent + MessageCatalogue.format(locale, "operator.plan.tree.pull_request",
                            Map.of("number", number)));
        var clean = OutputSafety.stripControlSequences(url);
        if (!clean.isBlank()) {
            out.println(urlIndent + clean);
        }
    }

    /**
     * The label a row of the tree names its needs kind by: the catalogue's word of the resolved kind
     * ({@link ConsolePrompt#kindWord}, never the wire word).
     *
     * @param locale the interface locale
     * @param kind   the runtime's needs kind, or {@code null} when it names none
     * @return the label of the kind
     */
    private static String needsLabel(String locale, @Nullable String kind) {
        return ConsolePrompt.kindWord(locale, kind);
    }

    private static String needsMarker(String locale, @Nullable String kind, int labelWidth, boolean ascii) {
        var label = printed(ascii, needsLabel(locale, kind));
        int pad = Math.max(0, labelWidth - TuiLayout.displayWidth(label));
        return "! " + label + " ".repeat(pad) + " ";
    }

    /**
     * @param stateKey the raw phase state, or {@code null} for a running plan
     * @return the role the design gives the state, or {@code null} for a state it does not colour
     */
    private static Style.@Nullable Role stateRole(@Nullable String stateKey) {
        var key = stateKey == null ? RUNNING : stateKey;
        return switch (key) {
            case RUNNING -> Style.Role.RUNNING;
            case "pausing", "paused", "held", "waiting" -> Style.Role.ATTENTION;
            case "failed" -> Style.Role.DANGER;
            case "done", "completed" -> Style.Role.DONE;
            default -> null;
        };
    }

    private void renderProjectByEpic(PrintWriter out, ProjectDetailResponse detail, String locale,
                        StatusColumns columns, boolean ascii) {
        // The mark leads the epic's row; once one epic carries a mark, a row without one keeps that column empty.
        var unmarked = detail.epics().stream()
                            .map(ActiveEpicSummary::mark)
                            .filter(Objects::nonNull)
                            .findFirst()
                            .map(mark -> " ".repeat(mark.bracketed().length() + 1))
                            .orElse("");
        for (var epic : detail.epics()) {
            String epicMarker = epicNeeds(epic)
                                ? needsMarker(locale, epic.needsOperatorKind(), columns.labelWidth(), ascii)
                                : " ".repeat(columns.markerWidth());
            var mark = epic.mark() == null ? unmarked : epic.mark().bracketed() + " ";
            var epicTitle = OutputSafety.stripControlSequences(epic.title());
            var plansCount = MessageCatalogue.format(locale, "overview.epic.plans", Map.of(
                                RUNNING, OverviewFormatting.runningPlanCount(epic),
                                "staged", epic.stagedPlansCount()
            ));
            var epicWord = printed(ascii, MessageCatalogue.format(locale, KEY_KIND_EPIC, Map.of()));
            // The mark takes its cells from the title field, so it never widens the row.
            int fieldWidth = Math.max(1, columns.titleWidth() - TuiLayout.displayWidth(mark));
            var shownTitle = printed(ascii, epicTitle);
            var titleField = shownTitle
                                + " ".repeat(Math.max(0, fieldWidth - TuiLayout.displayWidth(shownTitle)));
            out.printf("     %s%s%s  %s   %s%n", epicMarker, mark, epicWord, titleField, printed(ascii, plansCount));

            var childPlans = epic.plans();
            for (int i = 0; i < childPlans.size(); i++) {
                var child = childPlans.get(i);
                boolean last = i == childPlans.size() - 1;
                String branch = last ? "       " + Glyphs.TREE_LAST + "  " : "       " + Glyphs.TREE_BRANCH + "  ";
                renderPlanRow(out, child, branch, locale, columns, ascii);
            }
        }

        // Plans without epic
        var withoutEpic = detail.plans().stream()
                            .filter(p -> p.epicId() == null)
                            .toList();
        if (!withoutEpic.isEmpty()) {
            out.printf("     %s%n", MessageCatalogue.format(locale, "overview.group.without_epic", Map.of()));
            for (var plan : withoutEpic) {
                renderPlanRow(out, plan, PLAN_INDENT, locale, columns, ascii);
            }
        }
    }

    static void renderAlongsideLandings(PrintWriter out, List<AlongsideLanding> landings, String locale) {
        renderAlongsideLandings(out, landings, locale, new Style(false, false), false);
    }

    /**
     * @param out      the writer of the tree
     * @param landings the landings alongside the plans
     * @param locale   the interface locale
     * @param style    the roles the terminal allows
     * @param ascii    whether the output alphabet is ASCII, in which the marker column is measured
     */
    static void renderAlongsideLandings(PrintWriter out, List<AlongsideLanding> landings, String locale,
                        Style style, boolean ascii) {
        if (landings.isEmpty()) {
            return;
        }
        out.printf("     %s%n", MessageCatalogue.format(locale, "overview.group.alongside", Map.of()));
        var texts = new ArrayList<String>();
        var markers = new ArrayList<String>();
        var width = 20;
        for (var landing : landings) {
            var marker = printed(ascii, landingMarker(locale, landing));
            markers.add(marker);
            texts.add(printed(ascii, landingText(locale, landing)));
            width = Math.max(width, TuiLayout.displayWidth(marker));
        }
        for (var index = 0; index < texts.size(); index++) {
            var marker = markers.get(index);
            var line = PLAN_INDENT + padStatusCell(marker, width) + texts.get(index);
            out.println(OperatorStyle.highlight(line, marker.stripTrailing(), Style.Role.DANGER, style, 0));
        }
    }

    private static String landingMarker(String locale, AlongsideLanding landing) {
        if (!"failed".equalsIgnoreCase(landing.state()) && landing.holdKind() == null) {
            return "";
        }
        return "! " + MessageCatalogue.format(locale, "overview.needs.landing_failed", Map.of()) + " ";
    }

    private static String landingText(String locale, AlongsideLanding landing) {
        var state = landingStateWord(locale, landing);
        if ("removal".equalsIgnoreCase(landing.kind())) {
            var count = landing.count() != null ? landing.count() : 1;
            return MessageCatalogue.format(locale, "overview.landing.removal",
                                Map.of(KEY_COUNT, count, KEY_STATE, state));
        }
        var unitTitle = OutputSafety.stripControlSequences(Display.title(locale, null, landing.unit()));
        return MessageCatalogue.format(locale, "overview.landing.unit",
                            Map.of("unit", unitTitle, KEY_STATE, state));
    }

    private static String landingStateWord(String locale, AlongsideLanding landing) {
        var rawState = landing.state();
        return Display.word(locale, "landing", rawState);
    }

    static String formatRelativeTime(String locale, @Nullable Object raw, Clock clock) {
        if (raw == null) {
            return MessageCatalogue.format(locale, "common.time.unknown", Map.of());
        }
        var instant = instantOf(raw);
        if (instant == null) {
            return raw.toString();
        }
        return Display.time(locale, instant, clock);
    }

    private static @Nullable Instant instantOf(@Nullable Object raw) {
        if (raw == null) {
            return null;
        }
        if (raw instanceof Instant instant) {
            return instant;
        }
        try {
            return Instant.parse(raw.toString());
        } catch (DateTimeParseException _) {
            return null;
        }
    }

    static Map<String, Object> fetch(RuntimeClient runtime) throws IOException {
        var response = runtime.send(HttpRequest.get(RuntimeClient.STATUS_PATH));
        if (response.status() != 200) {
            throw new OperatorRefusedException(VERB, response);
        }
        var status = JsonTree.asObject(JsonTree.parse(response.body()));
        if (status == null) {
            throw new OperatorRefusedException(VERB, response);
        }
        return status;
    }

    private int notRunning() {
        var out = spec.commandLine().getOut();
        var locale = context.clientEnvironment().locale();
        out.println(json ? NOT_RUNNING_JSON : MessageCatalogue.get(locale, "operator.runtime.status_not_running"));
        if (!json) {
            // The line that says how to get it back (25-system.adoc, the runtime is not running).
            out.println(CommandWords.here(context, MessageCatalogue.get(locale, "operator.system.not_running")));
        }
        out.flush();
        return 0;
    }

    static String render(Map<String, Object> status) {
        return render(status, "en", Clock.systemDefaultZone());
    }

    static String render(Map<String, Object> status, String locale, Clock clock) {
        var text = new StringBuilder();
        line(text, "runtime", lifecycleWord(locale, status));
        line(text, VERSION, status.get(VERSION));
        line(text, "pid", status.get("pid"));
        line(text, "listener", status.get("listener"));
        line(text, "socket", status.get("socket_path"));
        line(text, "started", formatMoment(locale, status.get("started_at"), clock));
        line(text, "web", WebCommand.describe(locale, JsonTree.object(status, "web")));
        return text.toString();
    }

    static @Nullable String formatMoment(String locale, @Nullable Object raw, Clock clock) {
        if (raw == null) {
            return null;
        }
        var instant = instantOf(raw);
        if (instant == null) {
            return raw.toString();
        }
        return Display.time(locale, instant, Display.TimeStyle.SHORT, clock);
    }

    /**
     * The state of the runtime as the first line of the short status names it: the lifecycle state
     * while the runtime serves one other than running, with what is left of a drain
     * ({@code 25-system.adoc#commands}).
     *
     * @param locale the interface locale
     * @param status the status as read
     * @return the word of the state
     */
    private static String lifecycleWord(String locale, Map<String, Object> status) {
        var rawState = JsonTree.string(status, KEY_STATE);
        if (rawState == null) {
            rawState = JsonTree.string(status, "lifecycle_state");
        }
        if (rawState == null || RUNNING.equalsIgnoreCase(rawState)) {
            return RUNNING;
        }
        var stateKey = "system.lifecycle." + rawState.toLowerCase(Locale.ROOT);
        var word = MessageCatalogue.hasKey(locale, stateKey)
                            ? MessageCatalogue.format(locale, stateKey, Map.of())
                            : TerminalSanitizer.sanitizeLine(rawState);
        var remaining = JsonTree.integer(status, "drain_remaining_count");
        return MessageCatalogue.format(locale, "system.lifecycle.line",
                            Map.of(KEY_STATE, word, "finish", remaining != null ? remaining : 0));
    }

    /** A row of the short status; a value the runtime does not serve has no row. */
    private static void line(StringBuilder text, String label, @Nullable Object value) {
        if (value != null) {
            text.append(String.format("%-9s %s%n", label, value));
        }
    }
}
