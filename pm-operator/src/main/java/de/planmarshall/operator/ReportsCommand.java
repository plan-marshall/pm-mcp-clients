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
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.http.HttpResponse;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.report.ReadReportsRequest;
import de.planmarshall.api.report.ReadReportsResponse;
import de.planmarshall.api.report.ReportItem;
import de.planmarshall.api.report.ReportsPage;
import de.planmarshall.api.resource.ApiErrorCode;
import de.planmarshall.operator.reports.ReportRoles;
import de.planmarshall.operator.reports.ReportSubjects;
import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.Style;

import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;
import picocli.CommandLine.Spec;

/**
 * {@code pm-operator reports}: list unread reports, mark reports read, or open report details
 * according to {@code 24-reports.adoc} and {@code shared/reports.adoc}.
 */
@Command(name = "reports", description = "Lists, reads, or opens unread reports.",
                    subcommands = {
                                        ReportsCommand.ReadCommand.class,
                                        ReportsCommand.OpenCommand.class
                    })
@OperatorVerb
@ReadVerb
public final class ReportsCommand implements Callable<Integer> {

    private static final String REPORTS_API = "/api/v1/reports/";
    private static final String REPORT_NOT_FOUND = "operator.reports.not_found";
    private static final String READ_SUFFIX = "/read";
    private static final String EMPTY_JSON = "{}";
    private static final String GLYPH_CHECK = Glyphs.CHECK + " ";
    private static final String KEY_COUNT = "count";
    private static final String KEY_READ_DONE = "report.read.done";
    private static final int ID_WIDTH = 10;
    private static final int TARGET_WIDTH = 19;
    /** The indentation of a report below an epic, the deepest of the list. */
    private static final String EPIC_ROW_INDENT = "    ";
    private static final String STATUS = "status";
    private static final String VERB_PLAN = "plan";
    private static final String VERB_EPIC = "epic";
    private static final String VERB_READ_ALL = "reports read --all";
    private static final String VERB_OPEN = "reports open";

    private final OperatorContext context;

    @Spec
    CommandSpec spec = CommandSpec.create();

    @Option(names = "--project", description = "Filter by project ID")
    @Nullable
    String project;

    @Option(names = "--older", description = "Show older reports page")
    boolean older;

    @Option(names = "--json", descriptionKey = "operator.json.option.reports",
                        description = "Prints the unread reports as JSON.")
    boolean json;

    ReportsCommand(OperatorContext context) {
        this.context = context;
    }

    @Override
    public Integer call() throws IOException {
        var out = spec.commandLine().getOut();
        var path = OperatorUrlUtil.appendScope("/api/v1/reports", project, null);
        if (older) {
            path += (path.contains("?") ? "&" : "?") + "older=true";
        }

        var response = context.runtime(true).send(HttpRequest.get(path));
        if (response.status() == 200) {
            if (json) {
                // The runtime's own page, passed through (Q-26 of 2026-12-08).
                out.println(response.bodyText());
                out.flush();
                return 0;
            }
            printReports(out, context.clientEnvironment().locale(), response.bodyText(), OperatorStyle.of(context),
                                context.clock());
            return 0;
        }
        throw new OperatorRefusedException("reports", response);
    }

    private static void printReports(PrintWriter out, String locale, String bodyText, Style style,
                        Clock clock) throws IOException {
        var page = ReportsPage.fromJson(bodyText);
        if (page.items().isEmpty()) {
            out.println(style.paint(Style.Role.MUTED, MessageCatalogue.get(locale, "report.list.empty")));
            out.flush();
            return;
        }

        out.println(style.paint(Style.Role.PLACE, MessageCatalogue.format(locale, "operator.reports.title",
                            Map.of(KEY_COUNT, page.unreadCount()))));

        var projectGroups = groupReportsByProject(page.items(), locale);
        var unmeasured = new RowPrint(locale, style, clock, new Columns(ID_WIDTH, TARGET_WIDTH, 0));
        var row = unmeasured.with(columnsOf(out, page.items(), unmeasured));
        for (var entry : projectGroups.entrySet()) {
            printProjectGroup(out, entry.getKey(), entry.getValue(), row);
        }

        var firstId = page.items().get(0).id();
        out.println(style.paint(Style.Role.MUTED,
                            MessageCatalogue.format(locale, "operator.reports.read_hint", Map.of("id", firstId))));

        if (page.hasOlder() && page.olderCount() > 0) {
            out.println(style.paint(Style.Role.MUTED, MessageCatalogue.format(locale, "operator.reports.older",
                                Map.of(KEY_COUNT, page.olderCount()))));
        }
        out.flush();
    }

