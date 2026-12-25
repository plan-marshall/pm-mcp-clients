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
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.decomposition.DecompositionInstructRequest;
import de.planmarshall.api.decomposition.EpicDecomposition;
import de.planmarshall.api.decomposition.InstructAction;
import de.planmarshall.api.decomposition.StagedPlanRecord;
import de.planmarshall.api.decomposition.WorkstreamRecord;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.operator.dialogue.ChoicePrompt;
import de.planmarshall.operator.tui.Glyphs;

/**
 * The third step of starting an epic: its decomposition (design <em>Terminal Client: Starting
 * Work</em>, the decomposition). The planning role's draft is shown with its checks; a plan opens
 * for its detail, the operator's words rewrite one plan or the whole draft, and <em>Enter</em>
 * agrees the cut once every check passes.
 * <p>
 * How many plans run at once is never asked here: the epic takes the project's
 * {@code epic.parallelization_scope}, which the ready step showed as the value in force.
 */
final class EpicDecompositionDialogue {

    private static final String KEY_CHECKED = "decomposition.checks_pass";
    private static final String KEY_CHECKS_FAIL = "decomposition.checks_fail";
    private static final String KEY_PLAN_OPTION = "start.decomposition.plan_option";
    private static final String KEY_PROMPT = "start.decomposition.prompt";
    private static final String KEY_PLAN_PROMPT = "start.decomposition.plan_prompt";
    private static final String KEY_INSTRUCT = "start.decomposition.instruct_prompt";
    private static final String KEY_READ_BACK_ACCEPT = "start.decomposition.read_back_accept";
    private static final String KEY_LEFT = "start.decomposition.left_kept";
    private static final String KEY_UNAVAILABLE = "start.decomposition.unavailable";
    private static final String KEY_DONE = "start.decomposition.done";
    private static final String KEY_OBJECTIVE = "decomposition.objective";
    private static final String KEY_SURFACE = "decomposition.surface";
    private static final String KEY_DEPENDS = "decomposition.depends_on";
    private static final String KEY_NONE = "decomposition.none";
    private static final String KEY_WORKSTREAM = "decomposition.workstream_label";
    private static final String STATE_ID = "start.step.decomposition";
    private static final String KEY_COUNT = "count";
    private static final String KEY_CHECKS = "checks";
    private static final String KEY_PLAN = "plan";

    /**
     * The act the cut prompt runs for a key that is not a plan number, <em>Enter</em> or the leave
     * key.
     */
    enum CutAct {ADD, REWRITE}

    /** One key of the cut prompt and the act it runs. */
    record CutKey(String key, CutAct act) implements KeyAct {
    }

    /** The act the plan prompt runs for a key that is not <em>Enter</em> or the leave key. */
    enum PlanAct {KEEP, EDIT, BACK}

    /** One key of the plan prompt and the act it runs. */
    record PlanKey(String key, PlanAct act) implements KeyAct {
    }

    /** The decision the read-back prompt takes for a key that is not <em>Enter</em> or the leave key. */
    enum ReadBackAct {INSTRUCT_AGAIN, DISCARD}

    /** One key of the read-back prompt and the decision it takes. */
    record ReadBackKey(String key, ReadBackAct act) implements KeyAct {
    }

    /**
     * One key a prompt accepts: its spelling and the act or decision it runs. A prompt's branches
     * and its offered line read the same list of these, so a key and its act cannot separate.
     */
    interface KeyAct {
        String key();
    }

    /**
     * The keys the cut prompt accepts besides a plan number, <em>Enter</em> and the leave key, with
     * the act each one runs — the one structure its branches read and its offered line is built from.
     */
    static final List<CutKey> CUT_KEYS =
                        List.of(new CutKey("+", CutAct.ADD), new CutKey("r", CutAct.REWRITE));

    /**
     * The keys the plan prompt accepts besides <em>Enter</em> and the leave key, with the act each
     * one runs — the one structure its branches read and its offered line is built from.
     */
    static final List<PlanKey> PLAN_KEYS = List.of(new PlanKey("k", PlanAct.KEEP),
                        new PlanKey("e", PlanAct.EDIT), new PlanKey("b", PlanAct.BACK));

    /**
     * The keys the read-back prompt accepts besides <em>Enter</em> and the leave key, with the
     * decision each one takes — the one structure its branches read and its offered line is built from.
     */
    static final List<ReadBackKey> READ_BACK_KEYS = List.of(
                        new ReadBackKey("i", ReadBackAct.INSTRUCT_AGAIN),
                        new ReadBackKey("x", ReadBackAct.DISCARD));


    private final StartApi api;
    private final StartPrompt prompt;
    private final String project;
    private final String epicId;
    private final @Nullable String instruction;

