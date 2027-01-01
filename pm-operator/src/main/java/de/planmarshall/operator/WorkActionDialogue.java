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
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.control.ArchiveCheckLine;
import de.planmarshall.api.control.EpicResource;
import de.planmarshall.api.control.PlanOutcome;
import de.planmarshall.api.control.WorkActions;
import de.planmarshall.api.control.WorkRow;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.resource.ApiErrorCode;
import de.planmarshall.operator.actions.HoldActs;
import de.planmarshall.operator.actions.WorkActionsClient;
import de.planmarshall.operator.dialogue.ChoicePrompt;
import de.planmarshall.operator.dialogue.PromptKeys;
import de.planmarshall.operator.epicview.EpicViewFormatting;
import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.Style;

/**
 * One action of a plan or an epic, run as its dialogue ({@code doc/design/terminal-client/19-actions.adoc}).
 *
 * <p>The menu of a view and the verbs of the shell run through here, so both read the subject before
 * they ask, name the same consequences and end the same way. It first asks the runtime what the state
 * offers: an action the state does not allow is refused with the state and the actions it allows, and
 * one that applies but cannot run now is refused with the runtime's reason. Then the dialogue runs:
 * pausing with its point, cancelling or abandoning with the reason and the pull request, a plan's
 * settings, the review, the chat, the archive check, the epic's next plan, automatic mode, and the
 * common files. An option of the verb answers the question it stands for and never the consent; with
 * {@code --no-input} and every choice given, no consent is asked. After an act on an epic the epic is
 * read again, so the line says what the runtime did and not what the client expected.
 */
final class WorkActionDialogue {

    private static final String STATE_ID = "control.action";
    private static final String PLAN = "plan";
    private static final String EPIC = "epic";
    private static final String RUNNING = "running";
    private static final String SCOPE = "scope";
    private static final String STAGED = "staged";
    private static final String COUNT = "count";
    private static final String NUMBER = "number";
    private static final String INDENT = "  ";
    private static final String GAP = "   ";
    private static final int FACT_WIDTH = 15;
    private static final String CARRIED = "control.archive.carried";
    private static final String WITH_PLANS = "with_plans";
    private static final String KEY_STATE = "state";
    private static final String KEY_ACTION = "action";
    /** The state of an epic that lands, and the kind the texts of a hold take for a landing beside the plans. */
    private static final String LANDING = "landing";
    private static final String KEY_REASON = "reason";
    private static final String ACTION_ABORT = "abort";
    private static final String ACTION_CANCEL = "cancel";
    private static final String ACTION_ABANDON = "abandon";
    private static final String ACTION_NEXT = "next";
    private static final String ACTION_AUTO = "auto";
    private static final String ACTION_COMMON_FILES = "common_files";
    private static final String ACTION_ARCHIVE = "archive";
    private static final String REASONS = "reasons";
    private static final String DONE_MARK = Glyphs.CHECK + " ";
    private static final String KEY_CLOSE = "close";
    private static final String KEY_PLANS = "plans";
    private static final String CANCELLED = "cancelled";
    /** The states of a row whose plan has ended: {@code shipped} and every outcome a plan can end with. */
    private static final Set<String> ENDED_ROWS = Stream.concat(Stream.of("shipped"),
                        Arrays.stream(PlanOutcome.values()).map(PlanOutcome::value)).collect(Collectors.toUnmodifiableSet());
    private final OperatorContext context;
    private final PrintWriter out;
    private final StartPrompt prompt;
    private final WorkActionsClient client;
    private final String kind;
    private final String id;
    private final Answers answers;
    /** The refusal a dialogue this act opened let through, or {@code null}: it is no refusal of the act itself. */
    private @Nullable OperatorRefusedException inside;

    private WorkActionDialogue(OperatorContext context, StartPrompt prompt, String kind, String id, Answers answers) {
        this.context = context;
        this.out = prompt.out();
        this.kind = kind;
        this.id = id;
        this.answers = answers;
        this.prompt = prompt;
        this.client = new WorkActionsClient(context);
    }

    /**
     * What an act needs of the view beside the verb's own arguments.
     *
     * @param epic   the epic as the view holds it, or {@code null}
     * @param holdId the hold an act belongs to, or {@code null} for the first
     */
    public record ActContext(@Nullable EpicResource epic, @Nullable String holdId) {
    }

