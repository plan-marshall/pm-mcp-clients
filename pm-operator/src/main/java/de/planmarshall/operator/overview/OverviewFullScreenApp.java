/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator.overview;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.Serial;
import java.io.StringWriter;
import java.io.Writer;
import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.jline.terminal.Terminal;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.MachineApiPaths;
import de.planmarshall.api.changes.PlanChangeFile;
import de.planmarshall.api.changes.PlanChangesAnswer;
import de.planmarshall.api.changes.PlanChangesRoutes;
import de.planmarshall.api.control.EpicResource;
import de.planmarshall.api.control.HoldRecord;
import de.planmarshall.api.event.EventKind;
import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.http.HttpResponse;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.overview.ActiveEpicSummary;
import de.planmarshall.api.overview.ActivePlanSummary;
import de.planmarshall.api.overview.EndedWorkItem;
import de.planmarshall.api.overview.EndedWorkPage;
import de.planmarshall.api.overview.NeedsOperatorItem;
import de.planmarshall.api.overview.NeedsOperatorKind;
import de.planmarshall.api.overview.NeedsOperatorPage;
import de.planmarshall.api.overview.ProjectDetailResponse;
import de.planmarshall.api.overview.ProjectOverviewResponse;
import de.planmarshall.api.overview.ProjectSummary;
import de.planmarshall.api.process.ActivityEntry;
import de.planmarshall.api.process.ProcessTree;
import de.planmarshall.api.process.TaskActivity;
import de.planmarshall.api.project.BeingAddedProject;
import de.planmarshall.api.project.EnrolledProject;
import de.planmarshall.api.project.FavouritesUpdateRequest;
import de.planmarshall.api.project.ProjectExplorer;
import de.planmarshall.api.project.ProjectReadiness;
import de.planmarshall.api.report.PlanCompletionReport;
import de.planmarshall.api.report.ReadReportsRequest;
import de.planmarshall.api.report.ReportItem;
import de.planmarshall.api.report.ReportKind;
import de.planmarshall.api.report.ReportsPage;
import de.planmarshall.api.runtime.RuntimeClient;
import de.planmarshall.api.system.RuntimeLifecycleState;
import de.planmarshall.api.system.RuntimeStatus;
import de.planmarshall.api.system.SystemSnapshot;
import de.planmarshall.api.system.SystemWindow;
import de.planmarshall.operator.AsciiOutput;
import de.planmarshall.operator.ConsoleNotice;
import de.planmarshall.operator.ConsoleNoticeBuffer;
import de.planmarshall.operator.LoadRefusal;
import de.planmarshall.operator.NeedsOperatorNotices;
import de.planmarshall.operator.OperatorActions;
import de.planmarshall.operator.OperatorContext;
import de.planmarshall.operator.OperatorRefusedException;
import de.planmarshall.operator.OperatorStyle;
import de.planmarshall.operator.OperatorUrlUtil;
import de.planmarshall.operator.OutputSafety;
import de.planmarshall.operator.OverviewSavedState;
import de.planmarshall.operator.OverviewStateStore;
import de.planmarshall.operator.PmOperator;
import de.planmarshall.operator.StartPrompt;
import de.planmarshall.operator.actions.ActionMenus;
import de.planmarshall.operator.actions.ActionsMenu;
import de.planmarshall.operator.actions.WorkActionsClient;
import de.planmarshall.operator.dialogue.ChoicePrompt;
import de.planmarshall.operator.dialogue.LineReaders;
import de.planmarshall.operator.epicview.EpicViewLevel;
import de.planmarshall.operator.planview.ActivityPages;
import de.planmarshall.operator.planview.ChangesLevel;
import de.planmarshall.operator.planview.PlanChangeSizes;
import de.planmarshall.operator.planview.PlanCompletionLevel;
import de.planmarshall.operator.planview.PlanFacts;
import de.planmarshall.operator.planview.PlanFactsReader;
import de.planmarshall.operator.planview.PlanViewLevel;
import de.planmarshall.operator.planview.PlanViewLevel.EndedInfo;
import de.planmarshall.operator.planview.WorkerActivityLevel;
import de.planmarshall.operator.projects.ProjectOpenEntry;
import de.planmarshall.operator.projects.ProjectsExplorerActions;
import de.planmarshall.operator.projects.ProjectsExplorerLevel;
import de.planmarshall.operator.reports.ReportsLevel;
import de.planmarshall.operator.system.SystemLevel;
import de.planmarshall.operator.system.SystemView;
import de.planmarshall.operator.tui.FullScreenAvailability;
import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.Style;
import de.planmarshall.operator.tui.TuiHead;
import de.planmarshall.operator.tui.TuiKeyAction;
import de.planmarshall.operator.tui.TuiKeyRegistry;
import de.planmarshall.operator.tui.TuiLayout;
import de.planmarshall.operator.tui.TuiLevel;
import de.planmarshall.operator.tui.TuiMenu;
import de.planmarshall.operator.tui.TuiMenuEntry;
import de.planmarshall.operator.tui.TuiRow;
import de.planmarshall.operator.tui.TuiScreen;
import de.planmarshall.operator.tui.TuiScreenDriver;
import de.planmarshall.operator.tui.TuiScreenDriver.Result;
import de.planmarshall.operator.tui.TuiViewStack;

/**
 * Coordinates the full-screen overview application
 * ({@code doc/design/terminal-client/15-overview.adoc}):
 * view stack, TUI screen driver, live SSE updates, state persistence, and held notices.
 */
public final class OverviewFullScreenApp {

    private static final String ENDED_NEEDS_PROJECT = "operator.overview.ended_needs_project";
    private static final String PROJECTS_API_PREFIX = "/api/v1/projects/";
    private static final String PLANS_API_PREFIX = "/api/v1/plans/";
    private static final String PROCESS_PATH = "/process";
    /** From this status on the runtime failed to answer; a lower one is its answer. */
    private static final int SERVER_ERROR = 500;
    /** How long a reading the view repeats waits for an answer before it is given up and made again. */
    private static final Duration ANSWER_LIMIT = Duration.ofSeconds(10);
    private static final String ENDED_FIRST_PAGE = "/ended?page=1";
    private static final String SETUP_PREFIX = "setup:";
    private static final String PROJECT_VERB = "project";
    /** The option of {@code answer} that names the plan whose decision it is. */
    private static final String OPTION_PLAN = "--plan";
    private static final String VERB_ANSWER = "answer";
    private static final String VERB_SETUP = "setup";
    private static final String NEEDS_LEVEL = "needs";
    private static final String PROJECTS_LEVEL = "projects";
    private static final String PLAN_LEVEL = "plan";

    /** How often a changes file read is started again when a capture overtakes it. */
    private static final int CHANGES_READ_ATTEMPTS = 2;
    private static final String EXPLORER_LEVEL = "explorer";
    // The runtime menu's entries name the action they hand to the runtime verb, both as the
    // entry's action and as the verb's argument.
    private static final String RUNTIME_VERB = "runtime";
    private static final String ACTION_STOP = "stop";
    private static final String ACTION_RESTART = "restart";
    private static final String ACTION_UPGRADE = "upgrade";
    private static final String ACTION_CHECK = "check";
    private static final String STATUS_COMPLETED = "completed";
    private static final Set<String> STRUCTURAL_EVENTS = Set.of("activity.changed", "tokens.changed",
                        "state.entered", "state.left", "instance.changed", "needs_operator.changed",
                        // A capture moves the plan's changes: an open list is read again
                        // (plan-view.adoc § Live).
                        "plan.change_captured", "epic.mark_changed", "reset");

    /**
     * Initial CLI selection state.
     *
     * @param project      optional initial project ID
     * @param by           optional initial view grouping (epic/plan)
     * @param ended        whether initial level is ended work
     * @param plan         optional plan to open in its full-screen plan view
     * @param explorer     whether the explorer is the root instead of running work
     * @param system       whether the system view opens above the root
     * @param systemWindow optional system view window ({@code hour}, {@code today}, {@code 7d})
     * @param systemGroup  optional system view grouping ({@code model} or {@code role})
     * @param systemProject optional project the system view shows, or {@code null} for the saved one
     */
    public record InitialSelection(@Nullable String project, @Nullable String by, boolean ended,
    @Nullable String plan, boolean explorer, boolean system, @Nullable String systemWindow,
    @Nullable String systemGroup, @Nullable String systemProject) {
        public static final InitialSelection DEFAULT =
                            new InitialSelection(null, null, false, null, false, false, null, null, null);

        /**
         * @param project optional initial project ID
         * @param by      optional initial view grouping
         * @param ended   whether the initial level is ended work
         */
        public InitialSelection(@Nullable String project, @Nullable String by, boolean ended) {
            this(project, by, ended, null, false, false, null, null, null);
        }

        /**
         * @param plan an existing plan to open at its plan view
         * @return the selection
         */
        public static InitialSelection plan(String plan) {
            return new InitialSelection(null, null, false, plan, false, false, null, null, null);
        }

        /**
         * @return the selection that opens the projects explorer as the root
         */
        public static InitialSelection explorerRoot() {
            return explorer(null);
        }

        /**
         * @param project the project whose actions are open, or {@code null} for the root alone
         * @return the selection that opens the projects explorer
         */
        public static InitialSelection explorer(@Nullable String project) {
            return new InitialSelection(project, null, false, null, true, false, null, null, null);
        }

        /**
         * @param window  the system view's window, or {@code null} for the saved one
         * @param group   the system view's grouping, or {@code null} for the saved one
         * @param project the project the system view shows, or {@code null} for the saved one
         * @return the selection that opens the system view above the overview's root
         */
        public static InitialSelection system(@Nullable String window, @Nullable String group,
                            @Nullable String project) {
            return new InitialSelection(null, null, false, null, false, true, window, group, project);
        }
    }

    /**
     * The refusals of the overview's own reads at one moment, replaced as a whole so that a reader on
     * another thread never sees a half-written set.
     *
     * @param projects the refusal of the projects read, or {@code null}
     * @param needs    the refusal of the needs read, or {@code null}
     * @param explorer the refusal of the explorer read, or {@code null}
     */
    private record Refusals(@Nullable LoadRefusal projects, @Nullable LoadRefusal needs,
    @Nullable LoadRefusal explorer) {

        static final Refusals NONE = new Refusals(null, null, null);

        Refusals withProjects(@Nullable LoadRefusal refusal) {
            return new Refusals(refusal, needs, explorer);
        }

        Refusals withNeeds(@Nullable LoadRefusal refusal) {
            return new Refusals(projects, refusal, explorer);
        }

        Refusals withExplorer(@Nullable LoadRefusal refusal) {
            return new Refusals(projects, needs, refusal);
        }
    }

    private final OperatorContext context;
    private final Terminal terminal;
    private final String locale;
    private final boolean ascii;
    private final Style style;
    private Duration answerLimit = ANSWER_LIMIT;
    private final Clock clock;
    private final OverviewStateStore stateStore;
    private final ConsoleNoticeBuffer noticeBuffer;
    private final TuiViewStack stack = new TuiViewStack();
    private final AtomicBoolean running = new AtomicBoolean(true);
    private final AtomicBoolean interrupted = new AtomicBoolean(false);
    /** Whether a dialogue ran since the level was read: it may have changed what the level shows. */
    private final AtomicBoolean handedOff = new AtomicBoolean(false);
    private final AtomicBoolean connected = new AtomicBoolean(false);
    /** Set from the loss of the event stream until its next opening, which reads the snapshot again. */
    private final AtomicBoolean streamLost = new AtomicBoolean(false);
    /** The levels below this depth still show what was read before the stream was lost. */
    private final AtomicInteger staleBelow = new AtomicInteger();
    /** Counts the reads of the view the runtime left unanswered. */
    private final AtomicInteger unansweredReads = new AtomicInteger();
    private final SnapshotRecovery recovery = new SnapshotRecovery(this::readAgainAfterLoss);
    private final AtomicInteger unreadReports = new AtomicInteger(0);
    private final NeedsOperatorNotices needsNotices = new NeedsOperatorNotices();

    private final InitialSelection initialSelection;

    private final AtomicReference<ProjectOverviewResponse> cachedProjects = new AtomicReference<>();
    private final AtomicReference<List<ProjectDetailResponse>> cachedDetails = new AtomicReference<>(List.of());
    private final AtomicReference<List<EndedWorkPage>> cachedEndedPages = new AtomicReference<>(List.of());
    private final AtomicReference<NeedsOperatorPage> cachedNeedsOperator = new AtomicReference<>();
    private final Set<OverviewGroup> unfoldedGroups = EnumSet.noneOf(OverviewGroup.class);
    private final AtomicReference<ProjectsOverviewLevel> currentOverviewLevel = new AtomicReference<>();
    private final AtomicReference<ProjectsExplorerLevel> explorerLevel = new AtomicReference<>();
    private final AtomicReference<ProjectDetailResponse> currentProjectDetail = new AtomicReference<>();
    private final AtomicBoolean currentByEpic = new AtomicBoolean(false);
    private final AtomicReference<EndedWorkLevel> currentEndedLevel = new AtomicReference<>();
    private final AtomicReference<PlanViewLevel> currentPlanView = new AtomicReference<>();
    private final AtomicReference<WorkerActivityLevel> currentActivity = new AtomicReference<>();
    private final AtomicReference<ChangesLevel> currentChanges = new AtomicReference<>();
    private final AtomicReference<PlanCompletionLevel> currentCompletion = new AtomicReference<>();
    private final AtomicReference<EpicViewLevel> currentEpicView = new AtomicReference<>();
    private final AtomicReference<ReportsLevel> currentReports = new AtomicReference<>();
    private final AtomicReference<SystemLevel> currentSystem = new AtomicReference<>();
    // The model of every project, ended work, plan, activity, completion and epic level the stack
    // holds, by the level's id: Esc returns to a level whose model the level above replaced in the
    // fields above.
    private final Map<String, ProjectDetailResponse> projectDetails = new ConcurrentHashMap<>();
    private final Map<String, EndedWorkLevel> endedLevels = new ConcurrentHashMap<>();
    private final Map<String, PlanViewLevel> planViews = new ConcurrentHashMap<>();
    private final Map<String, WorkerActivityLevel> activities = new ConcurrentHashMap<>();
    private final Map<String, ChangesLevel> changesLevels = new ConcurrentHashMap<>();
    private final Map<String, PlanCompletionLevel> completions = new ConcurrentHashMap<>();
    private final Map<String, EpicViewLevel> epicViews = new ConcurrentHashMap<>();
    /** The live stream of the activity level that is shown; {@code null} while none is. */
    private final AtomicReference<@Nullable ShownActivityStream> activityStream = new AtomicReference<>();
    private final Object activityStreamLock = new Object();
    private @Nullable ActionsMenu actionsMenu;
    private @Nullable TuiMenu runtimeMenu;
    private @Nullable TuiMenu projectMenu;
    private @Nullable EnrolledProject projectMenuProject;
    private @Nullable BeingAddedProject projectMenuBeing;
    private List<ProjectOpenEntry> projectMenuOpenEntries = List.of();
    private @Nullable HoldRecord menuHold;
    private @Nullable EpicResource menuEpic;
    private @Nullable String menuKind;
    private @Nullable String menuLandingUnit;
    private @Nullable String menuDecision;
    private @Nullable String statusMessage;
    /**
     * The refusals of the overview's own reads: the refresh thread writes them and the render thread
     * reads them, so they live in one immutable holder that is replaced as a whole.
     */
    private final AtomicReference<Refusals> refusals = new AtomicReference<>(Refusals.NONE);
    private @Nullable String systemBanner;
    /** Who asked the drain the banner states, as the last {@code runtime.draining} said it. */
    private @Nullable String drainAskedBy;
    private @Nullable PrintWriter consoleOut;
    private @Nullable TuiScreenDriver activeDriver;
    private VerbRunner verbRunner;

    /**
     * Creates the full-screen overview application with system clock and context defaults.
     *
     * @param context        the operator context
     * @param terminal       the JLine terminal
     * @param initialProject optional initial project ID from CLI ({@code --project})
     * @param initialBy      optional initial view grouping ({@code --by epic} or {@code plan})
     * @param initialEnded   whether initial level is ended work ({@code --ended})
     */
    public OverviewFullScreenApp(OperatorContext context, Terminal terminal,
                        @Nullable String initialProject, @Nullable String initialBy,
                        boolean initialEnded) {
        this(context, terminal, new InitialSelection(initialProject, initialBy, initialEnded), context.clock(),
                            new OverviewStateStore(context.stateDirectory()), context.noticeBuffer());
    }

    /**
     * Creates the full-screen overview application with explicit clock, store, and notice buffer
     * for deterministic testing.
     *
     * @param context          the operator context
     * @param terminal         the JLine terminal
     * @param initialSelection initial selection parameters
     * @param clock            reference clock
     * @param stateStore       overview state store
     * @param noticeBuffer     notice buffer
     */
    public OverviewFullScreenApp(OperatorContext context, Terminal terminal,
                        InitialSelection initialSelection, Clock clock, OverviewStateStore stateStore,
                        ConsoleNoticeBuffer noticeBuffer) {
        this.context = Objects.requireNonNull(context, "context");
        this.terminal = Objects.requireNonNull(terminal, "terminal");
        this.locale = context.clientEnvironment().locale();
        this.ascii = Glyphs.asciiMode(context.clientEnvironment().buildEnvironment());
        this.style = Style.forEnvironment(context.isInteractiveTerminal(),
                            context.clientEnvironment().buildEnvironment(), terminal.getType());
        this.clock = Objects.requireNonNull(clock, "clock");
        this.stateStore = Objects.requireNonNull(stateStore, "stateStore");
        this.noticeBuffer = Objects.requireNonNull(noticeBuffer, "noticeBuffer");
        this.initialSelection = Objects.requireNonNull(initialSelection, "initialSelection");
        this.verbRunner = this::runCommand;
    }

    /**
     * Runs the full-screen overview.
     *
     * @param out output writer for notice summaries and fallback messages
     * @return the driver execution result, or {@code null} if initial selection failed to load
     * @throws IOException on terminal or network error
     */
    public @Nullable Result run(PrintWriter out) throws IOException {
        if (!TuiScreenDriver.canOpenFullScreen(context, terminal,
                            TuiLayout.needed(TuiLayout.View.OVERVIEW))) {
            var driver = new TuiScreenDriver(terminal, locale, ascii, style);
            return driver.run(this::buildScreen, _ -> false);
        }

        var runtime = context.runtime(true);
        keepOrRecover(() -> loadInitialData(runtime));
        if (initialSelection.plan() != null && currentPlanView.get() == null) {
            return null;
        }

        noticeBuffer.activate();
        recovery.start();
        Thread sseThread = startEventListener();

        try {
            var driver = new TuiScreenDriver(terminal, locale, ascii, style);
            activeDriver = driver;
            consoleOut = out;
            var result = driver.run(this::buildScreen, new OverviewKeyHandler());
            if (result == Result.INTERRUPTED) {
                interrupted.set(true);
            }
            return result;
        } finally {
            activeDriver = null;
            running.set(false);
            syncActivityStream();
            sseThread.interrupt();
            recovery.close();
            saveState();
            noticeBuffer.deactivate();
            var where = leavingPlace();
            var drained = noticeBuffer.drain(locale, where);
            out.println(drained.summary().isEmpty()
                                ? ConsoleNoticeBuffer.leavingLine(locale, where)
                                : drained.summary());
            for (var line : drained.lines()) {
                out.println(line);
            }
            out.flush();
        }
    }

    /**
     * Names where the operator was when the view closed, so the line the view leaves behind says
     * where and not only what arrived: the live header of the level the operator left, or the
     * overview itself when no level names a narrower place.
     *
     * @return the localized place
     */
    String leavingPlace() {
        synchronized (this) {
            var lvl = stack.level();
            if (lvl == null || lvl.kind() == TuiLevel.Kind.OVERVIEW) {
                return ConsoleNoticeBuffer.overviewPlace(locale);
            }
            var selected = stack.selected();
            var title = levelBreadcrumb(lvl, selected != null ? selected.id() : null);
            return title.isBlank() ? ConsoleNoticeBuffer.overviewPlace(locale) : title;
        }
    }

    /**
     * The header the level shows, recomputed from the live model: a report count or a system
     * window can change while the view is open, so the pushed level title may be stale.
     *
     * @param lvl        the level, or {@code null}
     * @param selectedId the selected row, or {@code null}
     * @return the header, empty when there is no level
     */
    private String levelBreadcrumb(@Nullable TuiLevel lvl, @Nullable String selectedId) {
        if (lvl == null) {
            return "";
        }
        var title = lvl.title();
        // A project's and an ended work heading carry the project's mark, which a refresh can change.
        return switch (lvl.kind()) {
            case PROJECT_BY_PLAN, PROJECT_BY_EPIC -> header(projectDetails.get(Objects.requireNonNull(lvl.id())), title,
                                detail -> new ProjectWorkLevel(detail, lvl.kind() == TuiLevel.Kind.PROJECT_BY_EPIC, false)
                                                    .level(locale).title());
            case ENDED -> header(endedLevels.get(Objects.requireNonNull(lvl.id())), title,
                                view -> view.level(locale).title());
            case PLAN -> header(currentPlanView.get(), title, view -> view.breadcrumb(locale, selectedId));
            case PLAN_ACTIVITY -> header(currentActivity.get(), title, view -> view.breadcrumb());
            case PLAN_CHANGES -> header(currentChanges.get(), title, view -> view.breadcrumb(locale));
            case PLAN_COMPLETION -> header(currentCompletion.get(), title, view -> view.breadcrumb(locale));
            case EPIC -> header(currentEpicView.get(), title, view -> view.level(locale).title());
            case REPORTS -> header(currentReports.get(), title, view -> view.breadcrumb(locale));
            case SYSTEM -> header(currentSystem.get(), title,
                                view -> view.breadcrumb(locale, SystemLevel.sectionOf(lvl.id())));
            default -> title;
        };
    }

    /**
     * @param view     the model of the level, or {@code null} when the level has none yet
     * @param fallback the title the level was pushed with
     * @param header   the header the live model renders
     * @param <T>      the model type
     * @return the live header, or the fallback when the model is missing
     */
    private static <T> String header(@Nullable T view, String fallback, Function<T, String> header) {
        return view != null ? header.apply(view) : fallback;
    }

    /**
     * @param lvl the level, or {@code null}
     * @return the footer the level shows, or {@code null} when it has none
     */
    private @Nullable String levelFooter(@Nullable TuiLevel lvl) {
        if (lvl == null) {
            return null;
        }
        return switch (lvl.kind()) {
            case PLAN -> planFooter();
            case EPIC -> TuiKeyRegistry.footer(TuiLevel.Kind.EPIC, locale, 0, withoutRow(TuiLevel.Kind.EPIC));
            case PLAN_ACTIVITY -> activityFooter();
            case SYSTEM -> systemFooter();
            default -> null;
        };
    }

    /**
     * @param kind the kind of the level shown
     * @return the actions a level without a selectable row leaves out of its footer (CR2-352)
     */
    private Set<TuiKeyAction> withoutRow(TuiLevel.Kind kind) {
        return stack.visibleRows().stream().anyMatch(TuiRow::selectable) ? Set.of() : TuiKeyRegistry.needingARow(kind);
    }

    private String planFooter() {
        var view = currentPlanView.get();
        var omitted = EnumSet.noneOf(TuiKeyAction.class);
        omitted.addAll(withoutRow(TuiLevel.Kind.PLAN));
        if (view == null || view.epicId() == null) {
            omitted.add(TuiKeyAction.EPIC);
        }
        if (view == null || !view.isEnded()) {
            omitted.add(TuiKeyAction.COMPLETION);
        }
        return TuiKeyRegistry.footer(TuiLevel.Kind.PLAN, locale, 0, omitted);
    }

    private String activityFooter() {
        var selected = stack.selected();
        var omitted = EnumSet.noneOf(TuiKeyAction.class);
        omitted.addAll(withoutRow(TuiLevel.Kind.PLAN_ACTIVITY));
        var activity = currentActivity.get();
        if (selected == null || activity == null || !activity.opens(selected.id(), locale, viewColumns())) {
            omitted.add(TuiKeyAction.OPEN);
        }
        return TuiKeyRegistry.footer(TuiLevel.Kind.PLAN_ACTIVITY, locale, 0, omitted);
    }

    private @Nullable String systemFooter() {
        var view = currentSystem.get();
        return view != null ? view.footer(locale, withoutRow(TuiLevel.Kind.SYSTEM)) : null;
    }

