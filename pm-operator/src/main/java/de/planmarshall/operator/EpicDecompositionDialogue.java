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
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.decomposition.DecompositionInstructRequest;
import de.planmarshall.api.decomposition.EpicDecomposition;
import de.planmarshall.api.decomposition.InstructAction;
import de.planmarshall.api.decomposition.StagedPlanRecord;
import de.planmarshall.api.decomposition.WorkstreamRecord;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.operator.dialogue.PromptKeys;
import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.Style;

/**
 * The decomposition of an epic (design <em>Terminal Client: Starting Work</em>, the decomposition): the
 * third step of starting an epic, and the dialogue {@code epic decompose} and {@code epic review} open for
 * a later run. The planning role's draft is shown with its checks, each on the line of the plan it
 * concerns; a plan opens for its detail, the operator's words rewrite one plan or the whole draft, the
 * chat talks over the draft, and <em>Enter</em> agrees the cut once every check passes.
 * <p>
 * How many plans run at once is never asked here: the epic takes the project's
 * {@code epic.parallelization_scope}, which the ready step showed as the value in force.
 */
final class EpicDecompositionDialogue {

    private static final int EXIT_OK = 0;
    private static final String KEY_LEFT = "start.decomposition.left_kept";
    private static final String KEY_INSTRUCT = "start.decomposition.instruct_prompt";
    private static final String KEY_INSTRUCT_AGAIN = "operator.actions.key.instruct_again";
    private static final String STATE_ID = "start.step.decomposition";
    private static final String EPIC = "epic";
    private static final String ADD = "+";

    /** Where the dialogue stands: the third step of a start, or a later run, which has no step counter. */
    enum Place {
        START, LATER_RUN
    }

    /** What the operator decides about the read-back of a changed plan. */
    private enum ReadBack {
        ACCEPT, INSTRUCT_AGAIN, DISCARD
    }

    private final OperatorContext context;
    private final StartApi api;
    private final StartPrompt prompt;
    private final String project;
    private final String epicId;
    private final Place place;

    /**
     * @param context the operator context
     * @param prompt  the dialogue's input and output surface
     * @param project the project
     * @param epicId  the epic
     * @param place   whether the dialogue is the third step of a start or a later run
     */
    EpicDecompositionDialogue(OperatorContext context, StartPrompt prompt, String project, String epicId,
                        Place place) {
        this.context = Objects.requireNonNull(context, "context");
        this.api = new StartApi(context);
        this.prompt = Objects.requireNonNull(prompt, "prompt");
        this.project = Objects.requireNonNull(project, "project");
        this.epicId = Objects.requireNonNull(epicId, "epicId");
        this.place = Objects.requireNonNull(place, "place");
    }

    /**
     * Runs the dialogue on the draft as the runtime holds it. Every way out keeps the draft and says so.
     *
     * @param instruction the words of {@code draft again}, or {@code null}
     * @return the exit code
     * @throws StartPrompt.StartLeftException when the operator left, after the dialogue said that the draft
     *                                        is kept
     * @throws IOException                    on transport failure
     */
    int run(@Nullable String instruction) throws IOException {
        var cut = api.decomposition(project, epicId);
        if (cut == null) {
            return unavailable();
        }
        if (instruction != null && !instruction.isBlank()) {
            var after = api.instruct(project, epicId,
                                new DecompositionInstructRequest(null, instruction, InstructAction.REWRITE));
            prompt.raw(readBack(cut, after, null));
            cut = after;
        }
        return run(cut);
    }

    /**
     * Runs the dialogue on a draft the caller read.
     *
     * @param cut the draft
     * @return the exit code
     * @throws IOException on transport failure
     */
    int run(EpicDecomposition cut) throws IOException {
        if (!prompt.asks()) {
            show(cut);
            prompt.line("decomposition.ways_on", Map.of(EPIC, clean(epicId)));
            return EXIT_OK;
        }
        try {
            prompt.fitPages();
            return loop(cut);
        } catch (StartPrompt.InterruptException interrupt) {
            interrupt.leaveWith(prompt.out(), prompt.fitted(text(KEY_LEFT, Map.of(EPIC, clean(epicId)))));
            throw new StartPrompt.InterruptException(true);
        } catch (StartPrompt.StartLeftException left) {
            left.leaveWith(prompt.out(), prompt.fitted(text(KEY_LEFT, Map.of(EPIC, clean(epicId)))));
            throw new StartPrompt.StartLeftException(true);
        }
    }

    private int unavailable() {
        prompt.refusalRaw(text("start.decomposition.unavailable", Map.of(EPIC, clean(epicId))));
        return PmOperator.EXIT_FAILURE;
    }

