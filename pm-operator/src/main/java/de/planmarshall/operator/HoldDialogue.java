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
import java.text.NumberFormat;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.control.AwaitedRecord;
import de.planmarshall.api.control.HoldRecord;
import de.planmarshall.api.control.HoldResolutionResult;
import de.planmarshall.api.display.Display;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.operator.actions.ActionMenus;
import de.planmarshall.operator.actions.HoldActs;
import de.planmarshall.operator.actions.WorkActionsClient;
import de.planmarshall.operator.dialogue.ChoicePrompt;
import de.planmarshall.operator.dialogue.PromptKeys;
import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.Style;

/**
 * What holds a plan, and its acts ({@code hold.show}, {@code hold.resolve}, {@code hold.apply},
 * UC-CTL-4).
 *
 * <p>It shows the hold's kind and since when it holds, its cause, how often it was tried, what an
 * overdue hold awaits, and — for an integrity hold — the tampered file with its recorded and current
 * size and digest. An act that cannot be undone
 * confirms first; after the act the plan either goes on or the remaining hold is shown again with
 * what still holds it.
 */
final class HoldDialogue {

    private static final String STATE_ID = "control.hold";
    private static final String ACT_ACCEPT = "accept";
    private static final String ACT_SHOW_PR = "show_pr";
    private static final String AWAITED_WAIT = "wait";
    private static final String INDENT = "  ";
    private static final String GAP = "   ";
    private static final String ARG_SPAN = "span";
    private static final int DIGEST_END = 4;

    private static final String PLAN = "plan";

    /** The argument that says whether a plan or an epic is held, for the texts that name it. */
    private static final String KIND_ARGUMENT = "kind";
    private static final String OPTION_ACT = "--act ";

    private final OperatorContext context;
    private final StartPrompt prompt;
    private final WorkActionsClient client;
    private final Clock clock;
    private final String kind;
    private final String planId;
    private final @Nullable String preselectedAct;

    private final WorkActionDialogue.Answers answers;

    /** Whether an act was sent: leaving then does not say that nothing was. */
    private boolean sent;

    private HoldDialogue(OperatorContext context, StartPrompt prompt, String kind, String planId, @Nullable String preselectedAct,
                        WorkActionDialogue.Answers answers) {
        this.context = context;
        this.kind = kind;
        this.planId = planId;
        this.preselectedAct = preselectedAct;
        this.answers = answers;
        this.clock = context.clock();
        this.prompt = prompt;
        this.client = new WorkActionsClient(context);
    }

    /**
     * Runs the dialogue of what holds a plan.
     *
     * @param context the operator context
     * @param out     the verb's output
     * @param planId  the plan
     * @param holdId  the hold to resolve, or {@code null} for the first
     * @param noInput whether the verb may ask nothing
     * @return the exit code
     * @throws IOException on transport failure
     */
    static int run(OperatorContext context, PrintWriter out, String planId, @Nullable String holdId,
                        boolean noInput) throws IOException {
        return run(context, out, PLAN, planId, holdId, null, noInput);
    }

    /**
     * Runs the dialogue of what holds a plan or an epic, with the act an actions menu already chose.
     *
     * @param context the operator context
     * @param out     the verb's output
     * @param kind    {@code plan} or {@code epic}
     * @param id      the subject
     * @param holdId  the hold to resolve, or {@code null} for the first
     * @param act     the act the menu chose, or {@code null} to ask it
     * @param noInput whether the verb may ask nothing
     * @return the exit code
     * @throws IOException on transport failure
     */
    static int run(OperatorContext context, PrintWriter out, String kind, String id, @Nullable String holdId,
                        @Nullable String act, boolean noInput) throws IOException {
        var prompt = new StartPrompt(context, out, context.clientEnvironment().locale(), noInput);
        var dialogue = new HoldDialogue(context, prompt, kind, id, act, WorkActionDialogue.Answers.NONE);
        return dialogue.guarded(() -> dialogue.execute(holdId));
    }

    /**
     * Runs {@code plan resolve}: a hold or an act the plan does not have is refused and nothing is sent,
     * and what the verb does not name is asked ({@code 19-actions.adoc#holds}).
     *
     * @param context the operator context
     * @param prompt  the prompt of the verb, with its two streams
     * @param planId  the plan
     * @param holdId  the hold, or {@code null} for the plan's one hold
     * @param act     the act, or {@code null} to ask
     * @param answers what the options answer
     * @return the exit code
     * @throws IOException on transport failure, or when the runtime refuses the read
     */
    static int verb(OperatorContext context, StartPrompt prompt, String planId, @Nullable String holdId,
                        @Nullable String act, WorkActionDialogue.Answers answers) throws IOException {
        var dialogue = new HoldDialogue(context, prompt, PLAN, planId, act, answers);
        return dialogue.guarded(() -> dialogue.resolveNamed(holdId));
    }