    private static Map<String, List<ReportItem>> groupReportsByProject(List<ReportItem> items, String locale) {
        var projectGroups = new LinkedHashMap<String, List<ReportItem>>();
        var thisMachine = MessageCatalogue.format(locale, "report.list.machine", Map.of());
        for (var item : items) {
            var proj = item.from().isSystem() ? thisMachine : item.from().project();
            if (proj.isBlank()) {
                proj = thisMachine;
            }
            projectGroups.computeIfAbsent(proj, _ -> new ArrayList<>()).add(item);
        }
        return projectGroups;
    }

    /** The widths of the columns of the list: each as wide as its longest cell. */
    private record Columns(int id, int target, int subject) {
    }

    /** What every row of one print shares. */
    private record RowPrint(String locale, Style style, Clock clock, Columns columns) {

        RowPrint with(Columns measured) {
            return new RowPrint(locale, style, clock, measured);
        }
    }

    /**
     * The columns of the list, measured as the writer writes them. The id and the name are as wide as
     * their longest cell; the subject is the column that gives way: it is as wide as its longest cell
     * and no wider than what the deepest indentation, the other columns and the longest time leave
     * of the terminal, so one long subject moves its own row only.
     */
    private static Columns columnsOf(PrintWriter out, List<ReportItem> items, RowPrint row) {
        var locale = row.locale();
        int id = ID_WIDTH;
        int target = TARGET_WIDTH;
        int subject = 0;
        int time = 0;
        for (var item : items) {
            var name = resolveTargetName(item, locale);
            id = Math.max(id, AsciiOutput.cells(out, ConsoleNotice.stripControlSequences(item.id())));
            target = Math.max(target, AsciiOutput.cells(out, name));
            subject = Math.max(subject, AsciiOutput.cells(out, subjectOf(item, name, locale)));
            time = Math.max(time, AsciiOutput.cells(out, timeOf(item, row)));
        }
        int room = AsciiOutput.columns(out) - EPIC_ROW_INDENT.length() - id - 1 - target - 1 - 2 - time;
        return new Columns(id, target, Math.min(subject, Math.max(0, room)));
    }

    private static String timeOf(ReportItem item, RowPrint row) {
        var locale = row.locale();
        var created = ConsoleNotice.stripControlSequences(item.localizedCreated(locale, row.clock()));
        var sent = ConsoleNotice.stripControlSequences(item.localizedSent(locale, row.clock()));
        return item.isSentLater() && !sent.equals(created)
                            ? created + Glyphs.SEP + MessageCatalogue.format(locale, "report.list.sent_at",
                            Map.of("time", sent))
                            : created;
    }

    /**
     * The subject of a row: the report's subject, without the name the row's own name column
     * already shows before it and beginning with a capital ({@code reports.adoc#list}: the row's
     * own cell names the plan).
     *
     * @param item   the report
     * @param name   the name the row shows in its name column
     * @param locale the interface locale
     * @return the subject, the name said once
     */
    static String subjectOf(ReportItem item, String name, String locale) {
        return ReportSubjects.withoutName(ConsoleNotice.stripControlSequences(item.localizedSubject(locale)), name);
    }

