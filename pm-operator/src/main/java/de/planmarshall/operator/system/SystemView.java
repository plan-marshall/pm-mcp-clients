/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator.system;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.ToIntFunction;
import java.util.function.UnaryOperator;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.display.Display;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.report.TokenFormat;
import de.planmarshall.api.system.CleanupSummary;
import de.planmarshall.api.system.ModelMetric;
import de.planmarshall.api.system.RuntimeLifecycleState;
import de.planmarshall.api.system.RuntimeMetrics;
import de.planmarshall.api.system.RuntimeStatus;
import de.planmarshall.api.system.SystemSnapshot;
import de.planmarshall.api.system.SystemWindow;
import de.planmarshall.api.system.WorkMetrics;
import de.planmarshall.api.system.WorkerMetric;
import de.planmarshall.api.system.WorkerState;
import de.planmarshall.operator.OutputSafety;
import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.RowLayout;
import de.planmarshall.operator.tui.Style;
import de.planmarshall.operator.tui.TuiLayout;

/**
 * The one formatter of the system view: it turns the snapshot the runtime served into the six
 * figures, and both views print those figures
 * ({@code doc/design/terminal-client/25-system.adoc#print}, {@code #full-screen}).
 *
 * <p>The printed view ({@code SystemCommand}) and the full-screen view ({@link SystemLevel}) render
 * from the same {@link Figure} list, so listeners, token units, and every figure read the same in
 * both. The model is the record of the wire read, {@code de.planmarshall.api.system.SystemSnapshot};
 * this class holds no second one.
 *
 * <p>Every name in a figure comes from the runtime and is shown as text: {@link OutputSafety}
 * removes control sequences before it reaches a view.
 */
public final class SystemView {

    /** The separator between two facts of one line. */
    public static final String DOT = Glyphs.SEP;

    /** The least width of the label column of the model rows. */
    private static final int MODEL_LABEL_WIDTH = 22;

    /** The fewest cells of the column of a figure's label in the printed view. */
    private static final int LABEL_COLUMN = 9;

    /** The indent of a detail line in the full-screen view. */
    public static final String DETAIL_INDENT = "      ";

    /** The grouping of the models per model. */
    public static final String GROUP_MODEL = "model";

    /** The grouping of the models per role. */
    public static final String GROUP_ROLE = "role";

    private static final String STATE_RUNNING = "running";
    private static final String PARAM_STATE = "state";
    private static final String PARAM_TIME = "time";
    private static final String PARAM_RUNNING = "running";
    private static final String PARAM_QUEUED = "queued";
    private static final String PARAM_WINDOW = "window";
    private static final String PARAM_BY = "by";
    private static final String PARAM_CALLS = "calls";
    private static final String PARAM_TOKENS = "tokens";
    private static final String PARAM_COUNT = "count";
    private static final String PARAM_VERSION = "version";
    private static final String PARAM_KIND = "kind";
    private static final String PARAM_USED = "used";
    private static final String PARAM_TOTAL = "total";
    private static final String PARAM_MODEL = "model";
    private static final String PARAM_SIZE = "size";
    private static final String FIELD_SLOTS_USED = "slots_used";
    private static final String FIELD_SLOTS_TOTAL = "slots_total";

    private static final List<String> PLAN_STATE_ORDER =
                        List.of(STATE_RUNNING, "waiting_for_you", "held", "paused", "pausing");
    private static final List<String> EPIC_STATE_ORDER =
                        List.of(STATE_RUNNING, "waiting_for_you", "held", "paused");

    private static final String KINDS_LOCK = "locks_held";

    /**
     * One figure of the view: its label, its line, and the detail lines printed below it.
     *
     * @param id              the row id of the figure (e.g. {@link SystemLevel#ROW_RUNTIME})
     * @param label           the localized label of the figure
     * @param line            the figure's line, without the label
     * @param details         the detail lines, in the order the design lists them
     * @param printedHeadline what only the printed view states before the line, or {@code null}
     */
    public record Figure(String id, String label, String line, List<String> details,
    @Nullable String printedHeadline) {

        /**
         * @param id      the row id of the figure
         * @param label   the localized label of the figure
         * @param line    the figure's line
         * @param details the detail lines
         */
        public Figure {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(label, "label");
            Objects.requireNonNull(line, "line");
            details = details == null ? List.of() : List.copyOf(details);
        }

        /**
         * @param id      the row id of the figure
         * @param label   the localized label of the figure
         * @param line    the figure's line
         * @param details the detail lines
         */
        public Figure(String id, String label, String line, List<String> details) {
            this(id, label, line, details, null);
        }
    }

