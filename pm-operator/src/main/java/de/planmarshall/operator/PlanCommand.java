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
import java.time.Clock;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.Callable;
import org.jline.terminal.Terminal;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.changes.PlanChangeFile;
import de.planmarshall.api.changes.PlanChangesAnswer;
import de.planmarshall.api.changes.PlanChangesCaptured;
import de.planmarshall.api.changes.PlanChangesRoutes;
import de.planmarshall.api.changes.PlanChangesUnavailable;
import de.planmarshall.api.control.PausePoint;
import de.planmarshall.api.control.PlanSettingsRecord;
import de.planmarshall.api.control.PlanSettingsUpdateResult;
import de.planmarshall.api.display.Display;
import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.http.HttpResponse;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.process.LeafJob;
import de.planmarshall.api.process.LeafTask;
import de.planmarshall.api.process.NodeState;
import de.planmarshall.api.process.OffTrackInfo;
import de.planmarshall.api.process.ProcessNode;
import de.planmarshall.api.process.ProcessTokens;
import de.planmarshall.api.process.ProcessTree;
import de.planmarshall.api.process.TaskActivity;
import de.planmarshall.api.report.ChangeMapRecord;
import de.planmarshall.api.report.DecisionRecord;
import de.planmarshall.api.report.DeliverableSummary;
import de.planmarshall.api.report.OwnCallRecord;
import de.planmarshall.api.report.PlanCompletionReport;
import de.planmarshall.api.report.ReplanningRecord;
import de.planmarshall.api.report.TokenBreakdownItem;
import de.planmarshall.api.report.TokenComponentRecord;
import de.planmarshall.api.report.TokenFormat;
import de.planmarshall.api.report.TokenUsageRecord;
import de.planmarshall.api.resource.ApiErrorCode;
import de.planmarshall.api.runtime.RuntimeClient;
import de.planmarshall.api.start.EntryKind;
import de.planmarshall.operator.overview.OverviewFullScreenApp;
import de.planmarshall.operator.planview.ActivityLines;
import de.planmarshall.operator.planview.ActivityPages;
import de.planmarshall.operator.planview.ChangesLevel;
import de.planmarshall.operator.planview.PlanChangeSizes;
import de.planmarshall.operator.planview.PlanCompletionLevel;
import de.planmarshall.operator.planview.PlanViewFormatting;
import de.planmarshall.operator.planview.PlanViewLevel;
import de.planmarshall.operator.tui.FullScreenAvailability;
import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.Style;
import de.planmarshall.operator.tui.TuiLayout;
import de.planmarshall.operator.tui.TuiRow;
import de.planmarshall.operator.tui.TuiScreenDriver;

import picocli.CommandLine.Command;
import picocli.CommandLine.ITypeConverter;
import picocli.CommandLine.Mixin;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;
import picocli.CommandLine.Spec;
import picocli.CommandLine.TypeConversionException;

/**
 * {@code pm-operator plan}: inspects, adds, pauses, resumes, watches, or terminates plans
 * (01-commands.adoc, 19-actions.adoc).
 * <p>
 * The class carried a class-wide {@code java:S2583} suppression for the keys
 * {@code AaJMMrgFnXSA1tbH3ZNS} and {@code AaJMMrgFnXSA1tbH3ZNT}, whose conditions Sonar reported
 * without a line (PLAN-245). The null flow the declared types hid here is the epic of a process
 * tree, which the tree's head carries only for a plan under an epic: the local that holds it now
 * declares that null, so its guards stay guards, and the keys no longer rest on a class-wide
 * suppression.
 */
@Command(name = "plan", description = "Inspects or controls plans.",
                    subcommands = {
                                        PlanCommand.AddCommand.class,
                                        PlanCommand.PauseCommand.class,
                                        PlanCommand.StartCommand.class,
                                        PlanCommand.FindingsCommand.class,
                                        PlanCommand.WatchesCommand.class,
                                        PlanCommand.CancelCommand.class,
                                        PlanCommand.AbandonCommand.class,
                                        PlanCommand.ResolveCommand.class,
                                        PlanCommand.SettingsCommand.class,
                                        PlanCommand.ChatCommand.class,
                                        PlanCommand.ReportCommand.class
                    })
@OperatorVerb
@ReadVerb
public final class PlanCommand implements Callable<Integer> {

    private static final String VERB_SETTINGS = "plan settings ";
    private static final String KIND = "plan";
    private static final String RUNNING_STATE = "running";
    private static final String PLANS_API = "/api/v1/plans/";
    private static final String PROCESS_PATH = "/process";

    private static final String KEY_DURATION = "duration";
    private static final String KEY_TOKENS = "tokens";
    private static final String KEY_VALUE = "value";
    private static final String KEY_PROJECT = "project";
    private static final String KEY_REASON = "reason";
    private static final String KEY_TOTAL = "total";
    private static final String KEY_INPUT = "input";
    private static final String KEY_OUTPUT = "output";
    private static final String KEY_COUNT = "count";
    private static final String KEY_RUN = "run";
    private static final String KEY_SIGNAL = "signal";
    private static final String KEY_STATE_ROW = "state";
    private static final String KEY_ASPECT = "aspect";
    private static final String PHASE = "phase";
    /** The cells of the title column of the printed tree; a longer title moves only its own row. */
    private static final int TITLE_COLUMN = 30;
    private static final String SETTINGS_SUFFIX = "/settings";

    private final OperatorContext context;
    private @Nullable FullScreenAvailability pendingUnavailable;
    private int pendingUnavailableColumns;

    @Spec
    CommandSpec spec = CommandSpec.create();

    @Parameters(index = "0", arity = "0..1", descriptionKey = HelpTexts.PLAN_ID_KEY,
                        description = HelpTexts.PLAN_ID)
    @Nullable
    String planId;

    @Option(names = "--all", descriptionKey = "plan.option.all", description = "Show all details")
    boolean all;

    @Option(names = "--depth", paramLabel = "<n>", converter = DepthConverter.class,
                        descriptionKey = "plan.option.depth",
                        description = "Opens n levels of the process tree (default 3).")
    @Nullable
    Integer depth;

    @Option(names = {"--task", "--activity"}, descriptionKey = "plan.option.activity",
                        description = "Task ID for worker activity")
    @Nullable
    String activity;

    @Option(names = "--tokens", descriptionKey = "plan.option.tokens", description = "Show tokens so far")
    boolean tokens;

    @Option(names = "--components", descriptionKey = "plan.option.components",
                        description = "Show raw token components")
    boolean components;

    @Option(names = "--watch", descriptionKey = "plan.option.watch", description = HelpTexts.WATCH_PLAN)
    boolean watch;

    @Option(names = "--changes", descriptionKey = "plan.option.changes",
                        description = "Print the plan's changes into the scrollback")
    boolean changes;

    @Option(names = "--file", paramLabel = "<path>", descriptionKey = "plan.option.file",
                        description = "With --changes: print one file's hunks")
    @Nullable
    String changesFile;

    @Option(names = "--print", descriptionKey = "plan.option.print",
                        description = "Prints the plan into the scrollback instead of opening the full-screen view.")
    boolean print;

    @Option(names = "--json", descriptionKey = "operator.json.option.plan",
                        description = "Prints the plan as JSON; never opens a view.")
    boolean json;

    PlanCommand(OperatorContext context) {
        this.context = Objects.requireNonNull(context, "context");
    }

    /**
     * Renders the refusal of a read on stderr. The body decides what the refusal
     * says: a code the runtime names keeps its own texts, and a 404 that names none is a route this
     * runtime does not know, never a fixed "not found". Its callers are the 404 of {@code plan <id>}
     * and of {@code plan <id> --activity} in this class, {@code epic <id>} in
     * {@link EpicCommand}, and the body-worded 404 paths in {@link AnswerCommand},
     * {@link ProjectCommand}, and {@link ReportsCommand}; {@code epic decompose} reads its 404 in
     * {@code DecompositionSupport}, not here.
     *
     * @param err      the verb's error output
     * @param context  the operator context, which knows where the person is
     * @param verb     the verb that was attempted
     * @param response the runtime's answer
     * @return the exit code of a refusal
     */
    static int refuseRead(PrintWriter err, OperatorContext context, String verb, HttpResponse response) {
        var refusal = new OperatorRefusedException(verb, response);
        RefusalRenderer.render(err, context, refusal);
        return refusal.exitCode();
    }

    /**
     * @return the flag {@code --changes} cannot be combined with, or {@code null} when the verb
     *         combines nothing
     */
    private @Nullable String conflictingChangesFlag() {
        if (!changes && changesFile == null) {
            return null;
        }
        if (activity != null) {
            return "--activity";
        }
        if (tokens) {
            return "--tokens";
        }
        if (components) {
            return "--components";
        }
        return watch ? "--watch" : null;
    }

    /**
     * Prints a local refusal of a verb run as one shell command on stderr, where every refusal goes
     * ({@code 03-dialogues.adoc#refusals}), so stdout carries none of it.
     *
     * @param err  the verb's error output
     * @param line the refusal's text in the operator's locale
     * @return the exit code of a refusal
     */
    private static int refuse(PrintWriter err, String line) {
        return ConfigCommand.refuse(err, line);
    }

    @Override
    public Integer call() throws IOException {
        var out = spec.commandLine().getOut();
        var err = spec.commandLine().getErr();
        var locale = context.clientEnvironment().locale();
        if (json && watch) {
            // A watch is a stream of frames, never one document: the two cannot both be asked for.
            throw Usage.refuseDocument(spec, locale, "operator.json.watch_conflict", Map.of());
        }
        if (json && (changes || changesFile != null || (activity != null && !activity.isBlank()))) {
            // These select another read than the process tree: printing the tree instead would
            // answer a document the caller did not ask for.
            throw Usage.refuseDocument(spec, locale, "operator.json.selector_conflict", Map.of());
        }
        if (conflictingChangesFlag() != null) {
            throw Usage.refuse(spec, locale, "operator.plan.changes.conflict", Map.of());
        }
        if (changesFile != null && changesFile.isBlank()) {
            throw Usage.refuse(spec, locale, "operator.plan.changes.file_blank", Map.of());
        }
        if (json) {
            return printJson(out);
        }
        var fullScreen = runFullScreen(out);
        if (fullScreen != null) {
            return fullScreen;
        }
        var runtime = context.runtime(true);

        if (planId != null && !planId.isBlank()) {
            return showOnePlan(out, err, runtime);
        }
        return listPlans(out, runtime);
    }

    /**
     * Prints the runtime's plan document, passed through (Q-26 of 2026-12-08): one plan's process
     * with its plan id, or the running plans' list when no plan is named.
     *
     * @param out the command's output
     * @return the exit code
     */
    private int printJson(PrintWriter out) throws IOException {
        var runtime = context.runtime(true);
        var path = planId != null && !planId.isBlank()
                            ? PLANS_API + OperatorUrlUtil.encodePathSegment(planId) + PROCESS_PATH
                            : "/api/v1/plans";
        var response = runtime.send(HttpRequest.get(path));
        if (response.status() == 200) {
            out.println(response.bodyText());
            out.flush();
            return 0;
        }
        // The handler renders a machine-readable run's refusal as the error document.
        throw new OperatorRefusedException("plan " + (planId != null ? planId : "list"), response);
    }

