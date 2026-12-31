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
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.function.UnaryOperator;
import org.jline.terminal.Terminal;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.runtime.RuntimeRecord;
import de.planmarshall.api.runtime.RuntimeUnavailableException;
import de.planmarshall.api.system.RuntimeLifecycleState;
import de.planmarshall.api.system.RuntimeStatus;
import de.planmarshall.api.system.SystemSnapshot;
import de.planmarshall.api.system.SystemWindow;
import de.planmarshall.api.system.WorkerMetric;
import de.planmarshall.api.system.WorkerState;
import de.planmarshall.operator.overview.OverviewFullScreenApp;
import de.planmarshall.operator.system.SystemFormatting;
import de.planmarshall.operator.system.SystemLevel;
import de.planmarshall.operator.system.SystemView;
import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.Style;
import de.planmarshall.operator.tui.TuiLayout;
import de.planmarshall.operator.tui.TuiScreenDriver;

import picocli.CommandLine.Command;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Option;
import picocli.CommandLine.Spec;

/**
 * {@code pm-operator system}: prints the system view (runtime, work, workers, jobs, models,
 * cleanup); never starts the runtime.
 *
 * <p>The printed view and the full-screen view render from one snapshot through one formatter,
 * {@link SystemView} ({@code doc/design/terminal-client/25-system.adoc#print}).
 */
@Command(name = "system", description = "Shows the system view; never starts the runtime.")
public final class SystemCommand implements Callable<Integer> {

    private static final String KEY_COUNT = "count";

    private final OperatorContext context;

    @Spec
    CommandSpec spec = CommandSpec.create();

    @Option(names = "--project", descriptionKey = HelpTexts.PROJECT_OPTION_KEY,
                        description = HelpTexts.PROJECT_OPTION)
    @Nullable
    String project;

    @Option(names = "--window", converter = ClosedSet.Window.class, completionCandidates = ClosedSet.Window.class,
                        description = "Time window for metrics: hour, today, 7d")
    @Nullable
    String window;

    @Option(names = "--by", converter = ClosedSet.Breakdown.class, completionCandidates = ClosedSet.Breakdown.class,
                        description = "Group metrics by model or role")
    @Nullable
    String by;

    @Option(names = "--watch", descriptionKey = HelpTexts.WATCH_VIEW_KEY, description = HelpTexts.WATCH_VIEW)
    boolean watch;

    @Option(names = "--json", descriptionKey = "operator.json.option.system",
                        description = "Output raw JSON")
    boolean json;

    SystemCommand(OperatorContext context) {
        this.context = Objects.requireNonNull(context, "context");
    }

    @Override
    public Integer call() throws IOException {
        var out = spec.commandLine().getOut();
        refuseWatchWithJson();
        var runtimeRecord = RuntimeRecord.read(context.paths().runtimeRecord());
        if (runtimeRecord.isEmpty() || !runtimeRecord.get().processAlive()) {
            return printNotRunning(out);
        }

        if (!json && context.isConsoleActive()) {
            var fullScreen = openFullScreen(out);
            if (fullScreen != null) {
                return fullScreen;
            }
        }

        if (watch) {
            // A watch that cannot open its stream is a refusal, never the line of a stopped runtime
            // with exit 0: the operator asked to be told when something changes.
            return followSystem(out);
        }
        try {
            return printSystem(out);
        } catch (RuntimeUnavailableException _) {
            return printNotRunning(out);
        }
    }

    /**
     * Prints the view and prints it again on each event of the runtime's stream that changes its
     * figures, as {@code status --watch} does ({@code 25-system.adoc#commands}).
     *
     * @param out the verb's output
     * @return the exit code
     * @throws OperatorRefusedException when the stream cannot be opened
     */
    private int followSystem(PrintWriter out) throws IOException {
        return PrintedWatch.follow(context, out, "system --watch", PrintedWatch::changesSystem,
                            () -> printSystem(out));
    }

    /**
     * Refuses {@code --watch} beside {@code --json}: a watch is a stream of frames, never one
     * document, so the two cannot both be asked for.
     *
     * @throws OperatorRefusedException when both are asked for
     */
    private void refuseWatchWithJson() throws OperatorRefusedException {
        if (json && watch) {
            throw new OperatorRefusedException(MessageCatalogue.format(context.clientEnvironment().locale(),
                                "operator.json.watch_conflict", Map.of()));
        }
    }