    private SystemView() {
    }

    /**
     * @param snapshot the snapshot the runtime served
     * @param locale   the interface locale
     * @param window   the models' window
     * @param groupBy  {@code model} or {@code role}
     * @return the six figures in the order the design lists them
     */
    public static List<Figure> root(SystemSnapshot snapshot, String locale, SystemWindow window,
                        @Nullable String groupBy) {
        return root(snapshot, locale, window, groupBy, TuiLayout::displayWidth);
    }

    /**
     * @param snapshot the snapshot the runtime served
     * @param locale   the interface locale
     * @param window   the models' window
     * @param groupBy  {@code model} or {@code role}
     * @param cells    the cells a text takes where the figures are written: a writer of ASCII writes
     *                 a sign or a wide character in another width than the screen draws it
     * @return the six figures in the order the design lists them
     */
    public static List<Figure> root(SystemSnapshot snapshot, String locale, SystemWindow window,
                        @Nullable String groupBy, ToIntFunction<String> cells) {
        Objects.requireNonNull(snapshot, "snapshot");
        var rows = new ArrayList<Figure>(6);
        rows.add(runtime(snapshot.runtime(), locale));
        rows.add(work(snapshot.work(), locale));
        rows.add(workers(snapshot.workers(), locale));
        rows.add(jobs(snapshot.jobs(), locale));
        rows.add(models(snapshot.models(), locale, window, groupBy, cells));
        rows.add(cleanup(snapshot.cleanup(), locale));
        return rows;
    }

    /**
     * @param snapshot the snapshot the runtime served
     * @param locale   the interface locale
     * @param groupBy  {@code model} or {@code role}
     * @return the printed view's body, one line per figure line and one per detail
     */
    public static List<String> printedLines(SystemSnapshot snapshot, String locale, @Nullable String groupBy) {
        var lines = new ArrayList<String>();
        var figures = root(snapshot, locale, snapshot.window(), groupBy);
        int width = labelWidth(figures, TuiLayout::displayWidth);
        for (var figure : figures) {
            var line = padded(figure.label(), width, TuiLayout::displayWidth) + " ";
            if (figure.printedHeadline() != null) {
                line += figure.printedHeadline() + DOT;
            }
            lines.add(line + figure.line());
            for (var detail : figure.details()) {
                lines.add(" ".repeat(width + 1) + detail);
            }
        }
        return lines;
    }

    /**
     * @param figures the figures of the view
     * @param cells   the cells a text takes as it is written
     * @return the cells of the label column of the printed view: as wide as the longest label
     */
    public static int labelWidth(List<Figure> figures, ToIntFunction<String> cells) {
        int width = LABEL_COLUMN;
        for (var figure : figures) {
            width = Math.max(width, cells.applyAsInt(figure.label()));
        }
        return width;
    }

    /**
     * @param text  the text of a cell
     * @param width the cells of its column
     * @param cells the cells a text takes as it is written
     * @return the text, followed by the blanks that fill its column
     */
    public static String padded(String text, int width, ToIntFunction<String> cells) {
        return text + " ".repeat(Math.max(0, width - cells.applyAsInt(text)));
    }

    /**
     * The columns of the worker rows of the printed view.
     *
     * @param role    the cells of the role
     * @param harness the cells of the harness
     * @param model   the cells of the model
     * @param state   the cells of the state
     * @param cells   the cells a text takes as it is written
     */
    public record WorkerColumns(int role, int harness, int model, int state, ToIntFunction<String> cells) {

        /** The columns of one worker's own line, measured as plain text. */
        static final WorkerColumns DEFAULT = new WorkerColumns(14, 10, 12, 12, TuiLayout::displayWidth);
    }

    /**
     * @param locale  the interface locale
     * @param workers the workers of the view
     * @param cells   the cells a text takes as it is written
     * @return the columns of their rows: each as wide as its longest cell and one blank
     */
    public static WorkerColumns workerColumns(String locale, List<WorkerMetric> workers, ToIntFunction<String> cells) {
        int role = WorkerColumns.DEFAULT.role();
        int harness = WorkerColumns.DEFAULT.harness();
        int model = WorkerColumns.DEFAULT.model();
        int state = WorkerColumns.DEFAULT.state();
        for (var worker : workers) {
            role = Math.max(role, cells.applyAsInt(clean(worker.role())) + 1);
            harness = Math.max(harness, cells.applyAsInt(clean(worker.harness())) + 1);
            model = Math.max(model, cells.applyAsInt(clean(worker.model())) + 1);
            state = Math.max(state, cells.applyAsInt(workerState(locale, worker)) + 1);
        }
        return new WorkerColumns(role, harness, model, state, cells);
    }