    void loadInitialData(RuntimeClient runtime) {
        if (initialSelection.explorer()) {
            showExplorerRoot(runtime);
            openActionsOf(initialSelection.project());
            fetchUnreadReports(runtime);
            return;
        }
        fetchProjects(runtime);
        fetchOverviewExtras(runtime);
        fetchNeedsOperator(runtime);
        fetchUnreadReports(runtime);
        seedNeedsNotices();

        var cached = cachedProjects.get();
        var projects = cached != null ? cached.projects() : List.<ProjectSummary>of();
        var rootLevel = overviewLevel(projects);
        currentOverviewLevel.set(rootLevel);
        var rootRows = rootLevel.rows(locale, clock, viewColumns(), viewRows(), unfoldedGroups);
        if ("epic".equalsIgnoreCase(initialSelection.by())
                            && (initialSelection.project() == null || initialSelection.project().isBlank())
                            && initialSelection.plan() == null && !initialSelection.ended()) {
            // The overview root has no by-epic grouping: say what the option needs (CR2-049).
            statusMessage = MessageCatalogue.format(locale, "operator.overview.by_epic_needs_project", Map.of());
        }

        if (initialSelection.system()) {
            stack.replaceRoot(ProjectsOverviewLevel.level(locale), rootRows, null);
            openSystem(initialSelection.systemWindow(), initialSelection.systemGroup(),
                                initialSelection.systemProject());
            return;
        }

        var saved = stateStore.read().orElse(OverviewSavedState.empty());

        var initialPlan = initialSelection.plan();
        if (initialPlan != null && !initialPlan.isBlank()) {
            openPlanAsRoot(runtime, initialPlan, rootRows);
            return;
        }

        if (initialSelection.ended()) {
            loadInitialEnded(runtime, rootRows, projects);
            return;
        }

        if (initialSelection.project() != null && !initialSelection.project().isBlank()) {
            stack.replaceRoot(ProjectsOverviewLevel.level(locale), rootRows, null);
            boolean byEpic = "epic".equalsIgnoreCase(initialSelection.by());
            openProject(runtime, initialSelection.project(), byEpic, null);
            return;
        }

        loadInitialSavedOrRoot(runtime, rootRows, projects, saved);
    }

    /**
     * Reads the machine's projects and shows the explorer as the root of the view: the root the
     * view opens with for {@code projects}, and the one {@code Esc} on the {@code plans} root leads
     * to ({@code doc/design/terminal-client/15-overview.adoc#full-screen-levels}). A refused read
     * leaves its refusal on the level, which {@link #fetchExplorer} always sets.
     *
     * @param runtime the runtime client
     */
    private void showExplorerRoot(RuntimeClient runtime) {
        fetchProjects(runtime);
        fetchOverviewExtras(runtime);
        fetchNeedsOperator(runtime);
        fetchExplorer(runtime);
        var level = Objects.requireNonNull(explorerLevel.get());
        var rows = level.rows(locale, clock);
        stack.replaceRoot(ProjectsExplorerLevel.level(locale), rows, ProjectsExplorerLevel.firstSelectableId(rows));
    }

    /**
     * Selects a project's row of the explorer and opens its actions; without a project, or with one
     * the explorer does not list, the root stays as it is.
     *
     * @param projectId the project, or {@code null}
     */
    private void openActionsOf(@Nullable String projectId) {
        var level = Objects.requireNonNull(explorerLevel.get());
        if (projectId == null || level.findProject(projectId) == null) {
            return;
        }
        stack.replaceRoot(ProjectsExplorerLevel.level(locale), level.rows(locale, clock),
                            ProjectsExplorerLevel.allProjectRowId(projectId));
        new OverviewKeyHandler().openProjectMenu();
    }

    void loadInitialEnded(RuntimeClient runtime, List<TuiRow> rootRows, List<ProjectSummary> projects) {
        stack.replaceRoot(ProjectsOverviewLevel.level(locale), rootRows, null);
        String targetProject = initialSelection.project();
        if ((targetProject == null || targetProject.isBlank()) && !projects.isEmpty()) {
            targetProject = projects.getFirst().projectId();
        }
        if (targetProject != null && !targetProject.isBlank()) {
            openEnded(runtime, targetProject);
        } else if (cachedProjects.get() != null) {
            // The operator asked for ended work: the answer is about that, not about what runs (CR2-051).
            // Where the projects could not be read, the root says so.
            var none = EndedWorkLevel.ofNoProject();
            endedLevels.put(none.projectId(), none);
            currentEndedLevel.set(none);
            stack.push(none.level(locale), none.rows(locale, clock, false, ascii), null);
        }
    }

    void loadInitialSavedOrRoot(RuntimeClient runtime, List<TuiRow> rootRows,
                        List<ProjectSummary> projects, OverviewSavedState saved) {
        var savedProjectId = saved.projectId();
        if (savedProjectId != null && projects.stream().anyMatch(p -> p.projectId().equals(savedProjectId))) {
            stack.replaceRoot(ProjectsOverviewLevel.level(locale), rootRows, savedProjectId);
            boolean byEpic = "epic".equalsIgnoreCase(initialSelection.by() != null ? initialSelection.by() : saved.projectView());
            openProject(runtime, savedProjectId, byEpic, saved.selectedId());
        } else {
            var targetId = saved.selectedId() != null
                                ? saved.selectedId()
                                : ProjectsOverviewLevel.firstSelectableId(rootRows);
            stack.replaceRoot(ProjectsOverviewLevel.level(locale), rootRows, targetId);
        }
    }

    /**
     * Seeds the view's own notice rule from the list of what waits it read at start: what that read
     * showed is in the view already and is not counted again as arriving meanwhile, while anything
     * beyond it is. A list the runtime did not serve showed nothing.
     */
    void seedNeedsNotices() {
        var shown = new LinkedHashMap<NeedsOperatorKind, Integer>();
        var page = cachedNeedsOperator.get();
        if (page != null) {
            for (var item : page.items()) {
                shown.merge(item.kind(), 1, Integer::sum);
            }
        }
        needsNotices.seed(shown);
    }

    void fetchNeedsOperator(RuntimeClient runtime) {
        try {
            var response = read(runtime, HttpRequest.get(MachineApiPaths.NEEDS_OPERATOR));
            if (response.status() == 200) {
                var first = parsed(response, NeedsOperatorPage::fromJson);
                var items = new ArrayList<>(first.items());
                var older = readOlderPages(runtime, first, items);
                if (older.refusal() != null) {
                    keepUnreadNeeds(first, items);
                }
                cachedNeedsOperator.set(new NeedsOperatorPage(1, 1, false, !older.whole(), first.total(), items));
                refuseNeeds(older.refusal());
                return;
            }
            keepNeeds(LoadRefusal.of(locale, response, NEEDS_LEVEL));
        } catch (UnreadableAnswerException | IllegalArgumentException _) {
            keepNeeds(LoadRefusal.unreadable(locale, NEEDS_LEVEL));
        } catch (IOException _) {
            keepNeeds(LoadRefusal.unreachable(locale, NEEDS_LEVEL));
        }
    }

    /** The list the view showed stays, and no longer says that it is the whole one. */
    private void keepNeeds(LoadRefusal refusal) {
        cachedNeedsOperator.updateAndGet(shown -> shown == null ? null
                            : new NeedsOperatorPage(1, 1, false, true, shown.total(), shown.items()));
        refuseNeeds(refusal);
    }

    /**
     * How the reading of the later pages of the needs list ended.
     *
     * @param refusal the refusal of a later page the runtime failed to serve, or {@code null}
     * @param whole   whether the last page was read and the list did not change between the first page and it
     */
    private record OlderNeeds(@Nullable LoadRefusal refusal, boolean whole) {
    }

    /**
     * Reads the pages after the first: the heading of the band counts every need, so each of them has to be
     * reached. A later page that is gone ends the reading and leaves what was read.
     *
     * @param runtime the runtime client
     * @param first   the first page
     * @param items   the needs of the first page, to which those of the later pages are added
     * @return how the reading ended
     */
    private OlderNeeds readOlderPages(RuntimeClient runtime, NeedsOperatorPage first,
                        List<NeedsOperatorItem> items) {
        @Nullable NeedsOperatorPage page = first;
        int number = 1;
        while (page != null && page.hasOlder() && number < first.totalPages()) {
            number++;
            try {
                var response = read(runtime, HttpRequest.get(MachineApiPaths.NEEDS_OPERATOR + "?page=" + number));
                if (response.status() >= SERVER_ERROR) {
                    return new OlderNeeds(LoadRefusal.of(locale, response, NEEDS_LEVEL), false);
                }
                page = response.status() == 200 ? parsed(response, NeedsOperatorPage::fromJson) : null;
            } catch (UnreadableAnswerException | IllegalArgumentException _) {
                return new OlderNeeds(LoadRefusal.unreadable(locale, NEEDS_LEVEL), false);
            } catch (IOException _) {
                return new OlderNeeds(LoadRefusal.unreachable(locale, NEEDS_LEVEL), false);
            }
            if (page != null) {
                items.addAll(page.items());
            }
        }
        return new OlderNeeds(null, page != null && !page.hasOlder() && page.total() == first.total());
    }

    /**
     * Keeps the needs the view showed that stand on a page that cannot be read: as many of the last ones
     * as the runtime counts beyond those that were read. A need that was answered leaves the view.
     *
     * @param first the first page as it is now
     * @param items the needs that were read, to which the kept ones are added
     */
    private void keepUnreadNeeds(NeedsOperatorPage first, List<NeedsOperatorItem> items) {
        var shown = cachedNeedsOperator.get();
        if (shown != null) {
            var read = items.stream().map(ProjectsOverviewLevel::rowIdOf).collect(Collectors.toSet());
            var missing = shown.items().stream().filter(item -> !read.contains(ProjectsOverviewLevel.rowIdOf(item)))
                                .toList();
            long unread = Math.clamp((long) first.total() - items.size(), 0, missing.size());
            items.addAll(missing.subList(missing.size() - (int) unread, missing.size()));
        }
    }

    private void refuseNeeds(@Nullable LoadRefusal refusal) {
        refusals.updateAndGet(current -> current.withNeeds(refusal));
    }

    private void refuseProjects(@Nullable LoadRefusal refusal) {
        refusals.updateAndGet(current -> current.withProjects(refusal));
    }

    private void refuseExplorer(@Nullable LoadRefusal refusal) {
        refusals.updateAndGet(current -> current.withExplorer(refusal));
    }

    /**
     * @param projects the projects the overview shows
     * @return the overview's root level with the refusals of its reads as they are now
     */
    private ProjectsOverviewLevel overviewLevel(List<ProjectSummary> projects) {
        var current = refusals.get();
        return new ProjectsOverviewLevel(projects, cachedNeedsOperator.get(), current.projects(), current.needs(),
                            cachedDetails.get(), cachedEndedPages.get(), ascii);
    }

    /**
     * Reads the project details and first ended-work pages the runs-now, waits and ended-today
     * bands show. A refused read leaves the band without that project's rows; one the runtime did
     * not answer keeps the rows it had, because no row is removed for being unreachable.
     *
     * @param runtime the runtime client
     */
    void fetchOverviewExtras(RuntimeClient runtime) {
        var cached = cachedProjects.get();
        if (cached == null) {
            cachedDetails.set(List.of());
            cachedEndedPages.set(List.of());
            return;
        }
        var details = new ArrayList<ProjectDetailResponse>();
        var ended = new ArrayList<EndedWorkPage>();
        for (var project : cached.projects()) {
            var segment = OperatorUrlUtil.encodePathSegment(project.projectId());
            readOrKeep(runtime, PROJECTS_API_PREFIX + segment, ProjectDetailResponse::fromJson, cachedDetails.get(),
                                shown -> shown.projectId().equals(project.projectId())).ifPresent(details::add);
            readOrKeep(runtime, PROJECTS_API_PREFIX + segment + ENDED_FIRST_PAGE, EndedWorkPage::fromJson,
                                cachedEndedPages.get(), shown -> shown.projectId().equals(project.projectId()))
                                .ifPresent(ended::add);
        }
        cachedDetails.set(List.copyOf(details));
        cachedEndedPages.set(List.copyOf(ended));
    }

    private <T> Optional<T> readOrKeep(RuntimeClient runtime, String path, BodyParser<T> parser, List<T> shown,
                        Predicate<T> ofTheProject) {
        try {
            var response = read(runtime, HttpRequest.get(path));
            if (response.status() == 200) {
                return Optional.of(parser.parse(response.bodyText()));
            }
            if (response.status() < SERVER_ERROR) {
                return Optional.empty();
            }
        } catch (IOException _) {
            // What was shown stays; the other projects still fill their rows.
        } catch (IllegalArgumentException _) {
            return Optional.empty();
        }
        return shown.stream().filter(ofTheProject).findFirst();
    }

    /** Parses the body of an answer. */
    @FunctionalInterface
    private interface BodyParser<T> {
        T parse(String body) throws IOException;
    }

    /** An answer that arrived and cannot be read, told from one that never came. */
    private static final class UnreadableAnswerException extends IOException {
        @Serial
        private static final long serialVersionUID = 1L;

        UnreadableAnswerException(Throwable cause) {
            super(cause);
        }
    }

    /**
     * Reads the body of an answer that arrived: what fails here is the answer, never the way to it.
     *
     * @throws UnreadableAnswerException when the body is not what the parser reads
     */
    private static <T> T parsed(HttpResponse response, BodyParser<T> parser) throws UnreadableAnswerException {
        try {
            return parser.parse(response.bodyText());
        } catch (IOException | IllegalArgumentException failure) {
            throw new UnreadableAnswerException(failure);
        }
    }

    void fetchProjects(RuntimeClient runtime) {
        try {
            var response = read(runtime, HttpRequest.get("/api/v1/projects"));
            if (response.status() == 200) {
                cachedProjects.set(parsed(response, ProjectOverviewResponse::fromJson));
                refuseProjects(null);
                return;
            }
            refuseProjects(LoadRefusal.of(locale, response, PROJECTS_LEVEL));
        } catch (UnreadableAnswerException | IllegalArgumentException _) {
            refuseProjects(LoadRefusal.unreadable(locale, PROJECTS_LEVEL));
        } catch (IOException _) {
            refuseProjects(LoadRefusal.unreachable(locale, PROJECTS_LEVEL));
        }
    }

    void fetchExplorer(RuntimeClient runtime) {
        try {
            var response = read(runtime, HttpRequest.get("/api/v1/projects"));
            if (response.status() != 200) {
                keepExplorerRefusal(LoadRefusal.of(locale, response, EXPLORER_LEVEL));
                return;
            }
            var explorer = parsed(response, ProjectExplorer::fromJson);
            refuseExplorer(null);
            // In one step with the sort it keeps: the operator may choose another one meanwhile.
            explorerLevel.updateAndGet(current -> new ProjectsExplorerLevel(explorer,
                                current != null && current.byMostUsed(), null));
        } catch (UnreadableAnswerException | IllegalArgumentException _) {
            keepExplorerRefusal(LoadRefusal.unreadable(locale, EXPLORER_LEVEL));
        } catch (IOException _) {
            keepExplorerRefusal(LoadRefusal.unreachable(locale, EXPLORER_LEVEL));
        }
    }

    /**
     * Records the refusal and keeps it on the level the sort toggle and a favourite reorder rebuild
     * from: the row must not vanish while the read still fails.
     *
     * @param refusal the refusal of the explorer read
     */
    private void keepExplorerRefusal(LoadRefusal refusal) {
        refuseExplorer(refusal);
        explorerLevel.updateAndGet(current -> new ProjectsExplorerLevel(current != null ? current.explorer()
                                                : new ProjectExplorer(List.of(), List.of(), List.of(), List.of()),
                            current != null && current.byMostUsed(), refusal));
    }

    void fetchUnreadReports(RuntimeClient runtime) {
        var page = fetchReportsPage(runtime);
        if (page != null) {
            unreadReports.set(page.unreadCount());
        }
    }

    /**
     * Reads the first page of unread reports.
     *
     * @param runtime the runtime client
     * @return the page, or {@code null} when the runtime did not serve it
     */
    @Nullable
    ReportsPage fetchReportsPage(RuntimeClient runtime) {
        try {
            var response = read(runtime, HttpRequest.get("/api/v1/reports"));
            if (response.status() == 200) {
                var page = ReportsPage.fromJson(response.bodyText());
                unreadReports.set(page.unreadCount());
                return page;
            }
        } catch (IOException | IllegalArgumentException _) {
            // The last page the view holds stays until the runtime answers again.
        }
        return null;
    }

    /**
     * Reads the system snapshot for one choice of window and project.
     *
     * @param runtime   the runtime client
     * @param window    the models' window
     * @param projectId the project, or {@code null} for all projects
     * @return the snapshot, or {@code null} when the runtime did not serve it
     */
    @Nullable
    SystemSnapshot fetchSystemSnapshot(RuntimeClient runtime, SystemWindow window,
                        @Nullable String projectId) {
        try {
            var path = "/api/v1/system?window=" + OperatorUrlUtil.encodePathSegment(window.value())
                                + (projectId != null
                                ? "&project=" + OperatorUrlUtil.encodePathSegment(projectId) : "");
            var response = read(runtime, HttpRequest.get(path));
            if (response.status() == 200) {
                return SystemSnapshot.fromJson(response.bodyText());
            }
        } catch (IOException | IllegalArgumentException _) {
            // The view keeps the snapshot it showed and says it could not reload.
        }
        return null;
    }

    boolean isCurrentProjectSetupNeedingOperator() {
        var detail = currentProjectDetail.get();
        var cached = cachedProjects.get();
        if (detail == null || cached == null) {
            return false;
        }
        var currentProjectId = detail.projectId();
        return cached.projects().stream()
                            .filter(p -> p.projectId().equals(currentProjectId))
                            .findFirst()
                            .map(ProjectSummary::setupNeedsOperator)
                            .orElse(false);
    }

    /**
     * Opens a project's level. A read the runtime refuses opens nothing and puts the refusal on the
     * status line, so the key that asked for the project never ends in silence.
     *
     * @return {@code true} when the runtime served the project and its level was opened
     */
    synchronized boolean openProject(RuntimeClient runtime, @Nullable String projectId, boolean byEpic, @Nullable String selectedId) {
        if (projectId == null || projectId.isBlank()) {
            return false;
        }
        try {
            var path = PROJECTS_API_PREFIX + OperatorUrlUtil.encodePathSegment(projectId);
            var response = runtime.send(HttpRequest.get(path));
            if (response.status() == 200) {
                var detail = parsed(response, ProjectDetailResponse::fromJson);
                currentProjectDetail.set(detail);
                projectDetails.put(detail.projectId(), detail);
                currentByEpic.set(byEpic);
                var levelModel = new ProjectWorkLevel(detail, byEpic, isCurrentProjectSetupNeedingOperator());
                var rows = levelModel.rows(locale, clock, false);
                stack.push(levelModel.level(locale), rows, selectedId);
                return true;
            }
        } catch (IOException _) {
            // said below, as a refused answer is
        }
        statusMessage = cannotOpen(projectId);
        return false;
    }

    void openEnded(RuntimeClient runtime, @Nullable String projectId) {
        if (projectId == null || projectId.isBlank()) {
            return;
        }
        try {
            var path = PROJECTS_API_PREFIX + OperatorUrlUtil.encodePathSegment(projectId) + ENDED_FIRST_PAGE;
            var response = runtime.send(HttpRequest.get(path));
            if (response.status() == 200) {
                var endedResponse = EndedWorkPage.fromJson(response.bodyText());
                var endedLevel = new EndedWorkLevel(endedResponse);
                currentEndedLevel.set(endedLevel);
                endedLevels.put(endedLevel.projectId(), endedLevel);
                stack.push(endedLevel.level(locale), endedLevel.rows(locale, clock, false, ascii), null);
            }
        } catch (IOException _) {
            // Fall back
        }
    }

    /**
     * Opens an epic's view as a level of the full-screen view.
     *
     * @param runtime the runtime client
     * @param epicId  the epic
     * @return {@code true} when the runtime served the epic
     */
    boolean openEpicView(String epicId) {
        try {
            var resource = new WorkActionsClient(context).epic(epicId);
            var view = new EpicViewLevel(clock, resource);
            currentEpicView.set(view);
            epicViews.put(view.epicId(), view);
            stack.push(view.level(locale), view.rows(locale), view.initialRowId());
            return true;
        } catch (IOException _) {
            return false;
        }
    }

    /**
     * Opens an ended epic whose resource the runtime no longer serves, from its ended work row.
     *
     * @param projectId the project whose ended work lists the row
     * @param item      the ended work row
     */
    void openEndedEpicView(String projectId, EndedWorkItem item) {
        String end = item.terminalReason();
        if (end == null) {
            end = STATUS_COMPLETED;
        }
        var note = new EpicViewLevel.EndedNote(
                            end,
                            item.reason(),
                            OverviewFormatting.formatEndedTime(locale, item.endedAt(), clock));
        var endedWork = endedLevels.get(projectId);
        var view = EpicViewLevel.ended(clock, item.id(), projectId, item.title(), note, item.mark(),
                            endedWork == null ? null : endedWork.mark());
        currentEpicView.set(view);
        epicViews.put(view.epicId(), view);
        stack.push(view.level(locale), view.rows(locale), view.initialRowId());
    }

    /**
     * Opens the plan the operator asked for by name as the root of the view. A plan the runtime
     * refuses leaves the overview as the root with the refusal on the status line, as a refused
     * project does, instead of a view without any level.
     *
     * @param runtime  the runtime client
     * @param planId   the plan the operator named
     * @param rootRows the rows of the overview, the root when the plan is refused
     */
    void openPlanAsRoot(RuntimeClient runtime, String planId, List<TuiRow> rootRows) {
        var refusal = readPlan(runtime, planId, null);
        if (refusal != null) {
            stack.replaceRoot(ProjectsOverviewLevel.level(locale), rootRows, null);
            statusMessage = cannotOpen(planId);
            return;
        }
        var view = Objects.requireNonNull(currentPlanView.get(), "currentPlanView");
        // The plan is the whole view when the operator asked for it by name; there is no caller
        // to return to, so Esc leaves the view.
        var level = TuiLevel.of(TuiLevel.Kind.PLAN, planId, view.breadcrumb(locale, null));
        stack.replaceRoot(level, view.rows(locale), view.initialRowId());
    }

    synchronized boolean openPlan(RuntimeClient runtime, String planId, @Nullable EndedInfo ended) {
        return fetchPlan(runtime, planId, ended);
    }

    boolean fetchPlan(RuntimeClient runtime, String planId, @Nullable EndedInfo ended) {
        return readPlan(runtime, planId, ended) == null;
    }

    /**
     * Opens a plan's view as a level of the full-screen view.
     *
     * @return {@code null} when the runtime served the plan's process and its level was opened, else
     *         the refusal, for the caller that has no other way to open the row to name
     */
    @Nullable
    LoadRefusal readPlan(RuntimeClient runtime, String planId, @Nullable EndedInfo ended) {
        try {
            var path = PLANS_API_PREFIX + OperatorUrlUtil.encodePathSegment(planId) + PROCESS_PATH;
            var response = runtime.send(HttpRequest.get(path));
            if (response.status() != 200) {
                return LoadRefusal.of(locale, response, PLAN_LEVEL);
            }
            var tree = parsed(response, ProcessTree::fromJson);
            var view = new PlanViewLevel(tree, ended, planFacts(runtime::send, runtime, tree), clock, ascii);
            currentPlanView.set(view);
            planViews.put(planId, view);
            var level = TuiLevel.of(TuiLevel.Kind.PLAN, planId,
                                view.breadcrumb(locale, null));
            stack.push(level, view.rows(locale), view.initialRowId());
            return null;
        } catch (UnreadableAnswerException | IllegalArgumentException _) {
            return LoadRefusal.unreadable(locale, PLAN_LEVEL);
        } catch (IOException _) {
            return LoadRefusal.unreachable(locale, PLAN_LEVEL);
        }
    }

    /** What is known of a plan beside its process; what needs the operator was read with the overview. */
    private PlanFacts planFacts(PlanFactsReader.Runtime asking, RuntimeClient runtime, ProcessTree tree) {
        return PlanFactsReader.read(asking, planId -> {
            try {
                return actionsClient().hold(runtime, PLAN_LEVEL, planId);
            } catch (IOException failure) {
                countUnanswered(failure);
                throw failure;
            }
        }, tree, cachedNeedsOperator.get(), locale, clock.instant());
    }