    @FunctionalInterface
    private interface Step {
        int run() throws IOException;
    }

    private int guarded(Step step) throws IOException {
        try {
            return step.run();
        } catch (StartPrompt.MissingInputException missing) {
            return prompt.needsChoice(missing, dialogueLabel());
        } catch (StartPrompt.StartLeftException left) {
            return sent ? left.leaveWith(prompt.out(), text("operator.actions.hold.left_held", Map.of(PLAN, clean(planId))))
                                : left.leave(prompt.out(), prompt.locale(), dialogueLabel());
        }
    }

    private String dialogueLabel() {
        return text("operator.dialogue.label.hold", Map.of(PLAN, clean(planId)));
    }

    /** A prompt of this dialogue; it leaves the line about leaving to the dialogue, which knows what was sent. */
    private ChoicePrompt ask() {
        return new ChoicePrompt(prompt, STATE_ID).leaveLabel(dialogueLabel()).leavingQuietly();
    }

    private int resolveNamed(@Nullable String holdId) throws IOException {
        var holds = client.holds(kind, planId);
        if (holds.isEmpty()) {
            prompt.refusalLine("operator.actions.hold.none", Map.of(PLAN, clean(planId)));
            return 1;
        }
        var ids = holds.stream().map(HoldRecord::holdId).toList();
        if (holdId != null && !ids.contains(holdId)) {
            return notOffered(holdId, ids);
        }
        var named = holdId != null ? holdId : oneOf(holds);
        var hold = select(holds, named);
        if (preselectedAct != null && !hold.offers(preselectedAct)) {
            return notOffered(preselectedAct, hold.acts());
        }
        return execute(named);
    }

    private int notOffered(String input, List<String> offered) {
        prompt.refusalLine("operator.dialogue.not_offered", Map.of("input", clean(input),
                            "offered", String.join(", ", offered.stream().map(HoldDialogue::clean).toList())));
        return 1;
    }

    /** The plan's one hold, or the one the operator picks where several things hold it. */
    private String oneOf(List<HoldRecord> holds) {
        if (holds.size() == 1) {
            return holds.getFirst().holdId();
        }
        var choice = ask()
                            .option(String.join("|", holds.stream().map(hold -> clean(hold.holdId())).toList()));
        choice.title(text("operator.actions.hold.which", Map.of(PLAN, clean(planId))));
        choice.explanation(text("operator.actions.hold.which_explain", Map.of()));
        for (var hold : holds) {
            choice.addChoice(hold.holdId(), clean(hold.holdId()),
                                HoldCauseText.text(prompt.locale(), hold.kind(), hold.cause()), null, false);
        }
        return choice.ask().key();
    }

    private int execute(@Nullable String holdId) throws IOException {
        var holds = client.holds(kind, planId);
        if (holds.isEmpty()) {
            prompt.line("operator.actions.hold.none", Map.of("plan", planId));
            return 0;
        }
        var hold = select(holds, holdId);
        // The menu's act belongs to the hold it named: once that hold is gone, or the hold that holds
        // now does not offer the act, the act is asked, never sent to another hold unseen.
        String chosen = preselectedActFor(hold, holdId);
        while (true) {
            show(hold);
            var act = chosen != null ? chosen : askAct(hold);
            chosen = null;
            var outcome = applyAct(hold, act);
            var nextHold = outcome.nextHold();
            if (nextHold == null) {
                return outcome.exitCode();
            }
            hold = nextHold;
        }
    }

    private @Nullable String preselectedActFor(HoldRecord hold, @Nullable String holdId) {
        if (preselectedAct == null || !hold.offers(preselectedAct)) {
            return null;
        }
        return holdId == null || hold.holdId().equals(holdId) ? preselectedAct : null;
    }