    private static String workerState(String locale, WorkerMetric worker) {
        return MessageCatalogue.format(locale, "system.workers.state", Map.of(PARAM_STATE, worker.state().value()));
    }

    /**
     * @param figure the figure
     * @return the figure's row as the full-screen view draws it: its label in the label column, its
     *         line in the title column
     */
    public static RowLayout figureLayout(Figure figure) {
        return RowLayout.builder()
                            .label(clean(figure.label()))
                            .title(clean(figure.line()))
                            .build();
    }

    /**
     * @param locale the interface locale
     * @param worker the worker
     * @return the worker's row: its role in the label column, its harness in the sub-label column,
     *         then its model, its state and its plan, the order the design shows
     */
    public static RowLayout workerLayout(String locale, WorkerMetric worker) {
        var state = MessageCatalogue.format(locale, "system.workers.state",
                            Map.of(PARAM_STATE, worker.state().value()));
        var plan = worker.currentPlanTitle();
        var role = worker.state() == WorkerState.BUSY ? Style.Role.RUNNING : null;
        return RowLayout.builder()
                            .label(clean(worker.role()))
                            .subLabel(clean(worker.harness()))
                            .state(state, role)
                            .title(clean(worker.model()))
                            .facts(plan == null || plan.isBlank() ? "" : clean(plan))
                            .order(RowLayout.Kind.LABEL, RowLayout.Kind.SUB_LABEL, RowLayout.Kind.TITLE,
                                                RowLayout.Kind.STATE, RowLayout.Kind.FACTS)
                            .build();
    }

    /**
     * @param figure the figure
     * @return the figure's detail block as the full-screen view draws it, or {@code null} for none
     */
    public static @Nullable String rowDetails(Figure figure) {
        if (figure.details().isEmpty()) {
            return null;
        }
        var prefixed = new ArrayList<String>(figure.details().size());
        for (var detail : figure.details()) {
            prefixed.add(DETAIL_INDENT + detail);
        }
        return String.join("\n", prefixed);
    }

    /**
     * The lifecycle state the view states first, in both views
     * ({@code doc/design/shared/system.adoc#lifecycle}): {@code draining · 2 plans finish},
     * {@code stopping}, {@code upgrading}, or {@code stopped}.
     *
     * @param locale the interface locale
     * @param status the runtime's status, or {@code null} when it could not be read
     * @return the line, or {@code null} while the runtime runs or its state is not known
     */
    public static @Nullable String lifecycleLine(String locale, @Nullable RuntimeStatus status) {
        if (status == null || status.state() == RuntimeLifecycleState.RUNNING) {
            return null;
        }
        // The count is what the runtime still holds while it drains; the later states stand alone.
        var finish = status.state() == RuntimeLifecycleState.DRAINING
                            ? Math.max(0, status.drainRemainingCount()) : 0;
        return lifecycleLine(locale, status.state(), finish);
    }

    /**
     * The plain line of a drain, for a client that knows of the drain and could not read what is left.
     *
     * @param locale the interface locale
     * @return the line without a figure
     */
    public static String drainingLine(String locale) {
        return lifecycleLine(locale, RuntimeLifecycleState.DRAINING, 0);
    }

    private static String lifecycleLine(String locale, RuntimeLifecycleState state, int finish) {
        return MessageCatalogue.format(locale, "system.lifecycle.line", Map.of(PARAM_STATE,
                            MessageCatalogue.format(locale, "system.lifecycle." + state.value(), Map.of()),
                            "finish", finish));
    }

    /**
     * @param runtime the runtime's figures
     * @param locale  the interface locale
     * @return the runtime figure
     */
    public static Figure runtime(RuntimeMetrics runtime, String locale) {
        var content = MessageCatalogue.format(locale, "system.runtime.since",
                            Map.of(PARAM_TIME, clean(runtime.startedAt()),
                                                "uptime", Display.duration(locale, runtime.uptimeSeconds())));
        if (runtime.newerVersion() != null) {
            content += DOT + MessageCatalogue.format(locale, "system.runtime.available",
                                Map.of(PARAM_VERSION, clean(runtime.newerVersion())));
        }
        var details = new ArrayList<String>(4);
        details.add(memoryLine(locale, runtime));
        details.add(MessageCatalogue.format(locale, "system.runtime.store",
                            Map.of(PARAM_SIZE, SystemFormatting.bytes(locale, runtime.machineStoreBytes()),
                                                "free", SystemFormatting.bytes(locale, runtime.diskFreeBytes()),
                                                PARAM_TIME, clean(runtime.measuredAt()))));
        details.add(listenersLine(locale, runtime));
        if (runtime.relaysBehindCount() > 0 && runtime.relaysBehindVersion() != null) {
            details.add(MessageCatalogue.format(locale, "system.runtime.relays_behind",
                                Map.of(PARAM_COUNT, runtime.relaysBehindCount(),
                                                    PARAM_VERSION, clean(runtime.relaysBehindVersion()))));
        }
        var headline = MessageCatalogue.format(locale, "system.runtime.version_build",
                            Map.of(PARAM_VERSION, clean(runtime.version()), "build", clean(runtime.build())));
        return new Figure(SystemLevel.ROW_RUNTIME, MessageCatalogue.format(locale, "system.runtime.title", Map.of()), content, details,
                            headline);
    }