    /**
     * Prints the view the run asked for: the runtime's snapshot document for {@code --json}, the
     * rendered system view otherwise.
     *
     * @param out the verb's output
     * @return the exit code
     */
    private int printSystem(PrintWriter out) throws IOException {
        var response = context.runtime(false).send(HttpRequest.get(systemPath()));
        if (response.status() != 200) {
            throw new OperatorRefusedException("system", response);
        }
        if (json) {
            out.println(response.bodyText());
            out.flush();
            return 0;
        }
        printSnapshot(out, SystemSnapshot.fromJson(response.bodyText()));
        out.flush();
        return 0;
    }

    /**
     * @return the read's path, narrowed by the window and the project the run asked for
     */
    private String systemPath() {
        var query = new ArrayList<String>();
        if (window != null && !window.isBlank()) {
            query.add("window=" + OperatorUrlUtil.encodePathSegment(window));
        }
        if (project != null && !project.isBlank() && !".".equals(project)) {
            query.add("project=" + OperatorUrlUtil.encodePathSegment(project));
        }
        return "/api/v1/system" + (query.isEmpty() ? "" : "?" + String.join("&", query));
    }

    /**
     * @param out the verb's output
     * @return the exit code of a run that finds no runtime to read: the running flag for a
     *         machine-readable run, the reason line otherwise
     */
    private int printNotRunning(PrintWriter out) {
        out.println(json
                            ? StatusCommand.NOT_RUNNING_JSON
                            : MessageCatalogue.format(context.clientEnvironment().locale(),
                            "operator.system.not_running", Map.of()));
        out.flush();
        return 0;
    }

    /**
     * Opens the system view on the alternate screen where the console can show it. Below the
     * minimum width it prints {@code operator.system.too_narrow} and returns {@code null}, so the
     * caller prints the snapshot instead
     * ({@code doc/design/terminal-client/25-system.adoc#full-screen}).
     *
     * @param out the console's writer
     * @return the exit code when the view ran, or {@code null} to print the snapshot
     */
    private @Nullable Integer openFullScreen(PrintWriter out) {
        Terminal terminal = null;
        try {
            terminal = context.createTerminal();
        } catch (IOException _) {
            return null;
        }
        var ownsTerminal = context.ownsTerminal(terminal);
        context.useTerminal(terminal);
        try {
            var availability = TuiScreenDriver.availability(context, terminal,
                                TuiLayout.needed(TuiLayout.View.SYSTEM));
            if (!availability.available()) {
                TuiScreenDriver.printUnavailable(context, spec.commandLine().getErr(), availability,
                                    TuiLayout.View.SYSTEM, terminal.getColumns());
                return null;
            }
            var app = new OverviewFullScreenApp(context, terminal,
                                OverviewFullScreenApp.InitialSelection.system(window, by, resolvedProject()),
                                context.clock(), new OverviewStateStore(context.stateDirectory()),
                                context.noticeBuffer());
            var result = app.run(out);
            if (result == TuiScreenDriver.Result.TOO_NARROW || result == TuiScreenDriver.Result.TOO_SMALL) {
                return null;
            }
            return app.interrupted() ? StartPrompt.EXIT_INTERRUPTED : 0;
        } catch (IOException _) {
            return null;
        } finally {
            try {
                context.clearTerminal(terminal);
            } catch (IllegalStateException _) {
                // Scope already cleared
            }
            if (ownsTerminal) {
                try {
                    terminal.close();
                } catch (IOException _) {
                    // The terminal is gone; the snapshot is printed all the same.
                }
            }
        }
    }

    private @Nullable String resolvedProject() {
        return project == null || project.isBlank() || ".".equals(project) ? null : project;
    }

    /**
     * Prints the view once: the lifecycle state first while there is one, then the six figures the
     * full-screen view draws, then the commands that lead on.
     *
     * @param out      the verb's output
     * @param snapshot the snapshot the runtime served
     */
    void printSnapshot(PrintWriter out, SystemSnapshot snapshot) {
        var locale = context.clientEnvironment().locale();
        var style = OperatorStyle.of(context);
        var status = readStatus();
        var lifecycle = SystemView.lifecycleLine(locale, status);
        if (lifecycle != null) {
            var lifecycleRole = status != null && (status.state() == RuntimeLifecycleState.STOPPING
                                || status.state() == RuntimeLifecycleState.STOPPED)
                                ? Style.Role.DANGER
                                : Style.Role.ATTENTION;
            out.println(style.paint(lifecycleRole, lifecycle));
        }
        out.println(style.paint(Style.Role.PLACE, MessageCatalogue.format(locale, "system.view.title", Map.of())));
        var figures = SystemView.root(snapshot, locale, snapshot.window(), by, text -> AsciiOutput.cells(out, text));
        var print = new FigurePrint(locale, style, SystemView.labelWidth(figures, text -> AsciiOutput.cells(out, text)),
                            SystemView.workerColumns(locale, snapshot.workers(), text -> AsciiOutput.cells(out, text)));
        for (var figure : figures) {
            printFigure(out, snapshot, figure, print);
        }
        out.println(style.paint(Style.Role.MUTED, footer(snapshot)));
    }

