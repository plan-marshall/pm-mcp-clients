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
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.control.DraftedPlan;
import de.planmarshall.api.control.ReviewDisposition;
import de.planmarshall.api.control.ReviewItemAction;
import de.planmarshall.api.control.ReviewItemResource;
import de.planmarshall.api.control.ReviewProposal;
import de.planmarshall.api.control.ReviewReadBackResource;
import de.planmarshall.api.control.ReviewResource;
import de.planmarshall.api.control.WatchTrigger;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.resource.ApiErrorCode;
import de.planmarshall.operator.actions.WorkActionsClient;
import de.planmarshall.operator.dialogue.ChoicePrompt;
import de.planmarshall.operator.dialogue.PromptWrap;
import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.Style;

/**
 * The findings or watches review of an epic ({@code review.open}, {@code review.item},
 * {@code review.keep}, {@code review.drop}, {@code review.commit}, UC-CTL-3).
 *
 * <p>It goes through the register's items one at a time, open ones first, and shows each item's
 * statement, rules, origin, and proposal. An item from outside the machine is printed as text
 * between quotes and never rendered. Keep, drop, the remaining proposals, and the finish write the
 * decisions to the epic's ledger; promote drafts a plan and stages it, and edit rewrites the item,
 * each after its read-back.
 */
final class ReviewDialogue {

    private static final String STATE_ID = "control.review";
    private static final String COUNT_PARAM = "count";
    static final String REGISTER_FINDINGS = "findings";
    static final String REGISTER_WATCHES = "watches";
    private static final String REGISTER_FIELD = "register";
    private static final String REASON_FIELD = "reason";
    private static final String KEY_HELP = "?";
    private static final String KEY_ENTER = "Enter";
    private static final String GAP = "   ";
    private static final String TAIL = GAP + KEY_HELP + GAP + Glyphs.CHEVRON + " ";

    private final OperatorContext context;
    private final PrintWriter out;
    private final StartPrompt prompt;
    /** The item this dialogue had the drafted plan made for, or {@code null} where it drafted none. */
    private @Nullable String draftedFor;
    /** The reason typed for each drop the runtime refused, by the item, offered again at the next one. */
    private final Map<String, String> refusedReasons = new HashMap<>();
    private final WorkActionsClient client;
    private final String epicId;
    private final String register;

    private ReviewDialogue(OperatorContext context, PrintWriter out, String epicId, String register,
                        boolean noInput) {
        this.context = context;
        this.out = out;
        this.epicId = epicId;
        this.register = register;
        this.prompt = new StartPrompt(context, out, context.clientEnvironment().locale(), noInput);
        this.client = new WorkActionsClient(context);
    }

    /**
     * Runs one register's review.
     *
     * @param context  the operator context
     * @param out      the verb's output
     * @param epicId   the epic
     * @param register {@code findings} or {@code watches}
     * @param noInput  whether the verb may ask nothing
     * @return the exit code
     * @throws IOException on transport failure
     */
    static int run(OperatorContext context, PrintWriter out, String epicId, String register,
                        boolean noInput) throws IOException {
        var dialogue = new ReviewDialogue(context, out, epicId,
                            REGISTER_WATCHES.equals(register) ? REGISTER_WATCHES : REGISTER_FINDINGS, noInput);
        try {
            return dialogue.execute();
        } catch (StartPrompt.MissingInputException _) {
            out.println(MessageCatalogue.format(dialogue.prompt.locale(), "operator.actions.review.stopped", Map.of()));
            out.flush();
            return StartDialogue.EXIT_MISSING_INPUT;
        } catch (StartPrompt.InterruptException interrupt) {
            return interrupt.leaveWith(out, MessageCatalogue.format(dialogue.prompt.locale(),
                                "operator.actions.review.left", Map.of("epic", OutputSafety.stripControlSequences(epicId))));
        } catch (StartPrompt.StartLeftException _) {
            return 0;
        }
    }

    private int execute() throws IOException {
        @Nullable
        ReviewResource review = client.review(epicId, register);
        while (review != null) {
            var open = review.openItems();
            review = open.isEmpty() ? finish() : askItem(review, open.getFirst());
        }
        return 0;
    }