    /**
     * @param api         the start contract
     * @param prompt      the dialogue's input and output surface
     * @param project     the project
     * @param epicId      the epic
     * @param instruction the words of {@code draft again}, or {@code null}
     */
    EpicDecompositionDialogue(StartApi api, StartPrompt prompt, String project, String epicId,
                        @Nullable String instruction) {
        this.api = Objects.requireNonNull(api, "api");
        this.prompt = Objects.requireNonNull(prompt, "prompt");
        this.project = Objects.requireNonNull(project, "project");
        this.epicId = Objects.requireNonNull(epicId, "epicId");
        this.instruction = instruction;
    }

    /**
     * Runs the decomposition dialogue. {@code Ctrl+C} keeps the draft as the leave key does, and says so.
     *
     * @return the exit code
     * @throws IOException on transport failure
     */
    int run() throws IOException {
        try {
            return decompose();
        } catch (StartPrompt.InterruptException interrupt) {
            interrupt.leaveWith(prompt.out(), text(KEY_LEFT, Map.of("epic", clean(epicId))));
            throw new StartPrompt.InterruptException(true);
        }
    }

    private int decompose() throws IOException {
        var cut = api.decomposition(project, epicId);
        if (cut == null) {
            prompt.raw(text(KEY_UNAVAILABLE, Map.of("epic", clean(epicId))));
            return 0;
        }
        if (instruction != null && !instruction.isBlank()) {
            var after = api.instruct(project, epicId,
                                new DecompositionInstructRequest(null, instruction, InstructAction.REWRITE));
            prompt.raw(readBack(cut, after, null));
            cut = after;
        }
        if (!prompt.asks()) {
            show(cut);
            prompt.raw(text(KEY_LEFT, Map.of("epic", clean(epicId))));
            return 0;
        }
        return loop(cut);
    }

    private int loop(EpicDecomposition start) throws IOException {
        var current = start;
        while (true) {
            // An answer typed before the cut is shown agrees to nothing the operator has read.
            TypedAhead.discard(prompt.reader().getTerminal());
            show(current);
            var answer = prompt.askRaw(options(current), STATE_ID,
                                text("decomposition.agree", Map.of()), epicId);
            if (answer.isEmpty()) {
                var checked = agree();
                if (checked == null) {
                    return 0;
                }
                current = checked;
            } else if (ChoicePrompt.isLeave(prompt.locale(), answer)) {
                prompt.raw(text(KEY_LEFT, Map.of("epic", clean(epicId))));
                return 0;
            } else {
                current = answerCut(current, answer);
            }
        }
    }

    /**
     * Runs the act an answer to the cut prompt names, or opens the plan it names, or says that the
     * answer is not offered.
     *
     * @param current the cut shown
     * @param answer  the answer that is neither <em>Enter</em> nor the leave key
     * @return the cut the dialogue goes on with
     * @throws IOException on transport failure
     */
    private EpicDecomposition answerCut(EpicDecomposition current, String answer) throws IOException {
        var cutKey = accepted(CUT_KEYS, answer);
        if (cutKey != null) {
            return switch (cutKey.act()) {
                case ADD -> add(current);
                case REWRITE -> rewrite(current);
            };
        }
        var target = planAt(current, answer);
        if (target == null) {
            notOffered(answer, offered(current));
            return current;
        }
        return openPlan(current, target);
    }

    /**
     * @param cut the cut shown
     * @return the keys the cut prompt offers, derived from the collection its branches accept
     */
    String offered(EpicDecomposition cut) {
        return plansOffered(cut.stagedPlanCount()) + offeredLine(CUT_KEYS);
    }

    /**
     * @param keys the structure a prompt's branches read
     * @return the line the prompt prints as offered
     */
    String offeredLine(List<? extends KeyAct> keys) {
        return String.join(", ", keys.stream().map(KeyAct::key).toList()) + ", " + leaveKey() + ", ?";
    }

    private static <T extends KeyAct> @Nullable T accepted(List<T> keys, String answer) {
        return keys.stream().filter(key -> key.key().equalsIgnoreCase(answer)).findFirst().orElse(null);
    }

    private static String plansOffered(int count) {
        if (count == 0) {
            return "";
        }
        if (count == 1) {
            return "1, ";
        }
        return "1-" + count + ", ";
    }

    private String leaveKey() {
        return prompt.locale().toLowerCase(Locale.ROOT).startsWith("de") ? "v" : "q";
    }

    /** Answers an input a prompt does not offer, or {@code ?}, with one line (03-dialogues.adoc#keys). */
    private void notOffered(String answer, String offered) {
        prompt.raw("?".equals(answer) ? text("operator.dialogue.no_explanation", Map.of())
                            : text("operator.dialogue.not_offered", Map.of("input", clean(answer), "offered", offered)));
    }