    /**
     * What the options of a verb answer before it is asked; a member that is {@code null} was not given.
     *
     * @param reason    {@code --reason}
     * @param closePr   {@code true} for {@code --close-pr}, {@code false} for {@code --keep-pr}
     * @param withPlans {@code true} for {@code --with-plans}, {@code false} for {@code --without-plans}
     * @param overScope {@code true} for {@code --over-scope}, {@code false} for {@code --no-over-scope}
     * @param point     the point a pause holds at
     * @param enabled   the value {@code epic auto} sets
     * @param count     the number {@code --common-files} or {@code --at-once} sets
     */
    record Answers(@Nullable String reason, @Nullable Boolean closePr, @Nullable Boolean withPlans,
    @Nullable Boolean overScope, @Nullable String point, @Nullable Boolean enabled, @Nullable Integer count) {

        /** No option was given: everything is asked. */
        static final Answers NONE = new Answers(null, null, null, null, null, null, null);

        static Answers ending(@Nullable String reason, @Nullable Boolean closePr, @Nullable Boolean withPlans) {
            return new Answers(reason, closePr, withPlans, null, null, null, null);
        }

        static Answers overScope(@Nullable Boolean overScope) {
            return new Answers(null, null, null, overScope, null, null, null);
        }

        static Answers pauseAt(@Nullable String point) {
            return new Answers(null, null, null, null, point, null, null);
        }

        static Answers auto(boolean enabled) {
            return new Answers(null, null, null, null, null, enabled, null);
        }

        static Answers count(int count) {
            return new Answers(null, null, null, null, null, null, count);
        }

        /**
         * @param first  whether the flag that says yes was given
         * @param second whether the flag that says no was given
         * @return the answer of two flags that exclude each other, or {@code null} when neither was given
         */
        static @Nullable Boolean ofFlags(boolean first, boolean second) {
            if (first) {
                return Boolean.TRUE;
            }
            return second ? Boolean.FALSE : null;
        }
    }

    /**
     * Runs one action of a plan or an epic.
     *
     * @param context the operator context
     * @param out     the verb's output
     * @param kind    {@code plan} or {@code epic}
     * @param id      the subject
     * @param action  the action the runtime offered
     * @param noInput whether the verb may ask nothing
     * @param act     the epic and the hold the view holds, or {@code null}
     * @return the exit code
     * @throws IOException on transport failure
     */
    static int run(OperatorContext context, PrintWriter out, String kind, String id, String action,
                        boolean noInput, @Nullable ActContext act) throws IOException {
        var holdId = act != null ? act.holdId() : null;
        var epic = act != null ? act.epic() : null;
        if (holdId != null) {
            return HoldDialogue.run(context, out, kind, id, holdId, action, noInput);
        }
        var prompt = new StartPrompt(context, out, context.clientEnvironment().locale(), noInput);
        var dialogue = new WorkActionDialogue(context, prompt, kind, id, Answers.NONE);
        var code = dialogue.guarded(action, () -> dialogue.execute(action, epic));
        // The chat and the settings are the view's other dialogues (04-console.adoc#console-dialogue-handoff):
        // a Ctrl+C in them leads back to the view as q does, and never ends it with 130.
        var back = "chat".equals(action) || "settings".equals(action);
        return back ? ActionSupport.leaveBack(code) : code;
    }

    /**
     * Sends one act of an alongside landing from the full-screen menu. Retrying can be repeated and is sent
     * at once; every other act asks first, because it cannot be taken back or this version does not know
     * what it does ({@code 19-actions.adoc#holds}).
     *
     * @param context   the operator context
     * @param out       the console's output
     * @param projectId the landing's project
     * @param unit      the landing's unit
     * @param action    the act the menu offered
     * @return the exit code
     * @throws IOException on transport failure, or when the runtime refuses the act
     */
    static int landing(OperatorContext context, PrintWriter out, String projectId, String unit, String action)
                        throws IOException {
        var prompt = new StartPrompt(context, out, context.clientEnvironment().locale(), false);
        // A landing beside the plans is neither a plan nor an epic: its refusal is thrown as the runtime sent it.
        var dialogue = new WorkActionDialogue(context, prompt, LANDING, unit, Answers.NONE);
        return dialogue.guarded(action, () -> dialogue.sendLanding(projectId, unit, action));
    }

    private int sendLanding(String projectId, String unit, String action) throws IOException {
        if (!"retry".equals(action) && prompt.asks()) {
            var consent = new ChoicePrompt(prompt, STATE_ID).leaveLabel(dialogueLabel(action));
            consent.title(HoldActs.GIVE_UP_REMOVAL.equals(action)
                                ? text("operator.actions.hold.confirm",
                                Map.of(KEY_ACTION, HoldActs.question(prompt.locale(), action))) + GAP
                                + text("control.hold.give_up_removal.explain", Map.of())
                                : text("operator.actions.hold.confirm_unknown", Map.of(KEY_ACTION, clean(action))));
            // A landing beside the plans is held as a hold of its own: the text names neither a plan nor an epic.
            consent.explanation(text("operator.actions.hold.consent_explain", Map.of("kind", LANDING)));
            if (!consent.askConsent()) {
                prompt.line(Style.Role.MUTED, "common.consent.nothing_done", Map.of());
                return 0;
            }
        }
        client.performLanding(projectId, unit, action);
        return 0;
    }

    /**
     * Runs one action as the shell verb does: the options answer what they stand for, the refusals go to
     * the error stream, and an epic's act reads the epic itself.
     *
     * @param context the operator context
     * @param prompt  the prompt of the verb, with its two streams
     * @param kind    {@code plan} or {@code epic}
     * @param id      the subject
     * @param action  the action
     * @param answers what the options answer
     * @return the exit code
     * @throws IOException on transport failure, or when the runtime refuses the read or the act
     */
    static int verb(OperatorContext context, StartPrompt prompt, String kind, String id, String action,
                        Answers answers) throws IOException {
        context.gate().verify();
        var dialogue = new WorkActionDialogue(context, prompt, kind, id, answers);
        return dialogue.guarded(action, () -> dialogue.execute(action, null));
    }