    /**
     * Shows an item and does what the operator decides about it.
     *
     * @return the review to go on with, or {@code null} where the operator leaves it
     */
    private @Nullable ReviewResource askItem(ReviewResource review, ReviewItemResource item) throws IOException {
        show(review, item);
        var decision = askDecision(review, item);
        if (decision == null) {
            return null;
        }
        return switch (decision) {
            case KEEP -> keep(item);
            case DROP -> drop(item);
            case PROMOTE -> promote(review, item);
            case EDIT -> edit(review, item);
            case CHAT -> {
                WorkChatDialogue.run(context, out, "epic", epicId, false, !prompt.asks());
                yield client.review(epicId, register);
            }
            case REMAINING -> acceptRemaining(review);
            case FINISH -> finish();
        };
    }

    private enum Decision {
        KEEP, DROP, PROMOTE, EDIT, CHAT, REMAINING, FINISH
    }

    private void show(ReviewResource review, ReviewItemResource item) {
        var style = prompt.style();
        prompt.raw(Style.Role.PLACE, MessageCatalogue.format(prompt.locale(), "control.review.title",
                            Map.of("epic", OutputSafety.stripControlSequences(epicId),
                                                REGISTER_FIELD, register)));
        prompt.raw(Style.Role.MUTED, MessageCatalogue.format(prompt.locale(), "operator.actions.review.progress",
                            Map.of("done", review.decided(), "total", review.total())));
        // The statement stands in its own field below: the item line names the item and its
        // disposition, in the catalogue's word.
        var disposition = dispositionWord(item.disposition().value());
        var itemLine = MessageCatalogue.format(prompt.locale(), "operator.actions.review.item",
                            Map.of("item", OutputSafety.stripControlSequences(item.itemId()),
                                                "state", disposition));
        // The colour follows the wire value; the word shown is the catalogue's.
        var role = OperatorStyle.stateRole(item.disposition().value());
        prompt.raw(OperatorStyle.highlight(itemLine, disposition, role, style,
                            itemLine.lastIndexOf(disposition)));
        field("control.review.statement", text(item));
        if (!item.rules().isEmpty()) {
            field("control.review.rules", String.join("; ", cleanAll(item.rules())));
        }
        field("control.review.origin", OutputSafety.stripControlSequences(item.origin()));
        var proposal = item.proposal();
        if (proposal != null && proposal.knownKind() != null) {
            field("control.review.proposal", proposalWord(item) + Glyphs.SEP + rationale(proposal));
        }
        var draft = review.draftedPlan();
        if (draft != null) {
            showDraft(draft);
        }
    }

    private void showDraft(DraftedPlan draft) {
        prompt.raw(Style.Role.PLACE, MessageCatalogue.format(prompt.locale(), "operator.actions.review.draft",
                            Map.of("plan", OutputSafety.stripControlSequences(draft.planId()))));
        if (draft.objective() != null) {
            field("decomposition.objective", OutputSafety.stripControlSequences(draft.objective()));
        }
        if (!draft.deliverables().isEmpty()) {
            field("decomposition.deliverables", String.join("; ", cleanAll(draft.deliverables())));
        }
        if (!draft.surface().isEmpty()) {
            field("decomposition.surface", String.join(", ", cleanAll(draft.surface())));
        }
    }

    private void field(String labelKey, String value) {
        prompt.line("operator.actions.review.field",
                            Map.of("label", MessageCatalogue.format(prompt.locale(), labelKey, Map.of()),
                                                "text", value));
    }

    private String dispositionWord(String disposition) {
        var key = "control.review.state." + disposition;
        return MessageCatalogue.hasKey(prompt.locale(), key) ? text(key)
                            : OutputSafety.stripControlSequences(disposition);
    }

