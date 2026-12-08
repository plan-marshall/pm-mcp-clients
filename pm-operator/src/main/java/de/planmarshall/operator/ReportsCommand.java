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
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Callable;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.report.ReadReportsRequest;
import de.planmarshall.api.report.ReadReportsResponse;
import de.planmarshall.api.report.ReportItem;
import de.planmarshall.api.report.ReportsPage;
import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.Style;

import picocli.CommandLine.Command;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;
import picocli.CommandLine.Spec;

/**
 * {@code pm-operator reports}: list unread reports, mark reports read, or open report details
 * according to {@code 24-reports.adoc} and {@code shared/reports.adoc}.
 */
@Command(name = "reports", description = "Reports operations.",
                    subcommands = {
                                        ReportsCommand.ReadCommand.class,
                                        ReportsCommand.OpenCommand.class
                    })
@OperatorVerb
public final class ReportsCommand implements Callable<Integer> {

    private static final String REPORTS_API = "/api/v1/reports/";
    private static final String GLYPH_CHECK = Glyphs.CHECK + " ";
    private static final String KEY_COUNT = "count";
    private static final String KEY_READ_DONE = "report.read.done";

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
            printReports(out, context.clientEnvironment().locale(), response.bodyText(), OperatorStyle.of(context));
            return 0;
        }
        throw new OperatorRefusedException("reports", response);
    }

    private static void printReports(PrintWriter out, String locale, String bodyText, Style style) throws IOException {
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
            printProjectGroup(out, locale, entry.getKey(), entry.getValue(), style);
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
                        List<ReportItem> projectItems, Style style) {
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
                printReportItem(out, locale, item, "    ", style);
            }
        }
        for (var item : planItems) {
            printReportItem(out, locale, item, "  ", style);
        }
        for (var item : projSelfItems) {
            printReportItem(out, locale, item, "  ", style);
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

    private static void printReportItem(PrintWriter out, String locale, ReportItem item, String indent, Style style) {
        var id = ConsoleNotice.stripControlSequences(item.id());
        var targetName = resolveTargetName(item, locale);
        var subject = ConsoleNotice.stripControlSequences(item.subject());
        var created = ConsoleNotice.stripControlSequences(item.created());
        var timeStr = item.isSentLater()
                            ? created + Glyphs.SEP + MessageCatalogue.format(locale, "report.list.sent_at",
                            Map.of("time", ConsoleNotice.stripControlSequences(item.sent())))
                            : created;

        var subjectRole = subjectRole(item);
        var subjectCol = String.format("%-37s", subject);
        var styledSubject = subjectRole == null
                            ? subjectCol
                            : OperatorStyle.highlight(subjectCol, subject, subjectRole, style, 0);
        out.println(String.format("%s%-10s %-19s ", indent, id, targetName)
                            + styledSubject + " " + style.paint(Style.Role.MUTED, timeStr));

        var body = item.body() != null && !item.body().isBlank() ? ConsoleNotice.stripControlSequences(item.body()) : "";
        var detailHint = item.detail() != null && !item.detail().isBlank()
                            ? MessageCatalogue.format(locale, "operator.reports.open_hint", Map.of("id", id)) : "";

        printItemBodyAndDetail(out, indent, body, detailHint, style);
    }

    private static Style.@Nullable Role subjectRole(ReportItem item) {
        return switch (item.kind()) {
            case PROJECT_ONBOARDED, PROJECT_RELEASED, PLAN_HOLD_RELEASED, EPIC_THROUGH, EPIC_RECUT_APPLIED ->
                Style.Role.DONE;
            case TASK_OFF_TRACK, SOURCE_FLAGGED, EPIC_WAITS_OVERLAP, DECISION_CLOSED_ELSEWHERE,
                SYSTEM_CLEANUP_DUE -> Style.Role.ATTENTION;
            case PLAN_ENDED, EPIC_ENDED -> endedRole(item);
            case PLAN_STARTED, PLAN_REVISED, EPIC_LAUNCHABLE -> null;
        };
    }

    private static Style.@Nullable Role endedRole(ReportItem item) {
        var outcome = item.subjectParams().get("outcome");
        if (outcome != null) {
            return OperatorStyle.stateRole(String.valueOf(outcome));
        }
        var lower = item.subject().toLowerCase(Locale.ROOT);
        int marker = lower.indexOf("ended:");
        if (marker < 0) {
            marker = lower.indexOf("beendet:");
        }
        var tail = marker >= 0 ? lower.substring(marker) : "";
        if (tail.contains("failed") || tail.contains("aborted") || tail.contains("cancelled")
                            || tail.contains("abandoned")) {
            return Style.Role.DANGER;
        }
        if (tail.contains("merged") || tail.contains("completed") || tail.contains("done")) {
            return Style.Role.DONE;
        }
        return null;
    }

    private static void printItemBodyAndDetail(PrintWriter out, String indent, String body, String detailHint,
                        Style style) {
        if (body.isEmpty() && detailHint.isEmpty()) {
            return;
        }
        var secondIndent = indent + "          ";
        String line;
        if (!body.isEmpty() && !detailHint.isEmpty()) {
            line = String.format("%s%-48s %s", secondIndent, body, detailHint);
        } else if (body.isEmpty()) {
            line = String.format("%s%48s%s", secondIndent, "", detailHint);
        } else {
            line = String.format("%s%s", secondIndent, body);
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
                                    HttpRequest.json("POST", REPORTS_API + safeId + "/read", "{}"));
                if (response.status() == 200 || response.status() == 204) {
                    marked++;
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
            var safeId = OperatorUrlUtil.encodePathSegment(reportId);
            var response = context.runtime(true).send(HttpRequest.get(REPORTS_API + safeId));
            if (response.status() == 200) {
                // Also mark as read in the same act
                context.runtime(true).send(HttpRequest.json("POST", REPORTS_API + safeId + "/read", "{}"));
                var bodyText = response.bodyText().trim();
                if (bodyText.startsWith("{")) {
                    try {
                        var item = ReportItem.fromJson(bodyText);
                        if (item.detail() != null && !item.detail().isBlank()) {
                            var args = PmConsole.parseArgs(item.detail());
                            return PmOperator.execute(context, out, spec.commandLine().getErr(), args.toArray(new String[0]));
                        }
                    } catch (IOException _) {
                        // ignore and fall through to text printing
                    }
                }
                out.println(bodyText);
                out.flush();
                return 0;
            }
            if (response.status() == 404) {
                var refusal = new OperatorRefusedException("reports open", response);
                if (refusal.rawCode() != null || refusal.serverMessage() != null) {
                    return PlanCommand.refuseRead(spec.commandLine().getErr(),
                                        context.clientEnvironment().locale(), "reports open", response);
                }
                var err = spec.commandLine().getErr();
                err.println(MessageCatalogue.format(context.clientEnvironment().locale(),
                                    "operator.reports.not_found", Map.of("id", reportId)));
                err.flush();
                return 1;
            }
            throw new OperatorRefusedException("reports open " + reportId, response);
        }
    }
}