    private static void printProjectGroup(PrintWriter out, String projectName, List<ReportItem> projectItems,
                        RowPrint row) {
        var style = row.style();
        out.println(style.paint(Style.Role.PLACE, ConsoleNotice.stripControlSequences(projectName)));

        var epicGroups = new LinkedHashMap<String, List<ReportItem>>();
        var planItems = new ArrayList<ReportItem>();
        var projSelfItems = new ArrayList<ReportItem>();

        for (var item : projectItems) {
            if (item.from().epic() != null && !item.from().epic().isBlank()) {
                epicGroups.computeIfAbsent(item.from().epic(), _ -> new ArrayList<>()).add(item);
            } else if (item.from().plan() != null && !item.from().plan().isBlank()) {
                planItems.add(item);
            } else {
                projSelfItems.add(item);
            }
        }

        for (var epicEntry : epicGroups.entrySet()) {
            out.println(style.paint(Style.Role.PLACE,
                                "  " + ConsoleNotice.stripControlSequences(epicEntry.getKey())));
            for (var item : epicEntry.getValue()) {
                printReportItem(out, item, EPIC_ROW_INDENT, row);
            }
        }
        for (var item : planItems) {
            printReportItem(out, item, "  ", row);
        }
        for (var item : projSelfItems) {
            printReportItem(out, item, "  ", row);
        }
    }

    private static String resolveTargetName(ReportItem item, String locale) {
        var targetName = item.from().plan();
        if (targetName == null || targetName.isBlank()) {
            targetName = item.from().epic();
        }
        if (targetName == null || targetName.isBlank()) {
            return MessageCatalogue.format(locale, "report.list.project", Map.of());
        }
        return ConsoleNotice.stripControlSequences(targetName);
    }

    /**
     * Prints one report as a row: the id, the name, the subject and the time on one line, every
     * cell whole; the body and the command of its detail on one indented line below it. The one
     * writer breaks a row that is wider than the terminal.
     */
    private static void printReportItem(PrintWriter out, ReportItem item, String indent, RowPrint row) {
        var locale = row.locale();
        var style = row.style();
        var columns = row.columns();
        var id = ConsoleNotice.stripControlSequences(item.id());
        var targetName = resolveTargetName(item, locale);
        var subject = subjectOf(item, targetName, locale);
        var timeStr = timeOf(item, row);

        var subjectRole = ReportRoles.subjectRole(item);
        var subjectCol = AsciiOutput.pad(out, subject, columns.subject());
        var styledSubject = subjectRole == null
                            ? subjectCol
                            : OperatorStyle.highlight(subjectCol, subject, subjectRole, style, 0);
        out.println(indent + AsciiOutput.pad(out, id, columns.id()) + " "
                            + AsciiOutput.pad(out, targetName, columns.target()) + " "
                            + styledSubject + "  " + style.paint(Style.Role.MUTED, timeStr));

        var body = item.body() != null && !item.body().isBlank() ? ConsoleNotice.stripControlSequences(item.body()) : "";
        var detailHint = item.detail() != null && !item.detail().isBlank()
                            ? MessageCatalogue.format(locale, "operator.reports.open_hint", Map.of("id", id)) : "";
        var below = new ArrayList<String>(2);
        if (!body.isEmpty()) {
            below.add(body);
        }
        if (!detailHint.isEmpty()) {
            below.add(detailHint);
        }
        if (!below.isEmpty()) {
            out.println(style.paint(Style.Role.MUTED,
                                indent + " ".repeat(columns.id() + 1) + String.join(Glyphs.SEP, below)));
        }
    }

    @Command(name = "read", description = "Marks reports read.")
    @OperatorVerb
    static final class ReadCommand implements Callable<Integer>, ChecksItsLine {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        @Parameters(arity = "0..*", description = "Report IDs to mark read")
        List<String> reportIds = new ArrayList<>();

        @Option(names = "--all", description = "Read the first page of the report list and mark the ids it read")
        boolean all;

        ReadCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public void refuseTheLine() {
            if (!all && reportIds.isEmpty()) {
                // The line names nothing to mark.
                throw Usage.refuse(spec, context.locale(), "operator.reports.ids_required", Map.of());
            }
            if (all && !reportIds.isEmpty()) {
                // The ids would be passed over: every unread report is more than the line names.
                throw Usage.refuse(spec, context.locale(), "operator.reports.ids_or_all", Map.of());
            }
        }