    private @Nullable EpicDecomposition agree() throws IOException {
        var checked = api.checkDecomposition(project, epicId);
        if (checked == null) {
            return null;
        }
        if (checked.everyCheckPasses() && api.commit(project, epicId) != null) {
            prompt.raw(text(KEY_DONE, Map.of("epic", clean(epicId),
                                "workstreams", checked.workstreams().size(),
                                "plans", checked.stagedPlanCount())));
            return null;
        }
        return checked;
    }

    private EpicDecomposition rewrite(EpicDecomposition before) throws IOException {
        var words = askWords(KEY_INSTRUCT, Map.of());
        if (words.isEmpty()) {
            return before;
        }
        var after = api.instruct(project, epicId,
                            new DecompositionInstructRequest(null, words, InstructAction.REWRITE));
        prompt.raw(readBack(before, after, null));
        return after;
    }

    private EpicDecomposition add(EpicDecomposition before) throws IOException {
        var words = askWords(KEY_INSTRUCT, Map.of());
        if (words.isEmpty()) {
            return before;
        }
        var after = api.instruct(project, epicId,
                            new DecompositionInstructRequest(null, words, InstructAction.ADD));
        prompt.raw(readBack(before, after, null));
        return after;
    }

    /**
     * Shows one plan and asks what to do with it. {@code e} edits it; keep, back, Enter and the leave
     * key return to the cut. The decomposition contract has no act that drops a plan, so no drop key
     * is offered; any other input is answered with one line and the same prompt.
     */
    private EpicDecomposition openPlan(EpicDecomposition cut, PlacedPlan placed) throws IOException {
        printPlan(placed);
        while (true) {
            var answer = prompt.askRaw(text(KEY_PLAN_PROMPT, Map.of()), STATE_ID,
                                text("decomposition.edit", Map.of()), epicId);
            var planKey = accepted(PLAN_KEYS, answer);
            if (planKey != null) {
                return switch (planKey.act()) {
                    case EDIT -> edit(cut, placed.plan());
                    case KEEP, BACK -> cut;
                };
            }
            if (answer.isEmpty() || ChoicePrompt.isLeave(prompt.locale(), answer)) {
                return cut;
            }
            notOffered(answer, offeredLine(PLAN_KEYS));
        }
    }

    private EpicDecomposition edit(EpicDecomposition before, StagedPlanRecord plan) throws IOException {
        var words = askEditWords(plan);
        if (words.isEmpty()) {
            // No words: the role was asked nothing, so there is no change to read back.
            return before;
        }
        var after = instructEdit(before, plan, words);
        var decision = readBackDecision();
        while (decision == ReadBackAct.INSTRUCT_AGAIN) {
            var more = askEditWords(plan);
            if (!more.isEmpty()) {
                after = instructEdit(after, plan, more);
            }
            decision = readBackDecision();
        }
        if (decision == ReadBackAct.DISCARD) {
            prompt.raw(text("start.decomposition.discarded", Map.of()));
            var reloaded = api.decomposition(project, epicId);
            return reloaded != null ? reloaded : before;
        }
        return after;
    }

    /** Asks for the operator's words for one plan; empty for no words. */
    private String askEditWords(StagedPlanRecord plan) {
        return askWords("start.decomposition.instruct.title", Map.of(KEY_PLAN, clean(plan.planId())));
    }

    /** Sends the operator's words for one plan and reads the change back. */
    private EpicDecomposition instructEdit(EpicDecomposition before, StagedPlanRecord plan, String words)
                        throws IOException {
        var after = api.instruct(project, epicId,
                            new DecompositionInstructRequest(plan.planId(), words, InstructAction.EDIT));
        prompt.raw(readBack(before, after, plan.planId()));
        return after;
    }

    /**
     * Asks how the read-back goes on: Enter accepts, {@code i} instructs again, {@code x} discards.
     * The edit is already in the draft, so the leave key keeps it as it is, like Enter; any other
     * input is answered with one line and the same prompt.
     */
    private @Nullable ReadBackAct readBackDecision() {
        while (true) {
            var answer = prompt.askRaw(text(KEY_READ_BACK_ACCEPT, Map.of()), STATE_ID,
                                text("decomposition.accept", Map.of()), epicId);
            var readBackKey = accepted(READ_BACK_KEYS, answer);
            if (readBackKey != null) {
                return readBackKey.act();
            }
            if (answer.isEmpty() || ChoicePrompt.isLeave(prompt.locale(), answer)) {
                return null;
            }
            notOffered(answer, offeredLine(READ_BACK_KEYS));
        }
    }

    private String askWords(String key, Map<String, ?> args) {
        return prompt.askRaw(text(key, args), STATE_ID,
                            text("decomposition.instruct.prompt", Map.of()), epicId);
    }