    /**
     * Asks the decision by its key. Only the keys the prompt draws are taken: the leave key leaves,
     * {@code ?} explains, {@code Enter} alone decides nothing, and any other input is answered with
     * one line and the same prompt ({@code 03-dialogues.adoc#keys}). The prompt wraps between its
     * keys where the terminal is narrower than the row.
     */
    private @Nullable Decision askDecision(ReviewResource review, ReviewItemResource item) {
        var offered = new LinkedHashMap<String, Decision>();
        var options = new StringBuilder();
        offer(offered, options, key("keep"), Decision.KEEP, act("keep", item, ReviewProposal.Kind.KEEP));
        offer(offered, options, key("drop"), Decision.DROP, act("drop", item, ReviewProposal.Kind.DROP));
        offer(offered, options, key("promote"), Decision.PROMOTE,
                            act("promote", item, ReviewProposal.Kind.PROMOTE));
        offer(offered, options, editKey(), Decision.EDIT, text("operator.actions.review.act.edit"));
        offer(offered, options, key("chat"), Decision.CHAT, text("operator.actions.review.act.chat"));
        var proposed = proposed(review.openItems()).size();
        if (proposed > 0) {
            offer(offered, options, key("accept_remaining"), Decision.REMAINING,
                                MessageCatalogue.format(prompt.locale(), "operator.actions.review.act.accept_remaining",
                                                    Map.of(COUNT_PARAM, proposed)));
        }
        offer(offered, options, key("finish"), Decision.FINISH, text("operator.actions.review.finish"));
        options.append(leaveKey()).append(") ").append(text("operator.dialogue.leave")).append(TAIL);
        var keys = String.join(", ", offered.keySet()) + ", " + KEY_HELP + ", " + leaveKey();
        var rendered = wrapped(options.toString());
        while (true) {
            var answer = prompt.askInline(rendered, STATE_ID,
                                MessageCatalogue.format(prompt.locale(), "control.review.title",
                                                    Map.of("epic", epicId, REGISTER_FIELD, register)), epicId);
            if (ChoicePrompt.isLeave(prompt.locale(), answer)) {
                return null;
            }
            var decision = decisionOf(offered, answer);
            if (decision != null) {
                return decision;
            }
            if (answer.isEmpty()) {
                prompt.line(Style.Role.ATTENTION, "operator.dialogue.enter_no_default", Map.of());
            } else if (KEY_HELP.equals(answer)) {
                prompt.line("operator.actions.review.explain", Map.of("leave", leaveKey()));
            } else {
                notOffered(answer, keys);
            }
        }
    }

    /**
     * @param name     the act's name in the catalogue
     * @param item     the item
     * @param proposed the proposal the act stands for
     * @return the act's label, with the marker where the planning role proposes this act; a move to
     *         the watches is asked behind <em>keep</em>
     */
    private String act(String name, ReviewItemResource item, ReviewProposal.Kind proposed) {
        var kind = item.proposal() != null ? item.proposal().knownKind() : null;
        var marked = kind == proposed
                            || kind == ReviewProposal.Kind.MOVE_TO_WATCHES && proposed == ReviewProposal.Kind.KEEP;
        return text("operator.actions.review.act." + name) + (marked ? " " + Glyphs.ARROW_LEFT : "");
    }

    private static @Nullable Decision decisionOf(Map<String, Decision> offered, String answer) {
        for (var entry : offered.entrySet()) {
            if (entry.getKey().equalsIgnoreCase(answer)) {
                return entry.getValue();
            }
        }
        return null;
    }

    /** Wraps a prompt between its keys at the terminal's width; a run that asks nothing opens no terminal. */
    private String wrapped(String row) {
        return prompt.asks() ? PromptWrap.betweenKeys(row, prompt.reader().getTerminal().getColumns()) : row;
    }

    private String editKey() {
        return MessageCatalogue.format(prompt.locale(), "operator.key.edit", Map.of());
    }

    /**
     * Promotes the item to a plan ({@code review.draft-plan}, {@code review.confirm-plan}): the
     * planning role drafts the plan, the draft is shown, and {@code Enter} stages it. {@code e} asks
     * what to change and reads the new draft back; {@code b} returns to the item and stages nothing.
     */
    private ReviewResource promote(ReviewResource review, ReviewItemResource item) throws IOException {
        try {
            var current = review;
            var waiting = current.draftedPlan();
            if (waiting == null) {
                working(text("control.review.drafting"));
                current = act(item, ReviewItemAction.PROMOTE, Map.of());
                draftedFor = item.itemId();
                showDraftOf(current);
                if (current.draftedPlan() == null) {
                    prompt.line(Style.Role.ATTENTION, "operator.actions.review.no_draft", Map.of());
                }
            } else if (!item.itemId().equals(draftedFor)) {
                // The draft carries no item, so one this dialogue did not draft is named as waiting.
                prompt.line(Style.Role.ATTENTION, "operator.actions.review.draft_waiting",
                                    Map.of("plan", OutputSafety.stripControlSequences(waiting.planId())));
                showDraft(waiting);
            }
            return confirmPlan(current, item);
        } catch (OperatorRefusedException refused) {
            return failed(refused);
        }
    }

