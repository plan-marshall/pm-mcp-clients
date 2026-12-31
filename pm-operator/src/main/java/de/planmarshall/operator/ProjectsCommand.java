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
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Callable;
import org.jline.terminal.Terminal;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.display.Display;
import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.project.BeingAddedProject;
import de.planmarshall.api.project.EnrolledProject;
import de.planmarshall.api.project.ProjectExplorer;
import de.planmarshall.operator.overview.OverviewFullScreenApp;
import de.planmarshall.operator.overview.OverviewFullScreenApp.InitialSelection;
import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.Style;
import de.planmarshall.operator.tui.TuiLayout;
import de.planmarshall.operator.tui.TuiScreenDriver;

import picocli.CommandLine.Command;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Option;
import picocli.CommandLine.Spec;

/**
 * {@code pm-operator projects [--list] [--filter <text>]}: lists enrolled projects (01-commands.adoc#commands,
 * 17-projects.adoc).
 */
@Command(name = "projects", description = "Explores and lists projects on this machine.")
@OperatorVerb
@ReadVerb
public final class ProjectsCommand implements Callable<Integer> {

    private static final String KEY_COUNT = "count";

    /** The cells of the name column of the printed list. */
    private static final int NAME_COLUMN = 18;

    private final OperatorContext context;

    @Spec
    CommandSpec spec = CommandSpec.create();

    @Option(names = "--list", description = "Prints the projects list into the terminal scrollback.")
    boolean list;

    @Option(names = {"-f", "--filter"}, description = "Filter projects by name or ID.")
    @Nullable
    String filter;

    @Option(names = "--json", descriptionKey = "operator.json.option.projects",
                        description = "Prints the projects list as JSON; never opens the explorer.")
    boolean json;

    /** The project whose actions the explorer opens with, or {@code null} for its root. */
    private final @Nullable String project;

    ProjectsCommand(OperatorContext context) {
        this(context, null);
    }

    /**
     * @param context the operator context
     * @param project the project whose actions the explorer opens with, or {@code null} for its root
     */
    ProjectsCommand(OperatorContext context, @Nullable String project) {
        this.context = Objects.requireNonNull(context, "context");
        this.project = project;
    }

    @Override
    public Integer call() throws IOException {
        if (json) {
            return printListJson();
        }
        if (!list && (filter == null || filter.isBlank())) {
            var code = runInteractiveExplorer();
            if (code != null) {
                return code;
            }
        }
        return printList();
    }

    /**
     * Prints the runtime's projects document, passed through (Q-26 of 2026-12-08).
     *
     * @return the exit code
     * @throws IOException when the runtime cannot be read
     */
    private int printListJson() throws IOException {
        var response = context.runtime(true).send(HttpRequest.get("/api/v1/projects"));
        if (response.status() != 200) {
            throw new OperatorRefusedException("projects", response);
        }
        var out = spec.commandLine().getOut();
        out.println(response.bodyText());
        out.flush();
        return 0;
    }