    private int showOnePlan(PrintWriter out, PrintWriter err, RuntimeClient runtime) throws IOException {
        if (changes || changesFile != null) {
            return printChanges(out, runtime, planId);
        }
        if (activity != null && !activity.isBlank()) {
            return printActivity(out, err, runtime);
        }
        var path = PLANS_API + OperatorUrlUtil.encodePathSegment(planId) + PROCESS_PATH;
        if (depth != null) {
            path += "?depth=" + depth;
        }
        var response = runtime.send(HttpRequest.get(path));
        if (response.status() == 200) {
            if (pendingUnavailable != null) {
                var unavailable = pendingUnavailable;
                pendingUnavailable = null;
                TuiScreenDriver.printUnavailable(context, err, unavailable, TuiLayout.View.PLAN,
                                    pendingUnavailableColumns);
            }
            printProcess(out, response.bodyText());
            return 0;
        }
        if (response.status() == 404) {
            var refusal = new OperatorRefusedException("plan", response);
            if (refusal.code() == ApiErrorCode.SCOPE_NOT_FOUND
                                || "scope_not_found".equals(refusal.rawCode())) {
                RefusalRenderer.renderParts(err, context, "operator.plan.not_found",
                                    Map.of("id", TerminalSanitizer.sanitizeLine(planId == null ? "" : planId)));
                return 1;
            }
            return refuseRead(err, context, "plan", response);
        }
        throw new OperatorRefusedException("plan " + planId, response);
    }

    private int printActivity(PrintWriter out, PrintWriter err, RuntimeClient runtime) throws IOException {
        var path = PLANS_API + OperatorUrlUtil.encodePathSegment(planId)
                            + "/tasks/" + OperatorUrlUtil.encodePathSegment(activity) + "/activity";
        var response = runtime.send(HttpRequest.get(path));
        if (response.status() == 200) {
            final TaskActivity first;
            try {
                first = TaskActivity.fromJson(response.bodyText());
            } catch (IOException _) {
                // Not a task activity the parser can read: print the body as it came
                out.println(response.bodyText());
                out.flush();
                return 0;
            }
            // A further page that fails is no first page to print as it came: the read fails as a whole.
            var taskActivity = ActivityPages.readFurther(first, path, runtime::send);
            var taskState = taskStateOf(runtime, planId, taskActivity.taskId());
            printTaskActivity(out, planId, taskActivity, taskState);
            return 0;
        }
        if (response.status() == 404) {
            return refuseRead(err, context, "plan", response);
        }
        throw new OperatorRefusedException("plan activity " + planId + " " + activity, response);
    }

    private void printProcess(PrintWriter out, String body) throws IOException {
        if (body.contains("\"nodes\"") || body.contains("\"plan_id\"")) {
            try {
                var tree = ProcessTree.fromJson(body);
                printProcessTree(out, tree);
                return;
            } catch (IOException _) {
                // Not a process tree the parser can read: fall through to print bodyText
            }
        }
        out.println(body);
        out.flush();
    }

    private int listPlans(PrintWriter out, RuntimeClient runtime) throws IOException {
        // List running plans
        var response = runtime.send(HttpRequest.get("/api/v1/plans"));
        if (response.status() == 200) {
            var locale = context.locale();
            var rows = ActionSupport.served(response.bodyText(), "plans").stream()
                                .map(plan -> listRow(locale, plan)).toList();
            if (rows.isEmpty()) {
                out.println(MessageCatalogue.format(locale, "operator.plan.none_running", Map.of()));
            } else {
                ActionSupport.printWorkList(out, MessageCatalogue.format(locale, "operator.plan.running_title", Map.of()),
                                    rows, OperatorStyle.of(context));
            }
            out.flush();
            return 0;
        }
        throw new OperatorRefusedException("plan list", response);
    }

    /** One running plan of the list: its id, its phase and its state in the operator's words, and its title. */
    private static ActionSupport.WorkRow listRow(String locale, Map<String, Object> plan) {
        var state = JsonTree.string(plan, KEY_STATE_ROW);
        return new ActionSupport.WorkRow(
                            OutputSafety.stripControlSequences(Objects.requireNonNullElse(JsonTree.string(plan, "id"), "")),
                            List.of(EpicCommand.phaseWord(locale, JsonTree.string(plan, PHASE)),
                                                EpicCommand.planStateWord(locale, state)),
                            state, ActionSupport.markedTitle(plan));
    }