    private StepOutcome applyAct(HoldRecord hold, String act) throws IOException {
        if (ACT_SHOW_PR.equals(act)) {
            // An act that only reads sends nothing: where nothing can be asked it is done once it has
            // printed the pull request. A hold that names none has shown none, so the choice is still owed.
            var shown = showPullRequest(hold);
            return new StepOutcome(0, shown && !prompt.asks() ? null : hold);
        }
        if (endsSubject(act)) {
            // Ending the subject is its own end, whichever menu or verb it is chosen in.
            return new StepOutcome(WorkActionDialogue.verb(context, prompt, kind, planId, ActionSupport.CANCEL, answers),
                                null);
        }
        if (!confirmed(hold, act)) {
            // An act sent earlier in this dialogue was done: then the line says only that the hold stays.
            if (sent) {
                prompt.line(Style.Role.MUTED, "operator.actions.hold.left_held", Map.of(PLAN, clean(planId)));
            } else {
                prompt.line(Style.Role.MUTED, "common.consent.nothing_done", Map.of());
            }
            return new StepOutcome(0, null);
        }
        var result = resolve(hold, act);
        if (result == null) {
            return new StepOutcome(1, null);
        }
        sent = true;
        // From here on this dialogue says what was left: a line of its own would say that nothing was sent.
        prompt.leaveQuietly();
        if (result.released()) {
            return new StepOutcome(released(act, result), null);
        }
        return new StepOutcome(0, afterStillHeld(hold, result));
    }

    private record StepOutcome(int exitCode, @Nullable HoldRecord nextHold) {
    }

    private @Nullable HoldResolutionResult resolve(HoldRecord hold, String act) {
        try {
            return client.resolveHold(kind, planId, hold.holdId(), act, null);
        } catch (IOException refused) {
            prompt.refusalRaw(MessageCatalogue.format(prompt.locale(), "operator.hold.refused",
                                Map.of("reason", OutputSafety.stripControlSequences(
                                                    OperatorRefusedException.screenText(refused, prompt.locale())))));
            return null;
        }
    }

    private int released(String act, HoldResolutionResult result) {
        var key = ACT_ACCEPT.equals(act) || HoldActs.ACCEPT_EDIT.equals(act)
                            ? "operator.actions.hold.goes_on" : "control.hold.released";
        var subject = clean(result.subject());
        prompt.raw(Style.Role.DONE, Glyphs.CHECK + " " + text(key, Map.of(PLAN, subject, "subject", subject)));
        return 0;
    }

    private @Nullable HoldRecord afterStillHeld(HoldRecord hold, HoldResolutionResult result) throws IOException {
        prompt.line("control.hold.still_held",
                            Map.of("cause", HoldCauseText.text(prompt.locale(), hold.kind(),
                                                result.cause() != null ? result.cause() : "")));
        var holds = client.holds(kind, planId);
        if (holds.isEmpty()) {
            prompt.line("control.hold.released", Map.of("subject", planId));
            return null;
        }
        return select(holds, hold.holdId());
    }

    private void show(HoldRecord hold) {
        var holdKind = hold.kind() != null ? hold.kind() : "";
        var awaited = hold.awaited();
        var title = MessageCatalogue.format(prompt.locale(), "control.hold.title",
                            Map.of("name", OutputSafety.stripControlSequences(hold.subjectId()), "kind", holdKind,
                                                "awaited", awaited != null ? awaited.kind() : ""));
        var since = hold.since();
        prompt.raw(since == null ? title : text("operator.actions.hold.since",
                            Map.of("title", title, "time", timeOrEmpty(since))));
        indented("operator.actions.hold.cause",
                            Map.of("cause", HoldCauseText.text(prompt.locale(), hold.kind(), hold.cause())));
        if (hold.attempts() > 0) {
            indented("control.hold.tried",
                                Map.of("count", hold.attempts(),
                                                    "time", timeOrEmpty(hold.lastTriedAt())));
        }
        if (awaited != null) {
            indented("operator.actions.hold.awaits", Map.of("what", awaits(hold, awaited)));
        }
        if ("integrity_hold".equals(holdKind)) {
            indented("operator.actions.hold.file", Map.of("file", clean(hold.filePath())));
            indented("operator.actions.hold.recorded",
                                Map.of("size", size(hold.recordedSize()), "digest", digest(hold.recordedDigest())));
            indented("operator.actions.hold.current",
                                Map.of("size", size(hold.currentSize()), "digest", digest(hold.currentDigest())));
            indented("control.hold.integrity.no_restore", Map.of());
        }
    }