    /**
     * The last line names the figures that lead somewhere and only the window and grouping the
     * view does not already show ({@code 25-system.adoc#print}).
     *
     * @param snapshot the snapshot the view shows
     * @return the footer line
     */
    private String footer(SystemSnapshot snapshot) {
        var effectiveWindow = window != null && !window.isBlank()
                            ? SystemWindow.fromValue(window)
                            : snapshot.window();
        var nextWindow = switch (effectiveWindow) {
            case HOUR -> SystemWindow.TODAY;
            case TODAY -> SystemWindow.SEVEN_DAYS;
            case SEVEN_DAYS -> SystemWindow.HOUR;
        };
        var effectiveBy = by != null ? by : SystemView.GROUP_MODEL;
        var nextBy = SystemView.GROUP_ROLE.equals(effectiveBy) ? SystemView.GROUP_MODEL : SystemView.GROUP_ROLE;
        return MessageCatalogue.format(context.clientEnvironment().locale(), "operator.system.follow",
                            Map.of("commands", "plans" + Glyphs.SEP + "cleanup" + Glyphs.SEP + "system --window "
                                                + nextWindow.value() + Glyphs.SEP + "system --by " + nextBy));
    }

    /** What every figure of one print shares: the label column and the columns of the worker rows. */
    private record FigurePrint(String locale, Style style, int labelWidth, SystemView.WorkerColumns workers) {
    }

    private static void printFigure(PrintWriter out, SystemSnapshot snapshot, SystemView.Figure figure,
                        FigurePrint print) {
        var locale = print.locale();
        var style = print.style();
        var indent = " ".repeat(print.labelWidth() + 1);
        var header = AsciiOutput.pad(out, figure.label(), print.labelWidth()) + " ";
        if (figure.printedHeadline() != null) {
            header += figure.printedHeadline() + SystemView.DOT;
        }
        var paintedHeader = OperatorStyle.highlight(header, figure.label(), Style.Role.PLACE, style, 0);
        var lineText = hasStateTokens(figure.id())
                            ? paintSystemStates(figure.line(), locale, style)
                            : figure.line();
        out.println(paintedHeader + lineText);
        if (SystemLevel.ROW_WORKERS.equals(figure.id())) {
            for (var worker : snapshot.workers()) {
                out.println(indent + paintWorkerDetail(worker, print));
            }
            return;
        }
        for (var detail : figure.details()) {
            out.println(indent + paintSystemDetail(figure.id(), detail, locale, style));
        }
    }

    private static String paintWorkerDetail(WorkerMetric worker, FigurePrint print) {
        var style = print.style();
        var role = OperatorStyle.stateRole(worker.state().value());
        if (role == null) {
            return style.paint(Style.Role.MUTED,
                                SystemView.workerLine(print.locale(), worker, UnaryOperator.identity(), print.workers()));
        }
        return SystemView.workerLine(print.locale(), worker, state -> style.paint(role, state), print.workers());
    }

    private static boolean hasStateTokens(String figureId) {
        return SystemLevel.ROW_WORK.equals(figureId)
                            || SystemLevel.ROW_WORKERS.equals(figureId)
                            || SystemLevel.ROW_JOBS.equals(figureId)
                            || SystemLevel.ROW_MODELS.equals(figureId);
    }

    private static String paintSystemDetail(String figureId, String detail, String locale, Style style) {
        if (hasStateTokens(figureId)) {
            var painted = paintSystemStates(detail, locale, style);
            if (!painted.equals(detail)) {
                return painted;
            }
        }
        return style.paint(Style.Role.MUTED, detail);
    }

    private static String paintSystemStates(String line, String locale, Style style) {
        var tokens = new LinkedHashMap<String, Style.Role>();
        for (var state : List.of("running", "waiting_for_you", "held", "paused", "pausing")) {
            putStateToken(tokens, overviewState(locale, state), OperatorStyle.stateRole(state));
        }
        for (var worker : WorkerState.values()) {
            putStateToken(tokens, MessageCatalogue.format(locale, "system.workers.state",
                                Map.of("state", worker.value())), OperatorStyle.stateRole(worker.value()));
        }
        putStateToken(tokens, MessageCatalogue.format(locale, "system.work.recovering", Map.of()),
                            Style.Role.ATTENTION);
        var result = highlightTokens(line, tokens, style);
        return paintModelCounters(result, locale, style);
    }

