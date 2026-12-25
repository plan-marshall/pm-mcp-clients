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
import java.util.Objects;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.control.DraftedPlan;
import de.planmarshall.api.control.ReviewDisposition;
import de.planmarshall.api.control.ReviewItemResource;
import de.planmarshall.api.control.ReviewProposal;
import de.planmarshall.api.control.ReviewReadBackResource;
import de.planmarshall.api.control.ReviewResource;
import de.planmarshall.api.message.MessageCatalogue;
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
    private static final String KEY_HELP = "?";
    private static final String KEY_ENTER = "Enter";
    private static final String GAP = "   ";
    private static final String SEPARATOR = " · ";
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
            field("control.review.proposal", proposalWord(item) + SEPARATOR + rationale(proposal));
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
                current = client.promoteItem(epicId, register, item.itemId(), null);
                draftedFor = item.itemId();
                showDraftOf(current);
                if (current.draftedPlan() == null) {
                    prompt.line(Style.Role.ATTENTION, "operator.actions.review.no_draft", Map.of());
                }
            } else if (!item.itemId().equals(draftedFor)) {
                // The draft carries no item: one this dialogue did not draft for this item is named as
                // what it is before staging is offered.
                prompt.line(Style.Role.ATTENTION, "operator.actions.review.draft_waiting",
                                    Map.of("plan", OutputSafety.stripControlSequences(waiting.planId())));
                showDraft(waiting);
            }
            return confirmPlan(current, item);
        } catch (OperatorRefusedException refused) {
            return failed(review, refused);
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
                return stage(current, item, draft.planId());
            }
            if (back.equalsIgnoreCase(answer)) {
                return current;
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
     * Stages the drafted plan. A refusal is said and leaves the review as it stood at the prompt, the
     * draft and what was changed in it included, so that a second try stages the same draft.
     */
    private ReviewResource stage(ReviewResource drafted, ReviewItemResource item, String planId) throws IOException {
        try {
            var staged = client.stagePlan(epicId, register);
            var plan = OutputSafety.stripControlSequences(planId);
            if (item.itemId().equals(draftedFor)) {
                prompt.line(Style.Role.DONE, "operator.actions.review.promoted",
                                    Map.of("item", OutputSafety.stripControlSequences(item.itemId()), "plan", plan));
            } else {
                // Which item an earlier draft was made for is not known here: only the plan is named.
                prompt.line(Style.Role.DONE, "operator.actions.review.staged", Map.of("plan", plan));
            }
            draftedFor = null;
            return staged;
        } catch (OperatorRefusedException refused) {
            return failed(drafted, refused);
        }
    }

    /** Asks what to change in the drafted plan and reads the new draft back; the draft is shown again after. */
    private ReviewResource redraft(ReviewResource drafted, ReviewItemResource item) throws IOException {
        Instruction instruct = () -> {
            var words = askWords("control.review.instruct_plan");
            if (words.isBlank()) {
                return null;
            }
            working(text("control.review.redrafting"));
            var redrafted = client.promoteItem(epicId, register, item.itemId(), words);
            draftedFor = item.itemId();
            return redrafted;
        };
        ReviewResource proposed;
        try {
            proposed = instruct.send();
        } catch (OperatorRefusedException refused) {
            // A refused redraft leaves the draft that stands.
            return failed(drafted, refused);
        }
        if (proposed == null) {
            return drafted;
        }
        var decided = readBack(proposed, instruct);
        showDraftOf(decided);
        return decided;
    }

    /**
     * Edits the item's statement and rules ({@code review.instruct}, {@code review.rewrite},
     * {@code review.read-back}): the operator's words go to the planning role as they are, and only
     * what it proposes is read back before it applies.
     */
    private ReviewResource edit(ReviewResource review, ReviewItemResource item) throws IOException {
        Instruction instruct = () -> {
            var words = askWords("operator.actions.review.instruct");
            if (words.isBlank()) {
                return null;
            }
            working(MessageCatalogue.format(prompt.locale(), "operator.actions.review.rewriting",
                                Map.of("item", OutputSafety.stripControlSequences(item.itemId()))));
            return client.editItem(epicId, register, item.itemId(), words);
        };
        try {
            var proposed = instruct.send();
            return proposed == null ? review : readBack(proposed, instruct);
        } catch (OperatorRefusedException refused) {
            return failed(review, refused);
        }
    }

    /** Asks the operator's words and sends them; {@code null} when the words were left empty. */
    @FunctionalInterface
    private interface Instruction {
        @Nullable
        ReviewResource send() throws IOException;
    }

    /**
     * Shows a read-back old against new and asks for it: {@code Enter} applies it, the discard key
     * keeps what was there before, and instruct again asks for other words. Nothing applies without
     * {@code Enter}.
     *
     * @return the review after the read-back was accepted or discarded
     */
    private ReviewResource readBack(ReviewResource proposed, Instruction again) throws IOException {
        var current = proposed;
        var keys = new ReadBackKeys(key("instruct_again"), key("discard"));
        var question = wrapped(text("operator.actions.review.accept_prompt") + GAP + keys.instructAgain() + ") "
                            + text("operator.actions.review.act.instruct_again") + GAP + keys.discard() + ") "
                            + text("operator.actions.review.act.discard") + TAIL);
        ReviewReadBackResource shown = null;
        while (true) {
            var readBack = current.readBack();
            if (readBack == null) {
                return current;
            }
            if (readBack != shown) {
                showChange(readBack.before(), readBack.after());
                shown = readBack;
            }
            var answer = prompt.askInline(question, STATE_ID, text("control.review.accept"), epicId);
            leaveIf(answer);
            var step = readBackAnswer(current, answer, keys, again);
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
     * Takes one answer to the read-back. A refused act is said and leaves the read-back as it stood,
     * so that it is asked again.
     */
    private ReadBackStep readBackAnswer(ReviewResource current, String answer, ReadBackKeys keys, Instruction again)
                        throws IOException {
        try {
            if (answer.isEmpty()) {
                return new ReadBackStep(client.acceptReadBack(epicId, register), true);
            }
            if (keys.discard().equalsIgnoreCase(answer)) {
                return new ReadBackStep(client.discardReadBack(epicId, register), true);
            }
            if (keys.instructAgain().equalsIgnoreCase(answer)) {
                var next = again.send();
                return new ReadBackStep(next != null ? next : current, false);
            }
        } catch (OperatorRefusedException refused) {
            return new ReadBackStep(failed(current, refused), false);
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

    private String askWords(String key) {
        // The leave key leaves here as at every prompt: nothing is sent (03-dialogues.adoc#keys).
        var words = prompt.askInline("  " + text(key) + StartPrompt.SUFFIX, STATE_ID, text(key), epicId);
        leaveIf(words);
        return words;
    }

    /** Names an act the runtime refused and leaves the review as it was. */
    private ReviewResource failed(ReviewResource review, OperatorRefusedException refused) {
        sayRefused(refused);
        return review;
    }

    private void sayRefused(OperatorRefusedException refused) {
        prompt.line(Style.Role.DANGER, "control.review.failed", Map.of("reason",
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
        String answer;
        while (true) {
            answer = prompt.askRaw("1) " + registerLabel(register) + "  2) " + registerLabel(other), STATE_ID,
                                MessageCatalogue.format(prompt.locale(), "control.review.keep_finding", Map.of()),
                                epicId);
            leaveIf(answer);
            if (answer.isEmpty() || "1".equals(answer) || "2".equals(answer)) {
                break;
            }
            notOffered(answer, "1-2, " + leaveKey());
        }
        boolean stay = !"2".equals(answer);
        var disposition = stay ? keptValue() : movedValue();
        var updated = decide(item, disposition, null);
        return updated != null ? updated : client.review(epicId, register);
    }

    /**
     * Records an item's disposition and prints what was recorded. A refusal is printed and ends
     * nothing: the review goes on as the runtime holds it then.
     *
     * @return the review after the disposition, or {@code null} where the runtime refused it
     */
    private @Nullable ReviewResource decide(ReviewItemResource item, ReviewDisposition disposition,
                        @Nullable String reason) throws IOException {
        var itemId = OutputSafety.stripControlSequences(item.itemId());
        ReviewResource updated;
        try {
            updated = client.disposition(epicId, item.itemId(), disposition.value(), reason);
        } catch (OperatorRefusedException refused) {
            prompt.line(Style.Role.DANGER, "control.review.failed_item", Map.of("item", itemId, "reason",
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
        var updated = decide(item, ReviewDisposition.DROPPED, reason);
        if (updated == null) {
            refusedReasons.put(item.itemId(), reason);
            return client.review(epicId, register);
        }
        refusedReasons.remove(item.itemId());
        return updated;
    }

    /** Asks why an item is dropped; {@code Enter} takes the reason a refused act was given before. */
    private String askReason(String question, String before) throws IOException {
        var reason = prompt.askRaw(question, STATE_ID, text("control.review.drop"), epicId);
        leaveIf(reason);
        return reason.isBlank() ? before : reason;
    }

    /**
     * Takes the proposal of every item not decided yet ({@code review.accept-remaining}), after one
     * confirmation that lists them. An item whose proposal cannot be taken this way stays open, and
     * the lines after the act say how many do and why. An act the runtime refuses is named and the
     * others go on.
     */
    private ReviewResource acceptRemaining(ReviewResource review) throws IOException {
        var open = review.openItems();
        var taken = open.stream().filter(item -> item.acceptedDisposition(register) != null).toList();
        prompt.line("operator.actions.review.remaining", Map.of(COUNT_PARAM, proposed(open).size()));
        open.forEach(this::showProposal);
        if (taken.isEmpty()) {
            sayStillOpen(open);
            return review;
        }
        var answer = prompt.askRaw(MessageCatalogue.format(prompt.locale(),
                            "control.review.accept_remaining_confirm",
                            Map.of(COUNT_PARAM, taken.size())) + "   " + text("operator.actions.yes_no"), STATE_ID,
                            MessageCatalogue.format(prompt.locale(), "control.review.accept_remaining",
                                                Map.of(COUNT_PARAM, taken.size())), epicId);
        if (!Answers.isYes(answer)) {
            return review;
        }
        for (var item : taken) {
            var disposition = Objects.requireNonNull(item.acceptedDisposition(register));
            var proposal = Objects.requireNonNull(item.proposal());
            decide(item, disposition, disposition == ReviewDisposition.DROPPED ? proposal.rationale() : null);
        }
        sayStillOpen(open);
        return client.review(epicId, register);
    }

    /** Lists one item with its proposal, and says of one whose proposal is not taken that it stays open. */
    private void showProposal(ReviewItemResource item) {
        prompt.raw("  " + OutputSafety.stripControlSequences(item.itemId()) + "  " + firstLine(item.statement()));
        var proposal = item.proposal();
        prompt.raw("      " + proposalWord(item)
                            + (item.acceptedDisposition(register) == null ? SEPARATOR + text("control.review.stays_open") : "")
                            + (proposal != null && proposal.knownKind() != null ? SEPARATOR + rationale(proposal) : ""));
    }

    private void sayStillOpen(List<ReviewItemResource> open) {
        var forAPlan = open.stream().filter(ReviewDialogue::isProposedForAPlan).count();
        var withoutProposal = open.stream().filter(item -> item.acceptedDisposition(register) == null).count() - forAPlan;
        if (forAPlan > 0) {
            prompt.line(Style.Role.ATTENTION, "control.review.remaining_plan", Map.of(COUNT_PARAM, forAPlan));
        }
        if (withoutProposal > 0) {
            prompt.line(Style.Role.ATTENTION, "control.review.remaining_none", Map.of(COUNT_PARAM, withoutProposal));
        }
    }

    private static List<ReviewItemResource> proposed(List<ReviewItemResource> items) {
        return items.stream().filter(item -> item.proposal() != null && item.proposal().knownKind() != null).toList();
    }

    private static boolean isProposedForAPlan(ReviewItemResource item) {
        return item.proposal() != null && item.proposal().knownKind() == ReviewProposal.Kind.PROMOTE;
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
            finished = client.commitReview(epicId);
        } catch (OperatorRefusedException refused) {
            sayRefused(refused);
            return client.review(epicId, register);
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