    /**
     * What an overdue hold awaits: the object, how long nothing changed or how long the wait lasts,
     * and the duration it was expected to take ({@code 19-actions.adoc#holds}).
     */
    private String awaits(HoldRecord hold, AwaitedRecord awaited) {
        var parts = new ArrayList<String>();
        parts.add(awaitedObject(hold, awaited));
        var now = clock.instant();
        var lastChange = awaited.lastChange();
        var longRunning = "long_running".equals(hold.cause());
        parts.add(lastChange != null && !longRunning
                            ? text("operator.actions.hold.awaits.no_change", Map.of(ARG_SPAN, span(lastChange, now)))
                            : text("operator.actions.hold.awaits.waiting", Map.of(ARG_SPAN, span(awaited.since(), now))));
        var expected = awaited.duration();
        if (expected != null) {
            parts.add(text("operator.actions.hold.awaits.expected",
                                Map.of(ARG_SPAN, Display.duration(prompt.locale(), expected.toSeconds()))));
        }
        return String.join(Glyphs.SEP, parts);
    }

    private String awaitedObject(HoldRecord hold, AwaitedRecord awaited) {
        var url = hold.pullRequestUrl();
        if (AWAITED_WAIT.equals(awaited.kind()) && url != null && !url.isBlank()) {
            var clean = OutputSafety.stripControlSequences(url);
            var prNumber = number(clean);
            return prNumber.isEmpty()
                                ? text("operator.actions.hold.awaits.checks_url", Map.of("url", clean))
                                : text("operator.actions.hold.awaits.checks", Map.of("number", prNumber));
        }
        var kindKey = "operator.actions.hold.awaits.kind." + awaited.kind();
        // A kind this version does not know is printed as the runtime sent it.
        var awaitedKind = MessageCatalogue.hasKey(prompt.locale(), kindKey) ? text(kindKey, Map.of())
                            : OutputSafety.stripControlSequences(awaited.kind());
        return text("operator.actions.hold.awaits.object",
                            Map.of("kind", awaitedKind, "id", OutputSafety.stripControlSequences(awaited.id())));
    }

    private String span(Instant from, Instant to) {
        return Display.duration(prompt.locale(), Duration.between(from, to).toSeconds());
    }

    private String size(@Nullable Long bytes) {
        return NumberFormat.getIntegerInstance(Locale.forLanguageTag(prompt.locale().replace('_', '-')))
                            .format(bytes != null ? bytes : 0L);
    }

    /** A digest is shortened in the middle, so both ends can be compared at a glance. */
    private static String digest(@Nullable String digest) {
        var value = clean(digest);
        return value.length() > 2 * DIGEST_END + 1
                            ? value.substring(0, DIGEST_END) + Glyphs.ELLIPSIS + value.substring(value.length() - DIGEST_END)
                            : value;
    }

    private static String clean(@Nullable String value) {
        return OutputSafety.stripControlSequences(value != null ? value : "");
    }

    private String text(String key, Map<String, ?> args) {
        return MessageCatalogue.format(prompt.locale(), key, args);
    }

    private void indented(String key, Map<String, ?> args) {
        prompt.raw(INDENT + text(key, args));
    }

    /**
     * Asks the act by its key, as every prompt asks ({@code 03-dialogues.adoc#keys}): {@code ?} explains
     * and asks again, the leave key says where the dialogue stopped, and an input the hold does not offer
     * is answered with one line and the same prompt.
     */
    private String askAct(HoldRecord hold) {
        var keys = PromptKeys.of(prompt.locale());
        var offered = hold.acts().stream().filter(act -> HoldActs.isKnown(prompt.locale(), act)).toList();
        var acts = new LinkedHashMap<String, String>();
        var used = new HashSet<>(Set.of(ChoicePrompt.leaveKey(prompt.locale())));
        for (var act : offered) {
            var label = HoldActs.label(prompt.locale(), hold, act);
            var key = ActionMenus.freeKey(used, actKey(act), label);
            acts.put(key, act);
            keys.key(key, label);
        }
        var ask = ask();
        ask.explanation(text("operator.actions.hold.explain", Map.of("leave", ChoicePrompt.leaveKey(prompt.locale()))));
        var key = ask.askKeys(keys, OPTION_ACT + String.join("|", hold.acts().stream().map(HoldDialogue::clean).toList()));
        return Objects.requireNonNull(acts.get(key), "the prompt answers only a key it was given");
    }

    private String actKey(String act) {
        return MessageCatalogue.format(prompt.locale(), "operator.actions.key." + keyName(act), Map.of());
    }