        @Override
        public Integer call() throws IOException {
            refuseTheLine();
            context.gate().verify();
            var out = spec.commandLine().getOut();
            return all ? readAll(out) : readByIds(out);
        }

        private Integer readAll(PrintWriter out) throws IOException {
            // Read the list first and mark exactly the reports it carried. The wire form is
            // the ids alone; the removed "all" body is never sent.
            var listResponse = context.runtime(true).send(HttpRequest.get("/api/v1/reports"));
            if (listResponse.status() != 200) {
                throw new OperatorRefusedException(VERB_READ_ALL, listResponse);
            }
            var page = ReportsPage.fromJson(listResponse.bodyText());
            var ids = new ArrayList<String>(page.items().size());
            for (var item : page.items()) {
                ids.add(item.id());
            }
            if (ids.isEmpty()) {
                out.println(MessageCatalogue.format(context.clientEnvironment().locale(),
                                    KEY_READ_DONE, Map.of(KEY_COUNT, 0)));
                out.flush();
                return 0;
            }
            var response = context.runtime(true).send(
                                HttpRequest.json("POST", "/api/v1/reports/read",
                                                    ReadReportsRequest.of(ids).toJson()));
            if (response.status() == 200 || response.status() == 204) {
                var style = OperatorStyle.of(context);
                out.println(style.paint(Style.Role.DONE, GLYPH_CHECK + MessageCatalogue.format(
                                    context.clientEnvironment().locale(), KEY_READ_DONE,
                                    Map.of(KEY_COUNT, markedCount(response, ids.size())))));
                // The command reads only the first page it lists: say so instead of letting the
                // operator read "marked read" as "nothing unread is left" (decision 10).
                if (page.hasOlder() && page.olderCount() > 0) {
                    out.println(style.paint(Style.Role.MUTED, MessageCatalogue.format(
                                        context.clientEnvironment().locale(), "operator.reports.read_all.older",
                                        Map.of(KEY_COUNT, page.olderCount()))));
                }
                out.flush();
                return 0;
            }
            throw new OperatorRefusedException(VERB_READ_ALL, response);
        }

        /**
         * @param response the answer to the mark request
         * @param sent     the number of ids that were sent
         * @return the count the runtime names, or the ids sent where it answers without a body
         * @throws OperatorRefusedException when the body of a {@code 200} is no answer to read
         */
        private static int markedCount(HttpResponse response, int sent) throws OperatorRefusedException {
            if (response.status() == 204 || response.bodyText().isBlank()) {
                return sent;
            }
            try {
                return ReadReportsResponse.fromJson(response.bodyText()).markedCount();
            } catch (IOException _) {
                throw new OperatorRefusedException(VERB_READ_ALL, response);
            }
        }

        private Integer readByIds(PrintWriter out) throws IOException {
            int marked = 0;
            var refused = false;
            var locale = context.clientEnvironment().locale();
            var err = spec.commandLine().getErr();
            for (var id : reportIds) {
                var safeId = OperatorUrlUtil.encodePathSegment(id);
                var response = context.runtime(true).send(
                                    HttpRequest.json("POST", REPORTS_API + safeId + READ_SUFFIX, EMPTY_JSON));
                if (response.status() == 200 || response.status() == 204) {
                    if (isAlreadyRead(response.bodyText())) {
                        out.println(MessageCatalogue.format(locale, "operator.reports.already_read",
                                            Map.of("id", id)));
                        out.flush();
                    } else {
                        marked++;
                    }
                    continue;
                }
                // The runtime refused this id: every refusal names its cause on stderr, the ids
                // that read fine are still marked, and the verb exits 1 (03-dialogues.adoc#refusals).
                refused = true;
                // A body that names its cause words the refusal, as `plan <id>` does; a bare 404 keeps
                // the report's own line.
                var refusal = new OperatorRefusedException("reports read", response);
                var style = OperatorStyle.of(context);
                if (response.status() == 404 && refusal.rawCode() == null && refusal.serverMessage() == null) {
                    RefusalRenderer.local(err, context, REPORT_NOT_FOUND, Map.of("id", id));
                } else {
                    RefusalRenderer.render(err, locale, refusal, style);
                }
            }
            if (marked > 0) {
                // The success line names what was marked; with nothing marked there is no success.
                out.println(OperatorStyle.of(context).paint(Style.Role.DONE,
                                    GLYPH_CHECK + MessageCatalogue.format(locale, KEY_READ_DONE,
                                                        Map.of(KEY_COUNT, marked))));
                out.flush();
            }
            return refused ? 1 : 0;
        }