    /**
     * Runs {@code epic next} as the verb does: it reads the epic and takes the one decision path of
     * the menu's {@code next} (19-actions.adoc). With no plan launchable and the scope full, or the
     * count of running plans unknown, it asks whether to start the plan over the scope; a flag answers
     * that before it is asked, and {@code --no-input} without one stops. {@code over_scope} is
     * {@code true} only as that answer, and the scope stays as it is either way.
     *
     * @param context   the operator context
     * @param prompt    the prompt of the verb
     * @param epicId    the epic
     * @param overScope {@code true} for {@code --over-scope}, {@code false} for {@code --no-over-scope},
     *                  {@code null} to ask
     * @return the exit code
     * @throws IOException on transport failure, or when the runtime refuses the read or the act
     */
    static int next(OperatorContext context, StartPrompt prompt, String epicId, @Nullable Boolean overScope)
                        throws IOException {
        var dialogue = new WorkActionDialogue(context, prompt, EPIC, epicId, Answers.overScope(overScope));
        return dialogue.guarded(ACTION_NEXT, () -> dialogue.next(dialogue.client.epic(epicId)));
    }

    /**
     * Runs {@code epic auto --at-once}: writes how many of the epic's plans run at once
     * ({@code 19-actions.adoc#epic-auto}).
     *
     * @param context the operator context
     * @param prompt  the prompt of the verb
     * @param epicId  the epic
     * @param count   how many plans may run at once, at least 1
     * @return the exit code
     * @throws IOException on transport failure, or when the runtime refuses the read or the write
     */
    static int atOnce(OperatorContext context, StartPrompt prompt, String epicId, int count) throws IOException {
        context.gate().verify();
        var dialogue = new WorkActionDialogue(context, prompt, EPIC, epicId, Answers.count(count));
        var before = dialogue.client.epic(epicId);
        if (before.scope() == count) {
            // A value the epic has already is said and not sent (19-actions.adoc#epic-auto).
            prompt.line(Style.Role.MUTED, "operator.actions.result.at_once_already", Map.of(EPIC, clean(epicId), COUNT, count));
            return 0;
        }
        dialogue.client.atOnce(epicId, count);
        dialogue.changed(before, dialogue.text("operator.actions.result.at_once", Map.of(EPIC, clean(epicId), COUNT, count)));
        return 0;
    }

    @FunctionalInterface
    private interface Step {
        int run() throws IOException;
    }

    private int guarded(String action, Step step) throws IOException {
        try {
            return step.run();
        } catch (StartPrompt.MissingInputException missing) {
            return prompt.needsChoice(missing, dialogueLabel(action));
        } catch (StartPrompt.StartLeftException left) {
            if (prompt.leavesQuietly()) {
                // An act was sent before this one was chosen; the caller says what was left.
                throw left;
            }
            return left.leave(out, prompt.locale(), dialogueLabel(action));
        } catch (OperatorRefusedException refusal) {
            return refused(refusal);
        }
    }

    /**
     * A refusal of the runtime is said with what the request was about. An act the state stopped
     * offering between the read and the act is answered as an act that was never offered: the state
     * and the acts it allows, read again. A subject the runtime does not know is named with the
     * command that lists its kind ({@code 19-actions.adoc#plan}), also where it is that second read
     * which no longer finds it. A refusal a dialogue of the act let through (see {@link #within})
     * is not the act's and is thrown as it is. Every other refusal is thrown as it is, and a refusal of the second
     * read is never answered with a third.
     */
    private int refused(OperatorRefusedException refusal) throws IOException {
        if (refusal == inside || !PLAN.equals(kind) && !EPIC.equals(kind)) {
            throw refusal;
        }
        if (refusal.code() != ApiErrorCode.ACT_NOT_AVAILABLE) {
            throw aboutSubject(refusal);
        }
        WorkActions actions;
        try {
            actions = client.actions(kind, id);
        } catch (OperatorRefusedException gone) {
            throw aboutSubject(gone);
        }
        return notAllowed(actions);
    }

    /**
     * Runs a dialogue the act opens. What that dialogue lets through is a refusal of an act of its
     * own (a chat's proposal another device answered already), not of the act on the plan or the
     * epic: it is marked, so that it passes as it is and the acts are not read again for it.
     */
    private int within(Step dialogue) throws IOException {
        try {
            return dialogue.run();
        } catch (OperatorRefusedException refusal) {
            inside = refusal;
            throw refusal;
        }
    }

    private OperatorRefusedException aboutSubject(OperatorRefusedException refusal) {
        return refusal.about("operator." + kind + ".not_found", Map.of("id", id));
    }

