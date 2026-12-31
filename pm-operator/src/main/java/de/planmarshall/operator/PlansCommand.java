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
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Callable;
import org.jline.terminal.Terminal;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.MachineApiPaths;
import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.overview.NeedsOperatorItem;
import de.planmarshall.api.overview.NeedsOperatorPage;
import de.planmarshall.api.overview.ProjectDetailResponse;
import de.planmarshall.api.overview.ProjectOverviewResponse;
import de.planmarshall.api.overview.ProjectSummary;
import de.planmarshall.api.runtime.RuntimeClient;
import de.planmarshall.api.runtime.RuntimeRecord;
import de.planmarshall.api.runtime.RuntimeUnavailableException;
import de.planmarshall.operator.overview.OverviewFullScreenApp;
import de.planmarshall.operator.tui.FullScreenAvailability;
import de.planmarshall.operator.tui.TuiLayout;
import de.planmarshall.operator.tui.TuiScreenDriver;

import picocli.CommandLine.Command;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Option;
import picocli.CommandLine.Spec;

/**
 * {@code pm-operator plans}: opens the full-screen overview across projects
 * ({@code doc/design/terminal-client/15-overview.adoc}).
 * Where full-screen is not available, below minimum width, or non-interactive, falls back to
 * the {@link StatusCommand} tree output. With {@code --json} it prints the running work as one
 * machine-readable document instead: the projects, their plans and epics, and what needs the
 * operator, never the runtime's status. With {@code --json --ended} it is the status command's
 * ended-work path, so the ended work is one machine-readable document there too.
 */
@Command(name = "plans", description = "Shows the overview of running work across projects.")
@OperatorVerb
public final class PlansCommand implements Callable<Integer> {

    /** The collection names of the document a machine-readable run prints. */
    private static final String PROJECTS = "projects";
    private static final String PLANS = "plans";
    private static final String EPICS = "epics";
    private static final String NEEDS = "needs";

    /** The field that names the project a plan or an epic was read from. */
    private static final String PROJECT_ID = "project_id";

    /** The verb the refusals of this command name. */
    private static final String VERB = "plans";

    /** The project id that names every project, as {@code status --project} reads it. */
    private static final String ALL_PROJECTS = ".";

    /**
     * The document a machine-readable run prints when no runtime answers: the four collections,
     * empty, so a script needs no special case for a stopped runtime (Q-26 of 2026-12-08).
     */
    static final String NOT_RUNNING_JSON =
                        "{\"running\":false,\"projects\":[],\"plans\":[],\"epics\":[],\"needs\":[]}";

    private final OperatorContext context;

    @Spec
    CommandSpec spec = CommandSpec.create();

    @Option(names = "--json", descriptionKey = "operator.json.option.plans",
                        description = "Prints the overview as JSON; with --ended, the ended work as JSON.")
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

    @Option(names = "--ended", description = "Show ended work")
    boolean ended;

    PlansCommand(OperatorContext context) {
        this.context = Objects.requireNonNull(context, "context");
    }

    @Override
    public Integer call() throws IOException {
        var out = spec.commandLine().getOut();
        if (json) {
            // A machine-readable run never opens a terminal: the document is the whole output, the
            // ended one included, which the status command prints.
            return ended ? runStatus() : printOverviewJson(out);
        }
        return runPrinted(out);
    }

