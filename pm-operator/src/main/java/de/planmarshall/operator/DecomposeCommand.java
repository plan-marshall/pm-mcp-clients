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
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Callable;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.decomposition.CheckSeverity;
import de.planmarshall.api.decomposition.DecompositionCheckFinding;
import de.planmarshall.api.decomposition.DecompositionCommitResult;
import de.planmarshall.api.decomposition.DecompositionInstructRequest;
import de.planmarshall.api.decomposition.EpicDecomposition;
import de.planmarshall.api.decomposition.InstructAction;
import de.planmarshall.api.decomposition.StagedPlanRecord;
import de.planmarshall.api.decomposition.WorkstreamRecord;
import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.http.HttpResponse;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.resource.ApiErrorCode;
import de.planmarshall.operator.tui.Glyphs;

import picocli.CommandLine.Command;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;
import picocli.CommandLine.Spec;

/**
 * {@code pm-operator epic decompose}: opens, reviews, shapes, and agrees an epic's decomposition
 * (UC-STA-6).
 * <p>
 * {@code decompose} opens the cut and continues a left decomposition; {@code review} runs the checks
 * first, and with {@code --agree} commits the cut without asking; {@code instruct} passes the operator's words
 * for a plan and prints the read-back, old against new. Every verb is an operator verb and refuses
 * outside an interactive terminal ({@link OperatorGate}, PM-SEC-3). The epic id names the epic
 * ({@code 01-commands.adoc}); its project is the one the runtime's epic names, and
 * {@code --project} names it where the operator wants to.
 */
@Command(name = "decompose", description = "Opens, or drafts again, the epic's decomposition.")
@OperatorVerb
public final class DecomposeCommand implements Callable<Integer> {

    static final String CONTEXT_PARAM = "context";

    @Spec
    CommandSpec spec = CommandSpec.create();

    @Parameters(index = "0", descriptionKey = HelpTexts.EPIC_ID_KEY, description = HelpTexts.EPIC_ID)
    String epicId = "";

    @Option(names = "--project", descriptionKey = "epic.option.project",
                        description = "Target project ID (default: the epic's own)")
    @Nullable
    String project;

    @Option(names = "--instruction", descriptionKey = "epic.option.instruction_again",
                        description = "The words of 'draft again'")
    @Nullable
    String instruction;

    @Option(names = "--no-input", descriptionKey = HelpTexts.NO_INPUT_DRAFT_KEY,
                        description = HelpTexts.NO_INPUT_DRAFT)
    boolean noInput;

    private final OperatorContext context;

    DecomposeCommand(OperatorContext context) {
        this.context = Objects.requireNonNull(context, CONTEXT_PARAM);
    }

    @Override
    public Integer call() throws IOException {
        context.gate().verify();
        var projectId = DecompositionSupport.project(context, project, epicId);
        var cut = projectId != null ? DecompositionSupport.load(context, projectId, epicId) : null;
        if (projectId == null || cut == null) {
            return DecompositionSupport.notFound(spec.commandLine().getErr(),
                                context.clientEnvironment().locale(), epicId);
        }
        if (instruction != null && !instruction.isBlank()) {
            var requested = new DecompositionInstructRequest(null, instruction, InstructAction.REWRITE);
            var rewritten = DecompositionSupport.instruct(context, projectId, epicId, requested);
            if (DecompositionSupport.addedPlanCount(cut, rewritten) == 1) {
                // Any other rewrite is read back by the tree the dialogue shows next.
                var out = spec.commandLine().getOut();
                DecompositionSupport.printReadBack(out, context.clientEnvironment().locale(), cut, rewritten, null);
                out.flush();
            }
            cut = rewritten;
        }
        return DecompositionSupport.open(context, spec, projectId, cut, noInput);
    }
}

/**
 * {@code pm-operator epic review}: runs the decomposition's checks and agrees the cut.
 */
@Command(name = "review", description = "Checks the decomposition and agrees the cut.")
@OperatorVerb
final class ReviewCommand implements Callable<Integer> {

    @Spec
    CommandSpec spec = CommandSpec.create();