    private int execute(String action, @Nullable EpicResource epic) throws IOException {
        var actions = client.actions(kind, id);
        var availability = actions.action(action);
        if (availability == null) {
            return notAllowed(actions);
        }
        if (!availability.available()) {
            if (EPIC.equals(kind) && ACTION_ARCHIVE.equals(action) && LANDING.equals(actions.state())) {
                prompt.refusalLine("operator.actions.archive_landing", Map.of(EPIC, clean(id)));
                return 1;
            }
            prompt.refusalLine("control.action.disabled",
                                Map.of(KEY_ACTION, action, KEY_REASON, clean(availability.reason())));
            return 1;
        }
        return switch (action) {
            case "pause" -> pause(actions);
            case "start" -> start();
            case ACTION_CANCEL, ACTION_ABANDON -> EPIC.equals(kind) ? endEpic() : end(action, actions);
            case "chat" -> within(this::chat);
            case "settings" -> within(this::settings);
            case ACTION_NEXT -> next(epic);
            case ACTION_AUTO -> auto(epic);
            case ACTION_COMMON_FILES -> commonFiles(epic);
            case "decompose" -> within(() -> decompose(epic));
            case "findings" ->
                within(() -> ReviewDialogue.run(context, prompt, id, ReviewDialogue.REGISTER_FINDINGS));
            case "watches" ->
                within(() -> ReviewDialogue.run(context, prompt, id, ReviewDialogue.REGISTER_WATCHES));
            case ACTION_ARCHIVE -> archive();
            default -> notAllowed(actions);
        };
    }

    private int notAllowed(WorkActions actions) {
        prompt.refusalLine("operator.actions.refused", Map.of("name", clean(id), KEY_STATE, clean(actions.state()),
                            "actions", allowed(actions)));
        return 1;
    }

    private int settings() throws IOException {
        return PlanSettingsDialogue.run(context, prompt, id, null);
    }

    private int pause(WorkActions actions) throws IOException {
        var given = answers.point();
        var point = given != null ? given : ActionSupport.pausePrompt(prompt, clean(id), cleanOrNull(actions.epicId())).ask().key();
        client.perform(kind, id, "pause", Map.of("point", point));
        if ("now".equals(point)) {
            done("operator.actions.result.paused", Map.of(PLAN, clean(id)));
        } else {
            done("operator.actions.result.pausing", Map.of(PLAN, clean(id), "point", point));
        }
        return 0;
    }

    private int start() throws IOException {
        client.perform(kind, id, "start", Map.of());
        done("operator.actions.result.started", Map.of(PLAN, clean(id)));
        return 0;
    }

    /**
     * Ends a plan. What ends, its epic and its pull request are named first; the options answer the
     * reason and the pull request, and the consent says what becomes of the plan and its branch
     * ({@code 19-actions.adoc#plan}).
     */
    private int end(String action, WorkActions actions) throws IOException {
        var outcome = integrityHeld(actions) ? ACTION_ABORT : action;
        var head = client.head(id);
        var number = head != null ? head.pullRequestNumber() : null;
        // A plan whose head could not be read may have an open pull request: it is asked about.
        var pullRequest = head == null || number != null;
        prompt.raw(Style.Role.PLACE, text("operator.actions.end.title", Map.of(KEY_ACTION, outcome, PLAN, clean(id))));
        if (head != null && !ACTION_ABANDON.equals(action)) {
            fact("operator.actions.end.what_ends", text("operator.actions.end.running_work",
                                Map.of("phase", clean(head.currentPhase()))));
        }
        if (number != null) {
            fact("operator.actions.end.pull_request", text("control.end.pr_open", Map.of(NUMBER, number)));
        }
        var epicId = cleanOrNull(actions.epicId());
        if (epicId != null) {
            fact("operator.actions.end.its_epic", text("operator.actions.end.told", Map.of(EPIC, epicId)));
        }
        var reason = reason(action);
        var closePr = pullRequest ? closePr(action) : Boolean.TRUE.equals(answers.closePr());
        var question = text("operator.actions.end.confirm", Map.of(KEY_ACTION, outcome, PLAN, clean(id),
                            "pr", pullRequestAfterwards(pullRequest, number, closePr), NUMBER, number != null ? number : 0));
        if (!consent(question, action)) {
            return nothingSent();
        }
        var payload = new LinkedHashMap<String, Object>();
        payload.put(KEY_REASON, reason);
        payload.put("close_pr", closePr);
        client.perform(kind, id, action, payload);
        done("operator.actions.result.ended", Map.of(PLAN, clean(id), "outcome", endedOutcome(outcome)));
        if (closePr && number != null) {
            done("operator.actions.result.pr_closed", Map.of(NUMBER, number));
        } else if (closePr && pullRequest) {
            done("operator.actions.result.pr_closed_unread", Map.of());
        }
        if (epicId != null) {
            done("operator.actions.result.epic_told", Map.of(EPIC, epicId));
        }
        return 0;
    }

    /** The word the consent takes for the pull request; one that could not be read has no number to name. */
    private static String pullRequestAfterwards(boolean pullRequest, @Nullable Integer number, boolean closePr) {
        if (!pullRequest) {
            return "none";
        }
        var afterwards = closePr ? KEY_CLOSE : "keep";
        return number != null ? afterwards : afterwards + "_unread";
    }