        private static boolean isAlreadyRead(String body) {
            if (body.isBlank()) {
                return false;
            }
            try {
                var map = JsonTree.asObject(JsonTree.parse(body));
                if (map == null) {
                    return false;
                }
                return "already_read".equals(JsonTree.string(map, STATUS))
                                    || Integer.valueOf(0).equals(JsonTree.integer(map, "marked_count"))
                                    && JsonTree.integer(map, KEY_COUNT) != null;
            } catch (IOException _) {
                return false;
            }
        }
    }

    @Command(name = "open", description = "Opens a report's detail and marks it read.")
    @OperatorVerb
    static final class OpenCommand implements Callable<Integer> {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        @Parameters(index = "0", description = "Id of the report, as `reports` lists it")
        String reportId = "";

        OpenCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public Integer call() throws IOException {
            context.gate().verify();
            var out = spec.commandLine().getOut();
            var err = spec.commandLine().getErr();
            var safeId = OperatorUrlUtil.encodePathSegment(reportId);
            var locale = context.clientEnvironment().locale();
            var response = context.runtime(true).send(HttpRequest.get(REPORTS_API + safeId));
            if (response.status() == 200) {
                return openDetail(out, err, locale, safeId, response.bodyText().trim());
            }
            if (response.status() == 404) {
                var refusal = new OperatorRefusedException(VERB_OPEN, response);
                var notFound = refusal.code() == ApiErrorCode.SCOPE_NOT_FOUND
                                    || refusal.code() == ApiErrorCode.TARGET_NOT_FOUND;
                if (!notFound && (refusal.rawCode() != null || refusal.serverMessage() != null)) {
                    return PlanCommand.refuseRead(err, locale, VERB_OPEN, response);
                }
                // A report the runtime does not hold is named, with the verb that lists the reports.
                RefusalRenderer.local(err, context, REPORT_NOT_FOUND, Map.of("id", reportId));
                return 1;
            }
            throw new OperatorRefusedException("reports open " + reportId, response);
        }

        private int openDetail(PrintWriter out, PrintWriter err, String locale, String safeId, String bodyText)
                            throws IOException {
            var item = parseItem(bodyText);
            if (item == null) {
                // Nothing of the report was shown: it stays unread, and reports read marks it.
                printLine(out, locale, "operator.reports.detail_unreadable");
                return 0;
            }
            var detail = item.detail();
            if (detail == null || detail.isBlank()) {
                printLine(out, locale, "operator.reports.no_detail");
                return 0;
            }
            var args = detailArgs(detail);
            var refused = args.isEmpty() ? ConsoleNotice.stripControlSequences(detail.trim()) : refusedDetail(args);
            if (refused != null) {
                // Every text of a report that reaches the terminal is stripped, the refused path too.
                err.println(OperatorStyle.refused(MessageCatalogue.format(locale, "operator.reports.open_refused",
                                    Map.of("id", ConsoleNotice.stripControlSequences(reportId),
                                                        "verb", ConsoleNotice.stripControlSequences(refused)))));
                err.flush();
                return 1;
            }
            // The report is read once its detail was shown: a detail the runtime refuses leaves it unread.
            int shown = PmOperator.execute(context, out, err, args.toArray(new String[0]));
            if (shown == 0) {
                markRead(safeId);
            }
            return shown;
        }