    /**
     * Runs the printed paths: the full-screen view where the terminal allows it, else the status
     * tree.
     *
     * @param out the command's output
     * @return the exit code
     */
    private int runPrinted(PrintWriter out) throws IOException {
        Terminal terminal = null;
        try {
            terminal = context.createTerminal();
        } catch (IOException _) {
            // terminal unavailable
        }
        var ownsTerminal = terminal != null && context.ownsTerminal(terminal);
        var lendsTerminal = terminal != null;
        if (lendsTerminal) {
            context.useTerminal(terminal);
        }

        try {
            // A terminal that cannot be opened is no terminal to draw on: the tree is printed with that reason.
            var availability = terminal == null
                                ? FullScreenAvailability.refused(FullScreenAvailability.Reason.NON_INTERACTIVE)
                                : TuiScreenDriver.availability(context, terminal,
                                TuiLayout.needed(TuiLayout.View.OVERVIEW));
            boolean canOpen = !json && terminal != null && availability.available();

            if (canOpen) {
                return runFullScreenApp(out, terminal);
            }

            if (!json) {
                TuiScreenDriver.printUnavailable(context, spec.commandLine().getErr(), availability,
                                    TuiLayout.View.OVERVIEW, terminal == null ? 0 : terminal.getColumns());
            }
            return delegateToStatus();
        } finally {
            if (lendsTerminal) {
                try {
                    context.clearTerminal(terminal);
                } catch (IllegalStateException _) {
                    // Scope already cleared
                }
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
     * Prints the running work as one document: the projects, their plans and epics, and what needs
     * the operator, in the order the runtime serves them
     * ({@code doc/design/terminal-client/15-overview.adoc}, Two Ways).
     *
     * @param out the command's output
     * @return the exit code
     */
    private int printOverviewJson(PrintWriter out) throws IOException {
        var runtimeRecord = RuntimeRecord.read(context.paths().runtimeRecord());
        if (runtimeRecord.isEmpty() || !runtimeRecord.get().processAlive()) {
            return printNotRunning(out);
        }

        List<ProjectSummary> projects;
        List<Map<String, Object>> plans = new ArrayList<>();
        List<Map<String, Object>> epics = new ArrayList<>();
        List<NeedsOperatorItem> needs;
        try {
            var runtime = context.runtime(false);
            projects = fetchProjects(runtime);
            for (var selected : projects) {
                var detail = fetchDetail(runtime, selected.projectId());
                // The document concatenates every project's detail, and a plan_id may occur in two
                // projects: each entry names the project it was read from, or a consumer cannot
                // tell them apart.
                detail.plans().forEach(plan -> plans.add(namesProject(plan.toMap(), selected.projectId())));
                detail.epics().forEach(epic -> epics.add(namesEpic(epic.toMap(), selected.projectId())));
            }
            needs = fetchNeeds(runtime);
        } catch (RuntimeUnavailableException _) {
            return printNotRunning(out);
        }

        var document = new LinkedHashMap<String, Object>();
        document.put(PROJECTS, projects.stream().map(ProjectSummary::toMap).toList());
        document.put(PLANS, plans);
        document.put(EPICS, epics);
        document.put(NEEDS, needs.stream().map(NeedsOperatorItem::toMap).toList());
        out.println(JsonTree.write(document));
        out.flush();
        return 0;
    }

    /**
     * @param entry     one plan's or epic's map
     * @param projectId the project the entry was read from
     * @return the entry, naming the project it belongs to
     */
    private static Map<String, Object> namesProject(Map<String, Object> entry, String projectId) {
        entry.put(PROJECT_ID, projectId);
        return entry;
    }

    /**
     * Names the project on an epic and on the plans it nests, so no {@code plans} entry in the
     * document is without one.
     *
     * @param epic      the epic's map
     * @param projectId the project the epic was read from
     * @return the epic, naming the project on itself and on every nested plan
     */
    private static Map<String, Object> namesEpic(Map<String, Object> epic, String projectId) {
        namesProject(epic, projectId);
        if (epic.get(PLANS) instanceof List<?> nested) {
            var named = new ArrayList<Object>();
            for (var entry : nested) {
                if (entry instanceof Map<?, ?> plan) {
                    var copy = new LinkedHashMap<String, Object>();
                    plan.forEach((key, value) -> copy.put(String.valueOf(key), value));
                    named.add(namesProject(copy, projectId));
                } else {
                    named.add(entry);
                }
            }
            epic.put(PLANS, named);
        }
        return epic;
    }

    /**
     * @param out the command's output
     * @return the exit code of a run that finds no runtime to read
     */
    private static int printNotRunning(PrintWriter out) {
        out.println(NOT_RUNNING_JSON);
        out.flush();
        return 0;
    }

    /**
     * @param runtime the runtime to read
     * @return the projects the run prints, in the runtime's order
     */
    private List<ProjectSummary> fetchProjects(RuntimeClient runtime) throws IOException {
        var response = runtime.send(HttpRequest.get("/api/v1/projects"));
        if (response.status() != 200) {
            throw new OperatorRefusedException(VERB, response);
        }
        return ProjectOverviewResponse.fromJson(response.bodyText()).projects().stream()
                            .filter(this::keeps)
                            .toList();
    }

    /**
     * @param runtime   the runtime to read
     * @param projectId the project whose plans and epics are read
     * @return the project's detail
     */
    private static ProjectDetailResponse fetchDetail(RuntimeClient runtime, String projectId) throws IOException {
        var response = runtime.send(HttpRequest.get(StatusCommand.projectPath(projectId)));
        if (response.status() != 200) {
            throw new OperatorRefusedException(VERB, response);
        }
        return ProjectDetailResponse.fromJson(response.bodyText());
    }

    /**
     * Reads every page of what waits, so a document is never a silent cut of one page.
     *
     * @param runtime the runtime to read
     * @return the items the run prints, in the runtime's order
     */
    private List<NeedsOperatorItem> fetchNeeds(RuntimeClient runtime) throws IOException {
        var items = new ArrayList<NeedsOperatorItem>();
        var pageNumber = 1;
        while (true) {
            var page = fetchNeedsPage(runtime, pageNumber);
            page.items().stream().filter(this::keeps).forEach(items::add);
            if (!page.hasOlder() || pageNumber >= page.totalPages()) {
                return items;
            }
            pageNumber++;
        }
    }

    /**
     * @param runtime    the runtime to read
     * @param pageNumber the page to read, 1-based
     * @return the page of what waits
     */
    private static NeedsOperatorPage fetchNeedsPage(RuntimeClient runtime, int pageNumber) throws IOException {
        var path = pageNumber <= 1 ? MachineApiPaths.NEEDS_OPERATOR
                            : MachineApiPaths.NEEDS_OPERATOR + "?page=" + pageNumber;
        var response = runtime.send(HttpRequest.get(path));
        if (response.status() != 200) {
            throw new OperatorRefusedException(VERB, response);
        }
        return NeedsOperatorPage.fromJson(response.bodyText());
    }

    /**
     * @param summary a project of the overview
     * @return whether the run prints that project
     */
    private boolean keeps(ProjectSummary summary) {
        return project == null || ALL_PROJECTS.equals(project) || project.equals(summary.projectId());
    }

    /**
     * @param item one item of what waits
     * @return whether the run prints that item, which an asked project never narrows to the
     *         machine's own items
     */
    private boolean keeps(NeedsOperatorItem item) {
        if (project == null || ALL_PROJECTS.equals(project)) {
            return true;
        }
        return item.project() != null && project.equals(item.project().id());
    }

    private int runFullScreenApp(PrintWriter out, Terminal terminal) throws IOException {
        String effectiveBy = byEpic ? "epic" : by;
        var app = new OverviewFullScreenApp(context, terminal, project, effectiveBy, ended);
        var result = app.run(out);
        if (app.interrupted()) {
            return StartPrompt.EXIT_INTERRUPTED;
        }
        if (result != TuiScreenDriver.Result.TOO_NARROW && result != TuiScreenDriver.Result.TOO_SMALL) {
            return 0;
        }

        // The terminal became too narrow or too short after opening: app.run(out) wrote the
        // catalogue line naming the reason to terminal.writer().
        return runStatusFallback(terminal);
    }

    private int runStatusFallback(Terminal terminal) throws IOException {
        terminal.writer().flush();
        return delegateToStatus();
    }

    private int delegateToStatus() throws IOException {
        // A machine-readable run is never the plan view's human tree: the status command carries
        // every --json path, the ended document included, and needs no project overview to print it.
        if (json) {
            return runStatus();
        }
        boolean overviewAvailable;
        try {
            overviewAvailable = context.runtime(false).send(HttpRequest.get("/api/v1/projects")).status() == 200;
        } catch (IOException _) {
            overviewAvailable = false;
        }

        if (overviewAvailable) {
            return runStatus();
        }

        var planCmd = new PlanCommand(context);
        planCmd.spec = this.spec;
        return planCmd.call();
    }

    /**
     * @return the exit code of the status command, carrying this command's own options
     * @throws IOException if the status command cannot print
     */
    private int runStatus() throws IOException {
        var statusCmd = new StatusCommand(context);
        statusCmd.spec = this.spec;
        statusCmd.json = this.json;
        statusCmd.project = this.project;
        statusCmd.by = this.by;
        statusCmd.byEpic = this.byEpic;
        statusCmd.ended = this.ended;
        return statusCmd.call();
    }
}