    private boolean closePr(String action) {
        var given = answers.closePr();
        if (given != null) {
            return given;
        }
        var pullRequest = new ChoicePrompt(prompt, STATE_ID).leaveLabel(dialogueLabel(action))
                            .option("--close-pr|--keep-pr");
        pullRequest.title(text("operator.actions.end.pull_request", Map.of()));
        pullRequest.explanation(text("operator.actions.end.pr_explain", Map.of()));
        pullRequest.addChoice(KEY_CLOSE, text("operator.actions.end.pr_close", Map.of()));
        pullRequest.addChoice("keep", text("operator.actions.end.pr_keep", Map.of()));
        return KEY_CLOSE.equals(pullRequest.ask().key());
    }

    private String reason(String action) {
        var given = answers.reason();
        return given != null && !given.isBlank() ? given
                            : ActionSupport.askEndReason(prompt, STATE_ID, dialogueLabel(action), kind, id);
    }

    /**
     * Asks the consent of an act that cannot be undone. No option answers it; a run that may ask
     * nothing got here only with every choice given, and its operator chose to be asked nothing.
     */
    private boolean consent(String question, String action) {
        if (!prompt.asks()) {
            return true;
        }
        var consent = new ChoicePrompt(prompt, STATE_ID).leaveLabel(dialogueLabel(action));
        consent.title(question);
        consent.explanation(text("operator.actions.end.consent_explain", Map.of("name", clean(id))));
        return consent.askConsent();
    }

    private int nothingSent() {
        if (prompt.leavesQuietly()) {
            // The hold's dialogue sent an act before it handed this end over: that one was done.
            prompt.line(Style.Role.MUTED, "operator.actions.hold.left_held", Map.of(PLAN, clean(id)));
        } else {
            prompt.line(Style.Role.MUTED, "common.consent.nothing_done", Map.of());
        }
        return 0;
    }

    /** The word the result line names the outcome with. */
    private static String endedOutcome(String outcome) {
        return switch (outcome) {
            case ACTION_CANCEL -> CANCELLED;
            case ACTION_ABANDON -> "abandoned";
            default -> "aborted";
        };
    }

    /**
     * Ends an epic: its plans that have not ended are listed, the choice for them and the reason are
     * taken, and the consent names what follows ({@code 19-actions.adoc#epic}).
     */
    private int endEpic() throws IOException {
        var live = liveRows(client.epic(id));
        prompt.raw(Style.Role.PLACE, text("operator.actions.epic.cancel.title", Map.of(EPIC, clean(id))));
        if (!live.isEmpty()) {
            prompt.raw(INDENT + text("operator.actions.epic.cancel.plans", Map.of()));
            var width = live.stream().mapToInt(row -> AsciiOutput.cells(prompt.out(), clean(row.planId()))).max()
                                .orElse(0);
            for (var row : live) {
                prompt.raw(INDENT + INDENT + AsciiOutput.pad(prompt.out(), clean(row.planId()), width) + GAP
                                    + EpicViewFormatting.statusText(prompt.locale(), row));
            }
        }
        // Without a plan in the list nothing is asked, but a plan staged meanwhile still follows the option.
        var withPlans = live.isEmpty() ? Boolean.TRUE.equals(answers.withPlans()) : withPlans();
        var reason = reason(ACTION_CANCEL);
        var plans = live.isEmpty() ? "none" : plansAfterwards(withPlans);
        if (!consent(text("operator.actions.epic.cancel.confirm", Map.of(EPIC, clean(id), KEY_PLANS, plans)), ACTION_CANCEL)) {
            return nothingSent();
        }
        var payload = new LinkedHashMap<String, Object>();
        payload.put(KEY_REASON, reason);
        payload.put(WITH_PLANS, withPlans);
        client.perform(EPIC, id, ACTION_CANCEL, payload);
        done("operator.actions.epic.cancel.done", Map.of(EPIC, clean(id)));
        // Read again also where no plan was listed: one staged meanwhile is named with what became of it.
        plansAfterCancel(withPlans, live.stream().map(WorkRow::planId).toList());
        return 0;
    }

    /**
     * Says what became of the epic's plans as the runtime reports them after the act, not as they were
     * listed. A plan that had ended before the act did not end with it.
     */
    private void plansAfterCancel(boolean withPlans, List<String> before) {
        var after = client.epicAfterAct(id);
        if (after == null) {
            unread();
            return;
        }
        if (withPlans) {
            plansLine("operator.actions.epic.cancel.done_with",
                                rows(after).filter(row -> before.contains(row.planId())
                                                    && CANCELLED.equals(normalize(row.status()))).toList());
        }
        plansLine(withPlans ? "operator.actions.epic.cancel.done_ending" : "operator.actions.epic.cancel.done_keep",
                            liveRows(after));
    }

    private static boolean waitsForNothing(WorkRow row) {
        return row.waitReason() == null || "none".equals(row.waitReason());
    }

    private void plansLine(String key, List<WorkRow> rows) {
        if (!rows.isEmpty()) {
            prompt.raw(INDENT + text(key, Map.of(KEY_PLANS,
                                String.join(", ", rows.stream().map(row -> clean(row.planId())).toList()))));
        }
    }

    private static String plansAfterwards(boolean withPlans) {
        return withPlans ? "with" : "keep";
    }