    private static String memoryLine(String locale, RuntimeMetrics runtime) {
        var memory = MessageCatalogue.format(locale, "system.runtime.memory",
                            Map.of(PARAM_USED, SystemFormatting.bytes(locale, runtime.heapUsedBytes()),
                                                "max", SystemFormatting.bytes(locale, runtime.heapMaxBytes()),
                                                "resident", SystemFormatting.bytes(locale, runtime.residentMemoryBytes())));
        var cpu = runtime.cpuPercent() != null && runtime.cpuPercent() >= 0.0
                            ? MessageCatalogue.format(locale, "system.runtime.cpu",
                            Map.of("percent", String.format(Locale.ROOT, "%.0f", runtime.cpuPercent())))
                            : MessageCatalogue.format(locale, "operator.system.runtime.cpu_unavailable", Map.of());
        return memory + DOT + cpu;
    }

    private static String listenersLine(String locale, RuntimeMetrics runtime) {
        var loopback = clean(runtime.loopbackListener());
        var network = clean(runtime.networkListener());
        return MessageCatalogue.format(locale, "system.runtime.listeners_console",
                            Map.of("loopback", loopback, "loopback_address", loopback,
                                                "lan", network, "lan_address", network,
                                                "devices", runtime.pairedDevicesCount()));
    }

    /**
     * @param work   the work figures
     * @param locale the interface locale
     * @return the work figure
     */
    public static Figure work(WorkMetrics work, String locale) {
        var plans = MessageCatalogue.format(locale, "system.work.plans", Map.of()) + "  "
                            + stateCounts(locale, work.plansByState(), PLAN_STATE_ORDER);
        var details = new ArrayList<String>(3);
        details.add(MessageCatalogue.format(locale, "system.work.epics", Map.of()) + "  "
                            + stateCounts(locale, work.epicsByState(), EPIC_STATE_ORDER));
        details.add(MessageCatalogue.format(locale, "system.work.tasks_console",
                            Map.of(PARAM_RUNNING, work.tasksRunning(), PARAM_QUEUED, work.tasksQueued())));
        details.add(projectsLine(locale, work));
        return new Figure(SystemLevel.ROW_WORK, MessageCatalogue.format(locale, "system.work.title", Map.of()), plans, details);
    }

    private static String projectsLine(String locale, WorkMetrics work) {
        var projects = MessageCatalogue.format(locale, "system.work.projects",
                            Map.of(PARAM_COUNT, work.activeProjectsCount()));
        if (!work.recoveringProjects().isEmpty()) {
            projects += " (" + String.join(", ", work.recoveringProjects().stream()
                                .map(SystemView::clean).toList())
                                + " " + MessageCatalogue.format(locale, "system.work.recovering", Map.of()) + ")";
        }
        return projects;
    }

    private static String stateCounts(String locale, Map<String, Integer> states, List<String> order) {
        var parts = new ArrayList<String>();
        for (var state : order) {
            appendState(parts, locale, states, state);
        }
        for (var entry : states.entrySet()) {
            if (!order.contains(entry.getKey())) {
                appendState(parts, locale, states, entry.getKey());
            }
        }
        return parts.isEmpty() ? MessageCatalogue.format(locale, "system.work.none_running", Map.of())
                            : String.join(DOT, parts);
    }

    private static void appendState(List<String> parts, String locale, Map<String, Integer> states,
                        String state) {
        var count = states.get(state);
        if (count != null && count > 0) {
            parts.add(MessageCatalogue.format(locale, "system.work.state_count",
                                Map.of(PARAM_COUNT, count, PARAM_STATE, stateLabel(locale, state))));
        }
    }

    private static String stateLabel(String locale, String state) {
        var key = "overview.state." + state;
        return MessageCatalogue.hasKey(locale, key)
                            ? MessageCatalogue.format(locale, key, Map.of())
                            : clean(state.replace('_', ' '));
    }