    void saveState() {
        try {
            var existing = stateStore.read().orElse(OverviewSavedState.empty());
            var lvl = stack.level();
            if (lvl == null) {
                return;
            }
            var kind = lvl.kind();
            if (kind == TuiLevel.Kind.PROJECTS) {
                // The explorer is a root of its own; it does not move the overview's start point.
                return;
            }
            if (kind == TuiLevel.Kind.PLAN_ACTIVITY || kind == TuiLevel.Kind.PLAN_COMPLETION
                                || kind == TuiLevel.Kind.PLAN_CHANGES || kind == TuiLevel.Kind.REPORTS
                                || kind == TuiLevel.Kind.BAND) {
                // A sub-level of a plan, or the reports, does not describe a place of the
                // overview; keep the snapshot the operator had before opening it.
                return;
            }
            if (kind == TuiLevel.Kind.SYSTEM) {
                stateStore.write(withSystemChoice(existing, existing.projectId(), existing.projectView(),
                                    existing.selectedId()));
                return;
            }
            var sel = stack.selected();
            var selectedId = sel != null ? sel.id() : null;
            var place = savedPlace(kind, lvl.id(), selectedId);

            var updated = withSystemChoice(existing, place.projectId(), place.view(), place.selectedId());
            stateStore.write(updated);
        } catch (IOException _) {
            // best effort persistence
        }
    }

    /**
     * Resolves the place the level and the selection describe, as the saved state names it.
     *
     * @param kind       the kind of the level the overview ended on
     * @param levelId    the level's id
     * @param selectedId the selected row's id, or {@code null}
     * @return the place the saved state names
     */
    private SavedPlace savedPlace(TuiLevel.Kind kind, @Nullable String levelId, @Nullable String selectedId) {
        if (kind == TuiLevel.Kind.PROJECT_BY_PLAN || kind == TuiLevel.Kind.PROJECT_BY_EPIC) {
            return new SavedPlace(levelId, kind == TuiLevel.Kind.PROJECT_BY_EPIC ? "epic" : "plan", selectedId);
        }
        if (kind == TuiLevel.Kind.PLAN) {
            var view = currentPlanView.get();
            if (view != null) {
                return new SavedPlace(view.projectId(), view.epicId() != null ? "epic" : "plan", view.planId());
            }
        } else if (kind == TuiLevel.Kind.EPIC) {
            var view = currentEpicView.get();
            if (view != null) {
                return new SavedPlace(view.projectId(), "epic", view.epicId());
            }
        }
        return new SavedPlace(null, null, selectedId);
    }

    /**
     * The place the overview ended in, as the saved state names it.
     *
     * @param projectId  the project, or {@code null}
     * @param view       the overview's view, or {@code null}
     * @param selectedId the row the overview ended on, or {@code null}
     */
    private record SavedPlace(@Nullable String projectId, @Nullable String view,
    @Nullable String selectedId) {
    }

    /**
     * The saved state with the operator's system choice carried over, whether or not the view
     * ended on a system level: {@code w}, {@code b} and {@code p} must survive leaving the view
     * from any level ({@code doc/design/terminal-client/15-overview.adoc#overview-persistence}).
     *
     * @param existing  the state as it was
     * @param projectId the project the overview ended in, or {@code null}
     * @param view      the overview's view, or {@code null}
     * @param selected  the overview's selection, or {@code null}
     * @return the state to write
     */
    private OverviewSavedState withSystemChoice(OverviewSavedState existing, @Nullable String projectId,
                        @Nullable String view, @Nullable String selected) {
        var system = currentSystem.get();
        return new OverviewSavedState(
                            projectId,
                            view,
                            selected,
                            system != null ? system.window().value() : existing.systemWindow(),
                            system != null ? system.groupBy() : existing.systemGroupBy(),
                            system != null ? system.projectId() : existing.systemProjectId());
    }

    /**
     * @param kind the notice kind resolved from the event name, or {@code null}
     * @return the buffer category the notice counts as
     */
    static ConsoleNoticeBuffer.Category categoryOf(@Nullable String kind) {
        return switch (kind != null ? kind : "") {
            case "question", "decision", "waiver", "answered_elsewhere" -> ConsoleNoticeBuffer.Category.DECISION;
            case "report" -> ConsoleNoticeBuffer.Category.REPORT;
            default -> ConsoleNoticeBuffer.Category.NEED;
        };
    }

    TuiScreenDriver.KeyHandler keyHandler() {
        return new OverviewKeyHandler();
    }

    TuiViewStack stack() {
        return stack;
    }

    void stop() {
        running.set(false);
        syncActivityStream();
    }

    synchronized TuiScreen buildScreen() {
        var lvl = stack.level();
        var kind = lvl != null ? lvl.kind() : TuiLevel.Kind.OVERVIEW;
        var selected = stack.selected();
        var selectedId = selected != null ? selected.id() : null;
        var breadcrumb = levelBreadcrumb(lvl, selectedId);
        var footer = levelFooter(lvl);
        var overviewModel = currentOverviewLevel.get();
        if (kind == TuiLevel.Kind.OVERVIEW) {
            if (overviewModel != null) {
                stack.refresh(overviewModel.rows(locale, clock, viewColumns(), viewRows(),
                                    unfoldedGroups, stack.filter()));
            }
        } else if (kind == TuiLevel.Kind.BAND && overviewModel != null && lvl.id() != null) {
            stack.refresh(overviewModel.bandRows(lvl.id(), locale, clock));
        } else if (kind == TuiLevel.Kind.PLAN_ACTIVITY) {
            refreshActivityRows();
        } else if (kind == TuiLevel.Kind.PLAN_CHANGES && currentChanges.get() != null) {
            stack.refresh(currentChanges.get().rows(locale, viewColumns()));
        }
        var countsModel = overviewModel;
        if (countsModel == null) {
            var cached = cachedProjects.get();
            countsModel = overviewLevel(cached != null ? cached.projects() : List.of());
        }
        var counts = overviewHeaderCounts(countsModel);
        var rows = stack.visibleRows();
        TuiMenu menu = currentMenu();
        return new TuiScreen(
                            breadcrumb,
                            kind,
                            rows,
                            stack.selectedIndex(),
                            stack.filter(),
                            stack.helpVisible(),
                            connected.get() && !recovery.lost(),
                            unreadReports.get(),
                            footer,
                            menu,
                            kind == TuiLevel.Kind.SYSTEM ? systemBanner : null,
                            counts[0],
                            counts[1],
                            counts[2],
                            statusMessage,
                            false,
                            levelHead(kind));
    }

    /** The lines that stand above the rows of a level: a plan's head above its route, a change's figures. */
    private @Nullable TuiHead levelHead(TuiLevel.Kind kind) {
        var plan = currentPlanView.get();
        if (kind == TuiLevel.Kind.PLAN && plan != null) {
            return plan.head(locale, viewColumns());
        }
        var changes = currentChanges.get();
        var line = kind == TuiLevel.Kind.PLAN_CHANGES && changes != null ? changes.headLine(locale) : null;
        return line == null ? null : new TuiHead(List.of(new TuiHead.Line(line)));
    }

    private void refreshActivityRows() {
        var activityModel = currentActivity.get();
        if (activityModel != null) {
            stack.refresh(activityModel.rows(locale, viewColumns()));
        }
    }

    private @Nullable TuiMenu currentMenu() {
        if (projectMenu != null) {
            return projectMenu;
        }
        if (runtimeMenu != null) {
            return runtimeMenu;
        }
        if (actionsMenu != null) {
            return actionsMenu.screenMenu();
        }
        return null;
    }

    static int[] overviewHeaderCounts(@Nullable ProjectsOverviewLevel overview) {
        if (overview == null) {
            return new int[]{0, 0, 0};
        }
        int needs = overview.needsOperator() != null ? overview.needsOperator().total() : 0;
        return new int[]{needs, overview.runsCount(), overview.waitsCount()};
    }

    /** The dialogue surface a suspended view hands its action to. */
    @FunctionalInterface
    private interface DialogueTask {
        int run() throws IOException;
    }

    /** What runs one verb the view hands off, by its words. */
    @FunctionalInterface
    public interface VerbRunner {
        /**
         * @param args the verb and its arguments
         * @return the verb's exit code
         * @throws IOException when the verb was refused, with the refusal as its message
         */
        int run(String... args) throws IOException;
    }

    private WorkActionsClient actionsClient() {
        return new WorkActionsClient(context);
    }

    /**
     * The writer a dialogue prints on: the console's own writer when it has one, else the process'
     * standard output. This is the CLI writing its own output, which {@code AGENTS.md} permits; the
     * suppression is the operator's selection (PLAN-186).
     *
     * @return the dialogue's output writer
     */
    @SuppressWarnings("java:S106")
    private PrintWriter dialogueOut() {
        // The console hands its own writer in, and the view already wrapped it; only the fallback
        // is wrapped here. Wrapping the console's writer again would stack two writers over one
        // delegate.
        return consoleOut != null ? consoleOut
                            : AsciiOutput.of(new PrintWriter(System.out, true),
                            context.clientEnvironment().buildEnvironment(), context::printedColumns);
    }

    /**
     * Sets where the dialogues the view hands off write, as {@code run} does with the console's
     * writer.
     *
     * @param out the writer of the dialogues
     */
    void dialogueOutput(PrintWriter out) {
        this.consoleOut = Objects.requireNonNull(out, "out");
    }

    private int viewColumns() {
        if ("dumb".equalsIgnoreCase(terminal.getType())) {
            return 120;
        }
        var columns = terminal.getColumns();
        return columns > 0 ? columns : 120;
    }

    private int viewRows() {
        if ("dumb".equalsIgnoreCase(terminal.getType())) {
            return 40;
        }
        var rows = terminal.getRows();
        return rows > 0 ? rows : 40;
    }

    /**
     * @return whether the view is being left, also by an interrupt at the key a dialogue waits for
     */
    private boolean isLeaving() {
        var driver = activeDriver;
        return interrupted.get() || (driver != null && driver.isStopping());
    }

    private void runDialogue(DialogueTask task) {
        runDialogue(task, true);
    }

    /**
     * Runs a command of the operator CLI. What it prints goes where the dialogues write; a refusal it
     * prints is also the refusal of the act, which the view shows in its status row
     * (15-overview.adoc#full-screen-dialogue).
     *
     * @param args the verb and its arguments
     * @return the exit code
     * @throws OperatorRefusedException when the command was refused
     */
    private int runCommand(String... args) throws IOException {
        var out = dialogueOut();
        var errors = new StringWriter();
        // The copy is taken before the lines are broken at the terminal's width, which the writer beneath does.
        var unwrapped = AsciiOutput.of(new PrintWriter(new ErrorCopy(out, errors), true),
                            context.clientEnvironment().buildEnvironment(), () -> 0);
        var code = PmOperator.execute(context, out, unwrapped, args);
        var refusal = OutputSafety.stripControlSequences(errors.toString()).lines().map(String::strip)
                            .filter(line -> !line.isEmpty()).findFirst();
        if (PmOperator.isRefusal(code) && refusal.isPresent()) {
            throw new OperatorRefusedException(OperatorStyle.withoutRefusedMark(refusal.get()));
        }
        return code;
    }

    /** Writes the errors of a command where its output goes, in their order, and keeps a copy. */
    private static final class ErrorCopy extends Writer {
        private final PrintWriter out;
        private final StringWriter copy;

        private ErrorCopy(PrintWriter out, StringWriter copy) {
            this.out = out;
            this.copy = copy;
        }

        @Override
        public void write(char[] text, int offset, int length) {
            out.write(text, offset, length);
            copy.write(text, offset, length);
        }

        @Override
        public void flush() {
            out.flush();
        }

        @Override
        public void close() {
            out.flush();
        }
    }

    /**
     * @param task   the dialogue
     * @param prints whether it prints something to read, which then stays until a key is pressed; a
     *               question alone does not, because its answer is carried out at once
     */
    private void runDialogue(DialogueTask task, boolean prints) {
        BooleanSupplier guarded = () -> {
            try {
                if (task.run() == StartPrompt.EXIT_INTERRUPTED) {
                    interrupted.set(true);
                    var runningDriver = activeDriver;
                    if (runningDriver != null) {
                        runningDriver.stop();
                    }
                }
                return prints;
            } catch (IOException refused) {
                statusMessage = OutputSafety.stripControlSequences(OperatorRefusedException.screenText(refused, locale));
                return false;
            }
        };
        var driver = activeDriver;
        if (driver != null) {
            driver.suspendFor(guarded);
        } else {
            guarded.getAsBoolean();
        }
        handedOff.set(handedOff.get() || prints);
    }

    /**
     * @return whether a dialogue of the view was interrupted with {@code Ctrl+C}, which ends the
     *         program with the interrupt status instead of returning to the view
     */
    public boolean interrupted() {
        return interrupted.get();
    }

    void openActions() {
        var lvl = stack.level();
        if (lvl == null) {
            return;
        }
        var selected = stack.selected();
        var selectedId = selected != null ? selected.id() : null;
        var kind = lvl.kind();
        if (kind == TuiLevel.Kind.SYSTEM) {
            openRuntimeActions();
            return;
        }
        if (selectedId == null && !TuiKeyRegistry.worksWithoutRow(kind, TuiKeyAction.ACTIONS)) {
            return;
        }
        try {
            openActionsFor(kind, selectedId == null ? "" : selectedId);
        } catch (IOException refused) {
            statusMessage = OutputSafety.stripControlSequences(OperatorRefusedException.screenText(refused, locale));
        }
    }

    /**
     * Opens the actions menu the level's own kind offers for the selected row.
     *
     * @param kind       the kind of the level shown
     * @param selectedId the selected row's id
     */
    private void openActionsFor(TuiLevel.Kind kind, String selectedId) throws IOException {
        switch (kind) {
            case ENDED -> openEndedRowActions(selectedId);
            case PLAN -> openPlanLevelActions(selectedId);
            case PLAN_ACTIVITY -> openActivityRowActions(selectedId);
            case PLAN_CHANGES -> openChangesRowActions(selectedId);
            case PLAN_COMPLETION -> openCompletionRowActions(selectedId);
            case EPIC -> openEpicRowActions(selectedId);
            case PROJECT_BY_PLAN, PROJECT_BY_EPIC -> openProjectRowActions(selectedId);
            case OVERVIEW, BAND -> openOverviewRowActions(selectedId);
            default -> {
                // A level without actions of its own keeps the menu closed.
            }
        }
    }

    /**
     * Opens the actions of a plan or epic row of the overview root's bands ({@code CR2-081}); a row
     * of another kind says that {@code a} needs such a row.
     *
     * @param selectedId the selected row's id
     */
    private void openOverviewRowActions(String selectedId) throws IOException {
        var overview = currentOverviewLevel.get();
        if (overview == null) {
            return;
        }
        for (var detail : overview.details()) {
            if (detail.plans().stream().anyMatch(candidate -> candidate.planId().equals(selectedId))) {
                openPlanActions(selectedId, selectedId);
                return;
            }
            for (var epic : detail.epics()) {
                if (epic.epicId().equals(selectedId)) {
                    openEpicActions(selectedId, selectedId);
                    return;
                }
                if (epic.plans().stream().anyMatch(candidate -> candidate.planId().equals(selectedId))) {
                    openPlanActions(selectedId, selectedId);
                    return;
                }
            }
        }
        var ended = cachedEndedPages.get().stream().flatMap(page -> page.items().stream())
                            .filter(item -> (ProjectsOverviewLevel.ENDED_PREFIX + item.id()).equals(selectedId)).findFirst();
        if (ended.isPresent()) {
            offerEndedActions(ended.get(), selectedId);
            return;
        }
        statusMessage = MessageCatalogue.format(locale, "operator.overview.actions_only_rows", Map.of());
    }

    /**
     * @param id the plan or item that could not be opened
     * @return the one short refusal sentence of the status row ({@code CR2-083})
     */
    private String cannotOpen(String id) {
        return MessageCatalogue.format(locale, "operator.overview.cannot_open",
                            Map.of("id", OutputSafety.stripControlSequences(id)));
    }

    private void openEndedRowActions(String selectedId) {
        var ended = currentEndedLevel.get();
        var item = ended != null ? ended.items().stream()
                            .filter(candidate -> candidate.id().equals(selectedId)).findFirst()
                            .orElse(null) : null;
        if (item != null) {
            offerEndedActions(item, selectedId);
        }
    }

    private void offerEndedActions(EndedWorkItem item, String rowId) {
        menuKind = "epic".equalsIgnoreCase(item.kind()) ? "epic" : "plan";
        menuDecision = null;
        actionsMenu = ActionMenus.ended(locale, item.id(), item.title(), rowId);
    }

    private void openPlanLevelActions(String selectedId) throws IOException {
        var view = currentPlanView.get();
        if (view != null) {
            openActionsOfPlan(view.planId(), selectedId);
        }
    }

    /** An ended plan offers the acts of an ended one on every level of its view (CR2-109). */
    private void openActionsOfPlan(String planId, String selectedId) throws IOException {
        // The plan below this level, not the one opened last: that can be another one by now.
        var view = planViews.get(planId);
        if (view != null && view.isEnded()) {
            menuKind = "plan";
            menuDecision = null;
            actionsMenu = ActionMenus.ended(locale, planId, view.planTitle(), selectedId);
            return;
        }
        openPlanActions(planId, selectedId);
    }

    private void openActivityRowActions(String selectedId) throws IOException {
        var activity = currentActivity.get();
        if (activity != null) {
            openActionsOfPlan(activity.planId(), selectedId);
        }
    }

    private void openChangesRowActions(String selectedId) throws IOException {
        var changes = currentChanges.get();
        if (changes != null) {
            openActionsOfPlan(changes.planId(), selectedId);
        }
    }

    private void openCompletionRowActions(String selectedId) {
        var completion = currentCompletion.get();
        if (completion == null) {
            return;
        }
        menuKind = "plan";
        menuDecision = null;
        var plan = planViews.get(completion.planId());
        actionsMenu = ActionMenus.ended(locale, completion.planId(), plan != null ? plan.planTitle() : completion.planId(),
                            selectedId);
    }

    private void openEpicRowActions(String selectedId) throws IOException {
        var view = currentEpicView.get();
        if (view == null) {
            return;
        }
        if (view.isEnded()) {
            menuKind = "epic";
            menuHold = null;
            menuDecision = null;
            menuEpic = null;
            actionsMenu = ActionMenus.ended(locale, view.epicId(), view.displayName(), selectedId);
            return;
        }
        var planId = view.planIdOf(selectedId);
        if (planId != null && !view.isStagedPlanRow(selectedId)) {
            openPlanActions(planId, selectedId);
            return;
        }
        openEpicActions(view.epicId(), selectedId);
    }

    private void openProjectRowActions(String selectedId) throws IOException {
        var detail = currentProjectDetail.get();
        if (detail == null) {
            return;
        }
        if (selectedId.startsWith("landing:")) {
            openLandingActions(selectedId.substring("landing:".length()), selectedId);
            return;
        }
        boolean epic = detail.epics().stream().anyMatch(candidate -> candidate.epicId().equals(selectedId));
        if (epic) {
            openEpicActions(selectedId, selectedId);
            return;
        }
        boolean plan = ProjectWorkLevel.plansOf(detail).stream().anyMatch(candidate -> candidate.planId().equals(selectedId));
        if (plan) {
            openPlanActions(selectedId, selectedId);
        }
    }

    private void openPlanActions(String planId, @Nullable String rowId) throws IOException {
        var client = actionsClient();
        var actions = client.actions("plan", planId);
        HoldRecord hold = null;
        try {
            hold = client.hold(PLAN_LEVEL, planId);
        } catch (IOException _) {
            // A plan without a readable hold list still offers its actions.
        }
        String openDecision = null;
        var decisionUnreadable = false;
        if (ActionMenus.waitsForDecision(actions.state())) {
            try {
                openDecision = client.openDecision(planId);
            } catch (IOException _) {
                // The plan's other actions still stand; the notice below names what is missing.
                decisionUnreadable = true;
            }
        }
        menuKind = "plan";
        menuHold = hold;
        menuEpic = null;
        menuDecision = openDecision;
        actionsMenu = ActionMenus.plan(locale, actions, hold, openDecision, rowId);
        if (actionsMenu == null) {
            statusMessage = MessageCatalogue.format(locale, "operator.actions.none", Map.of("name", planId));
        } else if (decisionUnreadable) {
            statusMessage = MessageCatalogue.format(locale, "operator.actions.decision_unreadable",
                                Map.of("plan", planId));
        }
    }

    private void openEpicActions(String epicId, @Nullable String rowId) throws IOException {
        var client = actionsClient();
        var actions = client.actions("epic", epicId);
        EpicResource resource = null;
        try {
            resource = client.epic(epicId);
        } catch (IOException _) {
            // The actions still offer what the state allows; the head facts default.
        }
        HoldRecord hold = null;
        if (actions.holdKind() != null) {
            try {
                hold = client.hold("epic", epicId);
            } catch (IOException _) {
                // An epic without a readable hold list still offers its actions, and no act of its own guess.
            }
        }
        menuKind = "epic";
        menuHold = hold;
        menuDecision = null;
        menuEpic = resource;
        var next = resource != null ? OperatorActions.nextLaunchable(resource) : null;
        // What the asked epic's own staged plans wait for, read from the resource just fetched:
        // never the epic view shown last, which may be another epic's or none at all when the menu
        // is opened on an epic's row of its project.
        var reasons = resource != null ? new EpicViewLevel(clock, resource).waitReasons(locale)
                            : List.<String>of();
        actionsMenu = ActionMenus.epic(locale, actions, hold,
                            new ActionMenus.EpicLabels(next, reasons,
                                                resource != null && resource.autoStart(),
                                                resource != null ? resource.overlapMaxFiles() : 0,
                                                resource != null ? resource.findings().newCount() : 0,
                                                resource != null ? resource.watches().open() : 0),
                            rowId);
        if (actionsMenu == null) {
            statusMessage = MessageCatalogue.format(locale, "operator.actions.none", Map.of("name", epicId));
        }
    }

    private void openLandingActions(String unit, String rowId) {
        var detail = currentProjectDetail.get();
        if (detail == null) {
            return;
        }
        var landing = detail.alongsideLandings().stream()
                            .filter(candidate -> unit.equals(candidate.unit()))
                            .findFirst().orElse(null);
        menuKind = "landing";
        menuLandingUnit = unit;
        menuHold = null;
        menuDecision = null;
        menuEpic = null;
        actionsMenu = ActionMenus.landing(locale, unit,
                            landing != null ? landing.kind() : null, rowId);
    }

    /**
     * @return the project of the level shown, the one a follow-up of ended work starts in, or
     *         {@code null} when the level belongs to no project the view holds
     */
    @Nullable
    String currentProjectId() {
        var lvl = stack.level();
        var id = lvl != null ? lvl.id() : null;
        if (id == null) {
            // No level, or a root: neither belongs to a project the view holds.
            return null;
        }
        // The model the view registered under the level's own id, never one a level above it
        // opened in between. A completion report opened from the reports has no plan view below it,
        // or one of another plan: its own report names its project.
        return switch (lvl.kind()) {
            case EPIC -> Optional.ofNullable(epicViews.get(id)).map(EpicViewLevel::projectId).orElse(null);
            case PLAN -> Optional.ofNullable(planViews.get(id)).map(PlanViewLevel::projectId).orElse(null);
            case PLAN_COMPLETION -> Optional.ofNullable(completions.get(id))
                                .map(completion -> completion.report().from().projectId()).orElse(null);
            case PROJECT_BY_PLAN, PROJECT_BY_EPIC -> Optional.ofNullable(projectDetails.get(id))
                                .map(ProjectDetailResponse::projectId).orElse(null);
            case ENDED -> Optional.ofNullable(endedLevels.get(id)).map(EndedWorkLevel::projectId)
                                .filter(project -> !project.isEmpty()).orElse(null);
            default -> null;
        };
    }

    /**
     * @return the item of what waits in the selected row, or {@code null} when the row is no such
     *         item. The row carries the item's own identity, so an item that arrived above it does
     *         not change what this answers.
     */
    @Nullable
    NeedsOperatorItem selectedNeedsItem() {
        var overview = currentOverviewLevel.get();
        var selected = stack.selected();
        return overview != null && selected != null ? overview.needsItemOf(selected.id()) : null;
    }

    /**
     * Replaces what runs a verb the view hands off, so a test observes the exact words without a
     * runtime behind every verb.
     *
     * @param runner the runner of a verb's words
     */
    public void verbRunner(VerbRunner runner) {
        this.verbRunner = Objects.requireNonNull(runner, "runner");
    }