    private int loop(EpicDecomposition start) throws IOException {
        var current = start;
        while (true) {
            // An answer typed before the cut is shown agrees to nothing the operator has read.
            TypedAhead.discard(prompt.reader().getTerminal());
            show(current);
            var answer = prompt.askKeys(cutKeys(current), STATE_ID, text("start.decomposition.agree", Map.of()), epicId,
                                text("start.decomposition.explain", Map.of()));
            if (PromptKeys.BY_ENTER.equals(answer)) {
                var checked = api.checkDecomposition(project, epicId);
                if (checked == null) {
                    return unavailable();
                }
                if (committed(checked)) {
                    return EXIT_OK;
                }
                current = checked;
            } else {
                current = answerCut(current, answer);
            }
        }
    }

    private PromptKeys cutKeys(EpicDecomposition cut) {
        var failing = cut.findings().size();
        var agree = cut.everyCheckPasses() ? text("start.decomposition.agree_ask", Map.of())
                            : text("start.decomposition.agree_failing", Map.of("checks",
                            text("decomposition.checks_fail", Map.of("count", failing))));
        return PromptKeys.of(prompt.locale()).asking(agree)
                            .numbers(DecompositionSupport.openPlans(cut).size(), text("decomposition.open_plan", Map.of()))
                            .key(ADD, text("start.decomposition.add", Map.of()))
                            .key(key("operator.start.key.draft_again"), text("start.decomposition.draft_again", Map.of()))
                            .key(key("operator.actions.key.chat"), text("start.decomposition.chat", Map.of()));
    }

    /**
     * Runs the act an answer to the cut prompt names, or opens the plan it names.
     *
     * @param current the cut shown
     * @param answer  a key the prompt offers beside <em>Enter</em>
     * @return the cut the dialogue goes on with
     * @throws IOException on transport failure
     */
    private EpicDecomposition answerCut(EpicDecomposition current, String answer) throws IOException {
        if (ADD.equals(answer)) {
            return instructDraft(current, InstructAction.ADD);
        }
        if (key("operator.start.key.draft_again").equals(answer)) {
            return instructDraft(current, InstructAction.REWRITE);
        }
        if (key("operator.actions.key.chat").equals(answer)) {
            if (WorkChatDialogue.run(context, prompt, "epic-draft", epicId, null, false)
                                == StartPrompt.EXIT_INTERRUPTED) {
                // Ctrl+C in the chat ends the verb, not only the chat: the chat has said that it was left.
                throw new StartPrompt.InterruptException(true);
            }
            return readAgain(current);
        }
        return openPlan(current, DecompositionSupport.openRows(current).get(Integer.parseInt(answer) - 1));
    }

    /**
     * Commits a cut whose checks were run, or says why it is not agreed.
     *
     * @param checked the cut with its checks run
     * @return whether the cut is committed
     * @throws IOException on transport failure
     */
    private boolean committed(EpicDecomposition checked) throws IOException {
        if (!checked.everyCheckPasses()) {
            prompt.line(Style.Role.ATTENTION, "decomposition.refused", Map.of(EPIC, clean(epicId), "cause",
                                text("decomposition.checks_fail", Map.of("count", checked.findings().size()))));
            return false;
        }
        if (api.commit(project, epicId) == null) {
            prompt.line(Style.Role.ATTENTION, "start.decomposition.not_committed", Map.of());
            return false;
        }
        prompt.raw(Style.Role.DONE, Glyphs.CHECK + " " + text("start.decomposition.done", Map.of(EPIC, clean(epicId),
                            "workstreams", checked.workstreams().size(),
                            "plans", checked.stagedPlanCount())));
        return true;
    }

    /** Passes the operator's words for the whole draft, or for a plan it does not have yet. */
    private EpicDecomposition instructDraft(EpicDecomposition before, InstructAction action) throws IOException {
        var words = askWords(KEY_INSTRUCT, Map.of());
        if (words.isEmpty()) {
            return before;
        }
        var after = api.instruct(project, epicId, new DecompositionInstructRequest(null, words, action));
        prompt.raw(readBack(before, after, null));
        return after;
    }

    /**
     * Shows one plan and asks what to do with it: edit it, or keep it as it is and go back to the cut. The
     * decomposition contract has no act that drops a plan, so no drop key is offered.
     */
    private EpicDecomposition openPlan(EpicDecomposition cut, DecompositionSupport.OpenRow row) throws IOException {
        var plan = row.plan();
        printPlan(row);
        var keys = PromptKeys.of(prompt.locale()).key(key("operator.actions.key.keep"),
                            text("operator.actions.review.act.keep", Map.of()))
                            .key(key("operator.key.edit"), text("start.ready.edit", Map.of()))
                            .key(key("operator.key.back"), text("start.sources.back", Map.of()));
        var answer = prompt.askKeys(keys, STATE_ID, text("decomposition.open_plan", Map.of()), epicId, null);
        return key("operator.key.edit").equals(answer) ? edit(cut, plan) : cut;
    }