    /**
     * @param workers the machine's workers
     * @param locale  the interface locale
     * @return the workers figure
     */
    public static Figure workers(List<WorkerMetric> workers, String locale) {
        long busy = workers.stream().filter(worker -> worker.state() == WorkerState.BUSY).count();
        long idle = workers.stream().filter(worker -> worker.state() == WorkerState.IDLE).count();
        var summary = MessageCatalogue.format(locale, "system.workers.count",
                            Map.of(PARAM_COUNT, workers.size(), "busy", busy, "idle", idle));
        return new Figure(SystemLevel.ROW_WORKERS, MessageCatalogue.format(locale, "system.workers.title", Map.of()), summary,
                            workerLines(locale, workers));
    }

    /**
     * @param locale  the interface locale
     * @param workers the machine's workers
     * @return one line per worker
     */
    public static List<String> workerLines(String locale, List<WorkerMetric> workers) {
        var lines = new ArrayList<String>(workers.size());
        for (var worker : workers) {
            lines.add(workerLine(locale, worker));
        }
        return lines;
    }

    /**
     * @param locale the interface locale
     * @param worker the worker
     * @return the worker's line
     */
    public static String workerLine(String locale, WorkerMetric worker) {
        return workerLine(locale, worker, UnaryOperator.identity());
    }

    /**
     * @param locale     the interface locale
     * @param worker     the worker
     * @param styleState decorator applied strictly to the state cell before appending any plan
     * @return the worker's line
     */
    public static String workerLine(String locale, WorkerMetric worker, UnaryOperator<String> styleState) {
        return workerLine(locale, worker, styleState, WorkerColumns.DEFAULT);
    }

    /**
     * @param locale     the interface locale
     * @param worker     the worker
     * @param styleState decorator applied strictly to the state cell before appending any plan
     * @param columns    the columns of the worker rows, measured as they are written
     * @return the worker's line
     */
    public static String workerLine(String locale, WorkerMetric worker, UnaryOperator<String> styleState,
                        WorkerColumns columns) {
        var state = workerState(locale, worker);
        var styled = styleState.apply(state);
        var cells = columns.cells();
        var prefix = padded(clean(worker.role()), columns.role(), cells)
                            + padded(clean(worker.harness()), columns.harness(), cells)
                            + padded(clean(worker.model()), columns.model(), cells);
        var plan = worker.currentPlanTitle();
        if (plan == null || plan.isBlank()) {
            return (prefix + styled).stripTrailing();
        }
        var pad = " ".repeat(Math.max(0, columns.state() - cells.applyAsInt(state)));
        return prefix + styled + pad + clean(plan);
    }

    /**
     * The jobs figure: one line per job kind, and the locks. Each fact is stated once, on its own
     * line ({@code doc/design/shared/system.adoc#jobs}).
     *
     * @param jobs   the job kinds and the locks the runtime holds
     * @param locale the interface locale
     * @return the jobs figure
     */
    public static Figure jobs(Map<String, Object> jobs, String locale) {
        return new Figure(SystemLevel.ROW_JOBS, MessageCatalogue.format(locale, "system.jobs.title", Map.of()),
                            locksLine(locale, jobs), jobKindLines(locale, jobs));
    }

    /**
     * @param locale the interface locale
     * @param jobs   the job kinds and the locks
     * @return one detail line per job kind, in the runtime's order
     */
    public static List<String> jobKindLines(String locale, Map<String, Object> jobs) {
        var lines = new ArrayList<String>(jobs.size());
        for (var kind : jobKinds(jobs)) {
            lines.add(MessageCatalogue.format(locale, "system.jobs.slots_console",
                                Map.of(PARAM_KIND, clean(kind), PARAM_USED, integer(jobs, kind, FIELD_SLOTS_USED),
                                                    PARAM_TOTAL, integer(jobs, kind, FIELD_SLOTS_TOTAL),
                                                    PARAM_QUEUED, integer(jobs, kind, PARAM_QUEUED))));
        }
        return lines;
    }

    /**
     * @param jobs the job kinds and the locks
     * @return the kinds that carry slots, in a stable order
     */
    public static List<String> jobKinds(Map<String, Object> jobs) {
        var kinds = new ArrayList<String>(jobs.size());
        for (var entry : jobs.entrySet()) {
            if (!KINDS_LOCK.equals(entry.getKey()) && JsonTree.asObject(entry.getValue()) != null) {
                kinds.add(entry.getKey());
            }
        }
        // The runtime may serve the kinds in any order; the view states them in the same one every
        // time, so a redrawn figure does not move its lines.
        kinds.sort(String::compareTo);
        return kinds;
    }