    @Parameters(index = "0", descriptionKey = HelpTexts.EPIC_ID_KEY, description = HelpTexts.EPIC_ID)
    String epicId = "";

    @Option(names = "--project", descriptionKey = "epic.option.project",
                        description = "Target project ID (default: the epic's own)")
    @Nullable
    String project;

    @Option(names = "--agree", descriptionKey = "epic.option.agree",
                        description = "Agree and commit the cut once every check passes")
    boolean agree;

    @Option(names = "--no-input", descriptionKey = HelpTexts.NO_INPUT_DRAFT_KEY,
                        description = HelpTexts.NO_INPUT_DRAFT)
    boolean noInput;

    private final OperatorContext context;

    ReviewCommand(OperatorContext context) {
        this.context = Objects.requireNonNull(context, DecomposeCommand.CONTEXT_PARAM);
    }

    @Override
    public Integer call() throws IOException {
        context.gate().verify();
        var out = spec.commandLine().getOut();
        var locale = context.clientEnvironment().locale();
        var projectId = DecompositionSupport.project(context, project, epicId);
        var cut = projectId != null ? DecompositionSupport.check(context, projectId, epicId) : null;
        if (projectId == null || cut == null) {
            return DecompositionSupport.notFound(spec.commandLine().getErr(), locale, epicId);
        }
        if (!agree) {
            return DecompositionSupport.open(context, spec, projectId, cut, noInput);
        }
        DecompositionSupport.printTree(out, locale, cut);
        if (!cut.everyCheckPasses()) {
            // The tree above names each failing check; the refusal of the agreement goes to stderr.
            out.flush();
            var err = spec.commandLine().getErr();
            err.println(Glyphs.CROSS + " " + MessageCatalogue.format(locale, "decomposition.checks_fail",
                                Map.of("count", cut.findings().size())));
            err.flush();
            return 1;
        }
        // a commit the runtime refuses is its refusal, with the reason it gives
        DecompositionSupport.commit(context, projectId, epicId);
        out.println(OperatorStyle.done(MessageCatalogue.format(locale, "decomposition.committed",
                            Map.of("epic", OutputSafety.stripControlSequences(cut.epicId()),
                                                "workstreams", cut.workstreams().size(),
                                                DecompositionSupport.PLANS_PARAM, cut.stagedPlanCount())), OperatorStyle.of(context)));
        out.flush();
        return 0;
    }
}

/**
 * {@code pm-operator epic instruct}: passes the operator's words for a plan and shows the
 * read-back, old against new.
 */
@Command(name = "instruct", description = "Shapes one staged plan and shows the read-back.")
@OperatorVerb
final class InstructCommand implements Callable<Integer>, ChecksItsLine {

    @Spec
    CommandSpec spec = CommandSpec.create();

    @Parameters(index = "0", descriptionKey = HelpTexts.EPIC_ID_KEY, description = HelpTexts.EPIC_ID)
    String epicId = "";

    @Option(names = "--project", descriptionKey = "epic.option.project",
                        description = "Target project ID (default: the epic's own)")
    @Nullable
    String project;

    @Option(names = "--plan", descriptionKey = "epic.option.staged_plan",
                        description = "The staged plan the words concern")
    @Nullable
    String plan;

    @Option(names = "--instruction", descriptionKey = "epic.option.words",
                        description = "The operator's words")
    @Nullable
    String instruction;

    @Option(names = "--action", converter = ClosedSet.InstructActions.class,
                        completionCandidates = ClosedSet.InstructActions.class,
                        descriptionKey = "epic.option.action",
                        description = "edit, add, or rewrite (default: edit)")
    @Nullable
    String action;

    private final OperatorContext context;

    InstructCommand(OperatorContext context) {
        this.context = Objects.requireNonNull(context, DecomposeCommand.CONTEXT_PARAM);
    }

