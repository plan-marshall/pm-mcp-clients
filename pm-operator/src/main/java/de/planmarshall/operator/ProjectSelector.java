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
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;
import org.jline.reader.LineReader;
import org.jline.terminal.Terminal;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.project.EnrolledProject;
import de.planmarshall.api.project.ProjectExplorer;
import de.planmarshall.api.project.ProjectReadiness;
import de.planmarshall.api.resource.ApiErrorCode;
import de.planmarshall.operator.dialogue.ChoicePrompt;
import de.planmarshall.operator.dialogue.LineReaders;
import de.planmarshall.operator.dialogue.PromptKeys;
import de.planmarshall.operator.overview.OverviewFormatting;

/**
 * Resolves {@code --project ?} (and {@code --project} without a value) before picocli parses the
 * verb ({@code doc/design/terminal-client/02-levels.adoc#addressing}): it shows the explorer's
 * projects, favourites first, and replaces the question with the chosen project id.
 *
 * <p>It runs in {@link PmOperator#execute} for every verb that names {@code --project}, so a verb
 * implements the selector once and nowhere repeats it. In the console {@link PmConsole} passes its
 * own {@link LineReader}; outside it the selector reads from the context's terminal.
 */
public final class ProjectSelector {

    private static final String OPTION = "--project";
    private static final String OPTION_PREFIX = "--project=";
    private static final String PLAN_OPTION = "--plan";
    private static final String PROJECT_LABEL = "project";
    private static final String PLAN_OPTION_PREFIX = "--plan=";
    private static final String DOT = ".";
    private static final String GIT_MARKER = ".git";
    private static final String QUESTION = "?";
    private static final int NEEDS_INPUT_CODE = 3;
    private static final int FAILURE_CODE = 1;

    private ProjectSelector() {
    }

    /**
     * What {@link PmOperator#execute} does next.
     *
     * @param args     the arguments to parse, with the selector resolved
     * @param exitCode the exit code to return when {@code proceed} is {@code false}
     * @param proceed  {@code true} to continue parsing the verb
     */
    public record Outcome(List<String> args, int exitCode, boolean proceed) {

        /**
         * @param args the arguments to parse
         * @return an outcome that continues
         */
        public static Outcome proceeding(List<String> args) {
            return new Outcome(List.copyOf(args), 0, true);
        }

        /**
         * @param exitCode the code to return
         * @return an outcome that stops the verb
         */
        public static Outcome stopping(int exitCode) {
            return new Outcome(List.of(), exitCode, false);
        }
    }

    /**
     * @param context the operator context
     * @param out     standard output
     * @param err     standard error
     * @param args    the arguments of the verb
     * @return whether to parse the verb and with which arguments
     */
    public static Outcome rewrite(OperatorContext context, PrintWriter out, PrintWriter err, String[] args) {
        return rewrite(context, out, err, args, null);
    }

    /**
     * @param context the operator context
     * @param out     standard output
     * @param err     standard error
     * @param args    the arguments of the verb
     * @param reader  the console's reader, or {@code null} to read from the context's terminal
     * @return whether to parse the verb and with which arguments
     */
    public static Outcome rewrite(OperatorContext context, PrintWriter out, PrintWriter err, String[] args,
                        @Nullable LineReader reader) {
        Objects.requireNonNull(context, "context");
        Objects.requireNonNull(out, "out");
        Objects.requireNonNull(err, "err");
        Objects.requireNonNull(args, "args");
        var locale = context.clientEnvironment().locale();
        // Only a line the selector answers is read a second time for its flags.
        var machineReadable = (takesOver(args) || projectDotGiven(args)) && PmOperator.machineReadable(context, args);
        String[] current = args;
        if (asksForProject(current)) {
            if (!mayAsk(context, current, machineReadable)) {
                // A machine-readable run never opens the selector: a choice would be human text beside
                // (or instead of) the one document, so it stops here like a run given --no-input.
                refuse(err, locale, machineReadable,
                                    MessageCatalogue.format(locale, "operator.projects.select.no_input", Map.of()));
                return Outcome.stopping(NEEDS_INPUT_CODE);
            }
            var projects = fetch(context, out, err, false);
            if (projects == null) {
                return Outcome.stopping(FAILURE_CODE);
            }
            if (projects.isEmpty()) {
                // Nothing to choose stops the verb with a failure: its line goes to stderr like the
                // selector's other refusals.
                err.println(OperatorStyle.refused(MessageCatalogue.format(locale, "project.explorer.empty", Map.of())));
                err.flush();
                return Outcome.stopping(FAILURE_CODE);
            }
            printList(out, locale, projects);
            var decision = choose(context, err, locale, projects, reader);
            if (!decision.proceed()) {
                return Outcome.stopping(decision.exitCode());
            }
            current = replace(current, OPTION, OPTION_PREFIX, decision.project().projectId())
                                .toArray(String[]::new);
        } else if (projectDotGiven(current)) {
            var resolved = resolveDot(context, err, current, locale, machineReadable);
            if (!resolved.proceed()) {
                return resolved;
            }
            current = resolved.args().toArray(String[]::new);
        }
        if (asksForPlan(current)) {
            return selectPlan(context, out, err, current, locale, machineReadable, reader);
        }
        return Outcome.proceeding(List.of(current));
    }