    /**
     * @param locale the interface locale
     * @param jobs   the job kinds and the locks
     * @return the locks line
     */
    public static String locksLine(String locale, Map<String, Object> jobs) {
        var locks = JsonTree.integer(jobs, KINDS_LOCK);
        return MessageCatalogue.format(locale, "system.jobs.locks", Map.of(PARAM_COUNT, locks != null ? locks : 0));
    }

    private static int integer(Map<String, Object> jobs, String kind, String field) {
        var slots = JsonTree.asObject(jobs.get(kind));
        if (slots == null) {
            return 0;
        }
        var value = JsonTree.integer(slots, field);
        return value != null ? value : 0;
    }

    /**
     * @param models  the models' calls in the window
     * @param locale  the interface locale
     * @param window  the models' window
     * @param groupBy {@code model} or {@code role}
     * @return the models figure
     */
    public static Figure models(List<ModelMetric> models, String locale, SystemWindow window,
                        @Nullable String groupBy) {
        return models(models, locale, window, groupBy, TuiLayout::displayWidth);
    }

    private static Figure models(List<ModelMetric> models, String locale, SystemWindow window,
                        @Nullable String groupBy, ToIntFunction<String> cells) {
        var summary = modelsSummary(models, locale, window, groupBy);
        var details = models.isEmpty() ? List.<String>of() : modelLines(locale, models, groupBy, cells);
        return new Figure(SystemLevel.ROW_MODELS, MessageCatalogue.format(locale, "system.models.title", Map.of()), summary, details);
    }

    /**
     * @param locale  the interface locale
     * @param models  the models' calls in the window
     * @param groupBy {@code model} or {@code role}
     * @return one line per model or per role
     */
    public static List<String> modelLines(String locale, List<ModelMetric> models, @Nullable String groupBy) {
        return modelLines(locale, models, groupBy, TuiLayout::displayWidth);
    }

    private static List<String> modelLines(String locale, List<ModelMetric> models, @Nullable String groupBy,
                        ToIntFunction<String> cells) {
        var groups = grouped(models, groupBy);
        // Each column is as wide as its longest cell, and the count of calls stands right-aligned,
        // so that the models can be compared downwards.
        int labelWidth = MODEL_LABEL_WIDTH;
        int callsWidth = 0;
        for (var entry : groups.entrySet()) {
            labelWidth = Math.max(labelWidth, cells.applyAsInt(entry.getKey()));
            callsWidth = Math.max(callsWidth, cells.applyAsInt(callsCell(locale, entry.getValue())));
        }
        var columns = new ModelColumns(labelWidth, callsWidth, cells);
        var lines = new ArrayList<String>();
        for (var entry : groups.entrySet()) {
            lines.add(modelLine(locale, entry.getKey(), entry.getValue(), columns));
        }
        return lines;
    }

    private static String modelsSummary(List<ModelMetric> models, String locale, SystemWindow window,
                        @Nullable String groupBy) {
        if (models.isEmpty()) {
            return MessageCatalogue.format(locale, "system.models.none", Map.of());
        }
        var totals = totals(models.stream().map(ModelTotals::of).toList());
        var windowLabel = windowLabel(locale, window);
        var grouping = MessageCatalogue.format(locale,
                            GROUP_ROLE.equals(groupBy)
                                                ? "system.models.grouping.role" : "system.models.grouping.model",
                            Map.of());
        if (totals.total() == 0 && totals.unmeasured() > 0) {
            // The reason is a fact of the line it belongs to; the figure states no second "not measured".
            return MessageCatalogue.format(locale, "operator.system.models.summary_no_tokens",
                                Map.of(PARAM_WINDOW, windowLabel, PARAM_BY, grouping, PARAM_CALLS, totals.calls()));
        }
        return MessageCatalogue.format(locale, "operator.system.models.summary",
                            Map.of(PARAM_WINDOW, windowLabel, PARAM_BY, grouping, PARAM_CALLS, totals.calls(),
                                                PARAM_TOKENS, tokensText(locale, totals)));
    }

    /**
     * @param locale the interface locale
     * @param label  the model's or the role's label
     * @param models the models of that label
     * @return the models' line
     */
    public static String modelLine(String locale, String label, List<ModelMetric> models) {
        return modelLine(locale, label, models, new ModelColumns(MODEL_LABEL_WIDTH, 0, TuiLayout::displayWidth));
    }

    /**
     * The columns of the models' lines.
     *
     * @param label the width of the label column
     * @param calls the width of the column of the calls
     * @param cells the cells a text takes where the lines are written
     */
    private record ModelColumns(int label, int calls, ToIntFunction<String> cells) {