    private void show(EpicDecomposition cut) {
        prompt.raw(text("start.step.counter", Map.of("step", 3, "total", 3)) + " "
                            + text(STATE_ID, Map.of()) + Glyphs.SEP + clean(cut.epicId()));
        var index = 1;
        for (var workstream : cut.workstreams()) {
            prompt.raw("  " + clean(workstream.id()) + "  " + clean(workstream.name()));
            for (var plan : workstream.stagedPlans()) {
                prompt.raw("  " + text(KEY_PLAN_OPTION, Map.of(
                                    "index", index,
                                    "plan", clean(plan.planId()),
                                    "surface", surface(plan),
                                    "suffix", suffix(plan))));
                index++;
            }
        }
        prompt.raw(checkLine(cut));
    }

    private String options(EpicDecomposition cut) {
        var checks = cut.everyCheckPasses() ? text(KEY_CHECKED, Map.of())
                            : text(KEY_CHECKS_FAIL, Map.of(KEY_COUNT, cut.findings().size()));
        return text(KEY_PROMPT, Map.of(KEY_COUNT, cut.stagedPlanCount(), KEY_CHECKS, checks));
    }

    private String checkLine(EpicDecomposition cut) {
        if (cut.everyCheckPasses()) {
            return "  " + text(KEY_CHECKED, Map.of());
        }
        var lines = new ArrayList<String>();
        cut.findings().forEach(finding -> lines.add("  " + Glyphs.CROSS + " " + clean(finding.message())));
        lines.add("  " + text(KEY_CHECKS_FAIL, Map.of(KEY_COUNT, cut.findings().size())));
        return String.join("\n", lines);
    }

    private void printPlan(PlacedPlan placed) {
        var plan = placed.plan();
        prompt.raw("  " + clean(plan.planId()));
        prompt.raw("    " + text(KEY_OBJECTIVE, Map.of()) + "     " + value(plan.objective()));
        prompt.raw("    " + text(KEY_SURFACE, Map.of()) + "       " + surface(plan));
        prompt.raw("    " + text(KEY_DEPENDS, Map.of()) + "    "
                            + (plan.dependencies().isEmpty() ? text(KEY_NONE, Map.of())
                            : clean(String.join(", ", plan.dependencies()))));
        prompt.raw("    " + text(KEY_WORKSTREAM, Map.of()) + "    "
                            + clean(placed.workstream().id() + " " + placed.workstream().name()));
    }

    /** A plan of the cut with the workstream it was found in. */
    private record PlacedPlan(WorkstreamRecord workstream, StagedPlanRecord plan) {
    }

    private static @Nullable PlacedPlan planAt(EpicDecomposition cut, String answer) {
        try {
            var index = Integer.parseInt(answer);
            var plans = new ArrayList<PlacedPlan>();
            for (var workstream : cut.workstreams()) {
                workstream.stagedPlans().forEach(plan -> plans.add(new PlacedPlan(workstream, plan)));
            }
            return index >= 1 && index <= plans.size() ? plans.get(index - 1) : null;
        } catch (NumberFormatException _) {
            return null;
        }
    }

    private String surface(StagedPlanRecord plan) {
        return plan.expectedSurface().isEmpty() ? text(KEY_NONE, Map.of())
                            : clean(String.join(", ", plan.expectedSurface()));
    }

    private String suffix(StagedPlanRecord plan) {
        var parts = new ArrayList<String>();
        if (!plan.dependencies().isEmpty()) {
            parts.add(text(KEY_DEPENDS, Map.of()) + " " + clean(String.join(", ", plan.dependencies())));
        }
        if (plan.isLocked()) {
            parts.add(text("decomposition.locked", Map.of()));
        } else if (!StagedPlanRecord.STATUS_STAGED.equals(plan.status())
                            && !StagedPlanRecord.STATUS_COMMITTED.equals(plan.status())) {
            parts.add(text("decomposition.change", Map.of("change", clean(plan.status()))));
        }
        return parts.isEmpty() ? "" : "  " + String.join(Glyphs.SEP, parts);
    }

    private String value(@Nullable String value) {
        return value == null || value.isBlank() ? text(KEY_NONE, Map.of()) : clean(value);
    }

    private String readBack(EpicDecomposition before, EpicDecomposition after, @Nullable String planId) {
        var buffer = new StringWriter();
        try (var writer = new PrintWriter(buffer)) {
            DecompositionSupport.printReadBack(writer, prompt.locale(), before, after, planId);
        }
        return buffer.toString().stripTrailing();
    }

    private static String clean(String value) {
        return TerminalSanitizer.sanitizeLine(value);
    }

    private String text(String key, Map<String, ?> args) {
        return MessageCatalogue.format(prompt.locale(), key, args);
    }
}