    /**
     * @param args the arguments of the verb
     * @return whether {@link #rewrite} answers the line before the verb does: it finds the project or the
     *         plan at the runtime, or refuses the line because it may not ask for them
     */
    static boolean takesOver(String[] args) {
        return namesProject(args) || asksForPlan(args);
    }

    /**
     * Prints a refusal of the selector itself: the one {@code ✗} line, or on a machine-readable run
     * the error document, so the error stream of a {@code --json} run carries no human sentence.
     */
    private static void refuse(PrintWriter err, String locale, boolean machineReadable, String line) {
        if (machineReadable) {
            RefusalRenderer.renderJson(err, locale, new OperatorRefusedException(line));
        } else {
            err.println(OperatorStyle.refused(line));
        }
        err.flush();
    }

    /** A machine-readable run, one without a terminal and one given {@code --no-input} are never asked. */
    private static boolean mayAsk(OperatorContext context, String[] args, boolean machineReadable) {
        return !machineReadable && context.isInteractiveTerminal() && !PmOperator.noInput(context, args);
    }

    /**
     * Resolves {@code --project .} to the enrolled project that contains the working directory, found
     * by the directory's git top level, or stops with the refusal {@code project_not_enrolled}.
     */
    private static Outcome resolveDot(OperatorContext context, PrintWriter err, String[] args, String locale,
                        boolean machineReadable) {
        var projects = fetch(context, new PrintWriter(new StringWriter()), err, machineReadable);
        if (projects == null) {
            return Outcome.stopping(FAILURE_CODE);
        }
        var resolved = matchWorkingDirectory(projects, context.workingDirectory());
        if (resolved == null) {
            if (machineReadable) {
                RefusalRenderer.renderJson(err, locale,
                                    new OperatorRefusedException(PROJECT_LABEL, ApiErrorCode.PROJECT_NOT_ENROLLED));
            } else {
                RefusalRenderer.render(err, context, ApiErrorCode.PROJECT_NOT_ENROLLED);
            }
            err.flush();
            return Outcome.stopping(FAILURE_CODE);
        }
        return Outcome.proceeding(replace(args, OPTION, OPTION_PREFIX, resolved));
    }

    /**
     * The project of a verb called without {@code --project}: the one {@code --project .} names.
     *
     * @param context the operator context
     * @param err     the error output the refusal is printed on
     * @return the project's id, or {@code null} when it cannot be told; the refusal is printed
     */
    static @Nullable String ofWorkingDirectory(OperatorContext context, PrintWriter err) {
        var projects = fetch(context, new PrintWriter(new StringWriter()), err, false);
        if (projects == null) {
            return null;
        }
        var resolved = matchWorkingDirectory(projects, context.workingDirectory());
        if (resolved == null) {
            RefusalRenderer.render(err, context, ApiErrorCode.PROJECT_NOT_ENROLLED);
            err.flush();
        }
        return resolved;
    }