    void runVerb(String... args) {
        runDialogue(() -> {
            var code = verbRunner.run(args);
            // A start the view hands off is one of the view's other dialogues: its interrupt
            // leaves back to the view as q does (04-console.adoc#console-dialogue-handoff).
            var start = args.length > 1 && (("plan".equals(args[0]) || "epic".equals(args[0]))
                                && "add".equals(args[1]));
            return start && code == StartPrompt.EXIT_INTERRUPTED ? 0 : code;
        });
    }

    /**
     * Runs what waits in a row of the needs list: the command the row prints, a decision by its address
     * across scopes ({@link OverviewFormatting#needsItemCommand(NeedsOperatorItem)}), so {@code !} never
     * opens something other than what the row names.
     *
     * @param item the item of the selected row
     */
    public void openNeedsItemAct(NeedsOperatorItem item) {
        var depth = stack.depth();
        var command = OverviewFormatting.needsItemCommand(item);
        var origin = decisionOrigin(item, command);
        if (origin == null) {
            runVerb(command.toArray(String[]::new));
        } else {
            // The decision is a line dialogue on the scrollback: it runs below the line that names
            // where it was opened from (14-transcripts-decisions.adoc#t-decision-overview).
            runDialogue(() -> {
                var out = dialogueOut();
                out.println(origin);
                out.flush();
                return verbRunner.run(command.toArray(String[]::new));
            });
        }
        while (stack.depth() > depth) {
            stack.back();
        }
        // The answered row is gone when the overview is drawn again, also where no event says so.
        refreshAfterDialogue();
    }

    private void refreshAfterDialogue() {
        handedOff.set(false);
        refreshOrRecover(this::refreshActiveLevels);
    }

    /**
     * @return the line naming where a decision or a waiver request was opened from, or {@code null}
     *         for a need that opens no answer dialogue
     */
    private @Nullable String decisionOrigin(NeedsOperatorItem item, List<String> command) {
        if (OverviewGroup.of(item.kind()) != OverviewGroup.DECIDE || command.size() != 2
                            || !VERB_ANSWER.equals(command.getFirst())) {
            return null;
        }
        var path = String.join(" " + Glyphs.CHEVRON + " ",
                            MessageCatalogue.format(locale, "operator.overview.band.needs", Map.of()),
                            MessageCatalogue.format(locale, OverviewGroup.DECIDE.labelKey(), Map.of()),
                            OutputSafety.stripControlSequences(OverviewFormatting.printedId(item)));
        return MessageCatalogue.format(locale, "operator.decision.opened_from", Map.of("path", path));
    }

    private Thread startEventListener() {
        var thread = new Thread(() -> {
            while (running.get()) {
                connectAndStreamEvents();
            }
        }, "pm-overview-sse");
        thread.setDaemon(true);
        thread.start();
        return thread;
    }

    /**
     * Has the open view drawn again. The threads that read for the view call it, and a read can end
     * after the operator left: then nothing is drawn, because the terminal belongs to what runs next,
     * or is closed.
     */
    private void redrawSoon() {
        if (!running.get()) {
            return;
        }
        try {
            terminal.raise(Terminal.Signal.WINCH);
        } catch (IllegalStateException _) {
            // The view was left and its terminal closed since the check: there is nothing to draw on.
        }
    }

    private void connectAndStreamEvents() {
        try {
            var runtime = context.runtime(false);
            try (var exchange = runtime.open(HttpRequest.get("/api/v1/events"))) {
                if (exchange.status() != 200 || !exchange.isEventStream()) {
                    throw new IOException("the event stream was refused with " + exchange.status());
                }
                if (streamLost.getAndSet(false)) {
                    // Asked for before the view counts as connected: it never says so with old rows.
                    recovery.request();
                }
                connected.set(true);
                recovery.wake();
                redrawSoon();
                var sseReader = exchange.events();
                var event = sseReader.next();
                while (running.get() && event != null) {
                    handleLiveEvent(event.event(), event.data());
                    event = sseReader.next();
                }
            }
            handleSseDisconnect();
        } catch (IOException _) {
            handleSseDisconnect();
        }
    }

    /**
     * Reads what the view shows again, because what happened while the stream was closed sent no event
     * here: the open level and the counts of the header now, a level below when it is shown again
     * ({@code 15-overview.adoc#full-screen-connection}). It reads while the stream is closed too: the
     * runtime can refuse the stream and still answer.
     *
     * @return whether the runtime answered every read
     */
    private boolean readAgainAfterLoss() {
        var unanswered = unansweredReads.get();
        TuiLevel top;
        int depth;
        synchronized (this) {
            depth = stack.depth();
            if (recovery.lost()) {
                staleBelow.set(depth);
            }
            top = stack.level();
        }
        refreshActiveLevels();
        boolean sameLevel;
        synchronized (this) {
            sameLevel = isSameLevel(top, stack.level());
            if (!sameLevel) {
                // Another level was opened during the reads: the one below it is read when it is shown.
                staleBelow.set(Math.max(staleBelow.get(), depth + 1));
            }
        }
        if (!sameLevel || !isOverview(top)) {
            readHeaderAgain();
        }
        redrawSoon();
        return unansweredReads.get() == unanswered;
    }

    /**
     * @return the client of what the view reads again by itself: it never starts a runtime the operator
     *         stopped, and gives up a read the runtime leaves unanswered, so that the next one is made
     */
    private RuntimeClient readingRuntime() throws IOException {
        return context.runtime(false).answeringWithin(answerLimit);
    }

    /**
     * Sets how long a repeated reading waits for its answer.
     *
     * @param limit the limit
     */
    void answerLimit(Duration limit) {
        this.answerLimit = Objects.requireNonNull(limit, "limit");
    }

    /** Reads what the header counts, on a level whose own reading does not. */
    private void readHeaderAgain() {
        try {
            var runtime = readingRuntime();
            fetchProjects(runtime);
            fetchNeedsOperator(runtime);
            fetchOverviewExtras(runtime);
            fetchUnreadReports(runtime);
        } catch (IOException _) {
            unansweredReads.incrementAndGet();
            return;
        }
        var cached = cachedProjects.get();
        if (cached != null && currentOverviewLevel.get() != null) {
            currentOverviewLevel.set(overviewLevel(cached.projects()));
        }
    }

    private static boolean isOverview(@Nullable TuiLevel level) {
        return level != null && (level.kind() == TuiLevel.Kind.OVERVIEW || level.kind() == TuiLevel.Kind.BAND);
    }

    private static boolean isSameLevel(@Nullable TuiLevel one, @Nullable TuiLevel other) {
        return one != null && other != null && one.kind() == other.kind() && Objects.equals(one.id(), other.id());
    }

    /**
     * Reads what is shown again after an event or an act of the operator, and leaves it to the
     * recovery where the runtime did not answer.
     *
     * @param refresh the reading
     */
    private void refreshOrRecover(Runnable refresh) {
        var shown = shownLevel();
        if (keepOrRecover(refresh) && !isSameLevel(shown, shownLevel())) {
            // The answer was for a level that is no longer the one shown, and was dropped.
            recovery.readAgain();
        }
    }

    /**
     * Reads what the operator opens, and leaves it to the recovery where the runtime did not answer.
     *
     * @param reading the reading
     * @return whether the runtime answered every read
     */
    private boolean keepOrRecover(Runnable reading) {
        var unanswered = unansweredReads.get();
        recovery.keep(reading);
        if (unansweredReads.get() == unanswered) {
            return true;
        }
        recovery.request();
        return false;
    }

    private synchronized @Nullable TuiLevel shownLevel() {
        return stack.level();
    }

    void handleSseDisconnect() {
        connected.set(false);
        streamLost.set(true);
        redrawSoon();
        if (running.get()) {
            try {
                Thread.sleep(1000L);
            } catch (InterruptedException _) {
                Thread.currentThread().interrupt();
                running.set(false);
            }
        }
    }

    void handleLiveEvent(@Nullable String eventName, @Nullable String data) {
        var eventMap = parseEvent(data);
        if (eventMap == null) {
            return;
        }
        var kind = ConsoleNotice.noticeKindOf(eventName, eventMap);
        holdNotice(eventName, kind, eventMap);

        var name = ConsoleNotice.nameOf(eventName, eventMap);
        if (isReportEvent(name)) {
            refreshOrRecover(this::refreshReports);
            return;
        }
        if ("runtime.draining".equals(name)) {
            recovery.keep(() -> applyDrainingBanner(eventMap));
            return;
        }
        if ("system.metrics".equals(name)) {
            refreshOrRecover(this::refreshSystem);
            return;
        }

        if (isStructuralChange(name)) {
            refreshOrRecover(this::refreshActiveLevels);
        }
    }

    /**
     * @param data the event's data member
     * @return the parsed event frame, or {@code null} when it is absent or no JSON object
     */
    private static @Nullable Map<String, Object> parseEvent(@Nullable String data) {
        if (data == null || data.isBlank()) {
            return null;
        }
        try {
            return JsonTree.asObject(JsonTree.parse(data));
        } catch (IOException _) {
            return null;
        }
    }

    /**
     * Offers the event's notice to the buffer while a full-screen view is open.
     *
     * @param eventName the SSE event name, or {@code null}
     * @param kind      the notice kind the event resolves to, or {@code null}
     * @param eventMap  the parsed event frame
     */
    private void holdNotice(@Nullable String eventName, @Nullable EventKind kind, Map<String, Object> eventMap) {
        if (context.isConsoleActive()) {
            return;
        }
        var notice = ConsoleNotice.fromEventMap(locale, eventName, eventMap);
        if (notice != null) {
            var category = categoryOf(kind != null ? kind.notice() : null);
            noticeBuffer.hold(category, 1);
            return;
        }
        for (var added : needsNotices.noticesOf(locale, eventName, eventMap)) {
            noticeBuffer.hold(categoryOf(added.kind()), 1);
        }
    }

    static boolean isReportEvent(String name) {
        return "report.sent".equals(name) || "report.read".equals(name) || "report.unread".equals(name);
    }

    /**
     * The progress line below the system view's header while the runtime drains
     * ({@code doc/design/terminal-client/25-system.adoc#full-screen}). The event says who asked the
     * drain; how much is left and which items they are is read from the runtime's status, since the
     * catalogue gives {@code runtime.draining} no member for it.
     *
     * @param eventMap the {@code runtime.draining} event
     */
    void applyDrainingBanner(Map<String, Object> eventMap) {
        drainAskedBy = JsonTree.string(eventMap, "asked_by");
        var status = fetchStatus();
        // The event alone says that the runtime drains: where the status cannot be read, the line names
        // no figure, so none of an earlier read stands for this drain.
        systemBanner = status != null ? lifecycleBanner(status) : withAsker(SystemView.drainingLine(locale));
        redrawSoon();
    }

    /**
     * The lifecycle line of the system view as the status states it: a drain names what is left where
     * the status names it, and who asked it where an event said so; every other state is the plain
     * line of {@link SystemView#lifecycleLine}.
     *
     * @param status the runtime's status
     * @return the line, or {@code null} while the runtime runs
     */
    private @Nullable String lifecycleBanner(RuntimeStatus status) {
        if (status.state() != RuntimeLifecycleState.DRAINING) {
            drainAskedBy = null;
            return SystemView.lifecycleLine(locale, status);
        }
        var line = SystemView.lifecycleLine(locale, status);
        if (!status.drainRemainingItems().isEmpty()) {
            var what = String.join(", ", status.drainRemainingItems().stream()
                                .map(OutputSafety::stripControlSequences).toList());
            line = MessageCatalogue.format(locale, "system.stopping.line",
                                Map.of("count", Math.max(0, status.drainRemainingCount()), "what", what));
        }
        return line != null ? withAsker(line) : null;
    }

    /** The line of a drain with who asked it behind it, where an event said so and it has a word. */
    private String withAsker(String line) {
        var askedKey = "system.stopping.asked." + drainAskedBy;
        return drainAskedBy != null && MessageCatalogue.hasKey(locale, askedKey)
                            ? line + Glyphs.SEP + MessageCatalogue.format(locale, askedKey, Map.of())
                            : line;
    }

    public static boolean isStructuralChange(String name) {
        return name.startsWith("project.") || name.startsWith("phase.") || name.startsWith("scope.")
                            || name.startsWith("hold.") || name.startsWith("condition.") || name.startsWith("task.")
                            || STRUCTURAL_EVENTS.contains(name);
    }

    /**
     * @param planId the plan
     * @return the changes level this view holds for the plan, or {@code null} when it holds none
     */
    @Nullable
    ChangesLevel changesLevel(String planId) {
        return changesLevels.get(planId);
    }

    /**
     * Reads one part of what the view shows, and counts it where the runtime left it unanswered. A
     * refusal is an answer: what the view asked for is gone, and asking again does not bring it back.
     *
     * @param runtime the runtime client
     * @param request the read
     * @return the answer
     * @throws IOException when the runtime cannot be reached
     */
    private HttpResponse read(RuntimeClient runtime, HttpRequest request) throws IOException {
        try {
            var response = runtime.send(request);
            if (response.status() >= SERVER_ERROR) {
                unansweredReads.incrementAndGet();
            }
            return response;
        } catch (IOException failure) {
            unansweredReads.incrementAndGet();
            throw failure;
        }
    }

    /**
     * Counts a read another class made for the view, unless the runtime refused it.
     *
     * @param failure why the read brought nothing
     */
    private void countUnanswered(IOException failure) {
        if (!(failure instanceof OperatorRefusedException refused) || refused.status() >= SERVER_ERROR) {
            unansweredReads.incrementAndGet();
        }
    }

    void refreshActiveLevels() {
        if (isLeaving()) {
            // The program is leaving: a read of an unresponsive runtime
            // must not delay it.
            return;
        }
        TuiLevel.Kind targetKind;
        String targetProjectId;
        synchronized (this) {
            var lvl = stack.level();
            targetKind = lvl != null ? lvl.kind() : null;
            targetProjectId = lvl != null ? lvl.id() : null;
        }
        if (targetKind == null) {
            return;
        }
        if (targetKind == TuiLevel.Kind.PROJECTS) {
            refreshExplorer();
            return;
        }
        if (targetKind == TuiLevel.Kind.REPORTS) {
            refreshReports();
            return;
        }
        if (targetKind == TuiLevel.Kind.SYSTEM) {
            refreshSystem();
            return;
        }

        try {
            var runtime = readingRuntime();
            if (targetKind == TuiLevel.Kind.PLAN) {
                refreshPlan(runtime);
                return;
            }
            if (targetKind == TuiLevel.Kind.PLAN_ACTIVITY) {
                refreshActivity(runtime);
                return;
            }
            if (targetKind == TuiLevel.Kind.PLAN_CHANGES) {
                refreshChanges(runtime);
                return;
            }
            if (targetKind == TuiLevel.Kind.EPIC) {
                refreshEpic();
                return;
            }
            fetchProjects(runtime);
            fetchUnreadReports(runtime);

            ProjectDetailResponse fetchedDetail = fetchTargetDetail(runtime, targetKind, targetProjectId);
            EndedWorkPage fetchedEnded = fetchTargetEnded(runtime, targetKind, targetProjectId);

            applyRefreshedData(targetKind, targetProjectId, fetchedDetail, fetchedEnded);
            redrawSoon();
        } catch (IOException _) {
            // best-effort refresh
        }
    }

    @Nullable
    ProjectDetailResponse fetchTargetDetail(RuntimeClient runtime, TuiLevel.Kind kind, @Nullable String projectId) throws IOException {
        if ((kind == TuiLevel.Kind.PROJECT_BY_PLAN || kind == TuiLevel.Kind.PROJECT_BY_EPIC) && projectId != null) {
            var response = read(runtime, HttpRequest.get(PROJECTS_API_PREFIX + OperatorUrlUtil.encodePathSegment(projectId)));
            if (response.status() == 200) {
                return ProjectDetailResponse.fromJson(response.bodyText());
            }
        }
        return null;
    }

    @Nullable
    EndedWorkPage fetchTargetEnded(RuntimeClient runtime, TuiLevel.Kind kind, @Nullable String projectId) throws IOException {
        if (kind == TuiLevel.Kind.ENDED && projectId != null && !projectId.isEmpty()) {
            var response = read(runtime, HttpRequest.get(PROJECTS_API_PREFIX + OperatorUrlUtil.encodePathSegment(projectId) + ENDED_FIRST_PAGE));
            if (response.status() == 200) {
                return EndedWorkPage.fromJson(response.bodyText());
            }
        }
        return null;
    }

    void applyRefreshedData(TuiLevel.Kind targetKind, @Nullable String targetProjectId,
                        @Nullable ProjectDetailResponse fetchedDetail,
                        @Nullable EndedWorkPage fetchedEnded) {
        var currentLvl = stack.level();
        if (currentLvl == null || currentLvl.kind() != targetKind
                            || !Objects.equals(currentLvl.id(), targetProjectId)) {
            return;
        }
        if (targetKind == TuiLevel.Kind.OVERVIEW || targetKind == TuiLevel.Kind.BAND) {
            applyRefreshedOverview(targetKind, targetProjectId);
        } else if (targetKind == TuiLevel.Kind.PROJECT_BY_PLAN || targetKind == TuiLevel.Kind.PROJECT_BY_EPIC) {
            applyRefreshedProject(targetKind, targetProjectId, fetchedDetail);
        } else if (targetKind == TuiLevel.Kind.ENDED && fetchedEnded != null) {
            applyRefreshedEnded(targetProjectId, fetchedEnded);
        }
    }

    private void applyRefreshedOverview(TuiLevel.Kind targetKind, @Nullable String targetProjectId) {
        try {
            var runtime = readingRuntime();
            fetchNeedsOperator(runtime);
            fetchOverviewExtras(runtime);
        } catch (IOException _) {
            // best effort
        }
        var cached = cachedProjects.get();
        var projects = cached != null ? cached.projects() : List.<ProjectSummary>of();
        var levelModel = overviewLevel(projects);
        synchronized (this) {
            var top = stack.level();
            if (top == null || top.kind() != targetKind || !Objects.equals(top.id(), targetProjectId)) {
                return;
            }
            currentOverviewLevel.set(levelModel);
            if (targetKind == TuiLevel.Kind.OVERVIEW) {
                stack.refresh(levelModel.rows(locale, clock, viewColumns(), viewRows(), unfoldedGroups,
                                    stack.filter()));
            } else if (top.id() != null) {
                stack.refresh(levelModel.bandRows(top.id(), locale, clock));
            }
        }
    }

    private void applyRefreshedProject(TuiLevel.Kind targetKind, @Nullable String targetProjectId,
                        @Nullable ProjectDetailResponse fetchedDetail) {
        if (fetchedDetail == null) {
            return;
        }
        synchronized (this) {
            var top = stack.level();
            if (top == null || top.kind() != targetKind || !Objects.equals(top.id(), targetProjectId)) {
                return;
            }
            currentProjectDetail.set(fetchedDetail);
            projectDetails.put(fetchedDetail.projectId(), fetchedDetail);
            var levelModel = new ProjectWorkLevel(fetchedDetail, currentByEpic.get(),
                                isCurrentProjectSetupNeedingOperator());
            stack.refresh(levelModel.rows(locale, clock, stack.helpVisible()));
        }
    }

    private void applyRefreshedEnded(@Nullable String targetProjectId, EndedWorkPage fetchedEnded) {
        synchronized (this) {
            var top = stack.level();
            if (top == null || top.kind() != TuiLevel.Kind.ENDED
                                || !Objects.equals(top.id(), targetProjectId)) {
                return;
            }
            var ended = currentEndedLevel.get();
            if (ended != null) {
                ended.refreshFirstPage(fetchedEnded);
                stack.refresh(ended.rows(locale, clock, stack.helpVisible(), ascii));
            }
        }
    }

    private void refreshExplorer() {
        try {
            var runtime = readingRuntime();
            fetchProjects(runtime);
            fetchOverviewExtras(runtime);
            fetchNeedsOperator(runtime);
            fetchExplorer(runtime);
            fetchUnreadReports(runtime);
        } catch (IOException _) {
            // The last report of the projects stays until the runtime is reachable again.
        }
        var cached = cachedProjects.get();
        if (cached != null && currentOverviewLevel.get() != null) {
            // The header counts from this level as soon as a piece of work was opened (CR2-168).
            currentOverviewLevel.set(overviewLevel(cached.projects()));
        }
        var level = explorerLevel.get();
        if (level != null) {
            level = new ProjectsExplorerLevel(level.explorer(), level.byMostUsed(), refusals.get().explorer());
        }
        if (level != null) {
            var refreshed = level;
            synchronized (this) {
                // A level the operator opened meanwhile keeps its own rows.
                var top = stack.level();
                if (top != null && top.kind() == TuiLevel.Kind.PROJECTS) {
                    var selected = stack.selected();
                    stack.refresh(refreshed.rows(locale, clock));
                    if (selected != null) {
                        stack.select(selected.id());
                    }
                }
            }
        }
        redrawSoon();
    }

    private void refreshPlan(RuntimeClient runtime) {
        final PlanViewLevel view;
        final String planId;
        synchronized (this) {
            // Taken together: a key between the two would have one plan's answer put into another's view.
            view = currentPlanView.get();
            var level = stack.level();
            planId = level != null && level.kind() == TuiLevel.Kind.PLAN ? level.id() : null;
        }
        if (view == null || planId == null) {
            return;
        }
        try {
            var response = read(runtime, HttpRequest.get(PLANS_API_PREFIX
                                + OperatorUrlUtil.encodePathSegment(planId) + PROCESS_PATH));
            if (response.status() != 200) {
                return;
            }
            var fresh = ProcessTree.fromJson(response.bodyText());
            fetchNeedsOperator(runtime);
            var facts = planFacts(request -> read(runtime, request), runtime, fresh);
            synchronized (this) {
                view.update(fresh, facts);
                // A level the operator opened meanwhile keeps its own rows: only the plan's frame is
                // published to (plan-view.adoc § Live).
                var top = stack.level();
                if (top != null && top.kind() == TuiLevel.Kind.PLAN && planId.equals(top.id())
                                    && currentPlanView.get() == view) {
                    stack.refresh(view.rows(locale));
                }
            }
            redrawSoon();
        } catch (IOException | IllegalArgumentException _) {
            // best-effort refresh
        }
    }

    private void refreshEpic() {
        var view = currentEpicView.get();
        if (view == null || view.isEnded()) {
            return;
        }
        try {
            var resource = new WorkActionsClient(context).epic(readingRuntime(), view.epicId());
            synchronized (this) {
                view.update(resource);
                // A level the operator opened meanwhile keeps its own rows.
                var top = stack.level();
                if (top != null && top.kind() == TuiLevel.Kind.EPIC && view.epicId().equals(top.id())
                                    && currentEpicView.get() == view) {
                    stack.refresh(view.rows(locale));
                }
            }
            redrawSoon();
        } catch (IOException failure) {
            countUnanswered(failure);
        }
    }

    /**
     * @param view an activity level
     * @return the path of the activity of its task
     */
    private static String activityPath(WorkerActivityLevel view) {
        return PLANS_API_PREFIX + OperatorUrlUtil.encodePathSegment(view.planId())
                            + "/tasks/" + OperatorUrlUtil.encodePathSegment(view.taskId()) + "/activity";
    }

    /**
     * Reads the activity of the shown level again and replaces its rows.
     *
     * @param runtime the runtime
     * @return {@code true} when the activity was read, also where its level was left meanwhile
     */
    private boolean refreshActivity(RuntimeClient runtime) {
        var view = currentActivity.get();
        if (view == null) {
            return false;
        }
        try {
            var response = read(runtime, HttpRequest.get(activityPath(view)));
            if (response.status() != 200) {
                return false;
            }
            var planView = planViews.get(view.planId());
            if (planView != null) {
                refreshPlanBelow(runtime, planView, view.planId());
            }
            var fresh = ActivityPages.readFurther(TaskActivity.fromJson(response.bodyText()), activityPath(view),
                                request -> read(runtime, request));
            var taskState = planView != null ? planView.taskStatusOf(view.taskId()) : null;
            synchronized (this) {
                if (!isCurrentActivity(view)) {
                    return true;
                }
                view.update(fresh, taskState);
                showActivityRows(view);
            }
            redrawSoon();
            return true;
        } catch (IOException | IllegalArgumentException _) {
            // best-effort refresh
            return false;
        }
    }

    /** The live stream of an activity level, with the level it belongs to. */
    private record ShownActivityStream(WorkerActivityLevel view, WorkerActivityStream stream) {
    }