    /**
     * Asks the consent of an act that cannot be undone and names what follows it
     * ({@code 19-actions.adoc#holds}); an act that can be undone is not asked about. A run with
     * {@code --no-input} named its act as an option and asks nothing, as an end of a plan does that was given
     * every answer.
     */
    private boolean confirmed(HoldRecord hold, String act) {
        var question = question(hold, act);
        if (question == null || !prompt.asks()) {
            return true;
        }
        var consent = ask();
        consent.title(question);
        consent.explanation(text("operator.actions.hold.consent_explain", Map.of(KIND_ARGUMENT, kind)));
        return consent.askConsent();
    }

    private @Nullable String question(HoldRecord hold, String act) {
        var asked = text("operator.actions.hold.confirm",
                            Map.of("action", HoldActs.question(prompt.locale(), hold, act)));
        return switch (act) {
            case ACT_ACCEPT, HoldActs.ACCEPT_EDIT -> text("operator.actions.hold.accept_prompt",
                                Map.of("file", clean(hold.filePath())))
                                + GAP + text("operator.actions.hold.confirm_accept", Map.of(KIND_ARGUMENT, kind));
            case HoldActs.REBASELINE -> asked + GAP + text("control.hold.rebaseline.explain", Map.of());
            case HoldActs.CANCEL_RUN -> asked + GAP
                                + text("operator.actions.hold.confirm_cancel_run", Map.of(KIND_ARGUMENT, kind));
            case HoldActs.GIVE_UP_REMOVAL -> asked + GAP + text("control.hold.give_up_removal.explain", Map.of());
            // The subject's own end is the end dialogue (endsSubject): what arrives here is the end of
            // a plan that an epic's hold offers, and the end of the epic that a plan's hold offers.
            case HoldActs.END_PLAN -> asked + GAP + endOfThePlan(hold);
            case HoldActs.CANCEL -> "epic".equals(hold.subjectKind())
                                ? asked + GAP + text("control.cancel_epic.afterwards", Map.of())
                                : asked + GAP + endOfThePlan(hold);
            case HoldActs.CANCEL_EPIC -> asked + GAP + text("control.cancel_epic.afterwards", Map.of());
            default -> openQuestion(act, asked);
        };
    }

    /** What follows the end of a plan through an epic's hold: the plan, where the hold names it, and the epic. */
    private String endOfThePlan(HoldRecord hold) {
        var plan = hold.planId();
        return plan == null || plan.isBlank() ? text("operator.actions.hold.confirm_end_plan_unnamed", Map.of())
                            : text("operator.actions.hold.confirm_end_plan", Map.of(PLAN, clean(plan)));
    }

    private @Nullable String openQuestion(String act, String asked) {
        if (HoldActs.needsNoConsent(act)) {
            return null;
        }
        return HoldActs.isKnown(prompt.locale(), act) ? asked
                            : text("operator.actions.hold.confirm_unknown", Map.of("action", clean(act)));
    }

    /** Whether the act ends what is held: the plan's end of an epic's item ends that plan, not the epic. */
    private boolean endsSubject(String act) {
        return HoldActs.ABORT.equals(act) || HoldActs.CANCEL.equals(act)
                            || (PLAN.equals(kind) ? HoldActs.END_PLAN : HoldActs.CANCEL_EPIC).equals(act);
    }

    /** @return whether a pull request was printed: a hold that names none prints the act's label alone */
    private boolean showPullRequest(HoldRecord hold) {
        var url = hold.pullRequestUrl();
        if (url == null || url.isBlank()) {
            prompt.line("operator.actions.hold.act.show_pr", Map.of());
            return false;
        }
        var clean = OutputSafety.stripControlSequences(url);
        var prNumber = number(clean);
        if (prNumber.isEmpty()) {
            prompt.line("operator.actions.pr_url", Map.of("url", clean));
        } else {
            prompt.line("operator.actions.pr_open", Map.of("number", prNumber, "url", clean));
        }
        return true;
    }

    private static String keyName(String act) {
        return HoldActs.keyName(act);
    }

    private static HoldRecord select(List<HoldRecord> holds, @Nullable String holdId) {
        if (holdId == null || holdId.isBlank()) {
            return holds.getFirst();
        }
        for (var hold : holds) {
            if (hold.holdId().equals(holdId)) {
                return hold;
            }
        }
        return holds.getFirst();
    }

    private static String number(String url) {
        var match = Pattern.compile("/(?:pulls?|merge_requests)/(\\d+)(?:$|[/?#])").matcher(url);
        return match.find() ? match.group(1) : "";
    }

    private String timeOrEmpty(@Nullable Instant instant) {
        return instant == null ? "" : DateTimeFormatter.ofPattern("HH:mm")
                            .format(instant.atZone(clock.getZone()));
    }
}