        /**
         * @param detail a report's detail
         * @return the read verb of the view the local-API path names, the path itself where no verb
         *         shows it, or nothing where the detail is no local-API path
         */
        static List<String> detailArgs(String detail) {
            var path = detail.trim();
            if (!path.startsWith("/api/")) {
                return List.of();
            }
            var raw = path.contains("?") ? path.substring(0, path.indexOf('?')) : path;
            var segments = new ArrayList<String>();
            try {
                for (var part : raw.split("/")) {
                    if (!part.isBlank()) {
                        segments.add(URLDecoder.decode(part, StandardCharsets.UTF_8));
                    }
                }
            } catch (IllegalArgumentException _) {
                // A malformed escape names no view: the detail is refused as every other path.
                return List.of(path);
            }
            if (segments.size() < 4 || !"api".equals(segments.get(0)) || !"v1".equals(segments.get(1))) {
                return List.of(path);
            }
            var verb = viewVerb(segments.subList(2, segments.size()));
            return verb.isEmpty() ? List.of(path) : verb;
        }

        /**
         * @param segments the path below {@code /api/v1}
         * @return the read verb of the view the path names, or nothing where no verb shows it
         */
        private static List<String> viewVerb(List<String> segments) {
            var kind = segments.get(0);
            var id = segments.get(1);
            var plan = "plans".equals(kind);
            var epic = "epics".equals(kind);
            int size = segments.size();
            if (size == 2) {
                return switch (kind) {
                    case "plans" -> List.of(VERB_PLAN, id);
                    case "epics" -> List.of(VERB_EPIC, id);
                    case "projects" -> List.of("project", id);
                    default -> List.of();
                };
            }
            if (size == 3 && plan && "completion".equals(segments.get(2))) {
                return List.of(VERB_PLAN, "report", id);
            }
            // A decision below a plan or an epic is shown by that plan or epic.
            if (size == 4 && (plan || epic) && "decisions".equals(segments.get(2))) {
                return List.of(plan ? VERB_PLAN : VERB_EPIC, id);
            }
            if (size == 5 && plan && "tasks".equals(segments.get(2)) && "activity".equals(segments.get(4))) {
                return List.of(VERB_PLAN, id, "--activity", segments.get(3));
            }
            return List.of();
        }

        private static @Nullable ReportItem parseItem(String bodyText) {
            if (!bodyText.startsWith("{")) {
                return null;
            }
            try {
                return ReportItem.fromJson(bodyText);
            } catch (IOException _) {
                return null;
            }
        }

        private void markRead(String safeId) throws IOException {
            var response = context.runtime(true).send(
                                HttpRequest.json("POST", REPORTS_API + safeId + READ_SUFFIX, EMPTY_JSON));
            if (response.status() != 200 && response.status() != 204) {
                throw new OperatorRefusedException(VERB_OPEN, response);
            }
        }

        private void printLine(PrintWriter out, String locale, String key) {
            out.println(MessageCatalogue.format(locale, key, Map.of("id", reportId)));
            out.flush();
        }

        private @Nullable String refusedDetail(List<String> args) {
            var flag = forbiddenFlag(args);
            if (flag != null) {
                return flag;
            }
            return forbiddenAct(args);
        }

        private static @Nullable String forbiddenFlag(List<String> args) {
            for (var arg : args) {
                if ("--yes".equals(arg) || "-y".equals(arg) || arg.startsWith("--yes=")) {
                    return arg;
                }
            }
            return null;
        }

        private @Nullable String forbiddenAct(List<String> args) {
            var out = spec.commandLine().getOut();
            var err = spec.commandLine().getErr();
            try {
                var parsed = PmOperator.rootCommandLine(context, out, err)
                                    .parseArgs(args.toArray(String[]::new));
                var path = new ArrayList<String>();
                var leaf = parsed.subcommand();
                while (leaf != null) {
                    path.add(leaf.commandSpec().name());
                    var next = leaf.subcommand();
                    if (next == null) {
                        break;
                    }
                    leaf = next;
                }
                if (leaf == null || path.isEmpty()) {
                    return args.getFirst();
                }
                var command = leaf.commandSpec().userObject();
                if (!command.getClass().isAnnotationPresent(ReadVerb.class)) {
                    return path.getLast();
                }
                return null;
            } catch (CommandLine.ParameterException _) {
                return args.size() == 2 ? args.getLast() : args.getFirst();
            }
        }
    }
}