    private boolean withPlans() {
        var given = answers.withPlans();
        if (given != null) {
            return given;
        }
        var plans = new ChoicePrompt(prompt, STATE_ID).leaveLabel(dialogueLabel(ACTION_CANCEL))
                            .option("--with-plans|--without-plans");
        plans.title(text("operator.actions.epic.cancel.plans", Map.of()));
        plans.explanation(text("operator.actions.epic.cancel.plans_explain", Map.of()));
        plans.addChoice(WITH_PLANS, text("operator.actions.epic.cancel.plans_with", Map.of()), null,
                            text("operator.actions.epic.cancel.plans_with_explain", Map.of()), false);
        plans.addChoice("keep_plans", text("operator.actions.epic.cancel.plans_keep", Map.of()), null,
                            text("operator.actions.epic.cancel.plans_keep_explain", Map.of()), false);
        return WITH_PLANS.equals(plans.ask().key());
    }

    private static List<WorkRow> liveRows(EpicResource epic) {
        return rows(epic).filter(row -> !ENDED_ROWS.contains(normalize(row.status()))).toList();
    }

    private static Stream<WorkRow> rows(EpicResource epic) {
        return epic.workstreams().stream().flatMap(workstream -> workstream.rows().stream());
    }

    private String dialogueLabel(String action) {
        var key = "operator.dialogue.label." + action;
        return MessageCatalogue.format(prompt.locale(),
                            MessageCatalogue.hasKey(prompt.locale(), key) ? key : "operator.dialogue.label.act", Map.of());
    }

    private int chat() throws IOException {
        return WorkChatDialogue.run(context, out, kind, id, false, !prompt.asks());
    }

    private int next(@Nullable EpicResource epic) throws IOException {
        if (epic == null) {
            prompt.line(Style.Role.ATTENTION, "control.epic.next_waiting", Map.of());
            return 0;
        }
        var running = epic.running();
        var launchable = nextLaunchable(epic);
        var overScope = false;
        var asked = launchable;
        if ((running != null && running >= epic.scope()) || (running == null && launchable == null)) {
            var candidate = launchable != null ? launchable : nextScopeBlocked(epic);
            if (candidate != null) {
                if (!askOverScope(epic, running, candidate)) {
                    prompt.line(Style.Role.MUTED, "operator.dialogue.left_over_scope", Map.of());
                    return 0;
                }
                overScope = true;
                asked = candidate;
            }
        }
        client.perform(kind, id, ACTION_NEXT, Map.of("over_scope", overScope));
        var after = client.epicAfterAct(id);
        if (after == null) {
            return unread();
        }
        var started = started(epic, after);
        if (started.isEmpty()) {
            nothingStarted(after, asked, overScope);
        } else {
            done("control.epic.auto_started", startedArguments(started, after));
        }
        return 0;
    }

    /**
     * Says why the epic shows no started plan: the one that was asked for may not have started yet, else
     * the staged ones say what they wait for.
     */
    private void nothingStarted(EpicResource after, @Nullable String asked, boolean overScope) {
        var pending = asked != null && rows(after).anyMatch(row -> asked.equals(row.planId())
                            && STAGED.equals(normalize(row.status()))
                            && (waitsForNothing(row) || overScope && SCOPE.equals(row.waitReason())));
        if (pending) {
            prompt.line(Style.Role.ATTENTION, "operator.actions.epic.next_pending", Map.of(PLAN, clean(asked)));
            return;
        }
        var reasons = waitReasons(after);
        if (reasons.isEmpty()) {
            prompt.line(Style.Role.ATTENTION, "operator.actions.epic.next_none_plain", Map.of(EPIC, clean(id)));
        } else {
            prompt.line(Style.Role.ATTENTION, "control.epic.next_none", Map.of(REASONS, reasons));
        }
    }

    private boolean askOverScope(EpicResource epic, @Nullable Integer running, String plan) {
        var given = answers.overScope();
        if (given != null) {
            // --over-scope or --no-over-scope answered the question before it was asked.
            return given;
        }
        var question = running != null
                            ? text("control.epic.scope_full",
                            Map.of(EPIC, clean(id), RUNNING, running, SCOPE, epic.scope(), PLAN, clean(plan)))
                            : text("control.epic.scope_unknown",
                            Map.of(EPIC, clean(id), SCOPE, epic.scope(), PLAN, clean(plan)));
        var startKey = text("operator.actions.key.start_over_scope", Map.of());
        var ask = new ChoicePrompt(prompt, STATE_ID).leaveLabel(dialogueLabel(ACTION_NEXT))
                            .option("--over-scope|--no-over-scope");
        ask.title(question);
        ask.explanation(text("operator.actions.next.explain", Map.of()));
        var keys = PromptKeys.of(prompt.locale())
                            .key(startKey, text("control.epic.start_over_scope",
                                                Map.of(RUNNING, running != null ? String.valueOf(((long) running) + 1) : "unknown",
                                                                    SCOPE, epic.scope())))
                            .key(text("operator.actions.key.leave_scope", Map.of()), text("control.epic.next_leave", Map.of()));
        return startKey.equals(ask.askKeys(keys, "--over-scope|--no-over-scope"));
    }

