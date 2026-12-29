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
import java.util.Map;
import java.util.Objects;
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
import de.planmarshall.operator.dialogue.PromptKeys;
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
    private static final String EPIC = "epic";
    private static final String FIRST = "1";
    private static final String SECOND = "2";

    private final OperatorContext context;
    private final StartPrompt prompt;
    /** The item this dialogue had the drafted plan made for, or {@code null} where it drafted none. */
    private @Nullable String draftedFor;
    /** The reason typed for each drop the runtime refused, by the item, offered again at the next one. */
    private final Map<String, String> refusedReasons = new HashMap<>();
    private final WorkActionsClient client;
    private final String epicId;
    private final String register;

    private ReviewDialogue(OperatorContext context, StartPrompt prompt, String epicId, String register) {
        this.context = context;
        this.epicId = epicId;
        this.register = register;
        this.prompt = prompt;
        this.client = new WorkActionsClient(context);
    }

    /**
     * Runs one register's review with one output, as the console does.
     *
     * @param context  the operator context
     * @param out      the output
     * @param epicId   the epic
     * @param register {@code findings} or {@code watches}
     * @param noInput  whether the verb may ask nothing
     * @return the exit code
     * @throws IOException on transport failure
     */
    static int run(OperatorContext context, PrintWriter out, String epicId, String register,
                        boolean noInput) throws IOException {
        return run(context, new StartPrompt(context, out, context.clientEnvironment().locale(), noInput), epicId, register);
    }

    /**
     * Runs one register's review.
     *
     * @param context  the operator context
     * @param prompt   the verb's prompt
     * @param epicId   the epic
     * @param register {@code findings} or {@code watches}
     * @return the exit code
     * @throws IOException on transport failure
     */
    static int run(OperatorContext context, StartPrompt prompt, String epicId, String register) throws IOException {
        var dialogue = new ReviewDialogue(context, prompt, epicId,
                            REGISTER_WATCHES.equals(register) ? REGISTER_WATCHES : REGISTER_FINDINGS);
        try {
            prompt.fitPages();
            return dialogue.execute();
        } catch (StartPrompt.MissingInputException _) {
            prompt.line("operator.actions.review.stopped", Map.of());
            return StartDialogue.EXIT_MISSING_INPUT;
        } catch (StartPrompt.StartLeftException left) {
            return left.leaveWith(prompt.out(), MessageCatalogue.format(prompt.locale(),
                                "operator.actions.review.left", Map.of(EPIC, OutputSafety.stripControlSequences(epicId))));
        }
    }

    private int execute() throws IOException {
        @Nullable
        ReviewResource review = client.review(epicId, register);
        while (review != null) {
            var open = review.openItems();
            review = open.isEmpty() ? finishDecided(review) : askItem(review, open.getFirst());
        }
        return 0;
    }

    /**
     * Shows an item and does what the operator decides about it.
     *
     * @return the review to go on with, or {@code null} where it is finished
     */
    private @Nullable ReviewResource askItem(ReviewResource review, ReviewItemResource item) throws IOException {
        show(review, item);
        return switch (askDecision(review, item)) {
            case KEEP -> keep(review, item);
            case DROP -> drop(item);
            case PROMOTE -> promote(review, item);
            case GIVE_UP_DRAFT -> giveUpDraft(item);
            case EDIT -> edit(review, item);
            case CHAT -> chat(review, item);
            case REMAINING -> acceptRemaining(review);
            case FINISH -> finish(review);
        };
    }

    private enum Decision {
        KEEP, DROP, PROMOTE, GIVE_UP_DRAFT, EDIT, CHAT, REMAINING, FINISH
    }

    private void show(ReviewResource review, ReviewItemResource item) {
        showHead(review);
        showItemLine(item);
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
            if (!item.itemId().equals(draftedFor)) {
                // The draft carries no item, so one this dialogue did not draft is named as waiting.
                prompt.line(Style.Role.ATTENTION, "operator.actions.review.draft_waiting",
                                    Map.of("plan", OutputSafety.stripControlSequences(draft.planId()), "back", backKey()));
            }
            showDraft(draft);
        }
    }

    private void showHead(ReviewResource review) {
        prompt.raw(Style.Role.PLACE, MessageCatalogue.format(prompt.locale(), "control.review.title",
                            Map.of(EPIC, OutputSafety.stripControlSequences(epicId), REGISTER_FIELD, register)));
        prompt.raw(Style.Role.MUTED, MessageCatalogue.format(prompt.locale(), "operator.actions.review.progress",
                            Map.of("done", review.decided(), "total", review.total())));
    }

    /**
     * Prints the item's id with its disposition in the catalogue's word. The statement stands in its own
     * line below; the colour follows the wire value.
     */
    private void showItemLine(ReviewItemResource item) {
        var disposition = dispositionWord(item.disposition().value());
        var itemLine = MessageCatalogue.format(prompt.locale(), "operator.actions.review.item",
                            Map.of("item", OutputSafety.stripControlSequences(item.itemId()), "state", disposition));
        prompt.raw(OperatorStyle.highlight(itemLine, disposition, OperatorStyle.stateRole(item.disposition().value()),
                            prompt.style(), itemLine.lastIndexOf(disposition)));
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
     * Asks the decision by its key; {@code Enter} alone decides nothing. Promote is offered only while no
     * drafted plan waits, or for the item this dialogue drafted it for: a draft does not say which item it
     * belongs to, and the wrong one would be promoted. Such a draft can be given up instead, which stages
     * nothing and lets an item be promoted anew.
     */
    private Decision askDecision(ReviewResource review, ReviewItemResource item) {
        var decisions = new LinkedHashMap<String, Decision>();
        var keys = PromptKeys.of(prompt.locale());
        offer(decisions, keys, key("keep"), Decision.KEEP, act("keep", item, ReviewProposal.Kind.KEEP));
        offer(decisions, keys, key("drop"), Decision.DROP, act("drop", item, ReviewProposal.Kind.DROP));
        if (review.draftedPlan() == null || item.itemId().equals(draftedFor)) {
            offer(decisions, keys, key("promote"), Decision.PROMOTE,
                                act("promote", item, ReviewProposal.Kind.PROMOTE));
        } else {
            offer(decisions, keys, backKey(), Decision.GIVE_UP_DRAFT, text("operator.actions.review.act.give_up_draft"));
        }
        offer(decisions, keys, editKey(), Decision.EDIT, text("operator.actions.review.act.edit"));
        offer(decisions, keys, key("chat"), Decision.CHAT, text("operator.actions.review.act.chat"));
        var proposed = proposed(review.openItems()).size();
        if (proposed > 0) {
            offer(decisions, keys, key("accept_remaining"), Decision.REMAINING,
                                MessageCatalogue.format(prompt.locale(), "operator.actions.review.act.accept_remaining",
                                                    Map.of(COUNT_PARAM, proposed)));
        }
        offer(decisions, keys, key("finish"), Decision.FINISH, text("operator.actions.review.finish"));
        var title = MessageCatalogue.format(prompt.locale(), "control.review.title",
                            Map.of(EPIC, epicId, REGISTER_FIELD, register));
        var answer = ask(keys, title, MessageCatalogue.format(prompt.locale(), "operator.actions.review.explain",
                            Map.of("leave", ChoicePrompt.leaveKey(prompt.locale()))));
        return Objects.requireNonNull(decisions.get(answer), "an offered key decides");
    }

    private static void offer(Map<String, Decision> decisions, PromptKeys keys, String key, Decision decision,
                        String label) {
        decisions.put(key, decision);
        keys.key(key, label);
    }

    private String ask(PromptKeys keys, String need, String explanation) {
        return prompt.askKeys(keys, STATE_ID, need, epicId, explanation);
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
            if (current.draftedPlan() == null) {
                working(text("control.review.drafting"));
                current = act(item, ReviewItemAction.PROMOTE, Map.of());
                draftedFor = item.itemId();
                showDraftOf(current);
                if (current.draftedPlan() == null) {
                    prompt.line(Style.Role.ATTENTION, "operator.actions.review.no_draft", Map.of());
                }
            }
            return confirmPlan(current, item);
        } catch (OperatorRefusedException refused) {
            return failed(refused);
        }
    }

    /** Gives up a draft that waited before this dialogue: nothing is staged, and what the runtime refuses is said. */
    private ReviewResource giveUpDraft(ReviewItemResource item) throws IOException {
        try {
            return act(item, ReviewItemAction.BACK, Map.of());
        } catch (OperatorRefusedException refused) {
            return failed(refused);
        }
    }

    private ReviewResource confirmPlan(ReviewResource drafted, ReviewItemResource item) throws IOException {
        var current = drafted;
        var back = backKey();
        var keys = PromptKeys.of(prompt.locale()).asking(text("operator.actions.review.stage_prompt"))
                            .key(editKey(), text("operator.actions.review.act.edit"))
                            .key(back, text("operator.actions.review.act.back"));
        while (true) {
            var draft = current.draftedPlan();
            if (draft == null) {
                return current;
            }
            var answer = ask(keys, text("control.review.stage"), text("operator.actions.review.explain_stage"));
            if (PromptKeys.BY_ENTER.equals(answer)) {
                return stage(item, draft.planId());
            }
            if (back.equals(answer)) {
                var returned = act(item, ReviewItemAction.BACK, Map.of());
                draftedFor = null;
                return returned;
            }
            current = redraft(current, item);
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
        var keys = PromptKeys.of(prompt.locale()).asking(text("operator.actions.review.accept_prompt"))
                            .key(key("instruct_again"), text("operator.actions.review.act.instruct_again"))
                            .key(key("discard"), text("operator.actions.review.act.discard"));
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
            var answer = ask(keys, text("control.review.accept"), text("operator.actions.review.explain_read_back"));
            var step = readBackAnswer(current, answer, item, again);
            if (step.done()) {
                return step.review();
            }
            current = step.review();
        }
    }

    /** The review after one answer to the read-back, and whether the read-back is decided with it. */
    private record ReadBackStep(ReviewResource review, boolean done) {
    }

    /**
     * Takes one answer to the read-back. A refused act is said, and the review is read again: a
     * read-back that still stands there is asked again.
     */
    private ReadBackStep readBackAnswer(ReviewResource current, String answer, ReviewItemResource item,
                        Wording again) throws IOException {
        try {
            if (PromptKeys.BY_ENTER.equals(answer)) {
                return new ReadBackStep(act(item, ReviewItemAction.ACCEPT, Map.of()), true);
            }
            if (key("discard").equals(answer)) {
                return new ReadBackStep(act(item, ReviewItemAction.DISCARD, Map.of()), true);
            }
            return new ReadBackStep(instruct(current, item, again), false);
        } catch (OperatorRefusedException refused) {
            return new ReadBackStep(failed(refused), false);
        }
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
            words = prompt.askField(text(key), STATE_ID, text(key), epicId, null);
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

    private ReviewResource keep(ReviewResource review, ReviewItemResource item) throws IOException {
        var other = REGISTER_FINDINGS.equals(register) ? REGISTER_WATCHES : REGISTER_FINDINGS;
        var place = askOneOfTwo(MessageCatalogue.format(prompt.locale(), "operator.actions.review.keep_as",
                                                Map.of("item", OutputSafety.stripControlSequences(item.itemId()))),
                            registerLabel(register), registerLabel(other), "operator.actions.review.explain_keep");
        if (backKey().equals(place)) {
            return review;
        }
        var disposition = FIRST.equals(place) ? keptValue() : movedValue();
        var payload = new LinkedHashMap<String, Object>();
        payload.put("as", disposition == ReviewDisposition.KEPT ? "finding" : "watch");
        if (SECOND.equals(place) && disposition == ReviewDisposition.WATCH) {
            // A watch is written with what makes it be checked again, so a new one names it.
            var checked = askOneOfTwo(text("control.review.trigger"), text("control.review.trigger_landing"),
                                text("control.review.trigger_base"), "operator.actions.review.explain_trigger");
            if (backKey().equals(checked)) {
                return review;
            }
            var trigger = SECOND.equals(checked) ? WatchTrigger.BASE_ADVANCED : WatchTrigger.LANDING;
            payload.put("trigger", Map.of("kind", trigger.wireValue()));
        }
        var updated = decide(item, disposition, ReviewItemAction.KEEP, payload);
        return updated != null ? updated : client.review(epicId, register);
    }

    /**
     * Asks which of two is meant; {@code Enter} takes the first.
     *
     * @return {@code 1}, {@code 2}, or the key that goes back
     */
    private String askOneOfTwo(String lead, String first, String second, String explanation) {
        return ask(PromptKeys.of(prompt.locale()).lead(lead).onEnter(FIRST, first).key(SECOND, second)
                            .key(backKey(), text("operator.actions.review.act.back")), lead, text(explanation));
    }

    private String backKey() {
        return text("operator.key.back");
    }

    /** Asks what the chat is about, this item first, and opens it. */
    private ReviewResource chat(ReviewResource review, ReviewItemResource item) throws IOException {
        var scope = askOneOfTwo(text("operator.actions.review.chat_about"), text("operator.actions.review.chat_item"),
                            text("operator.actions.review.chat_register"), "operator.actions.review.explain_chat");
        if (backKey().equals(scope)) {
            return review;
        }
        var subject = epicId + "/" + register;
        if (FIRST.equals(scope)) {
            WorkChatDialogue.run(context, prompt, "epic-item", subject + "/" + item.itemId(), null, false);
        } else {
            WorkChatDialogue.run(context, prompt, "epic-register", subject, null, false);
        }
        return client.review(epicId, register);
    }

    /** Asks for a consent, which only the language's own yes gives. */
    private boolean consents(String question, String explanation) {
        prompt.raw(Style.Role.PLACE, question);
        var yes = text("operator.key.yes");
        var keys = PromptKeys.of(prompt.locale()).key(yes, text("operator.dialogue.yes"))
                            .key(text("operator.key.no"), text("operator.dialogue.no"));
        return yes.equals(ask(keys, question, explanation));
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
        var reason = prompt.askField(question, STATE_ID, text("control.review.drop"), epicId, null);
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
        if (!consents(MessageCatalogue.format(prompt.locale(), "control.review.accept_remaining_confirm",
                            Map.of(COUNT_PARAM, decided)), text("operator.actions.review.explain_remaining"))) {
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
     * Shows a register whose every item is decided, each with its decision, and asks to finish it: nobody
     * closes what they have not seen.
     */
    private @Nullable ReviewResource finishDecided(ReviewResource review) throws IOException {
        showHead(review);
        for (var item : review.items()) {
            showItemLine(item);
            prompt.raw("      " + text(item));
        }
        return finish(review);
    }

    /**
     * Asks whether to write the decisions to the ledger, saying how many items stay open, and writes them.
     * A refusal is printed and leaves the review open.
     *
     * @return the review to go on with after a no or a refusal, or {@code null} where it is finished or
     *         nothing is left to decide
     */
    private @Nullable ReviewResource finish(ReviewResource review) throws IOException {
        var open = review.openItems().size();
        prompt.raw(Style.Role.MUTED, text("operator.actions.review.finish_explain"));
        if (!consents(MessageCatalogue.format(prompt.locale(), "operator.actions.review.finish_ask", Map.of("open", open)),
                            text("operator.actions.review.finish_explain"))) {
            if (open > 0) {
                return review;
            }
            prompt.line("operator.actions.review.not_finished", Map.of(REGISTER_FIELD, register, EPIC,
                                OutputSafety.stripControlSequences(epicId)));
            return null;
        }
        ReviewResource finished;
        try {
            finished = client.finishReview(epicId, register);
        } catch (OperatorRefusedException refused) {
            return failed(refused);
        }
        prompt.line(Style.Role.DONE, "operator.actions.review.finished",
                            Map.of(EPIC, OutputSafety.stripControlSequences(epicId),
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