        int of(String text) {
            return cells.applyAsInt(text);
        }
    }

    private static String callsCell(String locale, List<ModelMetric> models) {
        var totals = totals(models.stream().map(ModelTotals::of).toList());
        return MessageCatalogue.format(locale, "system.models.calls", Map.of(PARAM_CALLS, totals.calls()));
    }

    private static String modelLine(String locale, String label, List<ModelMetric> models, ModelColumns columns) {
        var totals = totals(models.stream().map(ModelTotals::of).toList());
        var calls = callsCell(locale, models);
        var line = label + " ".repeat(Math.max(0, columns.label() - columns.of(label))) + " "
                            + " ".repeat(Math.max(0, columns.calls() - columns.of(calls))) + calls
                            + "   " + modelTokensText(locale, totals, models);
        var extras = new ArrayList<String>(2);
        if (totals.errors() > 0) {
            extras.add(MessageCatalogue.format(locale, "system.models.error", Map.of(PARAM_COUNT, totals.errors())));
        }
        if (totals.retries() > 0) {
            extras.add(MessageCatalogue.format(locale, "system.models.retry", Map.of(PARAM_COUNT, totals.retries())));
        }
        if (totals.unmeasured() > 0 && totals.total() > 0) {
            // The line's total is a floor: the calls left out are counted once, beside the floor.
            extras.add(MessageCatalogue.format(locale, "system.models.unmeasured",
                                Map.of(PARAM_COUNT, totals.unmeasured())));
        }
        if (!extras.isEmpty()) {
            line += "   " + String.join(DOT, extras);
        }
        return line;
    }

    private static String modelTokensText(String locale, ModelTotals totals, List<ModelMetric> models) {
        if (totals.total() == 0 && totals.unmeasured() > 0) {
            return MessageCatalogue.format(locale, "system.models.not_measured",
                                Map.of(PARAM_MODEL, harnessOf(models)));
        }
        return tokensText(locale, totals);
    }

    /**
     * @param models the models of one line
     * @return the harness that reported no tokens, taken from the model itself so that a line
     *         grouped by role still names the harness and not the role
     */
    private static String harnessOf(List<ModelMetric> models) {
        return String.join(", ", models.stream()
                            .filter(model -> model.unmeasuredCalls() > 0)
                            .map(model -> clean(model.harnessAndModel()))
                            .map(name -> {
                                var colon = name.indexOf(':');
                                return colon < 1 ? name : name.substring(0, colon);
                            })
                            .distinct()
                            .toList());
    }

    private static String tokensText(String locale, ModelTotals totals) {
        if (totals.unmeasured() > 0 && totals.total() == 0) {
            return MessageCatalogue.format(locale, "common.tokens.not_measured", Map.of());
        }
        // The split carries the figure and its parts; the noun is a label of its own here, because
        // this line has no column header that says what the figure counts.
        var split = MessageCatalogue.format(locale, "common.tokens.split",
                            Map.of(PARAM_TOTAL, TokenFormat.formatTokens(totals.total(), totals.floor(), locale),
                                                "in", TokenFormat.formatTokens(totals.in(), totals.floor(), locale),
                                                "out", TokenFormat.formatTokens(totals.out(), totals.floor(), locale)));
        return MessageCatalogue.format(locale, "common.tokens.total", Map.of("figure", split));
    }

    private static String windowLabel(String locale, SystemWindow window) {
        var windowKey = switch (window) {
            case HOUR -> "hour";
            case TODAY -> "today";
            case SEVEN_DAYS -> "week";
        };
        return MessageCatalogue.format(locale, "system.models.window", Map.of(PARAM_WINDOW, windowKey));
    }

    private static Map<String, List<ModelMetric>> grouped(List<ModelMetric> models, @Nullable String groupBy) {
        var groups = new LinkedHashMap<String, List<ModelMetric>>();
        for (var model : models) {
            var label = GROUP_ROLE.equals(groupBy) && model.role() != null
                                ? model.role() : model.harnessAndModel();
            groups.computeIfAbsent(clean(label), _ -> new ArrayList<>()).add(model);
        }
        return groups;
    }

    private static ModelTotals totals(List<ModelTotals> models) {
        int calls = 0;
        long total = 0;
        long in = 0;
        long out = 0;
        int errors = 0;
        int retries = 0;
        int unmeasured = 0;
        boolean floor = false;
        for (var model : models) {
            calls += model.calls();
            total += model.total();
            in += model.in();
            out += model.out();
            errors += model.errors();
            retries += model.retries();
            unmeasured += model.unmeasured();
            floor = floor || model.floor();
        }
        return new ModelTotals(calls, total, in, out, errors, retries, floor, unmeasured);
    }