    private ReviewResource confirmPlan(ReviewResource drafted, ReviewItemResource item) throws IOException {
        var current = drafted;
        var back = MessageCatalogue.format(prompt.locale(), "operator.key.back", Map.of());
        var question = text("operator.actions.review.stage_prompt") + GAP + editKey() + ") "
                            + text("operator.actions.review.act.edit") + GAP + back + ") "
                            + text("operator.actions.review.act.back") + TAIL;
        while (true) {
            var draft = current.draftedPlan();
            if (draft == null) {
                return current;
            }
            var answer = prompt.askInline(wrapped(question), STATE_ID, text("control.review.stage"), epicId);
            leaveIf(answer);
            if (answer.isEmpty()) {
                return stage(item, draft.planId());
            }
            if (back.equalsIgnoreCase(answer)) {
                var returned = act(item, ReviewItemAction.BACK, Map.of());
                draftedFor = null;
                return returned;
            }
            if (editKey().equalsIgnoreCase(answer)) {
                current = redraft(current, item);
            } else if (KEY_HELP.equals(answer)) {
                prompt.line("operator.actions.review.explain_stage", Map.of());
            } else {
                notOffered(answer, KEY_ENTER + ", " + editKey() + ", " + back + ", " + KEY_HELP + ", " + leaveKey());
            }
        }
    }

    /**
     * Stages the drafted plan. A refusal is said and leaves the draft with the runtime, so that a second
     * try stages the same one.
     */
    private ReviewResource stage(ReviewItemResource item, String planId) throws IOException {
        try {
            var staged = act(item, ReviewItemAction.STAGE, Map.of());
            prompt.line(Style.Role.DONE, "operator.actions.review.promoted",
                                Map.of("item", OutputSafety.stripControlSequences(item.itemId()), "plan",
                                                    OutputSafety.stripControlSequences(planId)));
            draftedFor = null;
            return staged;
        } catch (OperatorRefusedException refused) {
            return failed(refused);
        }
    }

    /** Asks what to change in the drafted plan and reads the new draft back; the draft is shown again after. */
    private ReviewResource redraft(ReviewResource drafted, ReviewItemResource item) throws IOException {
        var wording = new Wording("control.review.instruct_plan", text("control.review.redrafting"));
        var proposed = instruct(drafted, item, wording);
        if (proposed.equals(drafted)) {
            return drafted;
        }
        draftedFor = item.itemId();
        var decided = readBack(proposed, item, wording);
        showDraftOf(decided);
        return decided;
    }

    /**
     * Edits the item's statement and rules ({@code review.instruct}, {@code review.rewrite},
     * {@code review.read-back}): the operator's words go to the planning role as they are, and only
     * what it proposes is read back before it applies.
     */
    private ReviewResource edit(ReviewResource review, ReviewItemResource item) throws IOException {
        var wording = new Wording("operator.actions.review.instruct",
                            MessageCatalogue.format(prompt.locale(), "operator.actions.review.rewriting",
                                                Map.of("item", OutputSafety.stripControlSequences(item.itemId()))));
        return readBack(instruct(review, item, wording), item, wording);
    }

    /** The key of the question for the operator's words, and the line that says who works from them. */
    private record Wording(String question, String working) {
    }