    @Override
    public Integer call() throws IOException {
        refuseTheLine();
        context.gate().verify();
        var locale = context.clientEnvironment().locale();
        var out = spec.commandLine().getOut();
        var projectId = DecompositionSupport.project(context, project, epicId);
        var before = projectId != null ? DecompositionSupport.load(context, projectId, epicId) : null;
        if (projectId == null || before == null) {
            return DecompositionSupport.notFound(spec.commandLine().getErr(), locale, epicId);
        }
        var requested = new DecompositionInstructRequest(plan, Objects.requireNonNullElse(instruction, ""),
                            parseAction(action));
        var after = DecompositionSupport.instruct(context, projectId, epicId, requested);
        DecompositionSupport.printReadBack(out, locale, before, after, plan);
        out.println(MessageCatalogue.format(locale, "decomposition.draft_only",
                            Map.of("epic", OutputSafety.stripControlSequences(epicId))));
        out.flush();
        return 0;
    }

    /**
     * Refuses a line without the words, and an edit that names no plan: the line itself lacks them,
     * whatever the machine and the runtime are in ({@code 01-commands.adoc#exit-codes}).
     */
    @Override
    public void refuseTheLine() {
        var locale = context.clientEnvironment().locale();
        if (instruction == null || instruction.isBlank()) {
            throw Usage.refuse(spec, locale, "decomposition.instruct.instruction_required", Map.of());
        }
        if (parseAction(action) == InstructAction.EDIT && (plan == null || plan.isBlank())) {
            throw Usage.refuse(spec, locale, "decomposition.instruct.plan_required", Map.of());
        }
    }

    private static InstructAction parseAction(@Nullable String value) {
        if (value == null || value.isBlank()) {
            return InstructAction.EDIT;
        }
        return InstructAction.fromWire(value);
    }
}

/**
 * The shared HTTP and printing surface of the decomposition verbs. The resource paths are the runtime's
 * wire contract, not a setting of the client.
 */
@SuppressWarnings("java:S1075")
final class DecompositionSupport {

    private static final String PATH_PROJECTS = "/api/v1/projects/";
    static final String PLANS_PARAM = "plans";
    private static final String PATH_EPICS = "/api/v1/epics/";
    private static final String KEY_NONE = "decomposition.none";

    private DecompositionSupport() {
        // Utility class
    }

    /**
     * The project of the epic: the one {@code --project} names, else the one the runtime's epic
     * names ({@code GET /api/v1/epics/{epic_id}}).
     *
     * @param context the operator context
     * @param project the project the operator named, or {@code null}
     * @param epicId  the epic
     * @return the project, or {@code null} where the runtime knows no such epic
     * @throws IOException on transport failure, or the runtime's refusal
     */
    static @Nullable String project(OperatorContext context, @Nullable String project, String epicId)
                        throws IOException {
        if (project != null && !project.isBlank()) {
            return project;
        }
        var response = context.runtime(true).send(HttpRequest.get(PATH_EPICS + OperatorUrlUtil.encodePathSegment(epicId)));
        if (!answered("epic " + epicId, response)) {
            return null;
        }
        var projectId = JsonTree.string(JsonTree.asObject(JsonTree.parse(response.bodyText())), "project_id");
        if (projectId == null || projectId.isBlank()) {
            throw new OperatorRefusedException(MessageCatalogue.format(context.locale(),
                                "operator.decompose.epic_no_project", Map.of("epic", OutputSafety.stripControlSequences(epicId))));
        }
        return projectId;
    }

    /**
     * Opens the dialogue of a later run on a draft the verb read ({@code 18-starting.adoc#decompose-again});
     * a run that may ask nothing prints the draft and the commands that change and agree it.
     *
     * @param context   the operator context
     * @param spec      the verb's specification
     * @param projectId the epic's project
     * @param cut       the draft
     * @param noInput   whether the verb may ask nothing
     * @return the exit code
     * @throws IOException on transport failure
     */
    static int open(OperatorContext context, CommandSpec spec, String projectId, EpicDecomposition cut,
                        boolean noInput) throws IOException {
        var prompt = ActionSupport.prompt(context, spec, noInput);
        try {
            return new EpicDecompositionDialogue(context, prompt, projectId, cut.epicId(),
                                EpicDecompositionDialogue.Place.LATER_RUN).run(cut);
        } catch (StartPrompt.StartLeftException left) {
            return left.exitCode();
        }
    }