    /**
     * Opens the live stream of the activity level that is shown and closes the one of a level that
     * is not: the stream is open only while its level is the one on screen
     * ({@code 16-plan-view.adoc#activity}). Called after every key, and when the view ends. A stream
     * that ended because the runtime serves none stays held while its level is shown, so that a key
     * on the level asks for no stream again.
     */
    private void syncActivityStream() {
        synchronized (activityStreamLock) {
            WorkerActivityLevel shown;
            synchronized (this) {
                var view = currentActivity.get();
                shown = running.get() && view != null && isCurrentActivity(view) ? view : null;
            }
            var held = activityStream.get();
            if (held != null && held.view() != shown) {
                activityStream.set(null);
                held.stream().close();
                held = null;
            }
            if (held == null && shown != null) {
                activityStream.set(new ShownActivityStream(shown, openActivityStream(shown)));
            }
        }
    }

    private WorkerActivityStream openActivityStream(WorkerActivityLevel view) {
        var path = ActivityPages.streamPath(activityPath(view), view.activity());
        var stream = new WorkerActivityStream(() -> context.runtime(false).open(HttpRequest.get(path)),
                            new WorkerActivityStream.Listener() {
                                @Override
                                public void entry(ActivityEntry entry) {
                                    takeActivityEntry(view, entry);
                                }

                                @Override
                                public void lost() {
                                    readActivityAgain();
                                }
                            });
        stream.start();
        return stream;
    }

    /**
     * Takes an entry of the live stream: it is added below the last one, and one whose position
     * shows that entries were lost has the activity read again first.
     *
     * @param view  the level the stream belongs to
     * @param entry the entry
     */
    private void takeActivityEntry(WorkerActivityLevel view, ActivityEntry entry) {
        WorkerActivityLevel.Arrival arrival;
        synchronized (this) {
            if (!running.get() || !isCurrentActivity(view)) {
                return;
            }
            arrival = view.offer(entry);
            if (arrival == WorkerActivityLevel.Arrival.ADDED) {
                showActivityRows(view);
            }
        }
        if (arrival == WorkerActivityLevel.Arrival.GAP) {
            // A read that failed leaves the entry out: the list keeps its highest position, so the
            // next entry shows the jump again and the read is tried again.
            if (!readActivityAgain()) {
                return;
            }
            synchronized (this) {
                if (isCurrentActivity(view) && view.append(entry)) {
                    showActivityRows(view);
                }
            }
        }
        if (arrival != WorkerActivityLevel.Arrival.KNOWN) {
            redrawSoon();
        }
    }

    /** @return {@code true} when the activity of the shown level was read */
    private boolean readActivityAgain() {
        if (!running.get()) {
            return false;
        }
        try {
            return refreshActivity(readingRuntime());
        } catch (IOException _) {
            // A runtime that cannot be read now leaves the rows the level had.
            return false;
        }
    }

    /**
     * Draws the level's rows again. The selection stays on the entry the operator chose, and goes to
     * the nearest one left when that entry is gone; only while it stands on the last row does it
     * follow the newest entry. Called under the monitor.
     *
     * @param view the activity level
     */
    private void showActivityRows(WorkerActivityLevel view) {
        var before = stack.rows();
        var selected = stack.selected();
        boolean atTail = selected != null && !before.isEmpty() && before.getLast().id().equals(selected.id());
        var visibleBefore = stack.visibleRows();
        var rows = view.rows(locale, viewColumns());
        stack.refresh(rows);
        if (atTail && !rows.isEmpty()) {
            stack.select(rows.getLast().id());
        } else if (selected != null) {
            stack.select(WorkerActivityLevel.nearestEntryLeft(visibleBefore, selected.id(), stack.visibleRows()));
        }
    }

    private void refreshPlanBelow(RuntimeClient runtime, PlanViewLevel planView, String planId) {
        try {
            var planResponse = read(runtime, HttpRequest.get(PLANS_API_PREFIX
                                + OperatorUrlUtil.encodePathSegment(planId) + PROCESS_PATH));
            if (planResponse.status() != 200) {
                return;
            }
            var freshPlan = ProcessTree.fromJson(planResponse.bodyText());
            fetchNeedsOperator(runtime);
            var facts = planFacts(request -> read(runtime, request), runtime, freshPlan);
            synchronized (this) {
                planView.update(freshPlan, facts);
            }
        } catch (IOException | IllegalArgumentException _) {
            // Keep the activity and the last known task state when the process read fails.
        }
    }

    private boolean isCurrentActivity(WorkerActivityLevel view) {
        var top = stack.level();
        return top != null && top.kind() == TuiLevel.Kind.PLAN_ACTIVITY
                            && Objects.equals(top.id(), view.planId() + "/" + view.taskId())
                            && currentActivity.get() == view;
    }

    /**
     * Reads the plan's changes again after a capture ({@code plan-view.adoc} § Live): the list keeps
     * the selected file by its path, the head's figures come from the plan, and an open file is read
     * again when its row changed — or when an earlier read did not land.
     *
     * @param runtime the runtime client
     */
    private void refreshChanges(RuntimeClient runtime) {
        var changes = currentChanges.get();
        if (changes == null) {
            return;
        }
        try {
            // The plan can end while its changes are open, and its actions then follow (CR2-109).
            var planView = planViews.get(changes.planId());
            if (planView != null) {
                refreshPlanBelow(runtime, planView, changes.planId());
            }
            var list = read(runtime, HttpRequest.get(PlanChangesRoutes.plan(changes.planId()).list()));
            if (list.status() != 200) {
                return;
            }
            var fresh = PlanChangesAnswer.fromJson(list.bodyText());
            var figures = PlanChangeSizes.probe(request -> read(runtime, request), changes.planId());
            final boolean needsRead;
            final @Nullable String openPath;
            synchronized (this) {
                needsRead = changes.update(fresh, figures);
                openPath = changes.openFilePath();
            }
            if (needsRead && openPath != null) {
                readOpenFile(runtime, changes, fresh, openPath);
            }
            synchronized (this) {
                var top = stack.level();
                if (top != null && top.kind() == TuiLevel.Kind.PLAN_CHANGES
                                    && changes.planId().equals(top.id()) && currentChanges.get() == changes) {
                    var selectedBefore = stack.selected() != null ? stack.selected().id() : null;
                    var rows = changes.rows(locale, viewColumns());
                    stack.refresh(rows);
                    var selectionVanished = selectedBefore != null
                                        && rows.stream().noneMatch(row -> row.id().equals(selectedBefore));
                    if (selectionVanished && openPath != null) {
                        stack.select(ChangesLevel.FILE_PREFIX + openPath);
                    }
                }
            }
            redrawSoon();
        } catch (IOException | IllegalArgumentException _) {
            // best-effort refresh
        }
    }

    /**
     * Reads the open file again after a capture whose row changed. A read that fails leaves the hunks
     * pending and never stops the list's own refresh.
     *
     * @param runtime  the runtime client
     * @param changes  the plan's changes
     * @param fresh    the list the refresh applied
     * @param openPath the path that was open when the row changed
     */
    private void readOpenFile(RuntimeClient runtime, ChangesLevel changes, PlanChangesAnswer fresh,
                        String openPath) {
        try {
            var file = read(runtime, HttpRequest.get(PlanChangesRoutes.plan(changes.planId()).file(openPath)));
            if (file.status() != 200) {
                return;
            }
            var content = PlanChangeFile.fromJson(file.bodyText());
            synchronized (this) {
                // The capture and the operator's own choice must both still be the ones asked about.
                if (changes.answer() == fresh && openPath.equals(changes.openFilePath())) {
                    changes.showFile(content, fresh);
                }
            }
        } catch (IOException | IllegalArgumentException _) {
            // The hunks wait for the next capture; the list below is refreshed either way.
        }
    }

    private void openRuntimeActions() {
        var level = currentSystem.get();
        if (level == null) {
            return;
        }
        var entries = new ArrayList<TuiMenuEntry>();
        entries.add(TuiMenuEntry.enabled("s", ACTION_STOP,
                            MessageCatalogue.format(locale, "system.action.stop", Map.of())));
        entries.add(TuiMenuEntry.enabled("r", ACTION_RESTART,
                            MessageCatalogue.format(locale, "system.action.restart", Map.of())));
        if (level.upgradeSupported()) {
            entries.add(TuiMenuEntry.enabled("u", ACTION_UPGRADE,
                                MessageCatalogue.format(locale, "system.action.upgrade", Map.of())));
        }
        if (level.versionUnknown()) {
            entries.add(TuiMenuEntry.enabled("c", ACTION_CHECK,
                                MessageCatalogue.format(locale, "operator.system.action.check", Map.of())));
        }
        runtimeMenu = TuiMenu.opening(SystemLevel.ROW_RUNTIME, entries);
    }

    /**
     * The {@code R} key and the console's {@code reports}: reads the first page of unread reports
     * and opens the reports level above the current one
     * ({@code doc/design/terminal-client/24-reports.adoc#full-screen}).
     * It holds the monitor like every opening: a redraw between the level and its rows would give the
     * new level the rows of the one below.
     */
    synchronized void openReports() {
        if (viewColumns() < TuiLayout.needed(TuiLayout.View.REPORTS)) {
            statusMessage = TuiScreenDriver.unavailableLine(locale, TuiLayout.View.REPORTS,
                                FullScreenAvailability.refused(FullScreenAvailability.Reason.TOO_NARROW),
                                viewColumns());
            return;
        }
        ReportsPage page = null;
        try {
            page = fetchReportsPage(context.runtime(true));
        } catch (IOException _) {
            // The level opens with what it has; the status line says the read failed.
        }
        var level = page != null
                            ? new ReportsLevel(page.items(), page.unreadCount())
                            : new ReportsLevel(List.of(), unreadReports.get());
        currentReports.set(level);
        var rows = level.rows(locale, clock);
        stack.push(TuiLevel.of(TuiLevel.Kind.REPORTS, "reports", level.breadcrumb(locale)), rows,
                            firstReportRowId(rows));
        if (page == null) {
            statusMessage = reportsUnread();
        }
        skipReportHeadings(1);
    }

    private String reportsUnread() {
        return MessageCatalogue.format(locale, "report.list.load_failed", Map.of());
    }

    /**
     * The {@code S} key and the console's {@code system}: reads the snapshot and opens the system
     * level above the current one ({@code doc/design/terminal-client/25-system.adoc#full-screen}).
     *
     * @param initialWindow the window the caller asked for, or {@code null} for the saved one
     * @param initialGroup  the grouping the caller asked for, or {@code null} for the saved one
     */
    synchronized void openSystem(@Nullable String initialWindow, @Nullable String initialGroup,
                        @Nullable String initialProject) {
        var saved = stateStore.read().orElse(OverviewSavedState.empty());
        var window = initialWindow != null ? SystemWindow.fromValue(initialWindow)
                            : SystemWindow.fromValue(saved.systemWindow());
        var groupBy = initialGroup != null ? initialGroup : saved.systemGroupBy();
        var projectId = initialProject != null ? initialProject : saved.systemProjectId();
        SystemSnapshot snapshot = null;
        try {
            snapshot = fetchSystemSnapshot(context.runtime(true), window, projectId);
        } catch (IOException _) {
            // The level opens with the failure line; r reads it again.
        }
        var level = snapshot != null
                            ? SystemLevel.root(snapshot, window, groupBy, projectId)
                            : SystemLevel.unavailable(window, groupBy, projectId);
        currentSystem.set(level);
        // The status states the lifecycle on entry; a progress event refines it while it lasts.
        // A status that cannot be read leaves the line as it is.
        var status = fetchStatus();
        if (status != null) {
            systemBanner = lifecycleBanner(status);
        }
        stack.push(TuiLevel.of(TuiLevel.Kind.SYSTEM, SystemLevel.LEVEL_ID, level.breadcrumb(locale)),
                            level.rows(locale), SystemLevel.ROW_RUNTIME);
    }

    /**
     * Reads the runtime's status for the lifecycle line the system view states first, the way the
     * printed view does ({@code doc/design/shared/system.adoc#state-line}). A status the client
     * cannot read leaves the line as it was; it never empties the view.
     *
     * @return the status, or {@code null} when it could not be read
     */
    @Nullable
    RuntimeStatus fetchStatus() {
        try {
            var response = read(readingRuntime(), HttpRequest.get("/api/v1/status"));
            if (response.status() == 200) {
                return RuntimeStatus.fromJson(response.bodyText());
            }
        } catch (IOException | IllegalArgumentException _) {
            // The view states no lifecycle it did not receive.
        }
        return null;
    }

    /**
     * Reads the reports again and shows them without moving the selection off its report.
     */
    void refreshReports() {
        ReportsPage page;
        try {
            page = fetchReportsPage(readingRuntime());
        } catch (IOException _) {
            return;
        }
        if (page == null) {
            return;
        }
        var level = new ReportsLevel(page.items(), page.unreadCount());
        currentReports.set(level);
        synchronized (this) {
            if (reportsUnread().equals(statusMessage)) {
                statusMessage = null;
            }
            var lvl = stack.level();
            if (lvl != null && lvl.kind() == TuiLevel.Kind.REPORTS) {
                var selected = stack.selected();
                stack.refresh(level.rows(locale, clock));
                if (selected != null && level.reportOf(selected.id()) != null) {
                    stack.select(selected.id());
                }
                skipReportHeadings(1);
            }
        }
        redrawSoon();
    }

    /**
     * Reads the system snapshot again with the operator's window and project.
     */
    void refreshSystem() {
        if (isLeaving()) {
            // The program is leaving: a read of an unresponsive runtime
            // must not delay it.
            return;
        }
        var level = currentSystem.get();
        if (level == null) {
            return;
        }
        SystemSnapshot snapshot;
        try {
            snapshot = fetchSystemSnapshot(readingRuntime(), level.window(), level.projectId());
        } catch (IOException _) {
            snapshot = null;
        }
        // The status states the lifecycle line. It is read beside the snapshot, so a failed snapshot
        // still corrects the line, and a status that cannot be read leaves it as it is.
        var status = fetchStatus();
        if (status != null) {
            systemBanner = lifecycleBanner(status);
        }
        if (snapshot == null) {
            return;
        }
        var fresh = level.withSnapshot(snapshot);
        if (!currentSystem.compareAndSet(level, fresh)) {
            // The operator changed the window, grouping, or project during the read; their choice
            // and its own read win.
            return;
        }
        synchronized (this) {
            var lvl = stack.level();
            if (lvl == null || lvl.kind() != TuiLevel.Kind.SYSTEM || currentSystem.get() != fresh) {
                return;
            }
            var section = SystemLevel.sectionOf(lvl.id());
            var selected = stack.selected();
            stack.refresh(fresh.rows(locale, section));
            if (selected != null) {
                stack.select(selected.id());
            }
        }
        redrawSoon();
    }

    /**
     * @param reportId the report
     * @return {@code true} when the runtime accepted the read or the report was read already
     */
    boolean markReportRead(String reportId) {
        try {
            context.gate().verifyAct();
            var path = "/api/v1/reports/" + OperatorUrlUtil.encodePathSegment(reportId) + "/read";
            var response = context.runtime(true).send(HttpRequest.json("POST", path, "{}"));
            return response.status() >= 200 && response.status() < 300 || response.status() == 404;
        } catch (OperatorRefusedException e) {
            statusMessage = OperatorRefusedException.screenText(e, locale);
            return false;
        } catch (IOException _) {
            return false;
        }
    }

    /**
     * @param reportIds the reports the level shows
     * @return {@code true} when the runtime accepted the read
     */
    boolean markReportsRead(List<String> reportIds) {
        try {
            context.gate().verifyAct();
            var request = new ReadReportsRequest(reportIds);
            var response = context.runtime(true).send(
                                HttpRequest.json("POST", "/api/v1/reports/read", request.toJson()));
            return response.status() >= 200 && response.status() < 300;
        } catch (OperatorRefusedException e) {
            statusMessage = OperatorRefusedException.screenText(e, locale);
            return false;
        } catch (IOException _) {
            return false;
        }
    }

    private static @Nullable String firstReportRowId(List<TuiRow> rows) {
        for (var row : rows) {
            if (ReportsLevel.reportIdOf(row.id()) != null) {
                return row.id();
            }
        }
        return null;
    }

    /**
     * Moves the selection off a group heading, as the explorer does for its own headings.
     *
     * @param delta the direction of the movement: {@code 1} down, {@code -1} up
     */
    private void skipReportHeadings(int delta) {
        var lvl = stack.level();
        if (lvl == null || lvl.kind() != TuiLevel.Kind.REPORTS) {
            return;
        }
        skipHeadings(delta, ReportsLevel::isHeading);
    }

    /**
     * Moves the selection in the direction given until it rests on a row that is no heading; at the
     * edge of the list it turns once, and a list of headings alone keeps the selection at its edge.
     * The movement is clamped at both edges, so the walk ends after at most twice the rows.
     *
     * @param delta     the direction of the movement: {@code 1} down, {@code -1} up
     * @param isHeading whether a row id is a heading
     */
    private void skipHeadings(int delta, Predicate<String> isHeading) {
        int direction = delta;
        boolean reversed = false;
        while (stack.selected() != null && isHeading.test(stack.selected().id())) {
            int before = stack.selectedIndex();
            stack.move(direction);
            if (stack.selectedIndex() == before) {
                if (reversed) {
                    return;
                }
                direction = -direction;
                reversed = true;
            }
        }
    }

    private final class OverviewKeyHandler implements TuiScreenDriver.KeyHandler {

        private OverviewKeyHandler() {
        }

        /**
         * Says that an act failed, unless the operator gate or the runtime refused it: the refusal
         * already stands on the status line and names why, which the general failure would hide.
         *
         * @param key the catalogue key of the failure
         */
        private void failedUnlessRefused(String key) {
            if (statusMessage == null) {
                statusMessage = MessageCatalogue.format(locale, key, Map.of());
            }
        }

        @Override
        public boolean handle(TuiKeyAction action) {
            if (action == TuiKeyAction.OPEN && changesFileSelected()) {
                // The changes level's file read is a blocking request: it runs outside the monitor so
                // that a capture can land between the read and the apply (16-plan-view.adoc#live).
                final String selectedId;
                synchronized (OverviewFullScreenApp.this) {
                    statusMessage = null;
                    var row = stack.selected();
                    selectedId = row != null ? row.id() : null;
                }
                changesOpenSelected(selectedId);
                syncActivityStream();
                return true;
            }
            boolean handled;
            synchronized (OverviewFullScreenApp.this) {
                statusMessage = null;
                handled = handleLocked(action);
            }
            if (handedOff.get()) {
                // The dialogue may have changed what the level shows (15-overview.adoc#full-screen-dialogue).
                refreshAfterDialogue();
            }
            // The key may have opened a worker's level or left it: its stream follows.
            syncActivityStream();
            return handled;
        }

        /**
         * @return whether {@code OPEN} acts on a changes file, the one action whose read must not
         *         run under the application monitor
         */
        private boolean changesFileSelected() {
            synchronized (OverviewFullScreenApp.this) {
                var changes = currentChanges.get();
                var level = stack.level();
                if (changes == null || level == null || level.kind() != TuiLevel.Kind.PLAN_CHANGES) {
                    return false;
                }
                var row = stack.selected();
                return row != null && changes.fileOf(row.id()) != null;
            }
        }

        /**
         * @param line the status line to show, set under the application monitor because the read
         *             that produced it runs outside it
         */
        private void setStatus(String line) {
            synchronized (OverviewFullScreenApp.this) {
                statusMessage = line;
            }
        }

        @Override
        public boolean menu(String trigger) {
            synchronized (OverviewFullScreenApp.this) {
                statusMessage = null;
                var openProjectMenu = projectMenu;
                if (openProjectMenu != null) {
                    handleProjectMenu(openProjectMenu, trigger);
                } else {
                    handleMenu(trigger);
                }
                if (handedOff.get()) {
                    refreshAfterDialogue();
                }
                // A menu key never leaves the view.
                return true;
            }
        }

        @Override
        public boolean menuNavigate(int delta) {
            synchronized (OverviewFullScreenApp.this) {
                if (projectMenu != null) {
                    projectMenu = projectMenu.move(delta);
                } else if (runtimeMenu != null) {
                    runtimeMenu = runtimeMenu.move(delta);
                } else if (actionsMenu != null) {
                    actionsMenu.move(delta);
                }
                return true;
            }
        }

        private void handleMenu(String trigger) {
            var openRuntimeMenu = runtimeMenu;
            if (openRuntimeMenu != null) {
                handleRuntimeMenu(openRuntimeMenu, trigger);
                return;
            }
            if (actionsMenu == null) {
                return;
            }
            if (trigger.isEmpty()) {
                actionsMenu = null;
                return;
            }
            var entry = actionsMenu.entry(trigger);
            if (entry == null) {
                return;
            }
            if (!entry.enabled()) {
                statusMessage = entry.reason() != null ? entry.reason() : "";
                return;
            }
            var menu = actionsMenu;
            actionsMenu = null;
            runMenuEntry(menu, entry);
            refreshAfterDialogue();
        }

        /**
         * @param trigger the menu's mnemonic, or the empty string to close the menu
         * @return {@code true} to keep the view open
         */
        private void runMenuEntry(ActionsMenu menu, TuiMenuEntry entry) {
            var subject = menu.subject();
            if (subject == ActionsMenu.Subject.LANDING) {
                if ("show_pr".equals(entry.action())) {
                    statusMessage = entry.label();
                    return;
                }
                var project = currentProjectId();
                if (project != null && menuLandingUnit != null) {
                    var unit = menuLandingUnit;
                    runDialogue(() -> OperatorActions.landing(context, dialogueOut(), project, unit, entry.action()));
                }
                return;
            }
            var kind = menuKind != null ? menuKind : "plan";
            if (subject == ActionsMenu.Subject.ENDED) {
                runDialogue(() -> OperatorActions.chatAboutEnded(context, dialogueOut(), kind, menu.subjectId()));
                return;
            }
            if (subject == ActionsMenu.Subject.PLAN && "decide".equals(entry.action())) {
                var decision = menuDecision;
                if (decision != null) {
                    runDialogue(() -> runCommand(VERB_ANSWER, decision, OPTION_PLAN, menu.subjectId(),
                                        "--interactive"));
                }
                return;
            }
            var holdId = menuHold != null && menuHold.offers(entry.action()) ? menuHold.holdId() : null;
            var epic = menuEpic;
            runDialogue(() -> OperatorActions.run(context, dialogueOut(), kind, menu.subjectId(), entry.action(),
                                epic, holdId));
        }

        /**
         * The menu is modal like every menu of the view ({@link TuiMenu}): a key it does not hold
         * leaves it open.
         *
         * @param menu    the open menu
         * @param trigger the menu's mnemonic, or the empty string to close the menu
         */
        private void handleRuntimeMenu(TuiMenu menu, String trigger) {
            if (trigger.isEmpty()) {
                runtimeMenu = null;
                return;
            }
            var entry = menu.entry(trigger);
            if (entry == null) {
                return;
            }
            runtimeMenu = null;
            switch (entry.action()) {
                case ACTION_STOP -> runDialogue(() -> runCommand(RUNTIME_VERB, ACTION_STOP));
                case ACTION_RESTART -> runDialogue(() -> runCommand(RUNTIME_VERB, ACTION_RESTART));
                case ACTION_UPGRADE -> runDialogue(() -> runCommand(RUNTIME_VERB, ACTION_UPGRADE));
                case ACTION_CHECK -> runDialogue(() -> runCommand(RUNTIME_VERB, ACTION_UPGRADE, "--check"));
                default -> {
                    // An entry this view does not know leaves the view unchanged.
                }
            }
            handedOff.set(false);
            refreshOrRecover(OverviewFullScreenApp.this::refreshSystem);
        }