    private static void putStateToken(Map<String, Style.Role> tokens, String text, Style.@Nullable Role role) {
        if (!text.isEmpty() && role != null) {
            tokens.putIfAbsent(text, role);
        }
    }

    private static String paintModelCounters(String line, String locale, Style style) {
        int extrasStart = modelExtrasStart(line);
        if (extrasStart < 0) {
            return line;
        }
        var result = line;
        var errorWord = wordAfterNumber(MessageCatalogue.format(locale, "system.models.error", Map.of(KEY_COUNT, 2)));
        var retryWord = wordAfterNumber(MessageCatalogue.format(locale, "system.models.retry", Map.of(KEY_COUNT, 2)));
        var singleError = wordAfterNumber(MessageCatalogue.format(locale, "system.models.error", Map.of(KEY_COUNT, 1)));
        var singleRetry = wordAfterNumber(MessageCatalogue.format(locale, "system.models.retry", Map.of(KEY_COUNT, 1)));
        result = OperatorStyle.highlight(result, errorWord, Style.Role.DANGER, style, extrasStart);
        if (result.equals(line)) {
            result = OperatorStyle.highlight(result, singleError, Style.Role.DANGER, style, extrasStart);
        }
        var afterError = result;
        result = OperatorStyle.highlight(result, retryWord, Style.Role.ATTENTION, style, extrasStart);
        if (result.equals(afterError)) {
            result = OperatorStyle.highlight(result, singleRetry, Style.Role.ATTENTION, style, extrasStart);
        }
        return result;
    }

    private static int modelExtrasStart(String line) {
        int col = Math.min(22, line.length());
        while (col < line.length() && line.charAt(col) == ' ') {
            col++;
        }
        int sep = line.indexOf("   ", col);
        return sep >= 0 ? sep + 3 : -1;
    }

    private static String wordAfterNumber(String phrase) {
        int space = phrase.indexOf(' ');
        return space >= 0 && space + 1 < phrase.length() ? phrase.substring(space + 1) : phrase;
    }

    private static String highlightTokens(String line, Map<String, Style.Role> tokens, Style style) {
        if (tokens.isEmpty() || line.isEmpty()) {
            return line;
        }
        var ordered = tokens.entrySet().stream()
                            .sorted(Comparator.<Map.Entry<String, Style.Role>>comparingInt(
                                                entry -> entry.getKey().length()).reversed())
                            .toList();
        var out = new StringBuilder(line.length());
        int pos = 0;
        while (pos < line.length()) {
            var matched = findTokenAt(line, pos, ordered);
            if (matched != null) {
                out.append(style.paint(matched.getValue(), matched.getKey()));
                pos += matched.getKey().length();
            } else {
                out.append(line.charAt(pos));
                pos++;
            }
        }
        return out.toString();
    }

    private static Map.@Nullable Entry<String, Style.Role> findTokenAt(String line, int pos,
                        List<Map.Entry<String, Style.Role>> ordered) {
        for (var entry : ordered) {
            var word = entry.getKey();
            if (line.startsWith(word, pos)) {
                return entry;
            }
        }
        return null;
    }

    private static String overviewState(String locale, String state) {
        return MessageCatalogue.format(locale, "overview.state." + state, Map.of());
    }

    /**
     * Reads the lifecycle state the view states first. The status is read beside the snapshot and
     * never turns a view that was served into a failure.
     *
     * @return the runtime's status, or {@code null} when it could not be read
     */
    private @Nullable RuntimeStatus readStatus() {
        try {
            var response = context.runtime(false).send(HttpRequest.get("/api/v1/status"));
            return response.status() == 200 ? RuntimeStatus.fromJson(response.bodyText()) : null;
        } catch (IOException _) {
            return null;
        }
    }

    /**
     * @param bytes a size in bytes
     * @return the size with its largest unit
     */
    public static String formatBytes(long bytes) {
        return SystemFormatting.bytes(bytes);
    }

    /**
     * @param locale the interface locale
     * @param bytes  a size in bytes
     * @return the size with its largest unit in the locale's decimal mark
     */
    public static String formatBytes(String locale, long bytes) {
        return SystemFormatting.bytes(locale, bytes);
    }
}
