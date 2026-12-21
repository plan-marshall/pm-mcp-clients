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
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.report.ReadReportsRequest;
import de.planmarshall.api.report.ReadReportsResponse;
import de.planmarshall.api.report.ReportItem;
import de.planmarshall.api.report.ReportsPage;
import de.planmarshall.operator.reports.ReportRoles;
import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.Style;
import de.planmarshall.operator.tui.TuiLayout;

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
    private static final String READ_SUFFIX = "/read";
    private static final String EMPTY_JSON = "{}";
    private static final String GLYPH_CHECK = Glyphs.CHECK + " ";
    private static final String KEY_COUNT = "count";
    private static final String KEY_READ_DONE = "report.read.done";
    private static final int PRINTED_WIDTH = 80;
    private static final int ID_WIDTH = 10;
    private static final int TARGET_WIDTH = 19;
    private static final String STATUS = "status";
    private static final String SET_OPTION = "--set";
    private static final String REMOVE_OPTION = "--remove";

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
        for (var entry : projectGroups.entrySet()) {
            printProjectGroup(out, locale, entry.getKey(), entry.getValue(), style, clock);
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

    private static void printProjectGroup(PrintWriter out, String locale, String projectName,
                        List<ReportItem> projectItems, Style style, Clock clock) {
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
                printReportItem(out, locale, item, "    ", style, clock);
            }
        }
        for (var item : planItems) {
            printReportItem(out, locale, item, "  ", style, clock);
        }
        for (var item : projSelfItems) {
            printReportItem(out, locale, item, "  ", style, clock);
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

    private static void printReportItem(PrintWriter out, String locale, ReportItem item, String indent, Style style,
                        Clock clock) {
        var id = ConsoleNotice.stripControlSequences(item.id());
        var targetName = resolveTargetName(item, locale);
        var subject = ConsoleNotice.stripControlSequences(item.localizedSubject(locale));
        var created = ConsoleNotice.stripControlSequences(item.localizedCreated(locale, clock));
        var sent = ConsoleNotice.stripControlSequences(item.localizedSent(locale, clock));
        var timeStr = item.isSentLater() && !sent.equals(created)
                            ? created + Glyphs.SEP + MessageCatalogue.format(locale, "report.list.sent_at",
                            Map.of("time", sent))
                            : created;

        var subjectRole = ReportRoles.subjectRole(item);
        var prefix = String.format("%s%-" + ID_WIDTH + "s %-" + TARGET_WIDTH + "s ",
                            indent, TuiLayout.truncate(id, ID_WIDTH),
                            TuiLayout.truncate(targetName, TARGET_WIDTH));
        var timeWidth = TuiLayout.displayWidth(timeStr);
        var prefixWidth = TuiLayout.displayWidth(prefix);
        var available = Math.max(0, PRINTED_WIDTH - prefixWidth);
        if (TuiLayout.displayWidth(subject) + 1 + timeWidth <= available) {
            var subjectRoom = available - timeWidth - 1;
            var subjectCol = subject + " ".repeat(Math.max(0, subjectRoom - TuiLayout.displayWidth(subject)));
            var styledSubject = subjectRole == null
                                ? subjectCol
                                : OperatorStyle.highlight(subjectCol, subject, subjectRole, style, 0);
            out.println(prefix + styledSubject + " " + style.paint(Style.Role.MUTED, timeStr));
        } else {
            var shown = TuiLayout.truncate(subject, available);
            var styledSubject = subjectRole == null
                                ? shown
                                : OperatorStyle.highlight(shown, shown, subjectRole, style, 0);
            out.println(prefix + styledSubject);
            out.println(" ".repeat(Math.max(0, PRINTED_WIDTH - timeWidth)) + style.paint(Style.Role.MUTED, timeStr));
        }

        var body = item.body() != null && !item.body().isBlank() ? ConsoleNotice.stripControlSequences(item.body()) : "";
        var detailHint = item.detail() != null && !item.detail().isBlank()
                            ? MessageCatalogue.format(locale, "operator.reports.open_hint", Map.of("id", id)) : "";

        printItemBodyAndDetail(out, indent, body, detailHint, style);
    }

    private static void printItemBodyAndDetail(PrintWriter out, String indent, String body, String detailHint,
                        Style style) {
        if (body.isEmpty() && detailHint.isEmpty()) {
            return;
        }
        var secondIndent = indent + "          ";
        var room = Math.max(0, PRINTED_WIDTH - TuiLayout.displayWidth(secondIndent));
        String line;
        if (!body.isEmpty() && !detailHint.isEmpty()) {
            var hintWidth = TuiLayout.displayWidth(detailHint);
            var bodyRoom = Math.max(0, room - 1 - hintWidth);
            var shownBody = TuiLayout.truncate(body, bodyRoom);
            line = secondIndent + shownBody
                                + " ".repeat(Math.max(1, bodyRoom + 1 - TuiLayout.displayWidth(shownBody)))
                                + detailHint;
        } else if (body.isEmpty()) {
            var hint = TuiLayout.truncate(detailHint, room);
            line = secondIndent + " ".repeat(Math.max(0, room - TuiLayout.displayWidth(hint))) + hint;
        } else {
            line = secondIndent + TuiLayout.truncate(body, room);
        }
        out.println(style.paint(Style.Role.MUTED, line));
    }

    @Command(name = "read", description = "Marks reports read.")
    @OperatorVerb
    static final class ReadCommand implements Callable<Integer> {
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
        public Integer call() throws IOException {
            context.gate().verify();
            var out = spec.commandLine().getOut();
            if (all) {
                return readAll(out);
            }
            if (reportIds.isEmpty()) {
                // A local refusal: no request was sent, and the one handler renders it on stderr.
                throw new OperatorRefusedException(MessageCatalogue.format(context.clientEnvironment().locale(),
                                    "operator.reports.ids_required", Map.of()));
            }
            return readByIds(out);
        }

        private Integer readAll(PrintWriter out) throws IOException {
            // Read the list first and mark exactly the reports it carried. The wire form is
            // the ids alone; the removed "all" body is never sent.
            var listResponse = context.runtime(true).send(HttpRequest.get("/api/v1/reports"));
            if (listResponse.status() != 200) {
                throw new OperatorRefusedException("reports read --all", listResponse);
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
                var parsed = ReadReportsResponse.fromJson(response.bodyText());
                var style = OperatorStyle.of(context);
                out.println(style.paint(Style.Role.DONE, GLYPH_CHECK + MessageCatalogue.format(
                                    context.clientEnvironment().locale(), KEY_READ_DONE,
                                    Map.of(KEY_COUNT, parsed.markedCount()))));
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
            throw new OperatorRefusedException("reports read --all", response);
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
                    err.println(style.paint(Style.Role.DANGER,
                                        MessageCatalogue.format(locale, "operator.reports.not_found",
                                                            Map.of("id", id))));
                    err.flush();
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

        @Parameters(index = "0", description = "Report ID")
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
                var refusal = new OperatorRefusedException("reports open", response);
                if (refusal.rawCode() != null || refusal.serverMessage() != null) {
                    return PlanCommand.refuseRead(err, locale, "reports open", response);
                }
                err.println(MessageCatalogue.format(locale, "operator.reports.not_found",
                                    Map.of("id", reportId)));
                err.flush();
                return 1;
            }
            throw new OperatorRefusedException("reports open " + reportId, response);
        }

        private int openDetail(PrintWriter out, PrintWriter err, String locale, String safeId, String bodyText)
                            throws IOException {
            var item = parseItem(bodyText);
            if (item == null) {
                markRead(safeId);
                printLine(out, locale, "operator.reports.detail_unreadable");
                return 0;
            }
            var detail = item.detail();
            if (detail == null || detail.isBlank()) {
                markRead(safeId);
                printLine(out, locale, "operator.reports.no_detail");
                return 0;
            }
            var args = detailArgs(detail);
            var refused = refusedDetail(args);
            if (refused != null) {
                err.println(MessageCatalogue.format(locale, "operator.reports.open_refused",
                                    Map.of("id", reportId, "verb", refused)));
                err.flush();
                return 1;
            }
            // The detail is read in the same act as the report
            markRead(safeId);
            return PmOperator.execute(context, out, err, args.toArray(new String[0]));
        }

        static List<String> detailArgs(String detail) {
            var trimmed = detail.trim();
            return trimmed.startsWith("/api/") ? detailArgsFromApiPath(trimmed) : PmConsole.parseArgs(trimmed);
        }

        private static List<String> detailArgsFromApiPath(String path) {
            var raw = path.contains("?") ? path.substring(0, path.indexOf('?')) : path;
            var segments = new ArrayList<String>();
            for (var part : raw.split("/")) {
                if (!part.isBlank()) {
                    segments.add(URLDecoder.decode(part, StandardCharsets.UTF_8));
                }
            }
            if (segments.size() == 4 && "api".equals(segments.get(0)) && "v1".equals(segments.get(1))) {
                var id = segments.get(3);
                return switch (segments.get(2)) {
                    case "plans" -> List.of("plan", id);
                    case "epics" -> List.of("epic", id);
                    case "projects" -> List.of("projects", "--filter", id);
                    default -> List.of(path);
                };
            }
            if (segments.size() == 5 && "api".equals(segments.get(0)) && "v1".equals(segments.get(1))
                                && "plans".equals(segments.get(2)) && "completion".equals(segments.get(4))) {
                return List.of("plan", "report", segments.get(3));
            }
            return List.of(path);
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
                throw new OperatorRefusedException("reports open", response);
            }
        }

        private void printLine(PrintWriter out, String locale, String key) {
            out.println(MessageCatalogue.format(locale, key, Map.of("id", reportId)));
            out.flush();
        }

        private @Nullable String refusedDetail(List<String> args) {
            if (args.isEmpty()) {
                return "";
            }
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
                if (path.equals(List.of("plan", "settings"))) {
                    if (leaf.hasMatchedOption(SET_OPTION)) {
                        return SET_OPTION;
                    }
                    if (leaf.hasMatchedOption(REMOVE_OPTION)) {
                        return REMOVE_OPTION;
                    }
                }
                return null;
            } catch (CommandLine.ParameterException _) {
                return args.size() == 2 ? args.getLast() : args.getFirst();
            }
        }
    }
}