    /**
     * @param err    the verb's error writer
     * @param epicId the epic the runtime does not know
     * @return the exit code of an epic not found
     */
    static int notFound(PrintWriter err, String locale, String epicId) {
        err.println(OperatorStyle.refused(MessageCatalogue.format(locale, "decomposition.epic_not_found",
                            Map.of("epic", OutputSafety.stripControlSequences(epicId)))));
        err.flush();
        return 1;
    }

    private static String basePath(String projectId, String epicId) {
        return PATH_PROJECTS + OperatorUrlUtil.encodePathSegment(projectId) + "/epics/"
                            + OperatorUrlUtil.encodePathSegment(epicId) + "/decomposition";
    }

    static @Nullable EpicDecomposition load(OperatorContext context, String projectId, String epicId)
                        throws IOException {
        var response = context.runtime(true).send(HttpRequest.get(basePath(projectId, epicId)));
        return decompositionOrNull("epic decompose", response);
    }

    static @Nullable EpicDecomposition check(OperatorContext context, String projectId, String epicId)
                        throws IOException {
        var response = context.runtime(true).send(
                            HttpRequest.json("POST", basePath(projectId, epicId) + "/check", "{}"));
        return decompositionOrNull("epic review", response);
    }

    /**
     * @param verb     the verb the refusal names
     * @param response the runtime's answer
     * @return the decomposition, or {@code null} when the runtime says the entry is missing
     * @throws IOException when the answer is a refusal other than the missing entry
     */
    private static @Nullable EpicDecomposition decompositionOrNull(String verb, HttpResponse response)
                        throws IOException {
        return answered(verb, response) ? EpicDecomposition.fromJson(response.bodyText()) : null;
    }

    /**
     * Classifies the answer of a read of the epic or of its decomposition, the one way both reads
     * take. The body decides, as for {@code plan <id>}: only a refusal whose code says the entry is
     * missing makes it a missing epic, and a 404 that names no code (a route the runtime does not
     * know, an empty body) or any other refusal is thrown as the refusal it is, rendered on stderr.
     *
     * @param verb     the verb the refusal names
     * @param response the runtime's answer
     * @return {@code true} for a 200, {@code false} when the runtime says the entry is missing
     * @throws OperatorRefusedException for every other answer
     */
    private static boolean answered(String verb, HttpResponse response) throws OperatorRefusedException {
        if (response.status() == 200) {
            return true;
        }
        var refusal = new OperatorRefusedException(verb, response);
        if (response.status() == 404 && refusal.code() == ApiErrorCode.SCOPE_NOT_FOUND) {
            return false;
        }
        throw refusal;
    }

    /**
     * @return the cut after the words; the verbs read the decomposition first, so an epic the
     *         runtime no longer knows here is its refusal
     */
    static EpicDecomposition instruct(OperatorContext context, String projectId, String epicId,
                        DecompositionInstructRequest request) throws IOException {
        var response = context.runtime(true).send(HttpRequest.json("POST",
                            basePath(projectId, epicId) + "/instruct", request.toJson()));
        if (response.status() != 200) {
            throw new OperatorRefusedException("epic instruct", response);
        }
        return EpicDecomposition.fromJson(response.bodyText());
    }

    static DecompositionCommitResult commit(OperatorContext context, String projectId, String epicId)
                        throws IOException {
        var response = context.runtime(true).send(
                            HttpRequest.json("POST", basePath(projectId, epicId) + "/commit", "{}"));
        if (response.status() != 200) {
            throw new OperatorRefusedException("epic review", response);
        }
        return DecompositionCommitResult.fromJson(response.bodyText());
    }

    static void printTree(PrintWriter out, String locale, EpicDecomposition cut) {
        var epicId = OutputSafety.stripControlSequences(cut.epicId());
        out.println(MessageCatalogue.format(locale, "decomposition.title", Map.of("epic", epicId)));
        printCut(out, locale, cut);
    }