    /**
     * @param projects the enrolled projects
     * @return the id of the enrolled project whose id names the working directory's git top level, or
     *         {@code null} when the working directory is not inside a git repository or names no
     *         enrolled project
     */
    static @Nullable String matchWorkingDirectory(List<EnrolledProject> projects, Path workingDirectory) {
        var top = gitTopLevel(workingDirectory);
        if (top == null || top.getFileName() == null) {
            return null;
        }
        var name = top.getFileName().toString();
        return projects.stream()
                            .filter(project -> matchesDirectoryName(project, name))
                            .map(EnrolledProject::projectId)
                            .findFirst()
                            .orElse(null);
    }

    private static boolean matchesDirectoryName(EnrolledProject project, String name) {
        if (project.projectId().equalsIgnoreCase(name)
                            || project.displayName().equalsIgnoreCase(name)) {
            return true;
        }
        return remoteBasename(project.remoteUrl()).map(name::equalsIgnoreCase).orElse(false);
    }

    private static Optional<String> remoteBasename(@Nullable String remoteUrl) {
        if (remoteUrl == null || remoteUrl.isBlank()) {
            return Optional.empty();
        }
        var trimmed = remoteUrl.strip();
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        var slash = Math.max(trimmed.lastIndexOf('/'), trimmed.lastIndexOf(':'));
        var base = slash >= 0 ? trimmed.substring(slash + 1) : trimmed;
        if (base.endsWith(".git")) {
            base = base.substring(0, base.length() - 4);
        }
        return base.isBlank() ? Optional.empty() : Optional.of(base);
    }

    /**
     * @param start the directory to start from
     * @return the main checkout's git top level for {@code start}, found by walking up to the directory
     *         that holds {@code .git}: a directory in a main checkout, or a git pointer file in a
     *         linked worktree whose common git directory names the main checkout; {@code null} when no
     *         parent holds one
     */
    static @Nullable Path gitTopLevel(Path start) {
        var current = start.toAbsolutePath().normalize();
        while (current != null) {
            var marker = current.resolve(GIT_MARKER);
            if (Files.exists(marker)) {
                if (Files.isRegularFile(marker)) {
                    var main = mainCheckoutOfLinkedWorktree(marker);
                    if (main != null) {
                        return main;
                    }
                }
                return current;
            }
            current = current.getParent();
        }
        return null;
    }

    private static @Nullable Path mainCheckoutOfLinkedWorktree(Path gitFile) {
        try {
            var text = Files.readString(gitFile, StandardCharsets.UTF_8).strip();
            if (!text.startsWith("gitdir:")) {
                return null;
            }
            var gitDirText = text.substring("gitdir:".length()).strip();
            var gitDir = Path.of(gitDirText);
            if (!gitDir.isAbsolute()) {
                gitDir = gitFile.getParent().resolve(gitDir);
            }
            gitDir = gitDir.normalize();
            var commonFile = gitDir.resolve("commondir");
            Path common;
            if (Files.isRegularFile(commonFile)) {
                common = gitDir.resolve(Files.readString(commonFile, StandardCharsets.UTF_8).strip()).normalize();
            } else if (gitDir.getParent() != null && "worktrees".equals(String.valueOf(gitDir.getParent().getFileName()))) {
                common = gitDir.getParent().getParent();
            } else {
                common = gitDir;
            }
            if (common.getFileName() != null && ".git".equals(common.getFileName().toString())) {
                return common.getParent();
            }
            return null;
        } catch (IOException | InvalidPathException _) {
            return null;
        }
    }