    /**
     * @param before the epic before the act
     * @param after  the epic as the runtime reports it after the act
     * @return the plans that were staged and no longer are: what the act started
     */
    private static List<String> started(EpicResource before, EpicResource after) {
        var staged = rows(before).filter(row -> STAGED.equals(normalize(row.status()))).map(WorkRow::planId).toList();
        return rows(after).filter(row -> staged.contains(row.planId()))
                            .filter(row -> !STAGED.equals(normalize(row.status())) && !ENDED_ROWS.contains(normalize(row.status())))
                            .map(row -> clean(row.planId())).toList();
    }

    private Map<String, Object> startedArguments(List<String> started, EpicResource after) {
        var running = after.running();
        return Map.of(KEY_PLANS, String.join(", ", started), RUNNING,
                            running != null ? running : EpicViewFormatting.UNKNOWN_COUNT, SCOPE, after.scope());
    }

    private String waitReasons(EpicResource epic) {
        return String.join(", ", rows(epic).filter(row -> STAGED.equals(normalize(row.status())))
                            .map(row -> EpicViewFormatting.waitReasonLine(prompt.locale(), row))
                            .filter(line -> !line.isEmpty()).toList());
    }

    /** Says that the act was taken where the epic could not be read after it. */
    private int unread() {
        prompt.line(Style.Role.ATTENTION, "operator.actions.result.unread", Map.of(EPIC, clean(id)));
        return 0;
    }

    /**
     * Prints what an act on the epic changed, and what it let start.
     *
     * @return the epic after the act, or {@code null} when it could not be read
     */
    private @Nullable EpicResource changed(EpicResource before, String line) {
        var after = client.epicAfterAct(id);
        var started = after != null ? started(before, after) : List.<String>of();
        prompt.raw(Style.Role.DONE, DONE_MARK + (after == null || started.isEmpty() ? line
                            : line + "; " + text("control.epic.auto_started", startedArguments(started, after))));
        if (after == null) {
            unread();
        }
        return after;
    }

    /**
     * Switches automatic mode. The verb names the value, the menu sends the one it does not show, and a
     * value the epic has already is said and not sent ({@code 19-actions.adoc#epic-auto}).
     */
    private int auto(@Nullable EpicResource epic) throws IOException {
        var resource = epic != null ? epic : client.epic(id);
        var given = answers.enabled();
        boolean enabled = given != null ? given : !resource.autoStart();
        if (enabled == resource.autoStart()) {
            prompt.line(Style.Role.MUTED, "control.epic.auto_already", Map.of(EPIC, clean(id), "mode", enabled ? "on" : "off"));
            return 0;
        }
        client.perform(kind, id, ACTION_AUTO, Map.of("enabled", enabled));
        if (!enabled) {
            done("control.epic.auto_off_done", Map.of(EPIC, clean(id)));
            return 0;
        }
        var after = changed(resource, text("operator.actions.result.auto_on", Map.of(EPIC, clean(id))));
        var reasons = after != null && started(resource, after).isEmpty() ? waitReasons(after) : "";
        if (!reasons.isEmpty()) {
            prompt.line(Style.Role.ATTENTION, "control.epic.auto_nothing", Map.of(REASONS, reasons));
        }
        return 0;
    }

    private int commonFiles(@Nullable EpicResource epic) throws IOException {
        var before = epic != null ? epic : client.epic(id);
        var given = answers.count();
        var count = given != null ? given : askCommonFiles(before);
        if (before.overlapMaxFiles() == count) {
            prompt.line(Style.Role.MUTED, "operator.actions.result.common_files_already", Map.of(EPIC, clean(id), COUNT, count));
            return 0;
        }
        client.perform(kind, id, ACTION_COMMON_FILES, Map.of(COUNT, count));
        var after = client.epicAfterAct(id);
        if (after == null) {
            return unread();
        }
        var started = started(before, after);
        done("control.epic.overlap_done", Map.of(EPIC, clean(id), COUNT, count,
                            "started", started.isEmpty() ? "none" : String.join(", ", started)));
        return 0;
    }

    /** Asks the count until it is a number of files; {@code ?} says what the count means. */
    private int askCommonFiles(EpicResource epic) {
        var question = text("operator.actions.common_files.ask", Map.of(EPIC, clean(id)));
        while (true) {
            var answer = prompt.askField(question, STATE_ID, "--common-files <n>", id,
                                text("control.epic.overlap_means", Map.of(COUNT, epic.overlapMaxFiles())));
            // The count of files two plans may share is a number of files: a negative one is no answer.
            if (!answer.isEmpty() && answer.length() < 7 && answer.chars().allMatch(c -> c >= '0' && c <= '9')) {
                return Integer.parseInt(answer);
            }
            prompt.line(Style.Role.ATTENTION, "operator.actions.common_files.invalid", Map.of());
        }
    }

    private int decompose(@Nullable EpicResource epic) throws IOException {
        var resource = epic != null ? epic : client.epic(id);
        return new EpicDecompositionDialogue(context, prompt, resource.projectId(), id,
                            EpicDecompositionDialogue.Place.LATER_RUN).run((String) null);
    }