        private boolean handleLocked(TuiKeyAction action) {
            switch (action) {
                case MOVE_UP -> {
                    stack.move(-1);
                    skipExplorerHeaders(-1);
                    skipReportHeadings(-1);
                    checkEndedPagination();
                }
                case MOVE_DOWN -> {
                    stack.move(1);
                    skipExplorerHeaders(1);
                    skipReportHeadings(1);
                    checkEndedPagination();
                }
                case PAGE_UP -> {
                    stack.page(-1, pageRows());
                    skipExplorerHeaders(-1);
                    skipReportHeadings(-1);
                    checkEndedPagination();
                }
                case PAGE_DOWN -> {
                    stack.page(1, pageRows());
                    skipExplorerHeaders(1);
                    skipReportHeadings(1);
                    checkEndedPagination();
                }
                case FIRST -> {
                    stack.first();
                    skipExplorerHeaders(1);
                    skipReportHeadings(1);
                }
                case LAST -> {
                    stack.last();
                    skipExplorerHeaders(-1);
                    skipReportHeadings(-1);
                    checkEndedPagination();
                }
                case HELP -> {
                    stack.toggleHelp();
                    refreshHelpRows();
                }
                case SWITCH_VIEW -> recovery.keep(this::switchView);
                case EPIC -> recovery.keep(this::jumpToEpic);
                case OPEN -> {
                    return openSelected();
                }
                case OPEN_OBJECT -> openObjectSelected();
                case TOGGLE_FOLD -> toggleFoldSelected();
                case DIGIT_1 -> handleDigit(1);
                case DIGIT_2 -> handleDigit(2);
                case DIGIT_3 -> handleDigit(3);
                case DIGIT_4 -> handleDigit(4);
                case DIGIT_5 -> handleDigit(5);
                case DIGIT_6 -> handleDigit(6);
                case DIGIT_7 -> handleDigit(7);
                case DIGIT_8 -> handleDigit(8);
                case DIGIT_9 -> handleDigit(9);
                case NEXT_BAND -> nextBand();
                case ENDED -> openEndedLevel();
                case RELOAD -> refreshOrRecover(OverviewFullScreenApp.this::refreshActiveLevels);
                case BACK -> {
                    handleBack();
                    return true;
                }
                case LEAVE -> {
                    return false;
                }
                case REPORTS -> keepOrRecover(OverviewFullScreenApp.this::openReports);
                case SYSTEM -> keepOrRecover(() -> openSystem(null, null, null));
                case MARK_READ -> recovery.keep(this::markSelectedReportRead);
                case MARK_ALL_READ -> recovery.keep(this::markShownReportsRead);
                case WINDOW -> refreshOrRecover(this::systemCycleWindow);
                case GROUP_BY -> refreshOrRecover(this::systemToggleGroup);
                case PER_PROJECT -> refreshOrRecover(this::systemToggleProject);
                case EXPAND_ALL -> expandSelected();
                case WHERE -> planJumpToWhere();
                case TOKENS -> planToggleTokens();
                case CHANGES -> planOpenChanges();
                case PROJECT -> jumpToProject();
                case COMPLETION -> planOpenCompletion();
                case ACTIONS -> openActions();
                case WAITS -> openWhatWaits();
                case FAVOURITE -> recovery.keep(this::toggleSelectedFavourite);
                case MOVE_FAVOURITE_DOWN -> recovery.keep(() -> moveFavourite(1));
                case MOVE_FAVOURITE_UP -> recovery.keep(() -> moveFavourite(-1));
                case SORT -> recovery.keep(this::toggleExplorerSort);
                case ADD_PROJECT -> runVerb(PROJECT_VERB, "add");
                case ADD_EPIC -> startWork(true);
                case ADD_PLAN -> startWork(false);
                case RUNNING_WORK -> openRunningWork();
                case SETUP -> openProjectSetup();
                case CONTINUE -> continueProject();
                case ABANDON -> abandonOnboarding();
                case ENROL_AGAIN -> enrolAgain();
                default -> {
                    // unhandled key actions
                }
            }
            return true;
        }

        @Override
        public void filter(String text) {
            synchronized (OverviewFullScreenApp.this) {
                var overview = currentOverviewLevel.get();
                var lvl = stack.level();
                if (overview != null && lvl != null && lvl.kind() == TuiLevel.Kind.OVERVIEW) {
                    stack.refresh(overview.rows(locale, clock, viewColumns(), viewRows(), unfoldedGroups, text));
                }
                stack.filter(text);
            }
        }

        /** Opens what waits for the operator in the selected row, or jumps to the next waiting row. */
        private void openWhatWaits() {
            var lvl = stack.level();
            var selected = stack.selected();
            if (lvl == null || selected == null) {
                return;
            }
            var kind = lvl.kind();
            var selectedId = selected.id();

            if (kind == TuiLevel.Kind.OVERVIEW) {
                openOverviewWait(selectedId);
                return;
            }

            if (kind == TuiLevel.Kind.PROJECT_BY_PLAN || kind == TuiLevel.Kind.PROJECT_BY_EPIC) {
                openProjectWait(selectedId);
                return;
            }

            if (kind == TuiLevel.Kind.EPIC) {
                openEpicRowWait(selectedId);
                return;
            }

            if (kind == TuiLevel.Kind.PLAN) {
                openPlanLevelWait();
            }
            // No other level binds ! (TuiKeyRegistry), so there is nothing else to open here.
        }

        /**
         * Opens what waits in a row of the overview's root, or jumps to the next waiting row.
         *
         * @param selectedId the selected row's id
         */
        private void openOverviewWait(String selectedId) {
            var needsItem = selectedNeedsItem();
            var group = ProjectsOverviewLevel.groupOfRowId(selectedId);
            var overview = currentOverviewLevel.get();
            if (group != null && overview != null) {
                // The row of a folded group names its oldest item, and that is what it opens (CR2-068).
                needsItem = overview.oldestItem(group);
            }
            if (needsItem != null) {
                openNeedsItemAct(needsItem);
                return;
            }
            var cached = cachedProjects.get();
            if (cached != null) {
                var project = cached.projects().stream().filter(p -> p.projectId().equals(selectedId))
                                    .findFirst().orElse(null);
                if (project != null && project.setupNeedsOperator()) {
                    runVerb(PROJECT_VERB, VERB_SETUP, project.projectId());
                    return;
                }
            }
            jumpToNextWaitingRow();
        }

        /**
         * Opens what waits in a row of a project's plans or epics, or jumps to the next waiting row.
         *
         * @param selectedId the selected row's id
         */
        private void openProjectWait(String selectedId) {
            if (selectedId.startsWith(SETUP_PREFIX)) {
                runVerb(PROJECT_VERB, VERB_SETUP, selectedId.substring(SETUP_PREFIX.length()));
                return;
            }
            var detail = currentProjectDetail.get();
            if (detail != null) {
                var plan = ProjectWorkLevel.plansOf(detail).stream().filter(p -> p.planId().equals(selectedId))
                                    .findFirst().orElse(null);
                if (plan != null && OverviewFormatting.needsOperator(plan)) {
                    openPlanWaitAct(plan.planId());
                    return;
                }
                var epic = detail.epics().stream().filter(e -> e.epicId().equals(selectedId))
                                    .findFirst().orElse(null);
                if (epic != null && OverviewFormatting.needsOperator(epic)) {
                    openEpicWaitAct(epic.epicId());
                    return;
                }
            }
            jumpToNextWaitingRow();
        }

        /**
         * Opens what waits in a row of an epic's view, the row's plan, or jumps to the next waiting row.
         *
         * @param selectedId the selected row's id
         */
        private void openEpicRowWait(String selectedId) {
            var view = currentEpicView.get();
            if (view != null) {
                var planId = view.planIdOf(selectedId);
                if (planId != null) {
                    openPlanWaitAct(planId);
                    return;
                }
            }
            jumpToNextWaitingRow();
        }

        /** Opens what waits in the plan level shown, or jumps to the next waiting row. */
        private void openPlanLevelWait() {
            var view = currentPlanView.get();
            if (view != null) {
                openPlanWaitAct(view.planId());
                return;
            }
            jumpToNextWaitingRow();
        }

        private void openPlanWaitAct(String planId) {
            try {
                var hold = actionsClient().hold(PLAN_LEVEL, planId);
                if (hold != null) {
                    runDialogue(() -> OperatorActions.runHold(context, dialogueOut(), PLAN_LEVEL, planId, hold.holdId()));
                    return;
                }
            } catch (IOException _) {
                // proceed to decisions
            }
            try {
                var openDecision = actionsClient().openDecision(planId);
                if (openDecision != null && !openDecision.isBlank()) {
                    String decision = openDecision;
                    runDialogue(() -> runCommand(VERB_ANSWER, decision, OPTION_PLAN, planId));
                    return;
                }
            } catch (IOException _) {
                // best effort
            }
            openActions();
        }

        private void openEpicWaitAct(String epicId) {
            try {
                var resource = actionsClient().epic(epicId);
                if (resource.findings().open() > 0) {
                    runVerb("epic", "findings", epicId);
                    return;
                }
            } catch (IOException _) {
                // best effort
            }
            openActions();
        }

        private void jumpToNextWaitingRow() {
            var rows = stack.rows();
            int size = rows.size();
            if (size <= 1) {
                return;
            }
            int currentIdx = stack.selectedIndex();
            for (int i = 1; i <= size; i++) {
                int candidateIdx = (currentIdx + i) % size;
                var row = rows.get(candidateIdx);
                if (row.needsOperator()) {
                    stack.select(row.id());
                    return;
                }
            }
        }

        /**
         * The level the keys act on. The handler reads keys only after {@link #loadInitialData}
         * gave the view its root, which every start of the view does, and the root is never popped,
         * so there always is one.
         *
         * @return the current level
         */
        private TuiLevel level() {
            return Objects.requireNonNull(stack.level(), "level");
        }

        private void refreshHelpRows() {
            var kind = level().kind();
            var detail = currentProjectDetail.get();
            var ended = currentEndedLevel.get();
            if ((kind == TuiLevel.Kind.PROJECT_BY_PLAN || kind == TuiLevel.Kind.PROJECT_BY_EPIC) && detail != null) {
                var levelModel = new ProjectWorkLevel(detail, currentByEpic.get(), isCurrentProjectSetupNeedingOperator());
                stack.refresh(levelModel.rows(locale, clock, stack.helpVisible()));
            } else if (kind == TuiLevel.Kind.ENDED && ended != null) {
                stack.refresh(ended.rows(locale, clock, stack.helpVisible(), ascii));
            }
        }

        private void switchView() {
            var kind = level().kind();
            if (kind != TuiLevel.Kind.PROJECT_BY_PLAN && kind != TuiLevel.Kind.PROJECT_BY_EPIC) {
                return;
            }
            var detail = currentProjectDetail.get();
            if (detail == null) {
                return;
            }
            boolean newByEpic = !currentByEpic.get();
            currentByEpic.set(newByEpic);
            var sel = stack.selected();
            replaceProjectLevel(detail, newByEpic, sel != null ? sel.id() : null);
        }

        /**
         * Replaces the project level shown with the project's other view, keeping its filter. A
         * project level is never a root of the view: it is always opened above the overview, the
         * explorer or a plan opened as the root.
         *
         * @param detail   the project's detail
         * @param byEpic   whether the new level is the view by epic
         * @param selectId the row to select in the new level, or {@code null} for its first
         */
        private void replaceProjectLevel(ProjectDetailResponse detail, boolean byEpic, @Nullable String selectId) {
            var currentFilter = stack.filter();
            var newLevelModel = new ProjectWorkLevel(detail, byEpic, isCurrentProjectSetupNeedingOperator());
            // back() closes an open help overlay or clears a filter before it pops: both go first,
            // so the project level is replaced, never stacked twice
            stack.closeHelp();
            stack.filter("");
            stack.back();
            stack.push(newLevelModel.level(locale), newLevelModel.rows(locale, clock, stack.helpVisible()), selectId);
            if (!currentFilter.isEmpty()) {
                stack.filter(currentFilter);
            }
        }

        private void jumpToEpic() {
            if (isReportsLevel()) {
                openReportEpic();
                return;
            }
            var lvl = level();
            if (lvl.kind() == TuiLevel.Kind.PLAN) {
                try {
                    jumpToPlanEpic(context.runtime(true));
                } catch (IOException _) {
                    // best effort
                }
                return;
            }
            var detail = currentProjectDetail.get();
            if (lvl.kind() != TuiLevel.Kind.PROJECT_BY_PLAN || detail == null) {
                return;
            }
            var selected = stack.selected();
            if (selected == null) {
                return;
            }
            var planId = selected.id();
            var epicId = detail.plans().stream()
                                .filter(p -> p.planId().equals(planId))
                                .map(ActivePlanSummary::epicId)
                                .filter(id -> id != null && !id.isBlank())
                                .findFirst()
                                .or(() -> epicHolding(detail, planId))
                                .orElse(null);
            if (epicId == null) {
                return;
            }

            currentByEpic.set(true);
            replaceProjectLevel(detail, true, epicId);
        }

        private static Optional<String> epicHolding(ProjectDetailResponse detail, String planId) {
            return detail.epics().stream()
                                .filter(epic -> epic.plans().stream().anyMatch(p -> p.planId().equals(planId)))
                                .map(ActiveEpicSummary::epicId)
                                .findFirst();
        }

        private boolean openSelected() {
            var selected = stack.selected();
            if (selected == null) {
                return true;
            }
            var kind = level().kind();
            var selectedId = selected.id();

            if (kind == TuiLevel.Kind.PROJECTS) {
                openProjectMenu();
                return true;
            }
            if (kind == TuiLevel.Kind.PLAN) {
                planOpenSelected(selectedId);
                return true;
            }
            if (kind == TuiLevel.Kind.ENDED) {
                openEndedSelected(selectedId);
                return true;
            }
            if (kind == TuiLevel.Kind.EPIC) {
                return epicOpenSelected(selectedId);
            }
            if (kind == TuiLevel.Kind.PLAN_ACTIVITY) {
                var activity = currentActivity.get();
                if (activity != null && activity.openRow(selectedId, locale, viewColumns())) {
                    stack.refresh(activity.rows(locale, viewColumns()));
                    stack.select(selectedId);
                }
                return true;
            }
            if (kind == TuiLevel.Kind.PLAN_COMPLETION) {
                return true;
            }
            if (kind == TuiLevel.Kind.PLAN_CHANGES) {
                changesOpenSelected(selectedId);
                return true;
            }
            if (kind == TuiLevel.Kind.REPORTS) {
                recovery.keep(() -> openSelectedReport(selectedId));
                return true;
            }
            if (kind == TuiLevel.Kind.SYSTEM) {
                systemOpenSelected();
                return true;
            }
            if (kind == TuiLevel.Kind.BAND) {
                openBandRow(selectedId);
                return true;
            }
            openUnopenedRow(selected, kind, selectedId);
            return true;
        }

        private void refreshOverviewRows() {
            var overview = currentOverviewLevel.get();
            if (overview == null) {
                return;
            }
            var selected = stack.selected();
            var selectedId = selected != null ? selected.id() : null;
            stack.refresh(overview.rows(locale, clock, viewColumns(), viewRows(), unfoldedGroups,
                                stack.filter()));
            if (selectedId != null) {
                stack.select(selectedId);
            }
        }

        private void unfoldGroup(OverviewGroup group) {
            if (unfoldedGroups.add(group)) {
                refreshOverviewRows();
            }
        }

        private void toggleFoldSelected() {
            var kind = level().kind();
            if (kind == TuiLevel.Kind.PLAN) {
                planToggleFoldSelected();
                return;
            }
            if (kind == TuiLevel.Kind.EPIC) {
                epicToggleFoldSelected();
                return;
            }
            if (kind != TuiLevel.Kind.OVERVIEW) {
                return;
            }
            var selected = stack.selected();
            var overview = currentOverviewLevel.get();
            if (selected == null || overview == null) {
                return;
            }
            var group = ProjectsOverviewLevel.groupOfRowId(selected.id());
            if (group == null) {
                var item = overview.needsItemOf(selected.id());
                if (item != null) {
                    group = ProjectsOverviewLevel.groupOf(item.kind());
                }
            }
            if (group == null) {
                return;
            }
            if (unfoldedGroups.remove(group)) {
                refreshOverviewRows();
                stack.select(ProjectsOverviewLevel.groupRowId(group));
            } else {
                unfoldedGroups.add(group);
                refreshOverviewRows();
            }
        }

        private void handleDigit(int digit) {
            if (level().kind() != TuiLevel.Kind.OVERVIEW) {
                return;
            }
            var overview = currentOverviewLevel.get();
            if (overview == null) {
                return;
            }
            var rows = stack.visibleRows();
            if (viewColumns() >= 120) {
                var item = overview.needsItemByNumber(digit);
                if (item != null) {
                    var rowId = ProjectsOverviewLevel.rowIdOf(item);
                    if (rows.stream().anyMatch(row -> row.id().equals(rowId))) {
                        stack.select(rowId);
                        openNeedsItemAct(item);
                    }
                }
                return;
            }
            var group = overview.groupAtNumber(digit);
            if (group != null) {
                // A filter shows the needs of a group without its row: the digit leads to the first of them.
                rows.stream().map(TuiRow::id).filter(id -> group == ProjectsOverviewLevel.groupOfRowId(id)
                                    || isNeedOf(overview, group, id)).findFirst().ifPresent(stack::select);
            }
        }

        private static boolean isNeedOf(ProjectsOverviewLevel overview, OverviewGroup group, String rowId) {
            var item = overview.needsItemOf(rowId);
            return item != null && OverviewGroup.of(item.kind()) == group;
        }

        private void nextBand() {
            if (level().kind() != TuiLevel.Kind.OVERVIEW) {
                return;
            }
            var rows = stack.visibleRows();
            if (rows.isEmpty()) {
                return;
            }
            int current = stack.selectedIndex();
            int heading = nextBandHeading(rows, current + 1);
            if (heading < 0) {
                heading = nextBandHeading(rows, 0);
            }
            if (heading < 0) {
                return;
            }
            stack.select(rows.get(firstRowAfterHeading(rows, heading)).id());
        }

        private static int nextBandHeading(List<TuiRow> rows, int from) {
            int index = from;
            while (index < rows.size() && !rows.get(index).id().startsWith(ProjectsOverviewLevel.BAND_PREFIX)) {
                index++;
            }
            return index < rows.size() ? index : -1;
        }

        private static int firstRowAfterHeading(List<TuiRow> rows, int heading) {
            for (int index = heading + 1;
                 index < rows.size()
                                     && !rows.get(index).id().startsWith(ProjectsOverviewLevel.BAND_PREFIX);
                 index++) {
                if (!ProjectsOverviewLevel.isHeading(rows.get(index).id())) {
                    return index;
                }
            }
            return heading;
        }

        private void openObjectSelected() {
            var selected = stack.selected();
            if (selected == null) {
                return;
            }
            var kind = level().kind();
            if (kind != TuiLevel.Kind.OVERVIEW && kind != TuiLevel.Kind.BAND) {
                return;
            }
            var overview = currentOverviewLevel.get();
            if (overview == null || ProjectsOverviewLevel.isHeading(selected.id())) {
                return;
            }
            if (openNeedsObjectSelected(overview, selected.id())) {
                return;
            }
            openSelectedObject(selected.id());
        }

        private boolean openNeedsObjectSelected(ProjectsOverviewLevel overview, String selectedId) {
            var group = ProjectsOverviewLevel.groupOfRowId(selectedId);
            if (group != null) {
                var oldest = overview.oldestItem(group);
                if (oldest != null) {
                    openObjectOfNeedsItem(oldest);
                }
                return true;
            }
            var item = overview.needsItemOf(selectedId);
            if (item != null) {
                openObjectOfNeedsItem(item);
                return true;
            }
            return false;
        }

        private void openSelectedObject(String selectedId) {
            if (selectedId.startsWith(ProjectsOverviewLevel.ENDED_PREFIX)) {
                var planId = endedPlanId(selectedId.substring(ProjectsOverviewLevel.ENDED_PREFIX.length()));
                if (planId != null) {
                    openEndedPlanById(planId);
                }
            } else if (planKnown(selectedId)) {
                openKnownPlan(selectedId, null);
            } else {
                openCachedProject(selectedId);
            }
        }

        private void openKnownPlan(String planId, @Nullable EndedInfo ended) {
            try {
                var refusal = readPlan(context.runtime(true), planId, ended);
                if (refusal != null) {
                    statusMessage = cannotOpen(planId);
                }
            } catch (IOException _) {
                statusMessage = cannotOpen(planId);
            }
        }

        private void openCachedProject(String projectId) {
            var cached = cachedProjects.get();
            if (cached != null && cached.projects().stream()
                                .anyMatch(project -> project.projectId().equals(projectId))) {
                try {
                    openProject(context.runtime(true), projectId, false, null);
                } catch (IOException refused) {
                    statusMessage = OutputSafety.stripControlSequences(
                                        OperatorRefusedException.screenText(refused, locale));
                }
            }
        }

        private void openObjectOfNeedsItem(NeedsOperatorItem item) {
            try {
                if (item.plan() != null && !item.plan().id().isBlank()) {
                    var refusal = readPlan(context.runtime(true), item.plan().id(), null);
                    if (refusal != null) {
                        statusMessage = cannotOpen(item.plan().id());
                    }
                    return;
                }
                if (item.epic() != null && !item.epic().id().isBlank()) {
                    openEpicView(item.epic().id());
                    return;
                }
                if (item.project() != null && !item.project().id().isBlank()) {
                    openProject(context.runtime(true), item.project().id(), false, null);
                }
            } catch (IOException refused) {
                statusMessage = OutputSafety.stripControlSequences(
                                    OperatorRefusedException.screenText(refused, locale));
            }
        }

        private void openBandRow(String selectedId) {
            var overview = currentOverviewLevel.get();
            var needsItem = overview != null ? overview.needsItemOf(selectedId) : null;
            if (needsItem != null) {
                openNeedsItemAct(needsItem);
                return;
            }
            if (selectedId.startsWith(ProjectsOverviewLevel.ENDED_PREFIX)) {
                var planId = endedPlanId(selectedId.substring(ProjectsOverviewLevel.ENDED_PREFIX.length()));
                if (planId != null) {
                    openEndedPlanById(planId);
                }
                return;
            }
            if (planKnown(selectedId)) {
                openKnownPlan(selectedId, null);
            }
        }

        /**
         * Opens what a row of a level without an opening rule of its own holds.
         *
         * @param selected   the selected row
         * @param kind       the kind of the level shown
         * @param selectedId the selected row's id
         */
        private void openUnopenedRow(TuiRow selected, TuiLevel.Kind kind, String selectedId) {
            if (!selected.openable()) {
                return;
            }
            if (kind == TuiLevel.Kind.OVERVIEW) {
                openOverviewRow(selectedId);
                return;
            }
            if (kind == TuiLevel.Kind.PROJECT_BY_PLAN || kind == TuiLevel.Kind.PROJECT_BY_EPIC) {
                // Drill-down to plan or epic detail
                drillDownWorkItem(selectedId);
            }
        }

        /**
         * Opens what waits in the row, or the row's project.
         *
         * @param selectedId the selected row's id
         */
        private void openOverviewRow(String selectedId) {
            var bandId = ProjectsOverviewLevel.bandOfRowId(selectedId);
            if (bandId != null) {
                openBandLevel(bandId);
                return;
            }
            if (ProjectsOverviewLevel.isHeading(selectedId)) {
                return;
            }
            var group = ProjectsOverviewLevel.groupOfRowId(selectedId);
            if (group != null) {
                unfoldGroup(group);
                return;
            }
            var band = ProjectsOverviewLevel.bandOfMoreRow(selectedId);
            if (band != null) {
                openBandLevel(band);
                return;
            }
            var overview = currentOverviewLevel.get();
            var needsItem = overview != null ? overview.needsItemOf(selectedId) : null;
            if (needsItem != null) {
                openNeedsItemAct(needsItem);
                return;
            }
            if (selectedId.startsWith(ProjectsOverviewLevel.ENDED_PREFIX)) {
                var planId = endedPlanId(selectedId.substring(ProjectsOverviewLevel.ENDED_PREFIX.length()));
                if (planId != null) {
                    openEndedPlanById(planId);
                }
                return;
            }
            try {
                if (planKnown(selectedId)) {
                    var refusal = readPlan(context.runtime(true), selectedId, null);
                    if (refusal != null) {
                        statusMessage = cannotOpen(selectedId);
                    }
                    return;
                }
                openProject(context.runtime(true), selectedId, false, null);
            } catch (IOException _) {
                // best effort
            }
        }

        private void openBandLevel(String band) {
            var overview = currentOverviewLevel.get();
            if (overview == null) {
                return;
            }
            var rows = overview.bandRows(band, locale, clock);
            var title = ProjectsOverviewLevel.bandName(band, locale);
            stack.push(TuiLevel.of(TuiLevel.Kind.BAND, band, title), rows,
                                ProjectsOverviewLevel.firstSelectableId(rows));
        }

        private boolean planKnown(String planId) {
            return projectOfPlan(planId) != null;
        }

        private @Nullable String endedPlanId(String rowId) {
            for (var page : cachedEndedPages.get()) {
                for (var item : page.items()) {
                    if (item.id().equals(rowId)) {
                        return item.id();
                    }
                }
            }
            return null;
        }