    /**
     * Asks the operator's words and sends them, after the act that opens the instruction in the state the
     * review stands in. Where the runtime refuses them, the review is read again, and as long as its
     * instruction stays open, which offers nothing but words, they are asked again.
     *
     * @return the review after the words, or as it stands where they were left empty or refused
     */
    private ReviewResource instruct(ReviewResource review, ReviewItemResource item, Wording wording)
                        throws IOException {
        var current = review;
        do {
            var words = askWords(current, wording.question());
            if (words.isBlank()) {
                return current;
            }
            working(wording.working());
            try {
                var opener = current.instructionOpener();
                if (opener != null) {
                    act(item, opener, Map.of());
                }
                return act(item, ReviewItemAction.INSTRUCT, Map.of("text", words));
            } catch (OperatorRefusedException refused) {
                current = failed(refused);
            }
        } while (current.instructionOpener() == null);
        return current;
    }

    private ReviewResource act(ReviewItemResource item, ReviewItemAction action, Map<String, Object> payload)
                        throws IOException {
        return client.reviewItemAct(epicId, register, item.itemId(), action, payload);
    }

    /**
     * Shows a read-back old against new and asks for it: {@code Enter} applies it, the discard key
     * keeps what was there before, and instruct again asks for other words. Nothing applies without
     * {@code Enter}.
     *
     * @return the review after the read-back was accepted or discarded
     */
    private ReviewResource readBack(ReviewResource proposed, ReviewItemResource item, Wording again)
                        throws IOException {
        var current = proposed;
        var keys = new ReadBackKeys(key("instruct_again"), key("discard"));
        var question = wrapped(text("operator.actions.review.accept_prompt") + " [Enter]" + GAP + keys.instructAgain() + ") "
                            + text("operator.actions.review.act.instruct_again") + GAP + keys.discard() + ") "
                            + text("operator.actions.review.act.discard") + TAIL);
        ReviewReadBackResource shown = null;
        while (true) {
            var readBack = current.readBack();
            if (readBack == null) {
                return current;
            }
            if (!readBack.equals(shown)) {
                showChange(readBack.before(), readBack.after());
                shown = readBack;
            }
            var answer = prompt.askInline(question, STATE_ID, text("control.review.accept"), epicId);
            leaveIf(answer);
            var step = readBackAnswer(current, answer, keys, item, again);
            if (step.done()) {
                return step.review();
            }
            current = step.review();
        }
    }

    /** The keys of the read-back beside {@code Enter}. */
    private record ReadBackKeys(String instructAgain, String discard) {
    }

    /** The review after one answer to the read-back, and whether the read-back is decided with it. */
    private record ReadBackStep(ReviewResource review, boolean done) {
    }

    /**
     * Takes one answer to the read-back. A refused act is said, and the review is read again: a
     * read-back that still stands there is asked again.
     */
    private ReadBackStep readBackAnswer(ReviewResource current, String answer, ReadBackKeys keys,
                        ReviewItemResource item, Wording again) throws IOException {
        try {
            if (answer.isEmpty()) {
                return new ReadBackStep(act(item, ReviewItemAction.ACCEPT, Map.of()), true);
            }
            if (keys.discard().equalsIgnoreCase(answer)) {
                return new ReadBackStep(act(item, ReviewItemAction.DISCARD, Map.of()), true);
            }
            if (keys.instructAgain().equalsIgnoreCase(answer)) {
                return new ReadBackStep(instruct(current, item, again), false);
            }
        } catch (OperatorRefusedException refused) {
            return new ReadBackStep(failed(refused), false);
        }
        if (KEY_HELP.equals(answer)) {
            prompt.line("operator.actions.review.explain_read_back", Map.of());
        } else {
            notOffered(answer, KEY_ENTER + ", " + keys.instructAgain() + ", " + keys.discard() + ", " + KEY_HELP
                                + ", " + leaveKey());
        }
        return new ReadBackStep(current, false);
    }

    private void showChange(@Nullable String before, @Nullable String after) {
        if (before != null && !before.isBlank()) {
            prompt.raw(Style.Role.MUTED, "  - " + OutputSafety.stripControlSequences(before).replace('\n', ' '));
        }
        if (after != null && !after.isBlank()) {
            prompt.raw("  + " + OutputSafety.stripControlSequences(after).replace('\n', ' '));
        }
    }

    private void showDraftOf(ReviewResource review) {
        var draft = review.draftedPlan();
        if (draft != null) {
            showDraft(draft);
        }
    }