    /**
     * Prints the workstreams with their plans, numbered through the whole cut, and what the last check
     * found: a finding stands on the line of each plan it concerns, one that names no plan of the cut below
     * them. A plan the decomposition may not change has no number.
     *
     * @param out    the writer
     * @param locale the interface locale
     * @param cut    the cut
     */
    static void printCut(PrintWriter out, String locale, EpicDecomposition cut) {
        // Counted as the plans are met, never looked up: two equal records are two rows with two numbers.
        var number = 0;
        for (var workstream : cut.workstreams()) {
            out.printf("  %s  %s%n", OutputSafety.stripControlSequences(workstream.id()),
                                OutputSafety.stripControlSequences(workstream.name()));
            for (var plan : workstream.stagedPlans()) {
                var numbered = isOpen(plan);
                if (numbered) {
                    number++;
                }
                printPlan(out, locale, numbered ? number + ")" : "", plan, findingsOf(locale, cut, plan));
            }
        }
        cut.findings().stream().filter(finding -> finding.affectedPlans().stream().allMatch(id -> cut.plan(id) == null))
                            .forEach(finding -> out.println("  " + mark(finding) + " "
                                                + OutputSafety.stripControlSequences(finding.message())));
        out.println("  " + (cut.everyCheckPasses()
                            ? MessageCatalogue.format(locale, "decomposition.checks_pass", Map.of())
                            : MessageCatalogue.format(locale, "decomposition.checks_fail",
                            Map.of("count", cut.findings().size()))));
    }

    /**
     * @param cut the cut
     * @return the plans the decomposition may change, in the order their numbers name them
     */
    static List<StagedPlanRecord> openPlans(EpicDecomposition cut) {
        return cut.workstreams().stream().flatMap(workstream -> workstream.stagedPlans().stream())
                            .filter(DecompositionSupport::isOpen).toList();
    }

    /**
     * A numbered row of the cut: a plan the decomposition may change, with the workstream it stands in.
     *
     * @param workstream the workstream of the row
     * @param plan       the plan of the row
     */
    record OpenRow(WorkstreamRecord workstream, StagedPlanRecord plan) {
    }

    /**
     * @param cut the cut
     * @return the numbered rows of the cut, in the order their numbers name them
     */
    static List<OpenRow> openRows(EpicDecomposition cut) {
        return cut.workstreams().stream().flatMap(workstream -> workstream.stagedPlans().stream()
                            .filter(DecompositionSupport::isOpen).map(plan -> new OpenRow(workstream, plan))).toList();
    }

    /** Whether the decomposition may change a plan: these are the plans that carry a number. */
    private static boolean isOpen(StagedPlanRecord plan) {
        return !plan.isLocked();
    }

    private static String mark(DecompositionCheckFinding finding) {
        return finding.severity() == CheckSeverity.ERROR ? Glyphs.CROSS : "!";
    }

    /** What the check found about one plan; an overlap is told on both lines, each naming the other plan. */
    private static String findingsOf(String locale, EpicDecomposition cut, StagedPlanRecord plan) {
        var told = new StringBuilder();
        for (var finding : cut.findings()) {
            if (!finding.affectedPlans().contains(plan.planId())) {
                continue;
            }
            var others = finding.affectedPlans().stream().filter(id -> !id.equals(plan.planId())).toList();
            var names = DecompositionCheckFinding.RULE_SURFACE_OVERLAP.equals(finding.rule())
                                && finding.message().contains(plan.planId()) && !others.isEmpty();
            told.append("  ").append(mark(finding)).append(' ').append(names
                                ? MessageCatalogue.format(locale, "decomposition.overlaps",
                                Map.of(PLANS_PARAM, OutputSafety.stripControlSequences(String.join(", ", others))))
                                : OutputSafety.stripControlSequences(finding.message()));
        }
        return told.toString();
    }