    private EpicDecomposition edit(EpicDecomposition before, StagedPlanRecord plan) throws IOException {
        var words = askEditWords(plan);
        if (words.isEmpty()) {
            // No words: the role was asked nothing, so there is no change to read back.
            return before;
        }
        var after = instructEdit(before, plan, words);
        var decision = readBackDecision();
        while (decision == ReadBack.INSTRUCT_AGAIN) {
            var more = askEditWords(plan);
            if (!more.isEmpty()) {
                after = instructEdit(after, plan, more);
            }
            decision = readBackDecision();
        }
        if (decision == ReadBack.DISCARD) {
            prompt.raw(text("start.decomposition.discarded", Map.of()));
            return readAgain(before);
        }
        return after;
    }

    /** Reads the cut as the runtime has it now; a cut that is gone meanwhile leaves the one shown. */
    private EpicDecomposition readAgain(EpicDecomposition shown) throws IOException {
        var read = api.decomposition(project, epicId);
        return read != null ? read : shown;
    }

    /** Asks for the operator's words for one plan; empty for no words. */
    private String askEditWords(StagedPlanRecord plan) {
        return askWords("start.decomposition.instruct.title", Map.of("plan", clean(plan.planId())));
    }

    /** Sends the operator's words for one plan and reads the change back. */
    private EpicDecomposition instructEdit(EpicDecomposition before, StagedPlanRecord plan, String words)
                        throws IOException {
        var after = api.instruct(project, epicId,
                            new DecompositionInstructRequest(plan.planId(), words, InstructAction.EDIT));
        prompt.raw(readBack(before, after, plan.planId()));
        return after;
    }

    /** Asks how the read-back goes on: Enter accepts, and the edit can be instructed again or discarded. */
    private ReadBack readBackDecision() {
        var again = key(KEY_INSTRUCT_AGAIN);
        var keys = PromptKeys.of(prompt.locale()).asking(text("operator.actions.review.accept_prompt", Map.of()))
                            .key(again, text("start.decomposition.instruct_again", Map.of()))
                            .key(key("operator.actions.key.discard"), text("start.decomposition.discard", Map.of()));
        var answer = prompt.askKeys(keys, STATE_ID, text("start.decomposition.accept", Map.of()), epicId, null);
        if (PromptKeys.BY_ENTER.equals(answer)) {
            return ReadBack.ACCEPT;
        }
        return again.equals(answer) ? ReadBack.INSTRUCT_AGAIN : ReadBack.DISCARD;
    }

    private String askWords(String question, Map<String, ?> args) {
        return prompt.askField(text(question, args), STATE_ID, "--instruction <text>", epicId, null);
    }

    private void show(EpicDecomposition cut) {
        var counter = place == Place.START ? text("start.step.counter", Map.of("step", 3, "total", 3)) + " " : "";
        prompt.raw(Style.Role.PLACE, counter + text(STATE_ID, Map.of()) + Glyphs.SEP + clean(cut.epicId()));
        prompt.raw(drawn(writer -> DecompositionSupport.printCut(writer, prompt.locale(), cut)));
    }

    private void printPlan(DecompositionSupport.OpenRow row) {
        var plan = row.plan();
        prompt.raw("  " + clean(plan.planId()));
        field("decomposition.objective", plan.objective());
        field("decomposition.surface", String.join(", ", plan.expectedSurface()));
        field("decomposition.depends_on", String.join(", ", plan.dependencies()));
        // The workstream of the row that was chosen, never one looked up by a plan equal to it.
        workstream(row.workstream());
    }

    private void workstream(WorkstreamRecord workstream) {
        field("decomposition.workstream_label", workstream.id() + " " + workstream.name());
    }

    private void field(String labelKey, @Nullable String value) {
        prompt.raw("    " + AsciiOutput.pad(prompt.out(), text(labelKey, Map.of()), 13) + " "
                            + (value == null || value.isBlank() ? text("decomposition.none", Map.of()) : clean(value)));
    }

    private String readBack(EpicDecomposition before, EpicDecomposition after, @Nullable String planId) {
        return drawn(writer -> DecompositionSupport.printReadBack(writer, prompt.locale(), before, after, planId));
    }

    private static String drawn(Consumer<PrintWriter> drawing) {
        var buffer = new StringWriter();
        try (var writer = new PrintWriter(buffer)) {
            drawing.accept(writer);
        }
        return buffer.toString().stripTrailing();
    }

    private String key(String catalogueKey) {
        return text(catalogueKey, Map.of());
    }

    private static String clean(String value) {
        return TerminalSanitizer.sanitizeLine(value);
    }

    private String text(String key, Map<String, ?> args) {
        return MessageCatalogue.format(prompt.locale(), key, args);
    }
}