    private void working(String what) {
        prompt.raw(Style.Role.MUTED, "    " + Glyphs.RUNNING + "  " + what);
    }

    /** Asks the operator's words; an instruction that stands open takes nothing else, so empty ones are asked again. */
    private String askWords(ReviewResource review, String key) {
        String words;
        do {
            // The leave key leaves here as at every prompt: nothing is sent (03-dialogues.adoc#keys).
            words = prompt.askInline("  " + text(key) + StartPrompt.SUFFIX, STATE_ID, text(key), epicId);
            leaveIf(words);
        } while (words.isBlank() && review.instructionOpener() == null);
        return words;
    }

    /** Names an act the runtime refused and reads the review again, as the runtime holds it now. */
    private ReviewResource failed(OperatorRefusedException refused) throws IOException {
        sayRefused(refused);
        return client.review(epicId, register);
    }

    private void sayRefused(OperatorRefusedException refused) {
        prompt.line(Style.Role.DANGER, "control.review.failed", Map.of(REASON_FIELD,
                            OutputSafety.stripControlSequences(refused.message(prompt.locale()))));
    }

    private static void offer(Map<String, Decision> offered, StringBuilder options, String key, Decision decision,
                        String label) {
        offered.put(key, decision);
        options.append(key).append(") ").append(label).append("   ");
    }

    private void notOffered(String answer, String offered) {
        prompt.line(Style.Role.ATTENTION, "operator.dialogue.not_offered",
                            Map.of("input", OutputSafety.stripControlSequences(answer), "offered", offered));
    }

    private String leaveKey() {
        return prompt.locale().toLowerCase(Locale.ROOT).startsWith("de") ? "v" : "q";
    }

    /** Leaves the review where it is: nothing more is sent. */
    private void leaveIf(String answer) {
        if (ChoicePrompt.isLeave(prompt.locale(), answer)) {
            throw new StartPrompt.StartLeftException();
        }
    }

    private ReviewResource keep(ReviewItemResource item) throws IOException {
        var other = REGISTER_FINDINGS.equals(register) ? REGISTER_WATCHES : REGISTER_FINDINGS;
        var stay = !"2".equals(askOneOfTwo("", registerLabel(register), registerLabel(other),
                            "control.review.keep_finding"));
        var disposition = stay ? keptValue() : movedValue();
        var payload = new LinkedHashMap<String, Object>();
        payload.put("as", disposition == ReviewDisposition.KEPT ? "finding" : "watch");
        if (!stay && disposition == ReviewDisposition.WATCH) {
            // A watch is written with what makes it be checked again, so a new one names it.
            var onAdvance = "2".equals(askOneOfTwo(text("control.review.trigger") + GAP,
                                text("control.review.trigger_landing"), text("control.review.trigger_base"),
                                "control.review.trigger"));
            var trigger = onAdvance ? WatchTrigger.BASE_ADVANCED : WatchTrigger.LANDING;
            payload.put("trigger", Map.of("kind", trigger.wireValue()));
        }
        var updated = decide(item, disposition, ReviewItemAction.KEEP, payload);
        return updated != null ? updated : client.review(epicId, register);
    }

    /** Asks which of two is meant; {@code Enter} takes the first, and the leave key leaves. */
    private String askOneOfTwo(String lead, String first, String second, String need) {
        while (true) {
            var answer = prompt.askRaw(lead + "1) " + first + "  2) " + second, STATE_ID, text(need), epicId);
            leaveIf(answer);
            if (answer.isEmpty() || "1".equals(answer) || "2".equals(answer)) {
                return answer;
            }
            notOffered(answer, "1-2, " + leaveKey());
        }
    }