    /**
     * @param cleanup the cleanup's figures
     * @param locale  the interface locale
     * @return the cleanup figure
     */
    public static Figure cleanup(CleanupSummary cleanup, String locale) {
        return new Figure(SystemLevel.ROW_CLEANUP, MessageCatalogue.format(locale, "system.cleanup.title", Map.of()),
                            cleanupLine(locale, cleanup), cleanupDetails(locale, cleanup));
    }

    /**
     * @param locale  the interface locale
     * @param cleanup the cleanup's figures
     * @return the cleanup's due line
     */
    public static String cleanupLine(String locale, CleanupSummary cleanup) {
        boolean due = cleanup.plansCount() > 0 || cleanup.epicsCount() > 0 || cleanup.logsCount() > 0
                            || cleanup.reportsCount() > 0 || cleanup.projectsCount() > 0;
        if (!due) {
            return MessageCatalogue.format(locale, "system.cleanup.line_none",
                                Map.of(PARAM_TIME, clean(cleanup.nextCheckAt())));
        }
        return MessageCatalogue.format(locale, "system.cleanup.line_due",
                            Map.of("what", MessageCatalogue.format(locale, "system.cleanup.summary.what",
                                                                    Map.of("plans", cleanup.plansCount(), "epics", cleanup.epicsCount(),
                                                                                        "logs", cleanup.logsCount(),
                                                                                        "reports", cleanup.reportsCount(),
                                                                                        "projects", cleanup.projectsCount())),
                                                PARAM_SIZE, SystemFormatting.bytes(locale, cleanup.freedBytes())));
    }

    /**
     * @param locale  the interface locale
     * @param cleanup the cleanup's figures
     * @return the cleanup's kept-for-good line
     */
    public static String keptLine(String locale, CleanupSummary cleanup) {
        return MessageCatalogue.format(locale, "operator.system.cleanup.kept",
                            Map.of(PARAM_COUNT, cleanup.keptForGoodCount(), PARAM_TIME, clean(cleanup.lastSweepAt())));
    }

    /**
     * @param locale  the interface locale
     * @param cleanup the cleanup's figures
     * @return the cleanup's detail lines
     */
    public static List<String> cleanupDetails(String locale, CleanupSummary cleanup) {
        var details = new ArrayList<String>(1);
        details.add(keptLine(locale, cleanup));
        return details;
    }

    /**
     * What the runtime runs, as the confirmation of an act states it
     * ({@code doc/design/shared/system.adoc#stop}). One derivation for the dialogue and for the
     * view's figures.
     *
     * @param locale   the interface locale
     * @param snapshot the snapshot the runtime served
     * @return the counts, each group left out where it is zero
     */
    public static String runningNow(String locale, SystemSnapshot snapshot) {
        var what = MessageCatalogue.format(locale, "system.confirm.what",
                            Map.of("plans", runningPlans(snapshot.work().plansByState()),
                                                "epics", runningPlans(snapshot.work().epicsByState()),
                                                "tasks", snapshot.work().tasksRunning(),
                                                "jobs", usedSlots(snapshot.jobs()),
                                                "workers", snapshot.workers().size()));
        // The counts are one ICU message, so a zero group leaves its separator behind, the leading
        // one included.
        var separator = DOT.strip();
        what = what.strip();
        while (what.startsWith(separator)) {
            what = what.substring(separator.length()).strip();
        }
        return what;
    }

    private static int runningPlans(Map<String, Integer> byState) {
        var count = byState.get(STATE_RUNNING);
        return count != null ? count : 0;
    }

    private static int usedSlots(Map<String, Object> jobs) {
        var used = 0;
        for (var kind : jobKinds(jobs)) {
            used += integer(jobs, kind, FIELD_SLOTS_USED);
        }
        return used;
    }

    /**
     * @param text a name the runtime served
     * @return the text without control sequences
     */
    public static String clean(@Nullable String text) {
        return text == null ? "" : OutputSafety.stripControlSequences(text);
    }

    /** The token figures of one model or of a group of models. */
    private record ModelTotals(int calls, long total, long in, long out, int errors, int retries, boolean floor,
    int unmeasured) {

        private static ModelTotals of(ModelMetric model) {
            return new ModelTotals(model.callsCount(), model.tokensTotal(), model.tokensIn(), model.tokensOut(),
                                model.errorsCount(), model.retriesCount(),
                                model.isFloor() || model.unmeasuredCalls() > 0, model.unmeasuredCalls());
        }
    }
}