    private static Outcome selectPlan(OperatorContext context, PrintWriter out, PrintWriter err, String[] args,
                        String locale, boolean machineReadable, @Nullable LineReader reader) {
        if (machineReadable || !context.isInteractiveTerminal() || PmOperator.noInput(context, args)) {
            refuse(err, locale, machineReadable,
                                MessageCatalogue.format(locale, "operator.plan.select.no_input", Map.of()));
            return Outcome.stopping(NEEDS_INPUT_CODE);
        }
        var projectFilter = optionValue(args, OPTION, OPTION_PREFIX);
        var plans = fetchPlans(context, err, locale, projectFilter);
        if (plans == null) {
            return Outcome.stopping(FAILURE_CODE);
        }
        if (plans.isEmpty()) {
            err.println(OperatorStyle.refused(MessageCatalogue.format(locale, "operator.plan.select.empty", Map.of())));
            err.flush();
            return Outcome.stopping(FAILURE_CODE);
        }
        printPlanList(out, locale, plans);
        var decision = choosePlan(context, err, locale, plans, reader);
        if (!decision.proceed()) {
            return Outcome.stopping(decision.exitCode());
        }
        return Outcome.proceeding(replace(args, PLAN_OPTION, PLAN_OPTION_PREFIX,
                            Objects.requireNonNull(decision.planId(), "planId")));
    }

    /**
     * One live plan the selector offers.
     *
     * @param id      the plan id
     * @param project the plan's project
     * @param phase   the plan's phase
     * @param state   the plan's state
     */
    record PlanChoice(String id, String project, String phase, String state) {
    }

    private static @Nullable List<PlanChoice> fetchPlans(OperatorContext context, PrintWriter err, String locale,
                        @Nullable String projectFilter) {
        try {
            var response = context.runtime(true).send(HttpRequest.get("/api/v1/plans"));
            if (response.status() != 200) {
                RefusalRenderer.render(err, context, new OperatorRefusedException("plans", response));
                err.flush();
                return null;
            }
            var plans = parsePlans(response.bodyText());
            if (projectFilter == null || projectFilter.isBlank()) {
                return plans;
            }
            return plans.stream().filter(plan -> plan.project().equalsIgnoreCase(projectFilter)).toList();
        } catch (IOException failure) {
            err.println(OperatorStyle.refused(OutputSafety.stripControlSequences(OperatorRefusedException.screenText(failure, locale))));
            err.flush();
            return null;
        }
    }

    static List<PlanChoice> parsePlans(String body) throws IOException {
        var root = JsonTree.parse(body);
        List<?> list = List.of();
        if (root instanceof Map<?, ?> map && map.get("plans") instanceof List<?> plans) {
            list = plans;
        } else if (root instanceof List<?> plans) {
            list = plans;
        }
        var result = new ArrayList<PlanChoice>();
        for (var item : list) {
            if (item instanceof Map<?, ?> raw) {
                @SuppressWarnings("unchecked")
                var map = (Map<String, Object>) raw;
                var id = JsonTree.string(map, "id");
                if (id == null) {
                    id = JsonTree.string(map, "plan_id");
                }
                if (id == null || id.isBlank()) {
                    continue;
                }
                var planId = Objects.requireNonNull(id, "id");
                result.add(new PlanChoice(planId, textOrEmpty(map, PROJECT_LABEL),
                                    textOrEmpty(map, "phase"), textOrEmpty(map, "state")));
            }
        }
        return List.copyOf(result);
    }

    private static String textOrEmpty(Map<String, Object> map, String key) {
        var value = JsonTree.string(map, key);
        return value == null ? "" : value;
    }

    private static void printPlanList(PrintWriter out, String locale, List<PlanChoice> plans) {
        out.println(MessageCatalogue.format(locale, "operator.plan.select.title", Map.of()));
        for (int index = 0; index < plans.size(); index++) {
            var plan = plans.get(index);
            out.println("  " + (index + 1) + ") "
                                + AsciiOutput.pad(out, OutputSafety.stripControlSequences(plan.project()), 20) + " "
                                + AsciiOutput.pad(out, OutputSafety.stripControlSequences(plan.id()), 24) + " "
                                + OutputSafety.stripControlSequences(plan.phase()) + " "
                                + OutputSafety.stripControlSequences(plan.state()));
        }
        out.flush();
    }