    /**
     * Records an item's disposition and prints what was recorded. A refusal is printed and ends
     * nothing: the review goes on as the runtime holds it then.
     *
     * @return the review after the disposition, or {@code null} where the runtime refused it
     */
    private @Nullable ReviewResource decide(ReviewItemResource item, ReviewDisposition disposition,
                        ReviewItemAction action, Map<String, Object> payload) throws IOException {
        var itemId = OutputSafety.stripControlSequences(item.itemId());
        ReviewResource updated;
        try {
            updated = act(item, action, payload);
        } catch (OperatorRefusedException refused) {
            prompt.line(Style.Role.DANGER, "control.review.failed_item", Map.of("item", itemId, REASON_FIELD,
                                OutputSafety.stripControlSequences(refused.message(prompt.locale()))));
            return null;
        }
        if (disposition == ReviewDisposition.DROPPED) {
            prompt.line(Style.Role.DANGER, "operator.actions.review.dropped", Map.of("item", itemId));
        } else {
            prompt.line(Style.Role.DONE, disposition == keptValue() ? "operator.actions.review.kept"
                                                    : "operator.actions.review.moved",
                                Map.of("item", itemId, REGISTER_FIELD, disposition == ReviewDisposition.KEPT
                                                    ? REGISTER_FINDINGS : REGISTER_WATCHES));
        }
        return updated;
    }

    private ReviewResource drop(ReviewItemResource item) throws IOException {
        var before = refusedReasons.getOrDefault(item.itemId(), "");
        var question = text("control.review.drop_reason")
                            + (before.isEmpty() ? "" : " [" + OutputSafety.stripControlSequences(before) + "]");
        var reason = askReason(question, before);
        while (reason.isBlank()) {
            // What is dropped leaves the epic's work for good, so its reason is recorded with it.
            prompt.line("operator.actions.end.reason_required", Map.of());
            reason = askReason(question, before);
        }
        var updated = decide(item, ReviewDisposition.DROPPED, ReviewItemAction.DROP, Map.of(REASON_FIELD, reason));
        if (updated == null) {
            refusedReasons.put(item.itemId(), reason);
            return client.review(epicId, register);
        }
        refusedReasons.remove(item.itemId());
        return updated;
    }

    /** Asks why an item is dropped; {@code Enter} takes the reason a refused act was given before. */
    private String askReason(String question, String before) {
        var reason = prompt.askRaw(question, STATE_ID, text("control.review.drop"), epicId);
        leaveIf(reason);
        return reason.isBlank() ? before : reason;
    }

    /**
     * Takes the proposal of every item not decided yet ({@code review.accept-remaining}), after one
     * confirmation that lists them. It is one act that names each item as it was listed: where one
     * changed since, the runtime accepts nothing and the review is shown again. An item whose proposal
     * needs a drafted plan or a trigger stays open, and the lines after the act say how many do.
     */
    private ReviewResource acceptRemaining(ReviewResource review) throws IOException {
        var open = review.openItems();
        var proposed = proposed(open);
        var decided = (int) proposed.stream().filter(ReviewItemResource::isDecidedByItsProposal).count();
        prompt.line("operator.actions.review.remaining", Map.of(COUNT_PARAM, proposed.size()));
        open.forEach(this::showProposal);
        if (decided == 0) {
            sayStillOpen(proposed.size(), open.size() - proposed.size());
            return review;
        }
        var answer = prompt.askRaw(MessageCatalogue.format(prompt.locale(),
                            "control.review.accept_remaining_confirm",
                            Map.of(COUNT_PARAM, decided)) + "   " + text("operator.actions.yes_no"), STATE_ID,
                            MessageCatalogue.format(prompt.locale(), "control.review.accept_remaining",
                                                Map.of(COUNT_PARAM, decided)), epicId);
        if (!Answers.isYes(answer)) {
            return review;
        }
        try {
            var leftOpen = client.acceptRemaining(epicId, register, proposed).size();
            prompt.line(Style.Role.DONE, "control.review.remaining_taken",
                                Map.of(COUNT_PARAM, proposed.size() - leftOpen));
            sayStillOpen(leftOpen, open.size() - proposed.size());
        } catch (OperatorRefusedException refused) {
            if (refused.code() == ApiErrorCode.CONFLICT) {
                prompt.line(Style.Role.ATTENTION, "control.review.remaining_conflict", Map.of());
            } else {
                sayRefused(refused);
            }
        }
        return client.review(epicId, register);
    }

    /** Lists one item with its proposal, and says of one the act does not decide that it stays open. */
    private void showProposal(ReviewItemResource item) {
        prompt.raw("  " + OutputSafety.stripControlSequences(item.itemId()) + "  " + firstLine(item.statement()));
        var proposal = item.proposal();
        prompt.raw("      " + proposalWord(item)
                            + (item.isDecidedByItsProposal() ? "" : Glyphs.SEP + text("control.review.stays_open"))
                            + (proposal != null && proposal.knownKind() != null
                            ? Glyphs.SEP + rationale(proposal) : ""));
    }