        private void openEndedPlanById(String planId) {
            for (var page : cachedEndedPages.get()) {
                for (var item : page.items()) {
                    if (!item.id().equals(planId)) {
                        continue;
                    }
                    var outcome = item.outcome();
                    if (outcome == null) {
                        outcome = STATUS_COMPLETED;
                    }
                    var info = new EndedInfo(outcome, item.reason(), item.endedAt());
                    try {
                        var refusal = readPlan(context.runtime(true), planId, info);
                        if (refusal != null) {
                            statusMessage = cannotOpen(planId);
                        }
                    } catch (IOException _) {
                        statusMessage = cannotOpen(planId);
                    }
                    return;
                }
            }
        }

        private void planOpenSelected(String selectedId) {
            var view = currentPlanView.get();
            if (view == null) {
                return;
            }
            if (PlanViewLevel.ALL_STEPS_ROW_ID.equals(selectedId)) {
                var row = view.openAllSteps();
                // A filter of the route finds nothing meant here: all steps start without one, as a level does.
                stack.filter("");
                refreshPlanRows();
                stack.select(row);
                return;
            }
            var taskId = view.taskIdOf(selectedId);
            if (taskId != null) {
                try {
                    openActivity(context.runtime(true), view.planId(), taskId);
                } catch (IOException _) {
                    // best effort
                }
                return;
            }
            var waitingPlan = view.waitingPlanOf(selectedId);
            if (waitingPlan != null) {
                // A step that waits opens what waits: its hold first, else its decision.
                openPlanWaitAct(waitingPlan);
                return;
            }
            if (view.openRow(selectedId)) {
                refreshPlanRows();
            }
        }

        /** Goes back from all steps to the route, one level of the view as the plan itself is one. */
        private boolean planCloseAllSteps() {
            var view = currentPlanView.get();
            if (view == null || !view.showsAllSteps()) {
                return false;
            }
            var row = view.closeAllSteps();
            refreshPlanRows();
            stack.select(row);
            return true;
        }

        private void openEndedSelected(String selectedId) {
            var ended = currentEndedLevel.get();
            if (ended == null) {
                return;
            }
            if (EndedWorkLevel.OLDER_ROW_ID.equals(selectedId)) {
                checkEndedPagination();
                return;
            }
            var item = ended.items().stream().filter(candidate -> candidate.id().equals(selectedId))
                                .findFirst().orElse(null);
            if (item == null) {
                return;
            }
            if ("epic".equalsIgnoreCase(item.kind())) {
                if (!openEpicView(item.id())) {
                    openEndedEpicView(ended.projectId(), item);
                }
                return;
            }
            String outcome = item.outcome();
            if (outcome == null) {
                outcome = STATUS_COMPLETED;
            }
            var endedInfo = new EndedInfo(outcome, item.reason(), item.endedAt());
            // an ended plan the runtime refuses opens nothing: the level stays and says so
            openKnownPlan(item.id(), endedInfo);
        }

        /**
         * @param rowId the row of the epic's view
         * @return {@code true} to keep the view open
         */
        private boolean epicOpenSelected(String rowId) {
            var view = currentEpicView.get();
            if (view == null) {
                return false;
            }
            var register = view.registerOf(rowId);
            if (register != null) {
                runDialogue(() -> OperatorActions.runReview(context, dialogueOut(), view.epicId(), register));
                return true;
            }
            var planId = view.planIdOf(rowId);
            if (planId != null && !view.isStagedPlanRow(rowId)) {
                try {
                    if (openPlan(context.runtime(true), planId, null)) {
                        return true;
                    }
                } catch (IOException _) {
                    // fall back to the row's details
                }
            }
            if (view.openable(rowId) && view.open(rowId) != null) {
                stack.refresh(view.rows(locale));
            }
            return true;
        }

        private void planToggleFoldSelected() {
            var view = planView();
            var selected = stack.selected();
            if (selected != null && view.toggleFoldRow(selected.id())) {
                refreshPlanRows();
            }
        }

        private void epicToggleFoldSelected() {
            var view = currentEpicView.get();
            var selected = stack.selected();
            if (view == null || selected == null) {
                return;
            }
            if (view.toggle(selected.id(), locale) != null) {
                stack.refresh(view.rows(locale));
                stack.select(selected.id());
            }
        }

        private void expandSelected() {
            var lvl = level();
            var selected = stack.selected();
            if (lvl.kind() == TuiLevel.Kind.EPIC) {
                var view = currentEpicView.get();
                if (view != null) {
                    view.expandAll();
                    stack.refresh(view.rows(locale));
                }
                return;
            }
            if (lvl.kind() == TuiLevel.Kind.PLAN) {
                var view = currentPlanView.get();
                if (view != null) {
                    view.expandAll(selected != null ? selected.id() : null);
                    refreshPlanRows();
                }
            }
        }

        private void jumpToProject() {
            if (isReportsLevel()) {
                openReportProject();
                return;
            }
            if (level().kind() == TuiLevel.Kind.EPIC) {
                var view = currentEpicView.get();
                if (view == null) {
                    return;
                }
                // p pushes the project's level, so that Esc returns to the epic the operator came
                // from even when the epic itself was opened from that project.
                try {
                    openProject(context.runtime(true), view.projectId(), false, null);
                } catch (IOException refused) {
                    statusMessage = OutputSafety.stripControlSequences(OperatorRefusedException.screenText(refused, locale));
                }
                return;
            }
            planJumpToProject();
        }

        private boolean openActivity(RuntimeClient runtime, String planId, String taskId) {
            var view = currentPlanView.get();
            if (view == null) {
                return false;
            }
            try {
                var path = PLANS_API_PREFIX + OperatorUrlUtil.encodePathSegment(planId)
                                    + "/tasks/" + OperatorUrlUtil.encodePathSegment(taskId) + "/activity";
                var response = runtime.send(HttpRequest.get(path));
                if (response.status() != 200) {
                    return false;
                }
                var activity = new WorkerActivityLevel(planId, view.pathOfTask(locale, taskId),
                                    ActivityPages.readFurther(TaskActivity.fromJson(response.bodyText()), path,
                                                        runtime::send),
                                    view.taskStatusOf(taskId), clock, ascii);
                var levelId = planId + "/" + taskId;
                currentActivity.set(activity);
                activities.put(levelId, activity);
                var level = TuiLevel.of(TuiLevel.Kind.PLAN_ACTIVITY, levelId, activity.breadcrumb());
                var rows = activity.rows(locale, viewColumns());
                stack.push(level, rows, rows.isEmpty() ? null : rows.getLast().id());
                return true;
            } catch (IOException | IllegalArgumentException _) {
                return false;
            }
        }

        /**
         * Opens the plan's changes as a level of the view (`d`, 16-plan-view.adoc#changes). The
         * head's figures are the plan's own size of change, never a sum over the rows.
         */
        private void planOpenChanges() {
            var view = currentPlanView.get();
            if (view == null) {
                return;
            }
            try {
                openChanges(context.runtime(true), view.planId());
            } catch (UnreadableAnswerException _) {
                statusMessage = LoadRefusal.unreadable(locale, PLAN_LEVEL).line();
            } catch (IOException _) {
                statusMessage = LoadRefusal.unreachable(locale, PLAN_LEVEL).line();
            }
        }

        private boolean openChanges(RuntimeClient runtime, String planId) throws IOException {
            var response = runtime.send(HttpRequest.get(PlanChangesRoutes.plan(planId).list()));
            if (response.status() != 200) {
                statusMessage = refusalOf(response);
                return false;
            }
            var answer = parsed(response, PlanChangesAnswer::fromJson);
            // The figures are the plan's, read now: a capture may have moved them since the plan
            // view was read (plan-view.adoc § Live).
            var changes = new ChangesLevel(planId, planPath(planId), answer,
                                PlanChangeSizes.sizeOf(runtime, planId), ascii);
            currentChanges.set(changes);
            changesLevels.put(planId, changes);
            var level = TuiLevel.of(TuiLevel.Kind.PLAN_CHANGES, planId, changes.breadcrumb(locale));
            var rows = changes.rows(locale, viewColumns());
            stack.push(level, rows, rows.isEmpty() ? null : rows.getFirst().id());
            return true;
        }

        /**
         * Opens the selected changes file. The blocking read runs OUTSIDE the application monitor,
         * which a capture needs to replace the list ({@code 16-plan-view.adoc#live}): the list the
         * read was started against is captured under the monitor, the request runs without it, and
         * the answer is applied under it again. A capture that landed meanwhile makes the read stale,
         * so the read is started again against the newer list, a bounded number of times; when every
         * attempt is overtaken the status line says so, and the operator sees that nothing landed.
         *
         * @param selectedId the selected row, taken under the monitor by the caller
         */
        private void changesOpenSelected(@Nullable String selectedId) {
            final ChangesLevel changes;
            final String path;
            synchronized (OverviewFullScreenApp.this) {
                changes = currentChanges.get();
                if (changes == null) {
                    return;
                }
                path = changes.fileOf(selectedId);
                if (path == null) {
                    return;
                }
            }
            for (var attempt = 0; attempt < CHANGES_READ_ATTEMPTS; attempt++) {
                final PlanChangesAnswer answerReadAgainst;
                synchronized (OverviewFullScreenApp.this) {
                    answerReadAgainst = changes.answer();
                }
                try {
                    var file = readChangedFile(changes.planId(), path);
                    if (file == null) {
                        return;
                    }
                    final boolean applied;
                    final boolean moved;
                    synchronized (OverviewFullScreenApp.this) {
                        applied = changes.showFile(file, answerReadAgainst);
                        moved = changes.answer() != answerReadAgainst;
                        if (applied) {
                            stack.refresh(changes.rows(locale, viewColumns()));
                        }
                    }
                    if (applied || !moved) {
                        // Applied, or the list did not move and the file is simply not one of its rows.
                        return;
                    }
                } catch (UnreadableAnswerException _) {
                    setStatus(LoadRefusal.unreadable(locale, PLAN_LEVEL).line());
                    return;
                } catch (IOException _) {
                    setStatus(LoadRefusal.unreachable(locale, PLAN_LEVEL).line());
                    return;
                }
            }
            setStatus(MessageCatalogue.format(locale, "plan.changes.overtaken", Map.of()));
        }

        /**
         * @param planId the plan
         * @param path   the changed file
         * @return the file, or {@code null} for a refused read, which the status line names
         * @throws IOException on transport failure, or for an answer that cannot be read
         */
        private @Nullable PlanChangeFile readChangedFile(String planId, String path) throws IOException {
            var response = context.runtime(true).send(HttpRequest.get(PlanChangesRoutes.plan(planId).file(path)));
            if (response.status() == 200) {
                return parsed(response, PlanChangeFile::fromJson);
            }
            // A file the held list does not name: the status line must say which file.
            setStatus(response.status() == 404
                                ? MessageCatalogue.format(locale, "plan.changes.file_not_found",
                                Map.of("path", OutputSafety.stripControlSequences(path)))
                                : refusalOf(response));
            return null;
        }

        /**
         * @param response a refused read
         * @return the refusal as the view's own texts name it
         */
        private String refusalOf(HttpResponse response) {
            return LoadRefusal.of(locale, response, PLAN_LEVEL).line();
        }

        private void changesCloseFile() {
            var changes = currentChanges.get();
            if (changes == null) {
                return;
            }
            synchronized (OverviewFullScreenApp.this) {
                var row = changes.openFileRowId();
                if (!changes.closeFile()) {
                    return;
                }
                stack.refresh(changes.rows(locale, viewColumns()));
                if (row != null) {
                    stack.select(row);
                }
            }
        }

        /** The path of a plan; its id where the level was opened without its plan. */
        private String planPath(String planId) {
            var view = planViews.get(planId);
            return view != null ? view.breadcrumb(locale, null)
                                : OutputSafety.stripControlSequences(planId);
        }

        private boolean openCompletion(RuntimeClient runtime, String planId) {
            try {
                var path = PLANS_API_PREFIX + OperatorUrlUtil.encodePathSegment(planId) + "/completion";
                var response = runtime.send(HttpRequest.get(path));
                if (response.status() != 200) {
                    return false;
                }
                var report = PlanCompletionReport.fromJson(response.bodyText());
                var levelModel = new PlanCompletionLevel(report, planPath(planId));
                currentCompletion.set(levelModel);
                completions.put(planId, levelModel);
                stack.push(TuiLevel.of(TuiLevel.Kind.PLAN_COMPLETION, planId, levelModel.breadcrumb(locale)),
                                    levelModel.rows(locale), null);
                return true;
            } catch (IOException | IllegalArgumentException _) {
                return false;
            }
        }

        private boolean belowIsProject(TuiLevel.Kind kind, String projectId) {
            // levelAt answers null for a root without a level below it
            var below = stack.levelAt(stack.depth() - 2);
            return below != null && below.kind() == kind && projectId.equals(below.id());
        }

        private void jumpToPlanProject(RuntimeClient runtime) {
            var view = currentPlanView.get();
            if (view == null) {
                return;
            }
            if (belowIsProject(TuiLevel.Kind.PROJECT_BY_PLAN, view.projectId())) {
                stack.back();
                refreshPoppedLevel();
                return;
            }
            openProject(runtime, view.projectId(), false, null);
        }

        private void jumpToPlanEpic(RuntimeClient runtime) {
            var view = currentPlanView.get();
            if (view == null) {
                return;
            }
            var epicId = view.epicId();
            if (epicId == null) {
                return;
            }
            // When the plan was opened from its epic's view, e returns to that view: it is the
            // level below the plan.
            if (belowIsEpic(epicId)) {
                stack.back();
                refreshPoppedLevel();
                return;
            }
            if (openEpicView(epicId)) {
                return;
            }
            // A runtime that does not serve the epic as a resource still shows its plans in the
            // project's view by epic.
            if (belowIsProject(TuiLevel.Kind.PROJECT_BY_EPIC, view.projectId())) {
                stack.back();
                refreshPoppedLevel();
                return;
            }
            openProject(runtime, view.projectId(), true, epicId);
        }

        private boolean belowIsEpic(String epicId) {
            // levelAt answers null for a root without a level below it
            var below = stack.levelAt(stack.depth() - 2);
            return below != null && below.kind() == TuiLevel.Kind.EPIC && epicId.equals(below.id());
        }

        private void refreshPlanRows() {
            var view = currentPlanView.get();
            if (view != null) {
                stack.refresh(view.rows(locale));
            }
        }

        /**
         * The model of the plan level the plan's own keys act on: {@code .}, {@code t}
         * and {@code c} are bound on the plan level alone, and a plan level is pushed and restored
         * with its model.
         *
         * @return the plan view of the current level
         */
        private PlanViewLevel planView() {
            return Objects.requireNonNull(currentPlanView.get(), "currentPlanView");
        }

        private void planJumpToWhere() {
            var active = planView().jumpToActive();
            refreshPlanRows();
            stack.select(active);
        }

        private void planToggleTokens() {
            var selected = stack.selected();
            var row = planView().toggleTokens(selected == null ? null : selected.id());
            refreshPlanRows();
            stack.select(row);
        }

        private int pageRows() {
            var kind = level().kind();
            return TuiLayout.pageRows(viewRows(), kind == TuiLevel.Kind.SYSTEM ? systemBanner : null, levelHead(kind));
        }

        private void planJumpToProject() {
            try {
                jumpToPlanProject(context.runtime(true));
            } catch (IOException _) {
                // best effort
            }
        }

        private void planOpenCompletion() {
            var view = planView();
            if (!view.isEnded()) {
                return;
            }
            try {
                openCompletion(context.runtime(true), view.planId());
            } catch (IOException _) {
                // best effort
            }
        }

        private void drillDownWorkItem(String itemId) {
            if (itemId.startsWith(SETUP_PREFIX)) {
                runVerb(PROJECT_VERB, VERB_SETUP, itemId.substring(SETUP_PREFIX.length()));
                return;
            }
            var detail = currentProjectDetail.get();
            var isEpic = detail != null && detail.epics().stream().anyMatch(e -> e.epicId().equals(itemId));
            if (isEpic) {
                // An epic opens its own view; its plans and sections are one level below.
                if (openEpicView(itemId)) {
                    return;
                }
                try {
                    openProject(context.runtime(true), detail.projectId(), true, itemId);
                } catch (IOException _) {
                    // best effort
                }
                return;
            }
            // A plan whose process the runtime refuses opens nothing: the level stays and names the
            // refusal, as a refused project does, so no level of the view acts on another plan.
            openKnownPlan(itemId, null);
        }

        private void openEndedLevel() {
            var lvl = level();
            var kind = lvl.kind();
            if (kind == TuiLevel.Kind.PROJECTS) {
                var project = selectedExplorerProject();
                if (project != null) {
                    // E opens the selected project's ended work, released or not (CR2-203).
                    openEndedFor(project.projectId());
                } else {
                    statusMessage = MessageCatalogue.format(locale, ENDED_NEEDS_PROJECT, Map.of());
                }
                return;
            }
            var targetProjectId = scopeProjectIdOf(lvl, kind);
            if (targetProjectId == null || targetProjectId.startsWith("__")) {
                statusMessage = MessageCatalogue.format(locale, ENDED_NEEDS_PROJECT, Map.of());
            } else {
                try {
                    openEnded(context.runtime(true), targetProjectId);
                } catch (IOException _) {
                    // best effort
                }
            }
        }

        /**
         * @param lvl  the level {@code E} is pressed on
         * @param kind its kind
         * @return the project id the ended work is scoped to, or {@code null} when the level names none
         */
        private @Nullable String scopeProjectIdOf(TuiLevel lvl, TuiLevel.Kind kind) {
            return switch (kind) {
                case OVERVIEW -> overviewScopeProjectId();
                case PROJECT_BY_PLAN, PROJECT_BY_EPIC -> lvl.id();
                case EPIC -> scopeEpicProjectId();
                case PLAN -> scopePlanProjectId(lvl.id());
                case PLAN_COMPLETION -> scopeCompletionProjectId(lvl.id());
                case PLAN_CHANGES -> projectOfPlanLevel(lvl.id());
                case PLAN_ACTIVITY -> scopeActivityProjectId(lvl.id());
                case REPORTS -> scopeReportsProjectId();
                case SYSTEM -> scopeSystemProjectId();
                default -> null;
            };
        }

        private @Nullable String scopeEpicProjectId() {
            var epic = currentEpicView.get();
            return epic != null ? epic.projectId() : null;
        }

        private @Nullable String scopePlanProjectId(@Nullable String id) {
            var held = id != null ? projectOfPlanLevel(id) : null;
            if (held != null) {
                return held;
            }
            var plan = currentPlanView.get();
            return plan != null && (id == null || plan.planId().equals(id)) ? plan.projectId() : null;
        }

        private @Nullable String scopeCompletionProjectId(@Nullable String id) {
            var completion = id != null ? completions.get(id) : null;
            var project = completion != null ? completion.report().from().projectId() : null;
            return project != null ? project : projectOfPlanLevel(id);
        }

        private @Nullable String scopeActivityProjectId(@Nullable String id) {
            if (id == null) {
                return null;
            }
            var slash = id.indexOf('/');
            return projectOfPlanLevel(slash > 0 ? id.substring(0, slash) : id);
        }

        private @Nullable String scopeReportsProjectId() {
            var reports = currentReports.get();
            var selected = stack.selected();
            var report = reports != null && selected != null ? reports.reportOf(selected.id()) : null;
            return report != null && !report.from().isSystem() ? report.from().projectId() : null;
        }

        private @Nullable String scopeSystemProjectId() {
            var system = currentSystem.get();
            return system != null ? system.projectId() : null;
        }

        /**
         * A needs row's id names the item, never a project: its scope is the project the item belongs
         * to, and a machine item that belongs to none opens nothing
         * ({@code doc/design/shared/needs-and-find.adoc#waits}).
         *
         * @return the scope the selected overview row names, or {@code null}
         */
        private @Nullable String overviewScopeProjectId() {
            var sel = stack.selected();
            var selectedId = sel != null ? sel.id() : null;
            var needsItem = needsItemOfId(selectedId);
            if (needsItem != null) {
                return projectOfNeedsItem(needsItem);
            }
            var endedProject = projectOfSelectedEnded(selectedId);
            if (endedProject != null) {
                return endedProject;
            }
            var planProject = selectedId != null ? projectOfPlan(selectedId) : null;
            if (planProject != null) {
                return planProject;
            }
            return fallbackProject(selectedId);
        }

        private @Nullable NeedsOperatorItem needsItemOfId(@Nullable String selectedId) {
            var overview = currentOverviewLevel.get();
            return selectedId != null && overview != null ? overview.needsItemOf(selectedId) : null;
        }

        private @Nullable String projectOfNeedsItem(NeedsOperatorItem item) {
            if (item.project() != null) {
                return item.project().id();
            }
            return item.plan() != null ? projectOfPlan(item.plan().id()) : null;
        }

        private @Nullable String projectOfSelectedEnded(@Nullable String selectedId) {
            if (selectedId == null || !selectedId.startsWith(ProjectsOverviewLevel.ENDED_PREFIX)) {
                return null;
            }
            return projectOfEnded(selectedId.substring(ProjectsOverviewLevel.ENDED_PREFIX.length()));
        }

        private @Nullable String fallbackProject(@Nullable String selectedId) {
            var cached = cachedProjects.get();
            if (cached == null) {
                return selectedId;
            }
            if (selectedId != null && cached.projects().stream()
                                .anyMatch(project -> project.projectId().equals(selectedId))) {
                return selectedId;
            }
            if (!cached.projects().isEmpty()) {
                return cached.projects().getFirst().projectId();
            }
            return selectedId;
        }

        private @Nullable String projectOfPlanLevel(@Nullable String planId) {
            if (planId == null) {
                return null;
            }
            var held = planViews.get(planId);
            if (held != null) {
                return held.projectId();
            }
            return projectOfPlan(planId);
        }

        private @Nullable String projectOfPlan(String planId) {
            for (var detail : cachedDetails.get()) {
                // A plan can stand in its epic alone (CR2-073).
                var plans = Stream.concat(detail.plans().stream(),
                                    detail.epics().stream().flatMap(epic -> epic.plans().stream()));
                if (plans.anyMatch(plan -> plan.planId().equals(planId))) {
                    return detail.projectId();
                }
            }
            return null;
        }

        private @Nullable String projectOfEnded(String itemId) {
            for (var page : cachedEndedPages.get()) {
                for (var item : page.items()) {
                    if (item.id().equals(itemId)) {
                        return page.projectId();
                    }
                }
            }
            return null;
        }

        private boolean isReportsLevel() {
            return level().kind() == TuiLevel.Kind.REPORTS;
        }

        private boolean isSystemLevel() {
            return level().kind() == TuiLevel.Kind.SYSTEM;
        }

        private void markSelectedReportRead() {
            var level = currentReports.get();
            var selected = stack.selected();
            if (level == null || selected == null) {
                return;
            }
            var reportId = ReportsLevel.reportIdOf(selected.id());
            if (reportId == null) {
                return;
            }
            if (!markReportRead(reportId)) {
                failedUnlessRefused("report.list.mark_read_failed");
                return;
            }
            var neighbour = level.neighbourOf(reportId, locale);
            applyReports(level.without(reportId), neighbour);
        }

        private void markShownReportsRead() {
            var level = currentReports.get();
            var ids = ReportsLevel.reportIdsIn(stack.visibleRows());
            if (level == null || ids.isEmpty()) {
                return;
            }
            if (!markReportsRead(ids)) {
                failedUnlessRefused("report.list.mark_all_failed");
                return;
            }
            applyReports(level.withoutAll(ids), null);
        }

        private void applyReports(ReportsLevel level, @Nullable String selectedRowId) {
            currentReports.set(level);
            unreadReports.set(level.unreadCount());
            stack.refresh(level.rows(locale, clock));
            if (selectedRowId != null) {
                stack.select(selectedRowId);
            }
            skipReportHeadings(1);
        }

        /**
         * Opens the report's detail in the same view and reads the report in the same act
         * ({@code doc/design/terminal-client/24-reports.adoc#full-screen}).
         *
         */
        private void openSelectedReport(String selectedId) {
            var level = currentReports.get();
            var report = level != null ? level.reportOf(selectedId) : null;
            if (report == null) {
                return;
            }
            if (!openReportDetail(report)) {
                failedUnlessRefused("report.list.load_failed");
                return;
            }
            if (!markReportRead(report.id())) {
                failedUnlessRefused("report.list.mark_read_failed");
                return;
            }
            var updated = level.without(report.id());
            currentReports.set(updated);
            unreadReports.set(updated.unreadCount());
        }