    private static PlanDecision choosePlan(OperatorContext context, PrintWriter err, String locale,
                        List<PlanChoice> plans, @Nullable LineReader reader) {
        LineReader active = reader;
        Terminal terminal = null;
        if (active == null) {
            try {
                terminal = context.createTerminal();
            } catch (IOException _) {
                err.println(OperatorStyle.refused(MessageCatalogue.format(locale, "operator.plan.select.no_input", Map.of())));
                err.flush();
                return new PlanDecision(null, false, NEEDS_INPUT_CODE);
            }
            active = LineReaders.on(terminal);
        }
        try {
            return readPlanDecision(active, context, err, locale, plans);
        } finally {
            if (terminal != null && context.ownsTerminal(terminal)) {
                try {
                    terminal.close();
                } catch (IOException _) {
                    // The dialogue is over; a terminal that cannot be closed changes no answer.
                }
            }
        }
    }

    private static PlanDecision readPlanDecision(LineReader active, OperatorContext context, PrintWriter err,
                        String locale, List<PlanChoice> plans) {
        try {
            var chosen = parsePlanChoice(askChoice(active, context, err, locale, "operator.plan.select.prompt",
                                plans.size(), typed -> parsePlanChoice(typed, plans) != null), plans);
            return new PlanDecision(Objects.requireNonNull(chosen).id(), true, 0);
        } catch (StartPrompt.StartLeftException left) {
            return new PlanDecision(null, false, left.exitCode());
        }
    }

    /** Asks for a row of the list printed above: its number, or its name in the form {@code named} knows. */
    private static String askChoice(LineReader reader, OperatorContext context, PrintWriter err, String locale,
                        String question, int count, Predicate<String> named) {
        return StartPrompt.sharing(context, err, reader, locale).askOnce(PromptKeys.of(locale)
                                                .lead(MessageCatalogue.format(locale, question, Map.of()))
                                                .numbers(count).accepting(named),
                            "operator.dialogue.label.choice",
                            MessageCatalogue.format(locale, "operator.select.explain", Map.of()));
    }

    /**
     * The plan selector's decision.
     *
     * @param planId   the chosen plan id, or {@code null} when the selector does not proceed
     * @param proceed  {@code true} to continue parsing the verb
     * @param exitCode the code to return when it does not proceed
     */
    private record PlanDecision(@Nullable String planId, boolean proceed, int exitCode) {
    }

    static @Nullable PlanChoice parsePlanChoice(String text, List<PlanChoice> plans) {
        var answer = text.trim();
        try {
            int index = Integer.parseInt(answer);
            return index >= 1 && index <= plans.size() ? plans.get(index - 1) : null;
        } catch (NumberFormatException _) {
            return plans.stream().filter(plan -> plan.id().equals(answer)).findFirst().orElse(null);
        }
    }

    /**
     * @param explorer the explorer's report
     * @return the projects in the explorer's order: favourites, recent, then the rest
     */
    public static List<EnrolledProject> order(ProjectExplorer explorer) {
        Objects.requireNonNull(explorer, "explorer");
        var ordered = new ArrayList<EnrolledProject>();
        var seen = new HashSet<String>();
        append(ordered, seen, explorer.favourites());
        append(ordered, seen, explorer.recent());
        append(ordered, seen, explorer.allProjects());
        return List.copyOf(ordered);
    }

    /**
     * Reads the choice of the project selector in the operator's language: a number, an exact id,
     * or the leave key the prompt prints.
     *
     * @param locale   the interface locale
     * @param text     the operator's answer
     * @param projects the projects as they were printed
     * @return the chosen project, or {@code null} for _leave_
     */
    public static @Nullable EnrolledProject parseChoice(String locale, @Nullable String text,
                        List<EnrolledProject> projects) {
        if (text == null) {
            return null;
        }
        var answer = text.trim();
        if (answer.isEmpty() || ChoicePrompt.isLeave(locale, answer)) {
            return null;
        }
        try {
            int index = Integer.parseInt(answer);
            return index >= 1 && index <= projects.size() ? projects.get(index - 1) : null;
        } catch (NumberFormatException _) {
            return projects.stream().filter(project -> project.projectId().equals(answer)).findFirst().orElse(null);
        }
    }

    private static boolean asksForProject(String[] args) {
        return asksFor(args, OPTION, OPTION_PREFIX);
    }