    private int archive() throws IOException {
        var check = client.archiveCheck(id);
        prompt.raw(Style.Role.PLACE, MessageCatalogue.format(prompt.locale(),
                            "operator.actions.archive.title", Map.of(EPIC, clean(id))));
        if (check.completionReviewFirst()) {
            prompt.raw(Style.Role.ATTENTION,
                                "  " + MessageCatalogue.format(prompt.locale(), "control.archive.review_first",
                                                    Map.of()));
            // The runtime reviews for the request and archives once the check passes, so it is asked now.
            if (!archiveConsent()) {
                return nothingSent();
            }
            client.perform(kind, id, ACTION_ARCHIVE, Map.of());
            prompt.line("operator.actions.archive.review_started", Map.of(EPIC, clean(id)));
            return 0;
        }
        for (var line : check.lines()) {
            // What is carried is no check: the line below names it with the record's own counts.
            if (!CARRIED.equals(line.label())) {
                prompt.raw(checkLine(line));
            }
        }
        prompt.raw(Style.Role.MUTED,
                            "  " + MessageCatalogue.format(prompt.locale(), "operator.actions.archive.carried",
                                                Map.of("findings", check.carriedFindings(),
                                                                    "watches", check.carriedWatches())));
        if (!check.passed()) {
            prompt.refusalLine("operator.actions.result.not_archivable", Map.of(EPIC, clean(id)));
            return 1;
        }
        if (!archiveConsent()) {
            return nothingSent();
        }
        client.perform(kind, id, ACTION_ARCHIVE, Map.of());
        done("operator.actions.result.archived", Map.of(EPIC, clean(id)));
        return 0;
    }

    /** The consent of the archive, whose no is called {@code not yet}. */
    private boolean archiveConsent() {
        if (!prompt.asks()) {
            return true;
        }
        var yes = text("operator.key.yes", Map.of());
        var ask = new ChoicePrompt(prompt, STATE_ID).leaveLabel(dialogueLabel(ACTION_ARCHIVE));
        ask.title(text("control.archive.action", Map.of()) + "?");
        ask.explanation(text("operator.actions.archive.explain", Map.of()));
        var keys = PromptKeys.of(prompt.locale())
                            .key(yes, text("operator.actions.archive.yes", Map.of()))
                            .key(text("operator.key.no", Map.of()), text("operator.actions.archive.not_yet", Map.of()));
        return yes.equals(ask.askKeys(keys, ACTION_ARCHIVE));
    }

    private String checkLine(ArchiveCheckLine line) {
        var label = label(line.label());
        var note = line.note() != null ? OutputSafety.stripControlSequences(line.note()) : null;
        var rendered = MessageCatalogue.format(prompt.locale(), "operator.actions.archive.check",
                            Map.of("mark", line.passed() ? Glyphs.CHECK : Glyphs.CROSS, "label", label,
                                                "note", note != null ? note : ""));
        return prompt.paint(line.passed() ? Style.Role.DONE : Style.Role.DANGER, rendered);
    }

    private String label(String label) {
        var rendered = MessageCatalogue.format(prompt.locale(), label, Map.of());
        return rendered.equals(label) ? OutputSafety.stripControlSequences(label) : rendered;
    }

    private String allowed(WorkActions actions) {
        var labels = new ArrayList<String>();
        for (var availability : actions.actions()) {
            labels.add(clean(availability.action()));
        }
        return String.join(", ", labels);
    }

    private String text(String key, Map<String, ?> arguments) {
        return MessageCatalogue.format(prompt.locale(), key, arguments);
    }

    private void done(String key, Map<String, ?> arguments) {
        prompt.raw(Style.Role.DONE, DONE_MARK + text(key, arguments));
    }

    /** One indented line of what an end touches: its label and what it says. */
    private void fact(String labelKey, String value) {
        var label = text(labelKey, Map.of());
        prompt.raw(Style.Role.MUTED, INDENT + label + " ".repeat(Math.max(1, FACT_WIDTH - label.length())) + value);
    }

    private static String clean(@Nullable String value) {
        return value != null ? OutputSafety.stripControlSequences(value) : "";
    }

    private static @Nullable String cleanOrNull(@Nullable String value) {
        return value != null ? OutputSafety.stripControlSequences(value) : null;
    }

    private static boolean integrityHeld(WorkActions actions) {
        return "integrity_hold".equals(actions.holdKind());
    }

    /**
     * @param epic the epic
     * @return the first staged plan that waits for nothing, the one the epic's next-work action
     *         starts, or {@code null}
     */
    static @Nullable String nextLaunchable(EpicResource epic) {
        for (var workstream : epic.workstreams()) {
            for (var row : workstream.rows()) {
                if (STAGED.equals(normalize(row.status()))
                                    && waitsForNothing(row)) {
                    return row.planId();
                }
            }
        }
        return null;
    }

    private static @Nullable String nextScopeBlocked(EpicResource epic) {
        for (var workstream : epic.workstreams()) {
            for (var row : workstream.rows()) {
                if (STAGED.equals(normalize(row.status())) && SCOPE.equals(row.waitReason())) {
                    return row.planId();
                }
            }
        }
        return null;
    }

    private static String normalize(String status) {
        return status.trim().toLowerCase(Locale.ROOT).replace(' ', '_');
    }
}