        private boolean openReportDetail(ReportItem report) {
            var runtime = runtimeQuietly();
            if (runtime == null) {
                return false;
            }
            var planId = trimToNull(report.from().planId());
            var epicId = trimToNull(report.from().epicId());
            if (report.kind() == ReportKind.PLAN_ENDED) {
                return planId != null && openCompletion(runtime, planId);
            }
            if (report.kind() == ReportKind.SYSTEM_CLEANUP_DUE) {
                openSystem(null, null, null);
                return pushSystemSection(SystemLevel.Section.CLEANUP);
            }
            // A report opens what it is about: a plan that cannot be shown is said so, and the
            // report stays unread; its epic or project is never opened in its place without a word.
            if (planId != null) {
                var refusal = readPlan(runtime, planId, null);
                if (refusal != null) {
                    statusMessage = cannotOpen(planId);
                }
                return refusal == null;
            }
            if (epicId != null && openEpicView(epicId)) {
                return true;
            }
            // A project level the runtime did not serve shows nothing, so the report stays unread.
            return !report.from().isSystem() && openProject(runtime, report.from().projectId(), false, null);
        }

        private void openReportProject() {
            var report = selectedReport();
            if (report == null || report.from().isSystem()) {
                return;
            }
            try {
                openProject(context.runtime(true), report.from().projectId(), false, null);
            } catch (IOException refused) {
                statusMessage = OutputSafety.stripControlSequences(OperatorRefusedException.screenText(refused, locale));
            }
        }

        private void openReportEpic() {
            var report = selectedReport();
            if (report == null) {
                return;
            }
            var epicId = trimToNull(report.from().epicId());
            if (epicId == null) {
                return;
            }
            if (openEpicView(epicId)) {
                return;
            }
            try {
                openProject(context.runtime(true), report.from().projectId(), true, epicId);
            } catch (IOException refused) {
                statusMessage = OutputSafety.stripControlSequences(OperatorRefusedException.screenText(refused, locale));
            }
        }

        private @Nullable ReportItem selectedReport() {
            var level = currentReports.get();
            var selected = stack.selected();
            return level != null && selected != null ? level.reportOf(selected.id()) : null;
        }

        private @Nullable RuntimeClient runtimeQuietly() {
            try {
                return context.runtime(true);
            } catch (IOException _) {
                return null;
            }
        }

        private boolean pushSystemSection(SystemLevel.Section section) {
            var level = currentSystem.get();
            if (level == null) {
                return false;
            }
            var rows = level.rows(locale, section);
            stack.push(TuiLevel.of(TuiLevel.Kind.SYSTEM, SystemLevel.levelId(section),
                                level.breadcrumb(locale, section)), rows, null);
            return true;
        }

        private void systemOpenSelected() {
            var selected = stack.selected();
            if (selected == null) {
                return;
            }
            var section = SystemLevel.sectionOf(level().id());
            if (section == SystemLevel.Section.JOBS) {
                if (SystemLevel.ROW_LOCKS.equals(selected.id())) {
                    pushSystemSection(SystemLevel.Section.LOCKS);
                }
                return;
            }
            if (section != SystemLevel.Section.ROOT) {
                return;
            }
            var figure = SystemLevel.figureOf(selected.id());
            if (figure == null) {
                return;
            }
            switch (figure) {
                case RUNTIME -> openRuntimeActions();
                case WORK -> followWorkToOverview();
                case WORKERS -> pushSystemSection(SystemLevel.Section.WORKERS);
                case JOBS -> pushSystemSection(SystemLevel.Section.JOBS);
                case MODELS -> pushSystemSection(SystemLevel.Section.MODELS);
                case CLEANUP -> pushSystemSection(SystemLevel.Section.CLEANUP);
            }
        }

        /**
         * The work figure leads to the overview of the running work: back to it where the system
         * level sits above one, otherwise the overview opens as a level of its own.
         */
        private void followWorkToOverview() {
            // levelAt answers null for a root without a level below it
            var below = stack.levelAt(stack.depth() - 2);
            if (below != null && below.kind() == TuiLevel.Kind.OVERVIEW) {
                stack.back();
                refreshPoppedLevel();
            } else {
                var cached = cachedProjects.get();
                var projects = cached != null ? cached.projects() : List.<ProjectSummary>of();
                var levelModel = overviewLevel(projects);
                currentOverviewLevel.set(levelModel);
                stack.push(ProjectsOverviewLevel.level(locale), levelModel.rows(locale, clock), null);
            }
            if (currentOverviewLevel.get() == null) {
                var cached = cachedProjects.get();
                currentOverviewLevel.set(overviewLevel(cached != null ? cached.projects() : List.of()));
            }
            openBandLevel(ProjectsOverviewLevel.BAND_RUNS);
        }

        private void systemCycleWindow() {
            var level = currentSystem.get();
            if (level == null || !isSystemLevel()) {
                return;
            }
            applySystemChoice(level.withChoice(level.nextWindow(), level.groupBy(), level.projectId()));
        }

        private void systemToggleGroup() {
            var level = currentSystem.get();
            if (level == null || !isSystemLevel()) {
                return;
            }
            applySystemChoice(level.withChoice(level.window(), level.nextGroupBy(), level.projectId()));
        }

        private void systemToggleProject() {
            var level = currentSystem.get();
            if (level == null || !isSystemLevel()) {
                return;
            }
            if (level.projectId() != null) {
                applySystemChoice(level.withChoice(level.window(), level.groupBy(), null));
                return;
            }
            var projectId = projectForSystem();
            if (projectId == null) {
                statusMessage = MessageCatalogue.format(locale, "operator.system.per_project_unavailable", Map.of());
                return;
            }
            applySystemChoice(level.withChoice(level.window(), level.groupBy(), projectId));
        }

        private @Nullable String projectForSystem() {
            var initial = initialSelection.project();
            if (initial != null && !initial.isBlank()) {
                return initial;
            }
            var cached = cachedProjects.get();
            return cached != null && !cached.projects().isEmpty()
                                ? cached.projects().getFirst().projectId() : null;
        }

        private void applySystemChoice(SystemLevel chosen) {
            SystemSnapshot snapshot = null;
            try {
                snapshot = fetchSystemSnapshot(context.runtime(true), chosen.window(), chosen.projectId());
            } catch (IOException _) {
                // The choice stands; the figures stay as they were.
            }
            var level = snapshot != null
                                ? chosen.withSnapshot(snapshot)
                                : SystemLevel.unavailable(chosen.window(), chosen.groupBy(), chosen.projectId());
            currentSystem.set(level);
            stack.refresh(level.rows(locale, SystemLevel.sectionOf(level().id())));
        }

        private void refreshPoppedLevel() {
            var lvl = level();
            restoreModel(lvl);
            switch (lvl.kind()) {
                case REPORTS -> refreshReturnedReports();
                case SYSTEM -> refreshReturnedSystem(lvl);
                case PLAN -> refreshPlanRows();
                case PLAN_CHANGES -> refreshReturnedChanges();
                default -> {
                    // The other levels keep the rows they had.
                }
            }
            if (stack.depth() < staleBelow.get()) {
                // Left to the recovery: going back does not wait for the runtime.
                staleBelow.set(stack.depth());
                recovery.request();
            }
        }

        private void refreshReturnedReports() {
            var level = currentReports.get();
            if (level != null) {
                stack.refresh(level.rows(locale, clock));
                skipReportHeadings(1);
            }
        }

        private void refreshReturnedSystem(TuiLevel lvl) {
            var level = currentSystem.get();
            if (level != null) {
                stack.refresh(level.rows(locale, SystemLevel.sectionOf(lvl.id())));
            }
        }

        /**
         * A capture may have landed while another level covered the changes: the level shows what it
         * had at once, and the recovery reads it again ({@code plan-view.adoc} § Live).
         */
        private void refreshReturnedChanges() {
            var level = currentChanges.get();
            if (level == null) {
                return;
            }
            stack.refresh(level.rows(locale, viewColumns()));
            recovery.readAgain();
        }

        /**
         * Makes the model of the level Esc returned to the one the keys and the header read: a
         * level above it may have opened another project, plan, task activity, completion report or
         * epic of the same kind and replaced the model while the level kept its own rows.
         *
         * @param lvl the level the view returned to
         */
        private void restoreModel(TuiLevel lvl) {
            var id = lvl.id();
            if (id == null) {
                // A root has no id, and no model a level above it could have replaced.
                return;
            }
            switch (lvl.kind()) {
                case PROJECT_BY_PLAN, PROJECT_BY_EPIC -> {
                    var detail = projectDetails.get(id);
                    if (detail != null) {
                        currentProjectDetail.set(detail);
                        currentByEpic.set(lvl.kind() == TuiLevel.Kind.PROJECT_BY_EPIC);
                    }
                }
                case ENDED -> Optional.ofNullable(endedLevels.get(id)).ifPresent(currentEndedLevel::set);
                case PLAN -> Optional.ofNullable(planViews.get(id)).ifPresent(currentPlanView::set);
                case PLAN_ACTIVITY -> Optional.ofNullable(activities.get(id)).ifPresent(currentActivity::set);
                case PLAN_CHANGES -> Optional.ofNullable(changesLevels.get(id)).ifPresent(currentChanges::set);
                case PLAN_COMPLETION -> Optional.ofNullable(completions.get(id)).ifPresent(currentCompletion::set);
                case EPIC -> Optional.ofNullable(epicViews.get(id)).ifPresent(currentEpicView::set);
                default -> {
                    // The other levels keep one model each, or none.
                }
            }
        }

        private static @Nullable String trimToNull(@Nullable String value) {
            return value == null || value.isBlank() ? null : value;
        }

        private boolean isExplorerLevel() {
            return level().kind() == TuiLevel.Kind.PROJECTS;
        }

        private void skipExplorerHeaders(int delta) {
            if (!isExplorerLevel()) {
                return;
            }
            skipHeadings(delta, ProjectsExplorerLevel::isHeader);
        }

        private @Nullable EnrolledProject selectedExplorerProject() {
            var level = explorerLevel.get();
            if (level == null) {
                return null;
            }
            var selected = stack.selected();
            return selected != null ? level.projectOf(selected.id()) : null;
        }

        private @Nullable BeingAddedProject selectedBeingAdded() {
            var level = explorerLevel.get();
            if (level == null) {
                return null;
            }
            var selected = stack.selected();
            return selected != null ? level.beingAddedOf(selected.id()) : null;
        }

        private static boolean isReleased(EnrolledProject project) {
            return project.isReleased() || project.readiness() == ProjectReadiness.RELEASED;
        }

        private void openProjectMenu() {
            var level = explorerLevel.get();
            var selected = stack.selected();
            if (level == null || selected == null) {
                return;
            }
            var project = level.projectOf(selected.id());
            var being = level.beingAddedOf(selected.id());
            if (project != null) {
                projectMenuProject = project;
                projectMenuBeing = null;
                projectMenuOpenEntries = isReleased(project) ? List.of() : openEntries(project.projectId());
                projectMenu = TuiMenu.opening(selected.id(),
                                    ProjectsExplorerActions.forProject(locale, project, projectMenuOpenEntries));
            } else if (being != null) {
                projectMenuProject = null;
                projectMenuBeing = being;
                projectMenuOpenEntries = List.of();
                projectMenu = TuiMenu.opening(selected.id(),
                                    ProjectsExplorerActions.forBeingAdded(locale));
            } else {
                projectMenu = null;
            }
        }

        private void handleProjectMenu(TuiMenu menu, String trigger) {
            if (trigger.isEmpty()) {
                closeProjectMenu();
                return;
            }
            var entry = menu.entry(trigger);
            if (entry == null) {
                return;
            }
            if (!entry.enabled()) {
                statusMessage = entry.reason() != null ? entry.reason() : "";
                return;
            }
            var project = projectMenuProject;
            var being = projectMenuBeing;
            var entries = projectMenuOpenEntries;
            closeProjectMenu();
            runProjectAction(entry.action(), project, being, entries);
            refreshAfterDialogue();
        }

        private void closeProjectMenu() {
            projectMenu = null;
            projectMenuProject = null;
            projectMenuBeing = null;
            projectMenuOpenEntries = List.of();
        }

        private void runProjectAction(String action, @Nullable EnrolledProject project,
                            @Nullable BeingAddedProject being, List<ProjectOpenEntry> entries) {
            switch (action) {
                case ProjectsExplorerActions.CONTINUE_STARTING -> continueOpenEntry(project, entries);
                case ProjectsExplorerActions.CONTINUE_SETUP -> runProjectSetup(project);
                case ProjectsExplorerActions.CONTINUE_ONBOARDING -> continueOnboarding(being);
                case ProjectsExplorerActions.ADD_EPIC -> startWork(project, true);
                case ProjectsExplorerActions.ADD_PLAN -> startWork(project, false);
                case ProjectsExplorerActions.RUNNING_WORK -> openRunningWork(project);
                case ProjectsExplorerActions.SETUP -> runProjectSetup(project);
                case ProjectsExplorerActions.FAVOURITE -> toggleFavourite(project);
                case ProjectsExplorerActions.ABANDON -> abandon(being);
                case ProjectsExplorerActions.ENROL_AGAIN -> enrolAgain(project);
                case ProjectsExplorerActions.ENDED_WORK -> openEndedForProject(project);
                default -> {
                    // An action this view does not know leaves the view unchanged.
                }
            }
        }

        private void continueOnboarding(@Nullable BeingAddedProject being) {
            Optional.ofNullable(being).ifPresent(run -> runVerb(PROJECT_VERB, "add", run.checkoutPath()));
        }

        private void openEndedForProject(@Nullable EnrolledProject project) {
            Optional.ofNullable(project).ifPresent(run -> openEndedFor(run.projectId()));
        }

        private void toggleSelectedFavourite() {
            toggleFavourite(selectedExplorerProject());
        }

        private void toggleFavourite(@Nullable EnrolledProject project) {
            if (project == null || isReleased(project)) {
                return;
            }
            try {
                context.gate().verifyAct();
                var body = new LinkedHashMap<String, Object>();
                body.put("favourite", !project.isFavourite());
                var path = PROJECTS_API_PREFIX + OperatorUrlUtil.encodePathSegment(project.projectId())
                                    + "/favourite";
                var response = context.runtime(true).send(HttpRequest.json("PUT", path, JsonTree.write(body)));
                if (response.status() != 200 && response.status() != 204) {
                    statusMessage = MessageCatalogue.format(locale, "project.explorer.favourite_failed", Map.of());
                }
            } catch (OperatorRefusedException e) {
                statusMessage = OperatorRefusedException.screenText(e, locale);
            } catch (IOException _) {
                statusMessage = MessageCatalogue.format(locale, "project.explorer.favourite_failed", Map.of());
            }
            refreshExplorer();
            skipExplorerHeaders(1);
        }

        private void moveFavourite(int delta) {
            var project = selectedExplorerProject();
            if (project == null || !project.isFavourite()) {
                return;
            }
            // A selected project of the explorer is a selected row of its level.
            var level = Objects.requireNonNull(explorerLevel.get());
            var selectedRowId = Objects.requireNonNull(stack.selected(), "selected").id();
            var favourites = new ArrayList<>(level.explorer().favourites());
            int from = -1;
            for (int index = 0; index < favourites.size(); index++) {
                if (favourites.get(index).projectId().equals(project.projectId())) {
                    from = index;
                    break;
                }
            }
            if (from < 0) {
                return;
            }
            int to = Math.clamp((long) from + delta, 0, favourites.size() - 1);
            if (to == from) {
                return;
            }
            var moved = favourites.remove(from);
            favourites.add(to, moved);
            var previous = level;
            var next = level.withFavourites(favourites);
            explorerLevel.set(next);
            stack.refresh(next.rows(locale, clock));
            stack.select(selectedRowId);
            try {
                context.gate().verifyAct();
                var ids = favourites.stream().map(EnrolledProject::projectId).toList();
                var response = context.runtime(true).send(HttpRequest.json("PUT", "/api/v1/explorer/favourites",
                                    new FavouritesUpdateRequest(ids).toJson()));
                if (response.status() != 200 && response.status() != 204) {
                    revertFavourites(previous);
                }
            } catch (OperatorRefusedException e) {
                revertFavourites(previous);
                statusMessage = OperatorRefusedException.screenText(e, locale);
            } catch (IOException _) {
                revertFavourites(previous);
            }
        }

        private void revertFavourites(ProjectsExplorerLevel previous) {
            explorerLevel.set(previous);
            stack.refresh(previous.rows(locale, clock));
            statusMessage = MessageCatalogue.format(locale, "project.explorer.reorder_failed", Map.of());
        }

        private void toggleExplorerSort() {
            var next = explorerLevel.updateAndGet(level -> level != null ? level.withSortToggled() : null);
            var selected = stack.selected();
            if (next == null) {
                return;
            }
            stack.refresh(next.rows(locale, clock));
            if (selected != null) {
                stack.select(selected.id());
            }
        }

        private List<ProjectOpenEntry> openEntries(String projectId) {
            try {
                var path = PROJECTS_API_PREFIX + OperatorUrlUtil.encodePathSegment(projectId);
                var response = context.runtime(true).send(HttpRequest.get(path));
                if (response.status() != 200) {
                    return List.of();
                }
                var detail = JsonTree.asObject(JsonTree.parse(response.bodyText()));
                return detail == null ? List.of() : ProjectOpenEntry.listFromProjectDetail(detail);
            } catch (IOException | IllegalArgumentException _) {
                return List.of();
            }
        }

        private void startWork(boolean epic) {
            startWork(selectedExplorerProject(), epic);
        }

        private void startWork(@Nullable EnrolledProject project, boolean epic) {
            if (project == null || isReleased(project)) {
                return;
            }
            if (ProjectsExplorerLevel.setupNeeds(project)) {
                statusMessage = ProjectsExplorerActions.notReadyReason(locale, project);
                return;
            }
            runVerb(epic ? "epic" : "plan", "add", "--project", project.projectId());
        }

        private void openRunningWork() {
            openRunningWork(selectedExplorerProject());
        }

        private void openRunningWork(@Nullable EnrolledProject project) {
            if (project == null || isReleased(project)) {
                return;
            }
            try {
                openProject(context.runtime(true), project.projectId(), false, null);
            } catch (IOException refused) {
                statusMessage = OutputSafety.stripControlSequences(OperatorRefusedException.screenText(refused, locale));
            }
        }

        private void openProjectSetup() {
            runProjectSetup(selectedExplorerProject());
        }

        private void runProjectSetup(@Nullable EnrolledProject project) {
            if (project == null || isReleased(project)) {
                return;
            }
            runVerb(PROJECT_VERB, VERB_SETUP, project.projectId());
        }

        private void enrolAgain() {
            enrolAgain(selectedExplorerProject());
        }

        private void enrolAgain(@Nullable EnrolledProject project) {
            if (project == null || !isReleased(project)) {
                return;
            }
            runVerb(PROJECT_VERB, VERB_SETUP, project.projectId(), "identity");
        }

        private void continueProject() {
            var being = selectedBeingAdded();
            if (being != null) {
                runVerb(PROJECT_VERB, "add", being.checkoutPath());
                return;
            }
            var project = selectedExplorerProject();
            if (project == null || isReleased(project)) {
                return;
            }
            if (ProjectsExplorerLevel.setupNeeds(project)) {
                runProjectSetup(project);
                return;
            }
            continueOpenEntry(project, openEntries(project.projectId()));
        }

        private void continueOpenEntry(@Nullable EnrolledProject project, List<ProjectOpenEntry> entries) {
            if (project == null || entries.isEmpty()) {
                return;
            }
            var entry = entries.getFirst();
            var verb = "epic".equalsIgnoreCase(entry.kind()) ? "epic" : "plan";
            runVerb(verb, "add", "--project", project.projectId(), "--entry", entry.entryId());
        }

        private void abandonOnboarding() {
            abandon(selectedBeingAdded());
        }

        private void abandon(@Nullable BeingAddedProject being) {
            if (being == null) {
                return;
            }
            var prompt = MessageCatalogue.format(locale, "operator.projects.select.abandon.confirm",
                                Map.of("path", OutputSafety.stripControlSequences(being.checkoutPath()),
                                                    "keys", MessageCatalogue.format(locale, "operator.actions.yes_no",
                                                                        Map.of())));
            var confirmed = new boolean[1];
            runDialogue(() -> {
                confirmed[0] = askYes(prompt);
                return 0;
            }, false);
            if (!confirmed[0]) {
                return;
            }
            var target = being.abandonLink();
            if (target == null || target.isBlank()) {
                target = "/api/v1/project-onboardings/" + OperatorUrlUtil.encodePathSegment(being.checkoutPath());
            }
            try {
                context.gate().verifyAct();
                var response = context.runtime(true).send(HttpRequest.delete(target));
                if (response.status() < 200 || response.status() >= 300) {
                    statusMessage = MessageCatalogue.format(locale, "project.adding.abandon_failed", Map.of());
                }
            } catch (OperatorRefusedException e) {
                statusMessage = OperatorRefusedException.screenText(e, locale);
            } catch (IOException _) {
                statusMessage = MessageCatalogue.format(locale, "project.adding.abandon_failed", Map.of());
            }
            refreshExplorer();
        }

        private boolean askYes(String prompt) throws IOException {
            var driver = activeDriver;
            var confirmTerminal = driver != null ? driver.terminal() : context.createTerminal();
            // A driver owns its terminal; of a terminal the confirmation opened itself, only the
            // one the context owns may be closed (never the console's lent terminal).
            boolean owned = driver == null && context.ownsTerminal(confirmTerminal);
            try {
                var reader = LineReaders.on(confirmTerminal);
                return new ChoicePrompt(reader, AsciiOutput.of(reader.getTerminal().writer(), context.environment(),
                                                        context::printedColumns), locale,
                                    "project.adding.abandon")
                                    .title(prompt)
                                    .leaveLabel(MessageCatalogue.format(locale, "operator.dialogue.label.act", Map.of()))
                                    .askConsent();
            } catch (StartPrompt.StartLeftException _) {
                // The confirmation is one of the view's other dialogues
                // (04-console.adoc#console-dialogue-handoff): q and Ctrl+C leave it back to the view.
                return false;
            } finally {
                if (owned) {
                    confirmTerminal.close();
                }
            }
        }

        private void openEndedFor(String projectId) {
            try {
                openEnded(context.runtime(true), projectId);
            } catch (IOException _) {
                // best effort
            }
        }

        private void checkEndedPagination() {
            var ended = currentEndedLevel.get();
            if (level().kind() != TuiLevel.Kind.ENDED || ended == null || !ended.hasOlder()) {
                return;
            }
            int idx = stack.selectedIndex();
            int total = stack.visibleRows().size();
            if (idx >= total - 1) {
                try {
                    var nextPage = ended.currentPage() + 1;
                    var path = PROJECTS_API_PREFIX + OperatorUrlUtil.encodePathSegment(ended.projectId())
                                        + "/ended?page=" + nextPage;
                    var response = readingRuntime().send(HttpRequest.get(path));
                    if (response.status() == 200) {
                        var olderPage = EndedWorkPage.fromJson(response.bodyText());
                        var shown = ended.items().size();
                        ended.appendOlderPage(olderPage);
                        stack.refresh(ended.rows(locale, clock, stack.helpVisible(), ascii));
                        // The selection goes on with the first of the older entries.
                        if (ended.items().size() > shown) {
                            stack.select(ended.items().get(shown).id());
                        }
                    } else {
                        statusMessage = LoadRefusal.of(locale, response, PROJECTS_LEVEL).line();
                    }
                } catch (IOException _) {
                    statusMessage = LoadRefusal.unreachable(locale, PROJECTS_LEVEL).line();
                }
            }
        }

        /**
         * The act of {@code Esc}/{@code ←}/{@code h}: closes help or the filter, closes an open
         * file of the changes level, or pops one level; on a root it stays there.
         */
        private void handleBack() {
            if (stack.helpVisible()) {
                stack.toggleHelp();
                refreshHelpRows();
            } else if (!stack.filter().isEmpty()) {
                stack.back();
            } else {
                closeChangesOrPop();
            }
        }

        private void closeChangesOrPop() {
            // On the changes level Esc closes an open file's hunks first, then the level.
            var current = stack.level();
            if (current != null && current.kind() == TuiLevel.Kind.PLAN_CHANGES) {
                var changes = currentChanges.get();
                if (changes != null && changes.hasOpenFile()) {
                    changesCloseFile();
                    return;
                }
            }
            if (current != null && current.kind() == TuiLevel.Kind.PLAN && planCloseAllSteps()) {
                return;
            }
            if (stack.depth() > 1) {
                stack.back();
                refreshPoppedLevel();
            }
            // On a root, Esc/←/h stay there; q is the key that leaves the view.
        }
    }
}