    /**
     * Opens the full-screen plan view when the verb is run interactively for one plan and without
     * a scrollback-only flag ({@code --print}, {@code --all}, {@code --depth}, {@code --activity},
     * {@code --tokens}, {@code --components}, {@code --watch}).
     *
     * @param out the writer of the console
     * @return {@code 0} when the view was left normally, {@code 130} when a dialogue of the view was
     *         interrupted, or {@code null} to use the scrollback
     * @throws IOException when the terminal cannot be opened
     */
    private @Nullable Integer runFullScreen(PrintWriter out) throws IOException {
        if (planId == null || planId.isBlank() || print || all || depth != null || activity != null
                            || tokens || components || watch || changes || changesFile != null) {
            return null;
        }
        if (!context.isInteractiveTerminal()) {
            // The view was asked for and cannot open: the reason is said once the plan was read, as
            // `plans` and `projects` say it (15-overview.adoc, a view that cannot open).
            pendingUnavailable = FullScreenAvailability.refused(FullScreenAvailability.Reason.NON_INTERACTIVE);
            pendingUnavailableColumns = 0;
            return null;
        }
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
                                TuiLayout.needed(TuiLayout.View.PLAN));
            if (!availability.available()) {
                // A plan that does not exist must be refused before the fallback notice is shown.
                pendingUnavailable = availability;
                pendingUnavailableColumns = terminal.getColumns();
                return null;
            }
            var app = new OverviewFullScreenApp(
                                context, terminal,
                                OverviewFullScreenApp.InitialSelection.plan(planId),
                                context.clock(),
                                new OverviewStateStore(context.stateDirectory()),
                                context.noticeBuffer());
            var result = app.run(out);
            if (app.interrupted() || result == TuiScreenDriver.Result.INTERRUPTED) {
                return StartPrompt.EXIT_INTERRUPTED;
            }
            if (result != TuiScreenDriver.Result.LEFT) {
                return null;
            }
            return 0;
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
                    // Terminal close failure ignored
                }
            }
        }
    }

    /**
     * Prints a plan's changes into the scrollback ({@code plan <id> --changes [--file <path>]},
     * 16-plan-view.adoc#changes). The head's figures are the plan's own size of change, and every
     * path and line is printed after its control sequences are removed.
     *
     * @param out     the writer of the console
     * @param runtime the runtime client
     * @param planId  the plan
     * @return {@code 0} when the changes or the file were printed, {@code 1} for a plan or a file
     *         the runtime does not hold
     * @throws IOException when the runtime cannot be read
     */
    private int printChanges(PrintWriter out, RuntimeClient runtime, String planId) throws IOException {
        var locale = context.clientEnvironment().locale();
        var response = runtime.send(HttpRequest.get(PlanChangesRoutes.plan(planId).list()));
        if (response.status() == 404) {
            RefusalRenderer.render(spec.commandLine().getErr(), context,
                                new OperatorRefusedException("plan changes", response));
            return 1;
        }
        if (response.status() != 200) {
            throw new OperatorRefusedException("plan changes " + planId, response);
        }
        var answer = PlanChangesAnswer.fromJson(response.bodyText());
        if (answer instanceof PlanChangesUnavailable) {
            // A state the runtime reports is a refusal of the request: exit 1, the text on stderr.
            return refuse(spec.commandLine().getErr(),
                                MessageCatalogue.format(locale, "plan.changes.unavailable", Map.of()));
        }
        var level = new ChangesLevel(planId, answer, PlanChangeSizes.sizeOf(runtime, planId));
        out.println(level.breadcrumb(locale));
        if (changesFile == null || !(answer instanceof PlanChangesCaptured captured)) {
            // The whole list, or the refusal's own text: a plan without a capture holds no file.
            printRows(out, level.printableRows(locale));
            return 0;
        }
        return printOneFile(out, runtime, planId, locale, level, captured);
    }

    /**
     * Prints one file's hunks, its row alone when it is binary, or the text that says the file is not
     * in the plan's changes ({@code plan <id> --changes --file <path>}).
     *
     * @param out       the writer of the console
     * @param runtime   the runtime client
     * @param planId    the plan
     * @param locale    the interface locale
     * @param level     the plan's changes
     * @param captured  the list the runtime answered
     * @return {@code 0} when the file or its row was printed, {@code 1} when it is not in the list
     * @throws IOException when the runtime cannot be read
     */
    private int printOneFile(PrintWriter out, RuntimeClient runtime, String planId, String locale,
                        ChangesLevel level, PlanChangesCaptured captured)
                        throws IOException {
        var binaryRow = level.printableFileRowOf(changesFile, locale);
        if (binaryRow != null && isBinary(captured, changesFile)) {
            // A binary file answers no lines: its row is the whole answer.
            printRows(out, List.of(binaryRow));
            return 0;
        }
        var fileResponse = runtime.send(HttpRequest.get(PlanChangesRoutes.plan(planId).file(changesFile)));
        if (fileResponse.status() == 404) {
            return noSuchFile(locale);
        }
        if (fileResponse.status() != 200) {
            throw new OperatorRefusedException("plan changes " + planId + " " + changesFile, fileResponse);
        }
        if (!level.showFile(PlanChangeFile.fromJson(fileResponse.bodyText()), level.answer())) {
            // The answer is this call's own list, so the identity check cannot fire here: the file the
            // runtime answered is simply not one of the list's rows.
            return noSuchFile(locale);
        }
        printRows(out, level.openFilePrintableRows(locale));
        return 0;
    }

    private int noSuchFile(String locale) {
        var err = spec.commandLine().getErr();
        err.println(OperatorStyle.refused(MessageCatalogue.format(locale, "plan.changes.file_not_found",
                            Map.of("path", OutputSafety.stripControlSequences(changesFile)))));
        err.flush();
        return 1;
    }

    private void printRows(PrintWriter out, List<TuiRow> rows) {
        var style = OperatorStyle.of(context);
        for (var row : rows) {
            // The printed form carries no indent: a piped hunk line begins with its own marker.
            for (var segment : row.segments()) {
                var role = segment.role();
                if (role == null) {
                    out.print(segment.text());
                } else {
                    out.print(style.paint(role, Objects.requireNonNull(segment.text(), "text")));
                }
            }
            out.println();
        }
        out.flush();
    }

    /**
     * @param captured the list
     * @param path     the file's path
     * @return {@code true} when the list marks the file binary
     */
    private static boolean isBinary(PlanChangesCaptured captured, String path) {
        return captured.files().stream()
                            .filter(file -> file.path().equals(path))
                            .findFirst()
                            .map(file -> file.binary())
                            .orElse(false);
    }

    private @Nullable String taskStateOf(RuntimeClient runtime, String planId, String taskId) {
        try {
            var response = runtime.send(HttpRequest.get(PLANS_API + OperatorUrlUtil.encodePathSegment(planId)
                                + PROCESS_PATH));
            if (response.status() != 200) {
                return null;
            }
            return findTaskStatus(ProcessTree.fromJson(response.bodyText()).nodes(), taskId);
        } catch (IOException | IllegalArgumentException _) {
            return null;
        }
    }

    private static @Nullable String findTaskStatus(List<ProcessNode> nodes, String taskId) {
        for (var node : nodes) {
            for (var task : node.leafTasks()) {
                if (task.taskId().equals(taskId)) {
                    return task.status();
                }
            }
            var nested = findTaskStatus(node.subNodes(), taskId);
            if (nested != null) {
                return nested;
            }
        }
        return null;
    }

    private void printTaskActivity(PrintWriter out, String planId, TaskActivity act,
                        @Nullable String taskState) {
        var locale = context.clientEnvironment().locale();
        var cleanPlan = OutputSafety.stripControlSequences(planId);
        var cleanTask = OutputSafety.stripControlSequences(act.taskId());
        out.printf("%s" + Glyphs.SEP + "%s%n", cleanPlan, cleanTask);

        var duration = Display.duration(locale, act.durationSeconds());
        var tokensStr = MessageCatalogue.format(locale, "report.completion.tokens_count",
                            Map.of(KEY_TOKENS, TokenFormat.formatTokens(act.tokensSoFar(), false, locale)));
        out.println("  " + MessageCatalogue.format(locale, "operator.plan.activity.subheader", Map.of(
                            "role", OutputSafety.stripControlSequences(act.role()),
                            "harness", OutputSafety.stripControlSequences(act.harness()),
                            "model", OutputSafety.stripControlSequences(act.model()),
                            "attempt", act.attempt(),
                            KEY_STATE_ROW, PlanViewFormatting.shortTaskState(locale,
                                                taskState != null ? taskState : RUNNING_STATE),
                            KEY_DURATION, duration,
                            KEY_TOKENS, tokensStr)));

        // The notes the full-screen level draws below its head (16-plan-view.adoc#activity).
        long gap = ActivityPages.gap(act);
        if (gap > 0) {
            out.println("  " + MessageCatalogue.format(locale, "plan.activity.gap", Map.of(KEY_COUNT, gap)));
        }
        if (act.serverOnly()) {
            out.println("  " + MessageCatalogue.format(locale, "plan.activity.server_only", Map.of()));
        }
        var lines = ActivityLines.of(locale, context.clock(), act.entries());
        if (lines.isEmpty()) {
            out.println("  " + MessageCatalogue.format(locale, "plan.activity.empty", Map.of()));
        }
        for (var line : lines) {
            out.println(line.text());
        }

        var offTrack = act.offTrack();
        if (offTrack != null) {
            printOffTrack(out, locale, offTrack);
        }
        out.flush();
    }

    private void printOffTrack(PrintWriter out, String locale, OffTrackInfo offTrack) {
        var sig = PlanViewFormatting.signal(locale, offTrack.signal());
        var action = PlanViewFormatting.action(locale, offTrack.action());
        boolean bounded = offTrack.value() != null && offTrack.threshold() != null;
        var key = bounded
                            ? "operator.plan.activity.off_track_banner"
                            : "operator.plan.activity.off_track_plain";
        var args = bounded
                            ? Map.<String, Object>of(KEY_SIGNAL, sig, KEY_VALUE, offTrack.value(),
                            "threshold", offTrack.threshold(), "action", action)
                            : Map.<String, Object>of(KEY_SIGNAL, sig, "action", action);
        out.println("  " + OperatorStyle.paintWarning(MessageCatalogue.format(locale, key, args),
                            OperatorStyle.of(context)));
    }

    /**
     * @param tree   the process tree
     * @param locale the interface locale
     * @return the pull request part of the tree's head line, empty when the plan has none
     */
    private static String pullRequestSuffix(OperatorContext context, ProcessTree tree, String locale) {
        var number = tree.pullRequestNumber();
        if (number == null) {
            return "";
        }
        var url = tree.pullRequestUrl();
        var urlPart = url != null ? " " + OutputSafety.stripControlSequences(url) : "";
        return Glyphs.SEP + MessageCatalogue.format(locale, "operator.plan.tree.pull_request",
                            Map.of("number", OperatorStyle.link(context, url, String.valueOf(number)))) + urlPart;
    }

    private void printProcessTree(PrintWriter out, ProcessTree tree) {
        var projectStr = OutputSafety.stripControlSequences(tree.project().projectId());
        @Nullable String epicStr = tree.epic() != null
                            ? OutputSafety.stripControlSequences(tree.epic().epicId()) : null;
        var planStr = OutputSafety.stripControlSequences(tree.planId());

        if (!projectStr.isEmpty()) {
            if (epicStr != null && !epicStr.isEmpty()) {
                out.printf("%s " + Glyphs.CHEVRON + " %s " + Glyphs.CHEVRON + " %s%n", projectStr, epicStr, planStr);
            } else {
                out.printf("%s " + Glyphs.CHEVRON + " %s%n", projectStr, planStr);
            }
        }

        var locale = context.clientEnvironment().locale();
        var durationStr = tree.durationSeconds() > 0 ? Glyphs.SEP + Display.duration(locale, tree.durationSeconds()) : "";
        var prStr = pullRequestSuffix(context, tree, locale);
        out.printf("%s" + Glyphs.SEP + "%s" + Glyphs.SEP + "%s%s%s%n",
                            planStr,
                            OutputSafety.stripControlSequences(tree.currentPhase()),
                            OutputSafety.stripControlSequences(PlanViewFormatting.phaseState(locale, tree.phaseState())),
                            durationStr,
                            prStr);

        if (!projectStr.isEmpty()) {
            if (epicStr != null && !epicStr.isEmpty()) {
                out.printf("  %s" + Glyphs.SEP + "%s %s %s%n",
                                    MessageCatalogue.format(locale, "operator.plan.tree.context",
                                                        Map.of(KEY_PROJECT, projectStr)),
                                    MessageCatalogue.format(locale, "common.kind.epic", Map.of()),
                                    AsciiOutput.pad(out, epicStr, 20),
                                    MessageCatalogue.format(locale, "operator.plan.tree.hint_project_epic",
                                                        Map.of(KEY_PROJECT, projectStr, "epic", epicStr)));
            } else {
                out.printf("  %s%s%n",
                                    MessageCatalogue.format(locale, "operator.plan.tree.context",
                                                        Map.of(KEY_PROJECT, AsciiOutput.pad(out, projectStr, 35))),
                                    MessageCatalogue.format(locale, "operator.plan.tree.hint_project",
                                                        Map.of(KEY_PROJECT, projectStr)));
            }
        }

        out.printf("  %s   %s %s%n",
                            MessageCatalogue.format(locale, "operator.plan.tree.tokens_so_far", Map.of()),
                            AsciiOutput.pad(out, formatTokens(tree.tokensSoFar(), locale), 25),
                            MessageCatalogue.format(locale, "operator.plan.tree.tokens_hint",
                                                Map.of("plan", planStr)));

        int maxDepth = parseDepth(depth, all);
        renderNodes(out, tree.nodes(), 1, new TreeColumns(maxDepth, stateWidth(out, tree.nodes(), locale, maxDepth)));
        out.flush();
    }

    /**
     * What every row of the printed tree shares.
     *
     * @param maxDepth   the deepest level that is printed
     * @param stateWidth the width of the state column
     */
    private record TreeColumns(int maxDepth, int stateWidth) {
    }

    private void renderNodes(PrintWriter out, List<ProcessNode> nodes, int level, TreeColumns columns) {
        for (var node : nodes) {
            renderNode(out, node, level, columns);
        }
    }

    /**
     * @param out      the writer the tree is printed on
     * @param nodes    the nodes of the tree
     * @param locale   the interface locale
     * @param maxDepth the deepest level that is printed
     * @return the width of the state column: that of its longest cell as the writer writes it, which
     *         is the longest state word of the language, or a cell the tree prints that is longer (a
     *         node that ran more than once, the word of a task or of a job)
     */
    private static int stateWidth(PrintWriter out, List<ProcessNode> nodes, String locale, int maxDepth) {
        var cells = new ArrayList<String>();
        for (var state : NodeState.values()) {
            cells.add(PlanViewFormatting.shortState(locale, state));
        }
        addStateCells(cells, nodes, locale, 1, maxDepth);
        int width = 0;
        for (var cell : cells) {
            width = Math.max(width, AsciiOutput.cells(out, cell));
        }
        return width;
    }

    /** Adds the state cells of the rows {@link #renderNode} prints for these nodes and below them. */
    private static void addStateCells(List<String> cells, List<ProcessNode> nodes, String locale, int level,
                        int maxDepth) {
        for (var node : nodes) {
            var state = NodeState.fromValue(node.state());
            if (node.pruneReason() == null && state != NodeState.NOT_IN_PLAN) {
                cells.add(nodeStateCell(node, state, locale));
                if (level < maxDepth) {
                    addLeafStateCells(cells, node, locale);
                    addStateCells(cells, node.subNodes(), locale, level + 1, maxDepth);
                }
            }
        }
    }

    private static void addLeafStateCells(List<String> cells, ProcessNode node, String locale) {
        for (var task : node.leafTasks()) {
            cells.add(PlanViewFormatting.shortTaskState(locale, task.status()));
        }
        var job = node.leafJob();
        if (job != null) {
            cells.add(PlanViewFormatting.shortTaskState(locale, job.status()));
        }
    }

    /**
     * @param node   a node the tree prints
     * @param state  the node's state
     * @param locale the interface locale
     * @return the state cell of the node's row: its word of the plan view, never the name the wire
     *         gives it, and behind it how often a done node ran when it ran more than once
     */
    private static String nodeStateCell(ProcessNode node, NodeState state, String locale) {
        var word = PlanViewFormatting.shortState(locale, state);
        return node.runCount() > 1 && state == NodeState.DONE ? word + " " + Glyphs.TIMES + node.runCount() : word;
    }

    /**
     * @param kind   the kind of a tree node
     * @param locale the interface locale
     * @return the word that precedes the node's title: the phase word for a phase, the
     *         sub-workflow word for a sub-workflow, nothing for any other kind
     */
    private static String kindPrefix(@Nullable String kind, String locale) {
        if (PHASE.equals(kind)) {
            return MessageCatalogue.format(locale, "plan.node.kind.phase", Map.of());
        }
        if ("sub_workflow".equals(kind)) {
            return MessageCatalogue.format(locale, "plan.node.kind.sub_workflow", Map.of());
        }
        return "";
    }

    /**
     * @param title the node's title
     * @param locale the interface locale
     * @return {@code true} when the title already names its own kind, in the interface's word or in
     *         the runtime's own English one; a title that merely starts with the kind's letters
     *         ({@code Phasenplan}) names no kind
     */
    private static boolean titleNamesItsKind(String title, String locale) {
        var phase = MessageCatalogue.format(locale, "plan.node.kind.phase", Map.of());
        var subWorkflow = MessageCatalogue.format(locale, "plan.node.kind.sub_workflow", Map.of());
        return startsWithKindWord(title, PHASE) || startsWithKindWord(title, "sub-workflow")
                            || (!phase.isBlank() && startsWithKindWord(title, phase))
                            || (!subWorkflow.isBlank() && startsWithKindWord(title, subWorkflow));
    }

    /**
     * @param title the node's title
     * @param word  the kind's word
     * @return {@code true} when the title is that word or starts with it as a word of its own,
     *         never when it only starts with its letters
     */
    private static boolean startsWithKindWord(String title, String word) {
        return title.equals(word) || title.startsWith(word + " ");
    }

    private void renderNode(PrintWriter out, ProcessNode node, int level, TreeColumns columns) {
        var indent = "  ".repeat(level);
        var stateEnum = NodeState.fromValue(node.state());
        // The sign comes from the table the writer writes in, so the plain signs stay distinct
        // (not in plan `.`, not taken `-`) and the cell is measured as written.
        var glyph = Glyphs.stateGlyph(stateEnum, AsciiOutput.isConverting(out));
        var locale = context.clientEnvironment().locale();

        if (node.pruneReason() != null || stateEnum == NodeState.NOT_IN_PLAN) {
            printNodeNotInPlan(out, locale, indent, signCell(out, null, glyph), node);
            return;
        }

        int maxDepth = columns.maxDepth();
        var stateCol = AsciiOutput.pad(out, nodeStateCell(node, stateEnum, locale), columns.stateWidth());

        var kindPrefix = kindPrefix(node.kind(), locale);
        var title = OutputSafety.stripControlSequences(node.title());
        if (titleNamesItsKind(title, locale)) {
            kindPrefix = "";
        }
        var titleCol = kindPrefix.isEmpty() ? title : kindPrefix + " " + title;

        printRow(out, indent, signCell(out, OperatorStyle.stateRole(stateEnum.value()), glyph), stateCol,
                            titleCol, nodeInfo(node, stateEnum, locale));

        if ((level + 1) <= maxDepth && !node.leafTasks().isEmpty()) {
            printLeafTasks(out, node.leafTasks(), level + 1, columns.stateWidth());
        }

        var leafJob = node.leafJob();
        if ((level + 1) <= maxDepth && leafJob != null) {
            printLeafJob(out, leafJob, level + 1, columns.stateWidth());
        }

        if (level < maxDepth && !node.subNodes().isEmpty()) {
            renderNodes(out, node.subNodes(), level + 1, columns);
        }
    }

    private void printNodeNotInPlan(PrintWriter out, String locale, String indent, String glyph, ProcessNode node) {
        var reason = PlanViewFormatting.pruneReason(locale, node.pruneReason());
        out.println(indent + glyph + " " + MessageCatalogue.format(
                            locale, "operator.plan.tree.not_in_plan", Map.of(
                                                "title", OutputSafety.stripControlSequences(node.title()),
                                                KEY_REASON, reason.isBlank() ? "" : " (" + reason + ")")));
    }

    /**
     * @param node   the node
     * @param state  the node's state
     * @param locale the interface locale
     * @return the parts that follow the node's title, as one text
     */
    private static String nodeInfo(ProcessNode node, NodeState state, String locale) {
        var infoParts = new ArrayList<String>();
        var currentRunStr = node.currentRun() > 1 && state == NodeState.RUNNING
                            ? MessageCatalogue.format(locale, "operator.plan.tree.run", Map.of(KEY_RUN, node.currentRun()))
                            : "";
        var durationStr = node.durationSeconds() > 0 ? Display.duration(locale, node.durationSeconds()) : "";
        if (!currentRunStr.isEmpty()) {
            infoParts.add(currentRunStr);
        }
        if (!durationStr.isEmpty()) {
            infoParts.add(durationStr);
        }
        if (!node.leafTasks().isEmpty()) {
            long doneCount = node.leafTasks().stream()
                                .filter(task -> "done".equalsIgnoreCase(task.status())
                                                    || "submitted".equalsIgnoreCase(task.status()))
                                .count();
            infoParts.add(MessageCatalogue.format(locale, "operator.plan.tree.tasks",
                                Map.of("done", doneCount, KEY_TOTAL, node.leafTasks().size())));
        }
        if (node.waitsFor() != null && !node.waitsFor().isBlank()) {
            infoParts.add(MessageCatalogue.format(locale, "operator.plan.tree.waits",
                                Map.of("target", OutputSafety.stripControlSequences(node.waitsFor()))));
        }
        return String.join(Glyphs.SEP, infoParts);
    }

    private void printLeafTasks(PrintWriter out, List<LeafTask> tasks, int level, int stateWidth) {
        var locale = context.clientEnvironment().locale();
        var taskIndent = "  ".repeat(level);
        for (var task : tasks) {
            var taskGlyph = signCell(out, OperatorStyle.stateRole(task.status()),
                                PlanViewLevel.taskGlyph(task.status(), AsciiOutput.isConverting(out)));
            var taskStateCol = AsciiOutput.pad(out, PlanViewFormatting.shortTaskState(locale, task.status()),
                                stateWidth);
            var taskDesc = OutputSafety.stripControlSequences(task.taskId() + " (" + task.role() + ")");
            var taskInfoParts = new ArrayList<String>();
            if (task.durationSeconds() > 0) {
                taskInfoParts.add(Display.duration(locale, task.durationSeconds()));
            }
            var taskOutcome = task.outcome();
            if (taskOutcome != null && !taskOutcome.isBlank()
                                && !PlanViewLevel.outcomeImpliedByState(task.status(), taskOutcome)) {
                taskInfoParts.add(closedWord(locale, "plan.task.outcome.", taskOutcome));
            }
            if (task.offTrack() != null) {
                taskInfoParts.add(MessageCatalogue.format(locale, "operator.plan.tree.off_track",
                                    Map.of(KEY_SIGNAL, PlanViewFormatting.signal(locale, task.offTrack().signal()))));
            }
            printRow(out, taskIndent, taskGlyph, taskStateCol, taskDesc,
                                String.join(Glyphs.SEP, taskInfoParts));
        }
    }

    private void printLeafJob(PrintWriter out, LeafJob job, int level, int stateWidth) {
        var locale = context.clientEnvironment().locale();
        var jobIndent = "  ".repeat(level);
        var jobGlyph = signCell(out, OperatorStyle.stateRole(job.status()),
                            PlanViewLevel.taskGlyph(job.status(), AsciiOutput.isConverting(out)));
        var jobStateCol = AsciiOutput.pad(out, PlanViewFormatting.shortTaskState(locale, job.status()), stateWidth);
        var jobDesc = MessageCatalogue.format(locale, "plan.node.kind.job", Map.of())
                            + OutputSafety.stripControlSequences(" (" + job.kind() + ")");
        var jobInfoParts = new ArrayList<String>();
        if (job.durationSeconds() > 0) {
            jobInfoParts.add(Display.duration(locale, job.durationSeconds()));
        }
        if (job.waitsSlot()) {
            jobInfoParts.add(MessageCatalogue.format(locale, "operator.plan.tree.waits_slot", Map.of()));
        }
        var jobOutcome = job.outcome();
        if (jobOutcome != null && !jobOutcome.isBlank()
                            && !PlanViewLevel.outcomeImpliedByState(job.status(), jobOutcome)) {
            jobInfoParts.add(closedWord(locale, "plan.job.outcome.", jobOutcome));
        }
        printRow(out, jobIndent, jobGlyph, jobStateCol, jobDesc,
                            String.join(Glyphs.SEP, jobInfoParts));
    }

    /**
     * @param out   the writer the row is printed on
     * @param role  the colour role of the state, or {@code null}
     * @param glyph the sign of the state, in the table the writer writes in
     * @return the painted sign, padded to the widest sign of that table: the plain sign of a running
     *         node takes two cells, and the rows of the other states stay in its column
     */
    private String signCell(PrintWriter out, Style.@Nullable Role role, String glyph) {
        var converting = AsciiOutput.isConverting(out);
        int width = 0;
        for (var state : NodeState.values()) {
            width = Math.max(width, AsciiOutput.cells(out, Glyphs.stateGlyph(state, converting)));
        }
        return paintState(role, glyph) + " ".repeat(Math.max(0, width - AsciiOutput.cells(out, glyph)));
    }

    /**
     * @param locale the interface locale
     * @param prefix the key prefix of a closed list
     * @param value  the value the runtime served
     * @return the catalogue word of the value, or the value as written when the list has no key
     */
    private static String closedWord(String locale, String prefix, String value) {
        var key = prefix + value.toLowerCase(Locale.ROOT);
        return MessageCatalogue.hasKey(locale, key)
                            ? MessageCatalogue.format(locale, key, Map.of())
                            : OutputSafety.stripControlSequences(value);
    }

    private String paintState(Style.@Nullable Role role, String text) {
        return role == null ? text : OperatorStyle.of(context).paint(role, text);
    }

    private static void printRow(PrintWriter out, String indent, String glyph, String stateCol, String titleCol,
                        String info) {
        var row = indent + glyph + " " + stateCol + " ";
        out.println(info.isEmpty() ? row + titleCol : row + AsciiOutput.pad(out, titleCol, TITLE_COLUMN) + " " + info);
    }

    static String formatTokens(ProcessTokens tokens, String locale) {
        if (tokens.noneYet()) {
            return MessageCatalogue.format(locale, "plan.view.tokens_none", Map.of());
        }
        var prefix = tokens.floor() ? Glyphs.GE + " " : "";
        return prefix + MessageCatalogue.format(locale, "operator.plan.tokens.split", Map.of(
                            KEY_TOTAL, TokenFormat.formatTokens(tokens.total(), false, locale),
                            KEY_INPUT, TokenFormat.formatTokens(tokens.input(), false, locale),
                            KEY_OUTPUT, TokenFormat.formatTokens(tokens.output(), false, locale)));
    }

    static String formatTokens(ProcessTokens tokens) {
        return formatTokens(tokens, "en");
    }

    private static int parseDepth(@Nullable Integer depth, boolean all) {
        if (all) {
            return Integer.MAX_VALUE;
        }
        return depth != null ? depth : 3;
    }

    /**
     * Parses {@code --depth <n>}: a positive number of levels. The value is validated at parse
     * time, so an explicit {@code 0} is refused with the usage and never sent to the runtime. The
     * command factory constructs it with the operator context, so the refusal is in the operator's
     * locale.
     */
    static final class DepthConverter implements ITypeConverter<Integer> {

        private final OperatorContext context;

        /**
         * @param context the operator context whose locale the refusal is written in
         */
        DepthConverter(OperatorContext context) {
            this.context = context;
        }

        @Override
        public Integer convert(String value) {
            try {
                int depth = Integer.parseInt(value.trim());
                if (depth < 1) {
                    throw new TypeConversionException(invalid());
                }
                return depth;
            } catch (NumberFormatException _) {
                throw new TypeConversionException(invalid());
            }
        }

        private String invalid() {
            return MessageCatalogue.get(context.locale(), "operator.plan.depth_invalid");
        }
    }

    @Command(name = "add", description = "Starts a plan from its sources.")
    @OperatorVerb
    static final class AddCommand implements Callable<Integer>, ChecksItsLine {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        @Mixin
        ActionSupport.CommonAddOptions common = new ActionSupport.CommonAddOptions();

        @Option(names = "--document", descriptionKey = "operator.add.option.document",
                            description = HelpTexts.ADD_DOCUMENT)
        List<String> documents = new ArrayList<>();

        @Option(names = "--by-others", descriptionKey = "operator.add.option.by_others",
                            description = HelpTexts.ADD_BY_OTHERS)
        boolean byOthers;

        @Option(names = "--issue", descriptionKey = "operator.add.option.issue",
                            description = HelpTexts.ADD_ISSUE)
        List<String> issues = new ArrayList<>();

        @Option(names = "--lesson", descriptionKey = "plan.add.option.lesson",
                            description = "Id of the lesson the plan starts from")
        @Nullable
        String lesson;

        @Option(names = "--local-changes", descriptionKey = "plan.add.option.local_changes",
                            description = "Take the local changes as a source")
        boolean localChanges;

        @Option(names = "--pull-request", descriptionKey = "plan.add.option.pull_request",
                            description = "The pull request the plan starts from, as URL or number")
        @Nullable
        String pullRequest;

        @Option(names = "--copy", descriptionKey = "operator.add.option.copy",
                            description = HelpTexts.ADD_COPY)
        boolean copy;

        @Option(names = "--move", descriptionKey = "operator.add.option.move",
                            description = HelpTexts.ADD_MOVE)
        boolean move;

        @Option(names = "--no-input", descriptionKey = HelpTexts.NO_INPUT_KEY,
                            description = HelpTexts.NO_INPUT)
        boolean noInput;

        @Option(names = "--entry", descriptionKey = "operator.add.option.entry",
                            description = HelpTexts.ADD_ENTRY)
        @Nullable
        String entryId;

        AddCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public void refuseTheLine() {
            StartDialogue.refuseContradiction(context, spec, copy && move, byOthers, documents);
        }

        @Override
        public Integer call() throws IOException {
            refuseTheLine();
            context.gate().verify();
            var answers = new StartAnswers()
                                .withProject(common.project)
                                .withDescription(common.description);
            answers.title = common.title;
            answers.id = common.id;
            answers.documents.addAll(documents);
            answers.byOthers = byOthers;
            answers.issues.addAll(issues);
            answers.lesson = lesson;
            answers.localChanges = localChanges;
            answers.pullRequest = pullRequest;
            answers.copy = copy;
            answers.move = move;
            answers.noInput = noInput;
            answers.entryId = entryId;
            return StartDialogue.run(context, spec, EntryKind.PLAN, answers);
        }
    }

    @Command(name = "pause", description = "Pauses a running plan.")
    @OperatorVerb
    static final class PauseCommand implements Callable<Integer> {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        @Parameters(index = "0", descriptionKey = HelpTexts.PLAN_ID_KEY, description = HelpTexts.PLAN_ID)
        String planId = "";

        @Option(names = "--now", descriptionKey = "plan.pause.option.now",
                            description = "Pause at once, without waiting for the running task")
        boolean now;

        @Option(names = "--after-task", descriptionKey = "plan.pause.option.after_task",
                            description = "Pause when the running task is done")
        boolean afterTask;

        @Option(names = "--after-phase", descriptionKey = "plan.pause.option.after_phase",
                            description = "Pause when the running phase is done")
        boolean afterPhase;

        @Option(names = "--no-input", descriptionKey = HelpTexts.NO_INPUT_KEY,
                            description = HelpTexts.NO_INPUT)
        boolean noInput;

        PauseCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public Integer call() throws IOException {
            ActionSupport.refuseBoth(context, spec, now, afterTask, ActionSupport.FlagPair.NOW_OR_TASK);
            ActionSupport.refuseBoth(context, spec, now, afterPhase, ActionSupport.FlagPair.NOW_OR_PHASE);
            ActionSupport.refuseBoth(context, spec, afterTask, afterPhase, ActionSupport.FlagPair.TASK_OR_PHASE);
            return WorkActionDialogue.verb(context, ActionSupport.prompt(context, spec, noInput), KIND, planId, "pause",
                                WorkActionDialogue.Answers.pauseAt(point()));
        }

        /** The point an option names, or {@code null} to ask. */
        private @Nullable String point() {
            if (now) {
                return PausePoint.NOW.value();
            }
            if (afterPhase) {
                return PausePoint.AFTER_PHASE.value();
            }
            return afterTask ? PausePoint.AFTER_TASK.value() : null;
        }
    }

    @Command(name = "start", description = "Resumes a paused plan.")
    @OperatorVerb
    static final class StartCommand implements Callable<Integer> {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        @Parameters(index = "0", descriptionKey = HelpTexts.PLAN_ID_KEY, description = HelpTexts.PLAN_ID)
        String planId = "";

        StartCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public Integer call() throws IOException {
            return WorkActionDialogue.verb(context, ActionSupport.prompt(context, spec, true), KIND, planId, "start",
                                WorkActionDialogue.Answers.NONE);
        }
    }

    @Command(name = "findings", description = "Displays findings of a plan.")
    @OperatorVerb
    @ReadVerb
    static final class FindingsCommand implements Callable<Integer> {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        @Parameters(index = "0", descriptionKey = HelpTexts.PLAN_ID_KEY, description = HelpTexts.PLAN_ID)
        String planId = "";

        FindingsCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public Integer call() throws IOException {
            var out = spec.commandLine().getOut();
            var endpoint = PLANS_API + OperatorUrlUtil.encodePathSegment(planId) + "/findings";
            var response = context.runtime(true).send(HttpRequest.get(endpoint));
            if (response.status() == 200) {
                out.println(response.bodyText());
                out.flush();
                return 0;
            }
            throw new OperatorRefusedException("plan findings", response);
        }
    }

    @Command(name = "watches", description = "Displays watches/listeners on a plan.")
    @OperatorVerb
    @ReadVerb
    static final class WatchesCommand implements Callable<Integer> {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        @Parameters(index = "0", descriptionKey = HelpTexts.PLAN_ID_KEY, description = HelpTexts.PLAN_ID)
        String planId = "";

        WatchesCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public Integer call() throws IOException {
            var out = spec.commandLine().getOut();
            var endpoint = PLANS_API + OperatorUrlUtil.encodePathSegment(planId) + "/watches";
            var response = context.runtime(true).send(HttpRequest.get(endpoint));
            if (response.status() == 200) {
                out.println(response.bodyText());
                out.flush();
                return 0;
            }
            throw new OperatorRefusedException("plan watches", response);
        }
    }

    @Command(name = "cancel", description = "Cancels a running plan.")
    @OperatorVerb
    static final class CancelCommand implements Callable<Integer> {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        @Mixin
        ActionSupport.TerminationOptions options = new ActionSupport.TerminationOptions();

        @Mixin
        ActionSupport.PullRequestOptions pullRequest = new ActionSupport.PullRequestOptions();

        CancelCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public Integer call() throws IOException {
            return ActionSupport.endPlan(context, spec, options, pullRequest, ActionSupport.CANCEL);
        }
    }

    @Command(name = "abandon", description = "Abandons a paused plan.")
    @OperatorVerb
    static final class AbandonCommand implements Callable<Integer> {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        @Mixin
        ActionSupport.TerminationOptions options = new ActionSupport.TerminationOptions();

        @Mixin
        ActionSupport.PullRequestOptions pullRequest = new ActionSupport.PullRequestOptions();

        AbandonCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public Integer call() throws IOException {
            return ActionSupport.endPlan(context, spec, options, pullRequest, "abandon");
        }
    }

    @Command(name = "chat", description = "Chats with a plan's planning role.")
    @OperatorVerb
    static final class ChatCommand implements Callable<Integer> {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        @Parameters(index = "0", descriptionKey = HelpTexts.PLAN_ID_KEY, description = HelpTexts.PLAN_ID)
        String planId = "";

        @Option(names = "--no-input", descriptionKey = HelpTexts.NO_INPUT_CHAT_KEY,
                            description = HelpTexts.NO_INPUT_CHAT)
        boolean noInput;

        ChatCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public Integer call() throws IOException {
            return ActionSupport.chat(context, spec, KIND, planId, noInput);
        }
    }

    @Command(name = "report", description = "Renders a plan's completion report.")
    @OperatorVerb
    @ReadVerb
    static final class ReportCommand implements Callable<Integer> {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        @Parameters(index = "0", descriptionKey = HelpTexts.PLAN_ID_KEY, description = HelpTexts.PLAN_ID)
        String planId = "";

        @Option(names = "--tokens", descriptionKey = "plan.report.option.tokens",
                            description = "Show the tokens by phase, role and model")
        boolean tokens;

        @Option(names = "--components", descriptionKey = "plan.option.components",
                            description = "Show raw token components")
        boolean components;

        /** The fewest cells of the label column, as the design draws it; a longer label widens it. */
        private static final int LABEL_COLUMN = 14;
        private static final String LABEL_DELIVERABLES = "report.completion.deliverables";
        private static final String LABEL_TOKENS = "report.completion.tokens";
        private static final List<String> LABEL_KEYS = List.of("report.completion.outcome",
                            "report.completion.reason", "report.completion.ran", LABEL_DELIVERABLES,
                            "report.completion.replanning", "report.completion.decisions",
                            "report.completion.own_calls", "report.completion.change_map",
                            LABEL_TOKENS, "report.completion.coverage", "report.completion.waste");
        private static final String NO_PAUSE = "none";
        private static final String KEY_STATE = "state";

        ReportCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public Integer call() throws IOException {
            var out = spec.commandLine().getOut();
            var response = context.runtime(true).send(
                                HttpRequest.get(PLANS_API + OperatorUrlUtil.encodePathSegment(planId) + "/completion"));
            if (response.status() == 409) {
                var state = RUNNING_STATE;
                try {
                    var parsed = JsonTree.parse(response.body());
                    if (parsed instanceof Map<?, ?> map && map.get(KEY_STATE) != null) {
                        state = map.get(KEY_STATE).toString();
                    }
                } catch (IOException _) {
                    // Ignore unparseable 409 body
                }
                var err = spec.commandLine().getErr();
                err.println(OperatorStyle.refused(MessageCatalogue.format(context.locale(), "operator.reports.not_ended",
                                    Map.of("plan", planId, KEY_STATE, stateWord(context.locale(), state)))));
                err.flush();
                return 1;
            }
            if (response.status() == 404) {
                RefusalRenderer.render(spec.commandLine().getErr(), context,
                                    new OperatorRefusedException("plan", response));
                return 1;
            }
            if (response.status() == 200) {
                var bodyText = response.bodyText().trim();
                if (bodyText.startsWith("{")) {
                    try {
                        printCompletionReport(out, bodyText, tokens, components);
                        return 0;
                    } catch (IOException _) {
                        // ignore and fall back to printing bodyText
                    }
                }
                out.println(bodyText);
                out.flush();
                return 0;
            }
            throw new OperatorRefusedException("plan report", response);
        }

        private static String stateWord(String locale, String state) {
            var normalized = state.toLowerCase(Locale.ROOT);
            var key = switch (normalized) {
                case "waiting", "waiting_for_operator" -> "state.plan.waiting_for_you";
                case "failed" -> "plan.node.state.failed";
                default -> "state.plan." + normalized;
            };
            return MessageCatalogue.hasKey(locale, key)
                                ? MessageCatalogue.format(locale, key, Map.of())
                                : MessageCatalogue.format(locale, "operator.reports.state_unknown",
                                Map.of(KEY_STATE, state));
        }

        private void printCompletionReport(PrintWriter out, String body, boolean showTokens, boolean showComponents) throws IOException {
            var report = PlanCompletionReport.fromJson(body);
            var locale = context.clientEnvironment().locale();

            printReportHeader(out, report, locale, context.clock());
            var ran = formatRan(report, locale, context.clock().getZone());
            printReportMetadata(out, report, locale, ran);

            printDeliverables(out, report.deliverables(), locale);
            printReplanning(out, report.replanningRecords(), locale);
            printDecisions(out, report.decisionRecords(), locale);
            printOwnCalls(out, report.ownCalls(), locale);
            printChangeMap(out, report.changeMap(), locale);

            var usage = report.tokenUsage();
            if (usage != null) {
                printTokensSummary(out, usage, ran, report.planId(), showTokens, showComponents, locale);
            }
            out.flush();
        }

        private void printReportHeader(PrintWriter out, PlanCompletionReport report, String locale, Clock clock) {
            var headParts = new ArrayList<String>();
            headParts.add(ConsoleNotice.stripControlSequences(report.planId()));
            var reportTitle = MessageCatalogue.get(locale, "report.completion.open");
            if (!"de".equalsIgnoreCase(locale) && !locale.startsWith("de")) {
                reportTitle = reportTitle.toLowerCase(Locale.ROOT);
            }
            headParts.add(reportTitle);
            headParts.add(ConsoleNotice.stripControlSequences(PlanCompletionLevel.formatOutcome(locale, report.outcome())));
            if (report.pullRequestNumber() != null) {
                headParts.add(OperatorStyle.link(context, report.pullRequestUrl(), "#" + report.pullRequestNumber()));
            }
            var ended = PlanCompletionLevel.endedText(report, locale, clock);
            headParts.add(ended != null && !ended.isBlank()
                                ? ConsoleNotice.stripControlSequences(ended)
                                : MessageCatalogue.format(locale, "common.unknown", Map.of()));
            out.println(String.join(Glyphs.SEP, headParts));
        }

        private static void printReportMetadata(PrintWriter out, PlanCompletionReport report, String locale, @Nullable String ran) {
            var from = report.from();
            var project = ConsoleNotice.stripControlSequences(from.project());
            var path = from.epic() != null && !from.epic().isBlank()
                                ? MessageCatalogue.format(locale, "report.completion.from_epic", Map.of(
                                KEY_PROJECT, project,
                                "epic", ConsoleNotice.stripControlSequences(from.epic())))
                                : MessageCatalogue.format(locale, "report.completion.from", Map.of(KEY_PROJECT, project));
            var planRef = MessageCatalogue.format(locale, "report.completion.plan_ref", Map.of(
                                "plan", ConsoleNotice.stripControlSequences(report.planId())));
            out.println("  " + AsciiOutput.pad(out, path, 50) + " " + planRef);

            var outcomeDesc = report.terminalReason() != null ? report.terminalReason() : report.outcome();
            labelRow(out, locale, text(locale, "report.completion.outcome"),
                                ConsoleNotice.stripControlSequences(outcomeDesc));
            if (report.pullRequestUrl() != null && !report.pullRequestUrl().isBlank()) {
                labelRow(out, locale, "", ConsoleNotice.stripControlSequences(report.pullRequestUrl()));
            }

            var reason = report.reason() != null && !report.reason().isBlank()
                                ? report.reason()
                                : MessageCatalogue.format(locale, "common.none", Map.of());
            labelRow(out, locale, text(locale, "report.completion.reason"), ConsoleNotice.stripControlSequences(reason));

            if (ran != null) {
                labelRow(out, locale, text(locale, "report.completion.ran"), ran);
            }
        }

        private static @Nullable String formatRan(PlanCompletionReport report, String locale, ZoneId zone) {
            var written = report.ran();
            if (written != null) {
                return ConsoleNotice.stripControlSequences(written);
            }
            if (report.durationSeconds() <= 0) {
                return null;
            }
            var duration = Display.duration(locale, report.durationSeconds());
            var started = report.startedAt();
            var endedAt = report.endedAt();
            if (started == null || endedAt == null) {
                return duration;
            }
            // Ran is the wall time from start to end and how long the operator paused it
            // (completion-report.adoc#layout): the pause is the operator's, never a name the
            // runtime wrote.
            var timeFmt = DateTimeFormatter.ofPattern("HH:mm").withZone(zone);
            // The text selects on the literal `none`: a translated word would fall into its
            // other branch and print a pause that never was.
            var paused = report.pausedSeconds() > 0
                                ? Display.duration(locale, report.pausedSeconds())
                                : NO_PAUSE;
            return MessageCatalogue.format(locale, "report.completion.ran_value", Map.of(
                                KEY_DURATION, duration,
                                "start", timeFmt.format(started),
                                "end", timeFmt.format(endedAt),
                                "paused", paused));
        }

        private static void printDeliverables(PrintWriter out, List<DeliverableSummary> deliverables, String locale) {
            if (deliverables.isEmpty()) {
                labelRow(out, locale, text(locale, LABEL_DELIVERABLES),
                                    // The report carries no phase the plan ended in, so none is named.
                                    MessageCatalogue.format(locale, "report.completion.deliverables_none_no_phase",
                                                        Map.of()));
            } else {
                long doneCount = deliverables.stream().filter(d -> "done".equalsIgnoreCase(d.state())).count();
                labelRow(out, locale, text(locale, LABEL_DELIVERABLES),
                                    MessageCatalogue.format(locale, "report.completion.deliverables_done", Map.of(
                                                        "done", doneCount,
                                                        KEY_TOTAL, deliverables.size())));
                var states = deliverables.stream().map(deliv -> Display.word(locale, "task", deliv.state())).toList();
                int stateWidth = Math.max(5, PrintedColumns.width(out, states));
                for (int index = 0; index < deliverables.size(); index++) {
                    out.println(detailIndent(out, locale) + AsciiOutput.pad(out, states.get(index), stateWidth) + " "
                                        + ConsoleNotice.stripControlSequences(deliverables.get(index).name()));
                }
            }
        }

        private static void printReplanning(PrintWriter out, List<ReplanningRecord> replanningRecords, String locale) {
            if (!replanningRecords.isEmpty()) {
                var first = replanningRecords.get(0);
                var repSummary = replanningRecords.size() + Glyphs.SEP + MessageCatalogue.format(locale,
                                    "report.completion.replanning_entry", Map.of(
                                                        "trigger", ConsoleNotice.stripControlSequences(first.trigger()),
                                                        "time", ConsoleNotice.stripControlSequences(first.time()),
                                                        "change", ConsoleNotice.stripControlSequences(first.change())));
                labelRow(out, locale, text(locale, "report.completion.replanning"), repSummary);
            }
        }

        private static void printDecisions(PrintWriter out, List<DecisionRecord> decisionRecords, String locale) {
            if (decisionRecords.isEmpty()) {
                return;
            }
            labelRow(out, locale, text(locale, "report.completion.decisions"),
                                String.valueOf(decisionRecords.size()));
            for (var d : decisionRecords) {
                // A decision is its id and its question, and below them, indented to the question,
                // the answer with who gave it and where (24-reports.adoc).
                var id = ConsoleNotice.stripControlSequences(d.id());
                var question = d.question() != null && !d.question().isBlank()
                                    ? " " + ConsoleNotice.stripControlSequences(d.question())
                                    : "";
                out.println(detailIndent(out, locale) + id + question);
                out.println(detailIndent(out, locale) + " ".repeat(AsciiOutput.cells(out, id) + 1)
                                    + PlanCompletionLevel.answerLine(d, locale));
            }
        }

        private static void printOwnCalls(PrintWriter out, List<OwnCallRecord> ownCalls, String locale) {
            if (ownCalls.isEmpty()) {
                return;
            }
            labelRow(out, locale, text(locale, "report.completion.own_calls"), String.valueOf(ownCalls.size()));
            int kindWidth = Math.max(19, PrintedColumns.width(out,
                                ownCalls.stream().map(ownCall -> ownCallKind(ownCall.kind(), locale)).toList()));
            var indent = detailIndent(out, locale);
            for (var ownCall : ownCalls) {
                var kind = AsciiOutput.pad(out, ownCallKind(ownCall.kind(), locale), kindWidth);
                var description = ConsoleNotice.stripControlSequences(ownCall.description());
                var judgment = ownCallJudgment(ownCall, locale);
                if (hasOwnCallDetails(ownCall)) {
                    out.println(indent + kind + " " + description);
                    var details = new ArrayList<String>();
                    if (ownCall.limit() != null && !ownCall.limit().isBlank()) {
                        details.add(MessageCatalogue.format(locale, "report.completion.own_call_limit",
                                            Map.of("limit", ConsoleNotice.stripControlSequences(ownCall.limit()))));
                    }
                    if (ownCall.endsWhen() != null && !ownCall.endsWhen().isBlank()) {
                        details.add(MessageCatalogue.format(locale, "report.completion.own_call_ends",
                                            Map.of("condition", ConsoleNotice.stripControlSequences(ownCall.endsWhen()))));
                    }
                    details.add(judgment);
                    out.println(indent + " ".repeat(kindWidth) + " " + String.join(Glyphs.SEP, details));
                } else {
                    out.println(indent + kind + " " + description + Glyphs.SEP + judgment);
                }
            }
        }

        private static String ownCallKind(String kind, String locale) {
            // The selector's `other` branch preserves a kind the catalogue does not know, so the
            // alternative set lives in the packs only.
            return MessageCatalogue.format(locale, "report.completion.own_call_kind",
                                Map.of("kind", ConsoleNotice.stripControlSequences(kind)));
        }

        private static boolean hasOwnCallDetails(OwnCallRecord ownCall) {
            return ownCall.limit() != null && !ownCall.limit().isBlank()
                                || ownCall.endsWhen() != null && !ownCall.endsWhen().isBlank();
        }

        private static String ownCallJudgment(OwnCallRecord ownCall, String locale) {
            if ("conflicts".equalsIgnoreCase(ownCall.judgment())) {
                var target = ownCall.conflictTarget();
                var item = target != null && !target.isBlank()
                                    ? ConsoleNotice.stripControlSequences(target)
                                    : MessageCatalogue.get(locale, "common.unknown");
                return MessageCatalogue.format(locale, "report.completion.own_call_conflicts", Map.of("item", item));
            }
            if ("consistent".equalsIgnoreCase(ownCall.judgment())) {
                return MessageCatalogue.format(locale, "report.completion.own_call_consistent", Map.of());
            }
            return ConsoleNotice.stripControlSequences(ownCall.judgment());
        }

        private static void printChangeMap(PrintWriter out, @Nullable ChangeMapRecord changeMap, String locale) {
            if (changeMap == null) {
                return;
            }
            var value = MessageCatalogue.format(locale, "report.completion.change_map_state",
                                Map.of(KEY_STATE_ROW, changeMap.state().toLowerCase(Locale.ROOT)));
            if (changeMap.cause() != null && !changeMap.cause().isBlank()) {
                value += Glyphs.SEP + MessageCatalogue.format(locale, "report.completion.change_map_cause",
                                    Map.of("cause", ConsoleNotice.stripControlSequences(changeMap.cause())));
            }
            labelRow(out, locale, text(locale, "report.completion.change_map"), value);
            for (var line : changeMap.diagram().split("\n", -1)) {
                out.println(detailIndent(out, locale) + ConsoleNotice.stripControlSequences(line));
            }
        }

        private void printTokensSummary(PrintWriter out, TokenUsageRecord usage, @Nullable String ran, String planId, boolean showTokens, boolean showComponents, String locale) {
            var totalSplit = TokenFormat.formatSplit(usage.total(), usage.input(), usage.output(), usage.floor(), locale);
            if (showTokens) {
                // The total carries its label as every other row does (24-reports.adoc).
                labelRow(out, locale, text(locale, LABEL_TOKENS), ran != null
                                    ? MessageCatalogue.format(locale, "report.completion.tokens_value",
                                    Map.of(KEY_TOKENS, totalSplit, KEY_DURATION, ran))
                                    : totalSplit);
                printTokensDetail(out, usage, planId, showComponents, locale);
            } else {
                labelRow(out, locale, text(locale, LABEL_TOKENS), totalSplit + Glyphs.SEP + (ran != null ? ran : ""));
                var covText = MessageCatalogue.format(locale, "report.completion.tokens_scope", Map.of(
                                    "workers", usage.workersCount(),
                                    "models", usage.modelsCount(),
                                    "coverage", MessageCatalogue.format(locale, "report.completion.tasks_measured", Map.of(
                                                        KEY_COUNT, usage.tasksMeasured(),
                                                        KEY_TOTAL, usage.tasksTotal()))));
                valueRow(out, locale, covText);
                var hint = MessageCatalogue.format(locale, "operator.reports.tokens_hint", Map.of("plan", planId));
                valueRow(out, locale, hint);
            }
        }

        private static String formatPin(TokenBreakdownItem item) {
            if (item.harnessModel() == null) {
                return "";
            }
            // The pin as the plan's records name it (completion-report.adoc#tokens): an effort the
            // records do not carry is left out, never stood in.
            var pin = " " + ConsoleNotice.stripControlSequences(item.harnessModel());
            var effort = item.effort();
            return effort != null && !effort.isBlank()
                                ? pin + Glyphs.SEP + ConsoleNotice.stripControlSequences(effort)
                                : pin;
        }

        private void printTokensDetail(PrintWriter out, TokenUsageRecord usage, String planId, boolean showComponents, String locale) {
            int unmeasured = usage.tasksTotal() - usage.tasksMeasured();
            var coverage = unmeasured > 0
                                ? MessageCatalogue.format(locale, "operator.plan.tokens.coverage",
                                Map.of("unmeasured", unmeasured, KEY_TOTAL, usage.tasksTotal()))
                                + unmeasuredReason(usage.unmeasuredReason(), locale)
                                : MessageCatalogue.format(locale, "report.tokens.all_measured",
                                Map.of(KEY_TOTAL, usage.tasksTotal()));
            labelRow(out, locale, text(locale, "report.completion.coverage"), coverage);

            printBreakdown(out, "  " + text(locale, "report.completion.by_phase"), usage.byPhase(), 10, false, showComponents, locale);
            printBreakdown(out, "  " + text(locale, "report.completion.by_role"), usage.byRole(), 13, true, showComponents, locale);
            printBreakdown(out, "  " + text(locale, "report.completion.by_model"), usage.byModel(), 20, false, showComponents, locale);
            printWaste(out, usage, locale);

            if (!showComponents) {
                valueRow(out, locale, MessageCatalogue.format(locale, "operator.reports.components_hint",
                                    Map.of("plan", planId)));
            }
        }

        private static void printBreakdown(PrintWriter out, String header, List<TokenBreakdownItem> items, int nameWidth, boolean isRole, boolean showComponents, String locale) {
            if (items.isEmpty()) {
                return;
            }
            out.println(header);
            var indent = " ".repeat(valueIndent(out, locale).length() - 2);
            int width = Math.max(nameWidth, PrintedColumns.width(out,
                                items.stream().map(item -> ConsoleNotice.stripControlSequences(item.name())).toList()));
            int pinWidth = Math.max(26, PrintedColumns.width(out, items.stream().map(ReportCommand::formatPin).toList()));
            for (var item : items) {
                var val = TokenFormat.formatSplit(item.total(), item.input(), item.output(), item.floor(), locale);
                var unmeasuredItem = item.unmeasured() > 0
                                    ? "   " + MessageCatalogue.format(locale, "report.tokens.unmeasured",
                                    Map.of(KEY_COUNT, item.unmeasured()))
                                    : "";
                var paddedName = AsciiOutput.pad(out, ConsoleNotice.stripControlSequences(item.name()), width);
                if (isRole) {
                    out.println(indent + paddedName + " " + AsciiOutput.pad(out, formatPin(item), pinWidth) + " " + val
                                        + unmeasuredItem);
                } else {
                    out.println(indent + paddedName + " " + val + unmeasuredItem);
                }
                if (showComponents && item.components() != null) {
                    valueRow(out, locale, formatComponents(item.components(), locale));
                }
            }
        }

        /**
         * @return the cells of the label column: the design's, or those of the longest label of the
         *         language as the writer writes it
         */
        private static int labelWidth(PrintWriter out, String locale) {
            int width = LABEL_COLUMN;
            for (var key : LABEL_KEYS) {
                width = Math.max(width, AsciiOutput.cells(out, text(locale, key)));
            }
            return width;
        }

        /** Prints a row of the report: its label in the label column, then its value. */
        private static void labelRow(PrintWriter out, String locale, String label, String value) {
            out.println("  " + AsciiOutput.pad(out, label, labelWidth(out, locale)) + " " + value);
        }

        /** @return the blanks before a row that continues below the values */
        private static String valueIndent(PrintWriter out, String locale) {
            return " ".repeat(labelWidth(out, locale) + 3);
        }

        /** Prints a row that continues below the values. */
        private static void valueRow(PrintWriter out, String locale, String value) {
            out.println(valueIndent(out, locale) + value);
        }

        /** @return the blanks before a detail below a value: two cells behind the value column */
        private static String detailIndent(PrintWriter out, String locale) {
            return valueIndent(out, locale) + "  ";
        }

        /**
         * @param reason the reason the runtime gave for tasks it did not measure, a key of the
         *               closed list or a text
         * @param locale the interface locale
         * @return the reason behind its colon, in the catalogue's words where it is a key; empty
         *         without a reason
         */
        private static String unmeasuredReason(@Nullable String reason, String locale) {
            if (reason == null || reason.isBlank()) {
                return "";
            }
            var key = "report.tokens.unmeasured_reason." + reason;
            return ": " + (MessageCatalogue.hasKey(locale, key)
                                ? MessageCatalogue.format(locale, key, Map.of())
                                : ConsoleNotice.stripControlSequences(reason));
        }

        private static void printWaste(PrintWriter out, TokenUsageRecord usage, String locale) {
            if (usage.totalWasteTokens() <= 0 && usage.wasteRecords().isEmpty()) {
                return;
            }
            labelRow(out, locale, text(locale, "report.completion.waste"),
                                MessageCatalogue.format(locale, "report.tokens.waste_value", Map.of(
                                                    KEY_TOKENS, TokenFormat.formatTokens(usage.totalWasteTokens(), false, locale),
                                                    "share", usage.wasteSharePercent(),
                                                    "coverage", usage.tasksTotal() > usage.tasksMeasured()
                                                                        ? "partial" : "all")));
            // The class and the amount are columns as wide as their longest cell.
            int labelWidth = 0;
            int amountWidth = 0;
            for (var w : usage.wasteRecords()) {
                labelWidth = Math.max(labelWidth, AsciiOutput.cells(out, wasteLabel(locale, w.wasteClass())));
                amountWidth = Math.max(amountWidth,
                                    AsciiOutput.cells(out, TokenFormat.formatTokens(w.tokens(), false, locale)));
            }
            for (var w : usage.wasteRecords()) {
                var extra = w.causeSummary() != null
                                    ? ConsoleNotice.stripControlSequences(w.causeSummary())
                                    : MessageCatalogue.format(locale, "report.completion.tasks_count",
                                    Map.of(KEY_COUNT, w.tasksCount()));
                out.println(valueIndent(out, locale)
                                    + AsciiOutput.pad(out, wasteLabel(locale, w.wasteClass()), labelWidth) + "   "
                                    + AsciiOutput.pad(out, TokenFormat.formatTokens(w.tokens(), false, locale), amountWidth)
                                    + "   " + extra);
            }
        }

        private static String wasteLabel(String locale, @Nullable String wasteClass) {
            if (wasteClass == null) {
                return "";
            }
            var key = "report.tokens.waste." + wasteClass;
            // The class set lives in the packs: a class without a text is shown as the runtime wrote
            // it, and a new translated class needs no change here.
            return MessageCatalogue.hasKey(locale, key)
                                ? MessageCatalogue.format(locale, key, Map.of())
                                : ConsoleNotice.stripControlSequences(wasteClass);
        }

        private static String formatComponents(@Nullable TokenComponentRecord c, String locale) {
            if (c == null) {
                return "";
            }
            // The labels live in the localized template; only the figures are passed. A component
            // the harness did not report says so and is never a 0.
            return MessageCatalogue.format(locale, "report.completion.component_row", Map.of(
                                KEY_INPUT, component(c.inputTokens(), locale),
                                "cache_read", component(c.cacheReadTokens(), locale),
                                "cache_write", component(c.cacheWriteTokens(), locale),
                                KEY_OUTPUT, component(c.outputTokens(), locale),
                                "reasoning", component(c.reasoningTokens(), locale)));
        }

        private static String component(@Nullable Long tokens, String locale) {
            return tokens == null
                                ? MessageCatalogue.format(locale, "report.tokens.component_not_reported", Map.of())
                                : TokenFormat.formatTokens(tokens, false, locale);
        }

        private static String text(String locale, String key) {
            return MessageCatalogue.format(locale, key, Map.of());
        }
    }

    @Command(name = "resolve", description = "Resolves what holds a plan.")
    @OperatorVerb
    static final class ResolveCommand implements Callable<Integer> {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        @Parameters(index = "0", descriptionKey = HelpTexts.PLAN_ID_KEY, description = HelpTexts.PLAN_ID)
        String planId = "";

        @Parameters(index = "1", arity = "0..1", descriptionKey = "plan.resolve.parameter.hold_id",
                            description = "Which hold to resolve, by its id; needed only where several things hold the plan")
        @Nullable
        String holdId;

        @Option(names = "--act", descriptionKey = "plan.resolve.option.act",
                            description = "The act that resolves the hold, one of those the hold offers; asked when it is missing")
        @Nullable
        String act;

        @Option(names = "--reason", descriptionKey = "plan.resolve.option.reason",
                            description = "Reason for an act that ends the plan")
        @Nullable
        String reason;

        @Mixin
        ActionSupport.PullRequestOptions pullRequest = new ActionSupport.PullRequestOptions();

        @Option(names = "--no-input", descriptionKey = HelpTexts.NO_INPUT_KEY,
                            description = HelpTexts.NO_INPUT)
        boolean noInput;

        ResolveCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public Integer call() throws IOException {
            ActionSupport.refuseBoth(context, spec, pullRequest.closePr, pullRequest.keepPr,
                                ActionSupport.FlagPair.PULL_REQUEST);
            context.gate().verify();
            return HoldDialogue.verb(context, ActionSupport.prompt(context, spec, noInput), planId, holdId, act,
                                WorkActionDialogue.Answers.ending(reason,
                                                    WorkActionDialogue.Answers.ofFlags(pullRequest.closePr, pullRequest.keepPr), null));
        }
    }

    @Command(name = "settings", description = "Shows or changes a plan's own settings values.")
    @OperatorVerb
    @ReadVerb
    static final class SettingsCommand implements Callable<Integer> {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        @Parameters(index = "0", descriptionKey = HelpTexts.PLAN_ID_KEY, description = HelpTexts.PLAN_ID)
        String planId = "";

        @Option(names = "--set", descriptionKey = "plan.settings.option.set",
                            description = "Set <aspect>=<value> as the plan's own value; `plan settings <id>` lists the aspects")
        @Nullable
        String set;

        @Option(names = "--remove", descriptionKey = "plan.settings.option.remove",
                            description = "Remove the plan's own value of an aspect, so the level above applies again")
        @Nullable
        String remove;

        @Option(names = {"-y", "--yes"}, descriptionKey = "plan.settings.option.yes",
                            description = "Apply again although another client changed the value first")
        boolean yes;

        @Option(names = "--no-input", descriptionKey = HelpTexts.NO_INPUT_CONFLICT_KEY,
                            description = HelpTexts.NO_INPUT_CONFLICT)
        boolean noInput;

        SettingsCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public Integer call() throws IOException {
            if (set != null && remove != null) {
                // The runtime takes one aspect per write against one revision: two would be no single change.
                throw Usage.refuse(spec, context.locale(), "operator.plan.settings.set_or_remove", Map.of());
            }
            if (set != null && set.indexOf('=') < 0) {
                // The line itself shows it: a usage error before the operator is checked or the plan read.
                throw Usage.refuse(spec, context.clientEnvironment().locale(),
                                    "operator.plan.settings.value_required", Map.of());
            }
            if (set != null || remove != null) {
                context.gate().verify();
            }
            var out = spec.commandLine().getOut();
            var settings = loadSettings();

            if (set == null && remove == null) {
                printSettings(out, settings);
                return 0;
            }

            String aspect;
            String value;
            if (remove != null) {
                aspect = remove;
                value = null;
            } else {
                var eq = set.indexOf('=');
                aspect = set.substring(0, eq).trim();
                value = set.substring(eq + 1).trim();
            }
            return apply(out, settings, aspect, value);
        }

        private PlanSettingsRecord loadSettings() throws IOException {
            var response = context.runtime(true).send(
                                HttpRequest.get(PLANS_API + OperatorUrlUtil.encodePathSegment(planId) + SETTINGS_SUFFIX));
            if (response.status() == 200) {
                return PlanSettingsRecord.fromJson(response.bodyText());
            }
            throw new OperatorRefusedException(VERB_SETTINGS + planId, response);
        }

        private int apply(PrintWriter out, PlanSettingsRecord settings, String aspect, @Nullable String value)
                            throws IOException {
            var locale = context.locale();
            var outcome = put(settings.revision(), aspect, value);
            var result = outcome.result();
            if (result.applied()) {
                var before = settings.value(aspect);
                out.println(PlanSettingsDialogue.changed(locale, planId, aspect, before != null ? before.value() : null,
                                    value, result.revision()));
                out.flush();
                return 0;
            }
            if (result.conflict()) {
                var current = result.currentValue() != null ? result.currentValue() : "";
                if (yes) {
                    var again = put(result.revision(), aspect, value);
                    if (again.result().applied()) {
                        out.println(PlanSettingsDialogue.changed(locale, planId, aspect, result.currentValue(), value,
                                            again.result().revision()));
                        out.flush();
                        return 0;
                    }
                    return refused(out, aspect, value, again.refusal());
                }
                if (noInput) {
                    // The --no-input stop prints the state and the option that answers it on stdout.
                    out.println(MessageCatalogue.format(locale, "common.conflict.changed", Map.of(KEY_VALUE, current)));
                    out.println(MessageCatalogue.format(locale, "common.conflict.no_input", Map.of(KEY_VALUE, current)));
                    out.flush();
                    return 3;
                }
                // A change another client overtook is refused: its line goes to stderr.
                out.flush();
                var err = spec.commandLine().getErr();
                err.println(OperatorStyle.refused(MessageCatalogue.format(locale, "common.conflict.changed", Map.of(KEY_VALUE, current))));
                err.flush();
                return 1;
            }
            return refused(out, aspect, value, outcome.refusal());
        }

        /**
         * The runtime's answer to one write of a setting.
         *
         * @param result  the write's result; a refusal is neither applied nor a conflict
         * @param refusal the runtime's coded refusal of the submitted value, or {@code null} when the
         *                answer was a settings result
         */
        private record PutOutcome(PlanSettingsUpdateResult result,
        @Nullable OperatorRefusedException refusal) {
        }

        private PutOutcome put(int revision, String aspect, @Nullable String value) throws IOException {
            var payload = new LinkedHashMap<String, Object>();
            payload.put(KEY_ASPECT, aspect);
            if (value != null) {
                payload.put(KEY_VALUE, value);
            } else {
                payload.put("remove", true);
            }
            payload.put("revision", revision);
            var endpoint = PLANS_API + OperatorUrlUtil.encodePathSegment(planId) + SETTINGS_SUFFIX;
            var response = context.runtime(true).send(HttpRequest.json("PUT", endpoint, JsonTree.write(payload)));
            if (response.status() == 200) {
                return new PutOutcome(PlanSettingsUpdateResult.fromJson(response.bodyText()), null);
            }
            if (response.status() == 409) {
                var answer = PlanSettingsUpdateResult.resultOrNull(response.bodyText());
                if (answer != null) {
                    return new PutOutcome(answer, null);
                }
            }
            // Every other answer is the runtime's own refusal: the code it sent decides the cause the
            // catalogue renders, and a code the catalogue does not know keeps the neutral line.
            return new PutOutcome(new PlanSettingsUpdateResult(false, false, revision, null, null),
                                new OperatorRefusedException(VERB_SETTINGS + planId, response));
        }

        private int refused(PrintWriter out, String aspect, @Nullable String value,
                            @Nullable OperatorRefusedException refusal) {
            // A refused setting is a failure of the one-shot verb: its lines go to stderr.
            out.flush();
            var err = spec.commandLine().getErr();
            var reason = choiceReason(aspect, value);
            var coded = refusal != null && refusal.code() != null;
            if (reason != null) {
                // The refusal's own three lines carry the mark where the runtime sent a code.
                err.println(coded ? reason : OperatorStyle.refused(reason));
            }
            if (coded) {
                RefusalRenderer.render(err, context, refusal);
            } else if (reason == null) {
                err.println(OperatorStyle.refused(neutralLine(aspect, value)));
            }
            err.flush();
            return 1;
        }

        /**
         * The "not one of the choices" line of a refusal. The settings are read again, so a value
         * outside the choices the runtime names for the setting is named as such; that reason comes
         * first, before any cause the runtime's own code adds.
         *
         * @param aspect the setting
         * @param value  the submitted value, {@code null} for a removal
         * @return the line, or {@code null} for a removal, a setting without choices, an unknown
         *         setting, a value among the choices, and a re-read that fails
         */
        private @Nullable String choiceReason(String aspect, @Nullable String value) {
            if (value == null) {
                return null;
            }
            var choices = rereadChoices(aspect);
            if (choices.isEmpty() || choices.contains(value)) {
                return null;
            }
            var locale = context.locale();
            var reason = MessageCatalogue.format(locale, "control.settings.refused.not_a_choice",
                                Map.of("choices", String.join(", ", choices)));
            return MessageCatalogue.format(locale, "control.settings.refused",
                                Map.of(KEY_VALUE, value, KEY_REASON, reason));
        }

        /**
         * Words a refusal that names no cause it could know: the setting and the value for a write,
         * the setting alone for a removal.
         *
         * @param aspect the setting
         * @param value  the submitted value, {@code null} for a removal
         * @return the neutral line in the operator's language
         */
        private String neutralLine(String aspect, @Nullable String value) {
            var locale = context.locale();
            if (value == null) {
                return MessageCatalogue.format(locale, "control.settings.refused_remove", Map.of(KEY_ASPECT, aspect));
            }
            return MessageCatalogue.format(locale, "control.settings.refused_set",
                                Map.of(KEY_ASPECT, aspect, KEY_VALUE, value));
        }

        /**
         * Reads the settings again to explain a refused value.
         *
         * @param aspect the setting
         * @return the choices the runtime names for the setting; empty for a setting without choices,
         *         an unknown setting, an answer other than 200, and a re-read that fails or answers a
         *         body that is no settings record — the refusal then names no cause it cannot know
         */
        private List<String> rereadChoices(String aspect) {
            try {
                var response = context.runtime(true).send(
                                    HttpRequest.get(PLANS_API + OperatorUrlUtil.encodePathSegment(planId) + SETTINGS_SUFFIX));
                if (response.status() != 200) {
                    return List.of();
                }
                var entry = PlanSettingsRecord.fromJson(response.bodyText()).value(aspect);
                return entry != null ? entry.choices() : List.of();
            } catch (IOException _) {
                // the re-read only explains the refusal; without it the refusal stands with the neutral line
                return List.of();
            }
        }

        private void printSettings(PrintWriter out, PlanSettingsRecord settings) {
            var locale = context.locale();
            out.println(OperatorStyle.of(context).paint(Style.Role.PLACE,
                                MessageCatalogue.format(locale, "control.settings.title", Map.of("plan", planId))));
            var rows = new ArrayList<List<String>>();
            for (var entry : settings.values()) {
                var value = entry.value();
                rows.add(List.of(SettingNames.aspect(locale, entry.aspect()),
                                    value == null ? Glyphs.EM_DASH : SettingNames.value(locale, entry.aspect(), value),
                                    MessageCatalogue.format(locale, "control.settings.origin",
                                                        Map.of("origin", entry.origin()))));
            }
            int aspectWidth = Math.max(18, PrintedColumns.width(out, rows.stream().map(List::getFirst).toList()));
            int valueWidth = Math.max(28, PrintedColumns.width(out, rows.stream().map(row -> row.get(1)).toList()));
            for (var row : rows) {
                out.println("  " + AsciiOutput.pad(out, row.get(0), aspectWidth) + " "
                                    + AsciiOutput.pad(out, row.get(1), valueWidth) + " " + row.get(2));
            }
            for (var command : changeCommands(settings)) {
                var group = command.startsWith(VERB_SETTINGS) ? PlanSettingsDialogue.GROUP_INTEGRATIONS
                                    : command.substring("config ".length(), command.indexOf(" --plan"));
                var label = MessageCatalogue.format(locale, "operator.actions.settings.aspect." + group, Map.of());
                out.println(MessageCatalogue.format(locale, "operator.plan.settings.change_group",
                                    Map.of("group", label, "command", command)));
            }
            out.flush();
        }

        /**
         * @param settings the plan's settings
         * @return for each group the plan has values in, the verb that changes them
         *         ({@code 19-actions.adoc#settings}); the integrations have no {@code config} verb, so
         *         their value is set with this one
         */
        private Set<String> changeCommands(PlanSettingsRecord settings) {
            var commands = new LinkedHashSet<String>();
            for (var entry : settings.values()) {
                var group = PlanSettingsDialogue.groupOf(entry.aspect());
                commands.add(PlanSettingsDialogue.GROUP_INTEGRATIONS.equals(group)
                                    ? VERB_SETTINGS + planId + " --set "
                                    + OutputSafety.stripControlSequences(entry.aspect()) + "=" + Glyphs.ELLIPSIS
                                    : "config " + group + " --plan " + planId);
            }
            return commands;
        }
    }
}