    private static void printPlan(PrintWriter out, String locale, String number, StagedPlanRecord plan,
                        String findings) {
        var surface = plan.expectedSurface().isEmpty()
                            ? MessageCatalogue.format(locale, KEY_NONE, Map.of())
                            : String.join(", ", plan.expectedSurface());
        var suffix = new StringBuilder();
        if (!plan.dependencies().isEmpty()) {
            suffix.append("  ").append(MessageCatalogue.format(locale, "decomposition.after",
                                Map.of(PLANS_PARAM, OutputSafety.stripControlSequences(String.join(", ", plan.dependencies())))));
        }
        if (plan.isLocked()) {
            suffix.append("  ").append(MessageCatalogue.format(locale, "decomposition.locked", Map.of()));
        } else if (!StagedPlanRecord.STATUS_STAGED.equals(plan.status())
                            && !StagedPlanRecord.STATUS_COMMITTED.equals(plan.status())) {
            suffix.append("  ").append(MessageCatalogue.format(locale, "decomposition.change",
                                Map.of("change", OutputSafety.stripControlSequences(plan.status()))));
        }
        // Each cell fills its column as it is written: plain letters are wider.
        out.println(("    " + AsciiOutput.pad(out, String.valueOf(number), 3)
                            + AsciiOutput.pad(out, OutputSafety.stripControlSequences(plan.planId()), 28) + " "
                            + AsciiOutput.pad(out, OutputSafety.stripControlSequences(surface), 30)
                            + suffix.append(findings)).stripTrailing());
    }

    /**
     * Prints the read-back of the words, old against new: the plan the words named, else the plan
     * they added; words that named no plan and added none or several (a rewrite of the cut) show the cut again.
     *
     * @param out    the writer
     * @param locale the interface locale
     * @param before the cut before the words
     * @param after  the cut after them
     * @param planId the plan the words named, or {@code null}
     */
    static void printReadBack(PrintWriter out, String locale, EpicDecomposition before, EpicDecomposition after,
                        @Nullable String planId) {
        var target = planId != null ? planId : addedPlanId(before, after);
        if (target == null || planId == null && addedPlanCount(before, after) > 1) {
            printTree(out, locale, after);
            return;
        }
        var newPlan = after.plan(target);
        out.println(MessageCatalogue.format(locale, "decomposition.read_back.title",
                            Map.of("plan", OutputSafety.stripControlSequences(target))));
        if (newPlan == null) {
            out.println("  " + MessageCatalogue.format(locale, "decomposition.plan_not_found",
                                Map.of("plan", OutputSafety.stripControlSequences(target))));
            return;
        }
        // a plan the words added had no old values: each line reads none against new
        var oldPlan = before.plan(target);
        diffLine(out, locale, "decomposition.objective", oldPlan != null ? oldPlan.objective() : null,
                            newPlan.objective());
        diffLine(out, locale, "decomposition.surface",
                            oldPlan != null ? String.join(", ", oldPlan.expectedSurface()) : null,
                            String.join(", ", newPlan.expectedSurface()));
        diffLine(out, locale, "decomposition.depends_on",
                            oldPlan != null ? String.join(", ", oldPlan.dependencies()) : null,
                            String.join(", ", newPlan.dependencies()));
    }

    private static void diffLine(PrintWriter out, String locale, String labelKey, @Nullable String before,
                        @Nullable String after) {
        var none = MessageCatalogue.format(locale, KEY_NONE, Map.of());
        var oldValue = before == null || before.isBlank() ? none : before;
        var newValue = after == null || after.isBlank() ? none : after;
        if (oldValue.equals(newValue)) {
            return;
        }
        var label = AsciiOutput.pad(out, MessageCatalogue.format(locale, labelKey, Map.of()), 14) + " ";
        out.println("  - " + label + OutputSafety.stripControlSequences(oldValue));
        out.println("  + " + label + OutputSafety.stripControlSequences(newValue));
    }

    static int addedPlanCount(EpicDecomposition before, EpicDecomposition after) {
        var count = 0;
        for (var workstream : after.workstreams()) {
            for (var plan : workstream.stagedPlans()) {
                if (before.plan(plan.planId()) == null) {
                    count++;
                }
            }
        }
        return count;
    }

    private static @Nullable String addedPlanId(EpicDecomposition before, EpicDecomposition after) {
        for (var workstream : after.workstreams()) {
            for (var plan : workstream.stagedPlans()) {
                if (before.plan(plan.planId()) == null) {
                    return plan.planId();
                }
            }
        }
        return null;
    }
}