    private void sayStillOpen(int leftOpen, int withoutProposal) {
        if (leftOpen > 0) {
            prompt.line(Style.Role.ATTENTION, "control.review.remaining_left", Map.of(COUNT_PARAM, leftOpen));
        }
        if (withoutProposal > 0) {
            prompt.line(Style.Role.ATTENTION, "control.review.remaining_none", Map.of(COUNT_PARAM, withoutProposal));
        }
    }

    private static List<ReviewItemResource> proposed(List<ReviewItemResource> items) {
        return items.stream().filter(ReviewItemResource::hasProposalToAnswer).toList();
    }

    private String proposalWord(ReviewItemResource item) {
        var kind = item.proposal() != null ? item.proposal().knownKind() : null;
        return MessageCatalogue.format(prompt.locale(), "control.review.proposal_kind",
                            Map.of("kind", kind != null ? kind.wireValue() : "none"));
    }

    private static String rationale(ReviewProposal proposal) {
        return OutputSafety.stripControlSequences(proposal.rationale()).replace('\n', ' ');
    }

    /**
     * Asks whether to write the decisions to the ledger, and writes them. A refusal is printed and
     * leaves the review open.
     *
     * @return the review as the runtime holds it after a refusal, or {@code null} where it is finished
     *         or the operator says no
     */
    private @Nullable ReviewResource finish() throws IOException {
        var answer = prompt.askRaw(MessageCatalogue.format(prompt.locale(), "control.review.finish", Map.of())
                            + "   " + text("operator.actions.yes_no"), STATE_ID,
                            MessageCatalogue.format(prompt.locale(), "control.review.finish", Map.of()), epicId);
        if (!Answers.isYes(answer)) {
            return null;
        }
        ReviewResource finished;
        try {
            finished = client.finishReview(epicId, register);
        } catch (OperatorRefusedException refused) {
            return failed(refused);
        }
        prompt.line(Style.Role.DONE, "operator.actions.review.finished",
                            Map.of("epic", OutputSafety.stripControlSequences(epicId),
                                                "done", finished.decided(), "total", finished.total()));
        return null;
    }

    private ReviewDisposition keptValue() {
        return REGISTER_FINDINGS.equals(register) ? ReviewDisposition.KEPT : ReviewDisposition.WATCH;
    }

    private ReviewDisposition movedValue() {
        return REGISTER_FINDINGS.equals(register) ? ReviewDisposition.WATCH : ReviewDisposition.KEPT;
    }

    private String registerLabel(String register) {
        var labelKey = REGISTER_FINDINGS.equals(register)
                            ? "operator.actions.review.keep_finding"
                            : "operator.actions.review.keep_watch";
        return MessageCatalogue.format(prompt.locale(), labelKey, Map.of());
    }

    private String text(String key) {
        return MessageCatalogue.format(prompt.locale(), key, Map.of());
    }

    private String key(String name) {
        return MessageCatalogue.format(prompt.locale(), "operator.actions.key." + name, Map.of());
    }

    private String text(ReviewItemResource item) {
        var statement = OutputSafety.stripControlSequences(item.statement()).replace('\n', ' ');
        if (item.isUntrusted()) {
            return "\"" + statement + "\"   "
                                + prompt.paint(Style.Role.ATTENTION,
                                MessageCatalogue.format(prompt.locale(),
                                                    "operator.actions.review.untrusted", Map.of()));
        }
        return statement;
    }

    private static String firstLine(String text) {
        var clean = OutputSafety.stripControlSequences(text).replace('\n', ' ').trim();
        return clean.length() > 60 ? clean.substring(0, 60) + Glyphs.ELLIPSIS : clean;
    }

    private static List<String> cleanAll(List<String> values) {
        var clean = new ArrayList<String>(values.size());
        for (var value : values) {
            clean.add(OutputSafety.stripControlSequences(value).replace('\n', ' '));
        }
        return clean;
    }
}