    /**
     * @param args the arguments of the verb
     * @return whether the line leaves its project to the selector, by a question or as the working directory
     */
    static boolean namesProject(String[] args) {
        return projectDotGiven(args) || asksForProject(args);
    }

    /**
     * @param args the arguments of the verb
     * @return whether the line leaves its plan to the selector
     */
    static boolean asksForPlan(String[] args) {
        for (int index = 0; index < args.length; index++) {
            var arg = args[index];
            if ("--".equals(arg)) {
                return false;
            }
            if (PLAN_OPTION.equals(arg) && index + 1 < args.length && QUESTION.equals(args[index + 1])) {
                return true;
            }
            if (arg.startsWith(PLAN_OPTION_PREFIX) && QUESTION.equals(arg.substring(PLAN_OPTION_PREFIX.length()))) {
                return true;
            }
        }
        return false;
    }

    private static boolean asksFor(String[] args, String option, String prefix) {
        for (int index = 0; index < args.length; index++) {
            var arg = args[index];
            if ("--".equals(arg)) {
                return false;
            }
            if (isOptionAsking(args, index, option, prefix)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isOptionAsking(String[] args, int index, String option, String prefix) {
        var arg = args[index];
        if (option.equals(arg)) {
            if (index + 1 >= args.length) {
                return true;
            }
            var value = args[index + 1];
            return value.isBlank() || QUESTION.equals(value) || value.startsWith("-");
        }
        if (arg.startsWith(prefix)) {
            var value = arg.substring(prefix.length());
            return value.isBlank() || QUESTION.equals(value);
        }
        return false;
    }

    private static @Nullable String optionValue(String[] args, String option, String prefix) {
        for (int index = 0; index < args.length; index++) {
            var arg = args[index];
            if ("--".equals(arg)) {
                return null;
            }
            if (option.equals(arg) && index + 1 < args.length) {
                return args[index + 1];
            }
            if (arg.startsWith(prefix)) {
                return arg.substring(prefix.length());
            }
        }
        return null;
    }

    private static boolean projectDotGiven(String[] args) {
        for (int index = 0; index < args.length; index++) {
            var arg = args[index];
            if ("--".equals(arg)) {
                return false;
            }
            if (OPTION.equals(arg) && index + 1 < args.length && DOT.equals(args[index + 1])) {
                return true;
            }
            if (arg.startsWith(OPTION_PREFIX) && DOT.equals(arg.substring(OPTION_PREFIX.length()))) {
                return true;
            }
        }
        return false;
    }

    /**
     * The line as the parser would read it after the choice, before anything is asked: a project left out
     * stands as the question itself, so that what the parser still refuses is the line's own error.
     *
     * @param args the arguments of the verb
     * @return the arguments with a value for every option the selector supplies
     */
    static String[] asAnswered(String[] args) {
        return asksForProject(args) ? replace(args, OPTION, OPTION_PREFIX, QUESTION).toArray(String[]::new) : args;
    }

    private static List<String> replace(String[] args, String option, String prefix, String value) {
        var resolved = new ArrayList<String>(args.length);
        int index = 0;
        while (index < args.length) {
            var arg = args[index];
            if ("--".equals(arg)) {
                resolved.addAll(Arrays.asList(args).subList(index, args.length));
                break;
            }
            if (option.equals(arg)) {
                resolved.add(option);
                resolved.add(value);
                if (index + 1 < args.length && (QUESTION.equals(args[index + 1]) || args[index + 1].isBlank()
                                    || DOT.equals(args[index + 1]))) {
                    index++;
                }
            } else if (arg.startsWith(prefix)) {
                resolved.add(prefix + value);
            } else {
                resolved.add(arg);
            }
            index++;
        }
        return List.copyOf(resolved);
    }

    private static @Nullable List<EnrolledProject> fetch(OperatorContext context, PrintWriter out, PrintWriter err,
                        boolean machineReadable) {
        var locale = context.clientEnvironment().locale();
        try {
            var response = context.runtime(true).send(HttpRequest.get("/api/v1/projects"));
            if (response.status() != 200) {
                // The refusal of the projects read, with its cause, in the operator's locale.
                var refusal = new OperatorRefusedException("projects", response);
                if (machineReadable) {
                    RefusalRenderer.renderJson(err, locale, refusal);
                } else {
                    RefusalRenderer.render(err, context, refusal);
                }
                return null;
            }
            return order(ProjectExplorer.fromJson(response.bodyText()));
        } catch (IOException failure) {
            refuse(err, locale, machineReadable,
                                OutputSafety.stripControlSequences(OperatorRefusedException.screenText(failure, locale)));
            return null;
        }
    }

    private static void printList(PrintWriter out, String locale, List<EnrolledProject> projects) {
        out.println(MessageCatalogue.format(locale, "operator.projects.select.title", Map.of()));
        for (int index = 0; index < projects.size(); index++) {
            var project = projects.get(index);
            out.println("  " + (index + 1) + ") "
                                + AsciiOutput.pad(out, OverviewFormatting.marked(project.mark(),
                                OutputSafety.stripControlSequences(project.projectId())), 28)
                                + " " + readiness(locale, project));
        }
        out.flush();
    }

    /**
     * @param project  the chosen project, or {@code null} when the selector does not proceed
     * @param proceed  {@code true} to replace the question with the project
     * @param exitCode the code to return when it does not proceed
     */
    private record Decision(@Nullable EnrolledProject project, boolean proceed, int exitCode) {

        private static Decision chosen(EnrolledProject project) {
            return new Decision(Objects.requireNonNull(project, PROJECT_LABEL), true, 0);
        }

        private static Decision left(StartPrompt.StartLeftException left) {
            return new Decision(null, false, left.exitCode());
        }

        private static Decision noInput() {
            return new Decision(null, false, NEEDS_INPUT_CODE);
        }
    }

    private static Decision choose(OperatorContext context, PrintWriter err, String locale,
                        List<EnrolledProject> projects, @Nullable LineReader reader) {
        if (reader != null) {
            return choose(reader, context, err, locale, projects);
        }
        Terminal terminal;
        try {
            terminal = context.createTerminal();
        } catch (IOException _) {
            err.println(OperatorStyle.refused(MessageCatalogue.format(locale, "operator.projects.select.no_input", Map.of())));
            err.flush();
            return Decision.noInput();
        }
        try {
            return choose(LineReaders.on(terminal), context, err, locale, projects);
        } finally {
            // A terminal lent by the console is not this selector's to close.
            if (context.ownsTerminal(terminal)) {
                try {
                    terminal.close();
                } catch (IOException _) {
                    // The dialogue is over; a terminal that cannot be closed changes no answer.
                }
            }
        }
    }

    private static Decision choose(LineReader reader, OperatorContext context, PrintWriter err, String locale,
                        List<EnrolledProject> projects) {
        try {
            var typed = askChoice(reader, context, err, locale, "operator.projects.select.prompt", projects.size(),
                                answer -> parseChoice(locale, answer, projects) != null);
            return Decision.chosen(Objects.requireNonNull(parseChoice(locale, typed, projects)));
        } catch (StartPrompt.StartLeftException left) {
            return Decision.left(left);
        }
    }

    private static String readiness(String locale, EnrolledProject project) {
        if (project.isReleased() || project.readiness() == ProjectReadiness.RELEASED) {
            return MessageCatalogue.format(locale, "project.state.released", Map.of());
        }
        if (project.readiness() == ProjectReadiness.SETUP_NEEDS) {
            var need = project.setupNeedsSummary() != null && !project.setupNeedsSummary().isBlank()
                                ? OutputSafety.stripControlSequences(project.setupNeedsSummary())
                                : MessageCatalogue.format(locale, "project.state.setup", Map.of());
            return MessageCatalogue.format(locale, "project.state.setup_needs", Map.of("need", need));
        }
        return MessageCatalogue.format(locale, "project.state.ready", Map.of());
    }

    private static void append(List<EnrolledProject> ordered, HashSet<String> seen, List<EnrolledProject> projects) {
        for (var project : projects) {
            if (seen.add(project.projectId())) {
                ordered.add(project);
            }
        }
    }
}