    private @Nullable Integer runInteractiveExplorer() throws IOException {
        var terminal = openTerminal();
        if (terminal == null) {
            return null;
        }
        var ownsTerminal = context.ownsTerminal(terminal);
        context.useTerminal(terminal);
        try {
            var code = openExplorer(terminal);
            return code >= 0 ? code : null;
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

    private @Nullable Terminal openTerminal() {
        try {
            return context.createTerminal();
        } catch (IOException _) {
            // Without a terminal the scrollback list is the whole view.
            return null;
        }
    }

    /**
     * Opens the explorer when the terminal can draw it, or names why it cannot.
     *
     * @param terminal the terminal the console owns, or one this command created
     * @return the exit code the view ended with, or {@code -1} when it could not be drawn
     * @throws IOException when the view cannot be drawn
     */
    private int openExplorer(Terminal terminal) throws IOException {
        var availability = TuiScreenDriver.availability(context, terminal,
                            TuiLayout.needed(TuiLayout.View.PROJECTS));
        if (!availability.available()) {
            TuiScreenDriver.printUnavailable(context, spec.commandLine().getErr(), availability,
                                TuiLayout.View.PROJECTS, terminal.getColumns());
            return -1;
        }
        var app = new OverviewFullScreenApp(context, terminal, InitialSelection.explorer(project),
                            context.clock(), new OverviewStateStore(context.stateDirectory()),
                            context.noticeBuffer());
        var result = app.run(spec.commandLine().getOut());
        if (result == TuiScreenDriver.Result.TOO_NARROW || result == TuiScreenDriver.Result.TOO_SMALL) {
            return -1;
        }
        return app.interrupted() ? StartPrompt.EXIT_INTERRUPTED : 0;
    }

    private int printList() throws IOException {
        var response = context.runtime(true).send(HttpRequest.get("/api/v1/projects"));
        var out = spec.commandLine().getOut();
        if (response.status() == 200) {
            var explorer = parseExplorer(response.body());
            renderExplorer(out, explorer, filter, context.clientEnvironment().locale(), context.clock(),
                                OperatorStyle.of(context));
        } else {
            throw new OperatorRefusedException("projects", response);
        }
        out.flush();
        return 0;
    }

    private static ProjectExplorer parseExplorer(byte[] body) throws IOException {
        var parsed = JsonTree.parse(body);
        return switch (parsed) {
            case Map<?, ?> map -> {
                @SuppressWarnings("unchecked")
                var m = (Map<String, Object>) map;
                yield ProjectExplorer.fromMap(m);
            }
            case List<?> items -> {
                var all = new ArrayList<EnrolledProject>();
                var favs = new ArrayList<EnrolledProject>();
                for (var item : items) {
                    if (item instanceof Map<?, ?> itemMap) {
                        @SuppressWarnings("unchecked")
                        var m = (Map<String, Object>) itemMap;
                        var p = EnrolledProject.fromMap(m);
                        all.add(p);
                        if (p.isFavourite()) {
                            favs.add(p);
                        }
                    }
                }
                yield new ProjectExplorer(favs, List.of(), all, List.of());
            }
            default -> new ProjectExplorer(List.of(), List.of(), List.of(), List.of());
        };
    }

    private static void renderExplorer(PrintWriter out, ProjectExplorer explorer, @Nullable String filter, String locale,
                        Clock clock, Style style) {
        if (explorer.allProjects().isEmpty() && explorer.beingAdded().isEmpty() && explorer.favourites().isEmpty()) {
            out.println(style.paint(Style.Role.MUTED,
                                MessageCatalogue.format(locale, "project.explorer.empty", Map.of())));
            return;
        }

        var title = MessageCatalogue.format(locale, "project.explorer.title", Map.of());
        out.println(style.paint(Style.Role.PLACE, title));
        // The rule is as wide as the title it underlines: no line of a print has a fixed width.
        out.println(style.paint(Style.Role.MUTED, Glyphs.RULE.repeat(TuiLayout.displayWidth(title))));

        // As soon as one row carries a mark, a row without one keeps that column empty.
        var unmarked = explorer.allProjects().stream()
                            .map(EnrolledProject::mark)
                            .filter(Objects::nonNull)
                            .findFirst()
                            .map(mark -> " ".repeat(mark.bracketed().length() + 1))
                            .orElse("");

        if (filter != null && !filter.isBlank()) {
            renderFiltered(out, explorer.allProjects(), filter, locale, clock, style, unmarked);
            return;
        }

        renderBeingAdded(out, explorer.beingAdded(), locale, style);
        renderFavourites(out, explorer.favourites(), locale, clock, style, unmarked);
        renderRecent(out, explorer.recent(), locale, clock, style, unmarked);
        renderAll(out, explorer.allProjects(), locale, clock, style, unmarked);
    }

    private static void renderFiltered(PrintWriter out, List<EnrolledProject> allProjects, String filter, String locale,
                        Clock clock, Style style, String unmarked) {
        var query = filter.trim().toLowerCase(Locale.ROOT);
        var matches = allProjects.stream()
                            .filter(p -> p.projectId().toLowerCase(Locale.ROOT).contains(query)
                                                || p.displayName().toLowerCase(Locale.ROOT).contains(query))
                            .toList();
        if (matches.isEmpty()) {
            out.println(style.paint(Style.Role.MUTED, MessageCatalogue.format(locale, "project.explorer.no_matches",
                                Map.of("filter", OutputSafety.stripControlSequences(filter)))));
        } else {
            out.println(style.paint(Style.Role.PLACE, MessageCatalogue.format(locale, "project.explorer.matches", Map.of(
                                "filter", OutputSafety.stripControlSequences(filter), KEY_COUNT, matches.size()))));
            for (var p : matches) {
                printProjectRow(out, p, locale, clock, style, unmarked);
            }
        }
    }

    private static void renderBeingAdded(PrintWriter out, List<BeingAddedProject> beingAdded, String locale,
                        Style style) {
        if (beingAdded.isEmpty()) {
            return;
        }
        out.println(style.paint(Style.Role.PLACE, MessageCatalogue.format(locale, "project.adding.title", Map.of())));
        for (var b : beingAdded) {
            var safePath = OutputSafety.stripControlSequences(b.checkoutPath());
            var safeStep = OutputSafety.stripControlSequences(b.currentStep());
            var row = MessageCatalogue.format(locale, "project.adding.row", Map.of(
                                "path", safePath, "step", safeStep,
                                "done", b.stepNumber(), "total", b.totalSteps()));
            int pathIndex = row.indexOf(safePath);
            int searchFrom = pathIndex >= 0 ? pathIndex + safePath.length() : 0;
            int stepStart = row.indexOf(safeStep, searchFrom);
            var painted = stepStart >= 0
                                ? row.substring(0, stepStart) + style.paint(Style.Role.RUNNING, row.substring(stepStart))
                                : row;
            out.println("    " + painted);
        }
    }

    private static void renderFavourites(PrintWriter out, List<EnrolledProject> favourites, String locale, Clock clock,
                        Style style, String unmarked) {
        if (favourites.isEmpty()) {
            return;
        }
        out.println(style.paint(Style.Role.PLACE,
                            MessageCatalogue.format(locale, "project.explorer.favourites", Map.of())));
        for (var p : favourites) {
            printProjectRow(out, p, locale, clock, style, unmarked);
        }
    }

    private static void renderRecent(PrintWriter out, List<EnrolledProject> recent, String locale, Clock clock,
                        Style style, String unmarked) {
        if (recent.isEmpty()) {
            return;
        }
        out.println(style.paint(Style.Role.PLACE,
                            MessageCatalogue.format(locale, "project.explorer.recent", Map.of())));
        for (var p : recent) {
            printProjectRow(out, p, locale, clock, style, unmarked);
        }
    }

    private static void renderAll(PrintWriter out, List<EnrolledProject> allProjects, String locale, Clock clock,
                        Style style, String unmarked) {
        if (allProjects.isEmpty()) {
            return;
        }
        var allTitle = MessageCatalogue.format(locale, "project.explorer.all", Map.of());
        var byName = MessageCatalogue.format(locale, "project.explorer.by_name", Map.of());
        out.println(style.paint(Style.Role.PLACE, allTitle + " (" + byName + ")"));
        for (var p : allProjects) {
            printProjectRow(out, p, locale, clock, style, unmarked);
        }
    }

    private static void printProjectRow(PrintWriter out, EnrolledProject project, String locale, Clock clock,
                        Style style, String unmarked) {
        // The identity mark leads the row, before the favourite star (17-projects.adoc#explorer).
        var identity = project.mark() == null ? unmarked : project.mark().bracketed() + " ";
        var favourite = project.isFavourite() ? Glyphs.STAR + " " : "  ";
        var name = OutputSafety.stripControlSequences(project.displayName());
        var readiness = switch (project.readiness()) {
            case READY -> style.paint(Style.Role.DONE, MessageCatalogue.format(locale, "project.state.ready", Map.of()));
            case RELEASED -> style.paint(Style.Role.MUTED,
                                MessageCatalogue.format(locale, "project.state.released", Map.of()));
            case SETUP_NEEDS -> style.paint(Style.Role.ATTENTION,
                                MessageCatalogue.format(locale, "project.state.setup_needs", Map.of("need",
                                                    project.setupNeedsSummary() != null
                                                                        ? OutputSafety.stripControlSequences(project.setupNeedsSummary())
                                                                        : MessageCatalogue.format(locale, "project.state.setup", Map.of()))));
        };

        var sb = new StringBuilder();
        sb.append("  ").append(identity).append(favourite).append(AsciiOutput.pad(out, name, NAME_COLUMN)).append("   ")
                            .append(readiness);

        if (project.needsOperatorCount() > 0) {
            sb.append("   ").append(style.paint(Style.Role.ATTENTION,
                                MessageCatalogue.format(locale, "project.explorer.needs_you",
                                                    Map.of(KEY_COUNT, project.needsOperatorCount()))));
        }

        var work = new ArrayList<String>();
        if (project.activePlansCount() > 0) {
            work.add(MessageCatalogue.format(locale, "project.explorer.plans_count",
                                Map.of(KEY_COUNT, project.activePlansCount())));
        }
        if (project.activeEpicsCount() > 0) {
            work.add(MessageCatalogue.format(locale, "project.explorer.epics_count",
                                Map.of(KEY_COUNT, project.activeEpicsCount())));
        }
        if (!work.isEmpty()) {
            sb.append("   ").append(style.paint(Style.Role.MUTED, String.join(Glyphs.SEP, work)));
        }

        if (project.lastActive() != null) {
            sb.append("   ").append(style.paint(Style.Role.MUTED, formatRelativeTime(locale, project.lastActive(), clock)));
        }

        out.println(sb.toString().stripTrailing());
    }

    /**
     * Renders a project's last activity as the age the display rule gives it, in the interface
     * language.
     *
     * @param locale  the interface locale
     * @param instant the last activity, or {@code null}
     * @param clock   the clock "now" means, the context's
     * @return the age, or an empty string for {@code null}
     */
    public static String formatRelativeTime(String locale, @Nullable Instant instant, Clock clock) {
        return Display.time(locale, instant, clock);
    }
}
