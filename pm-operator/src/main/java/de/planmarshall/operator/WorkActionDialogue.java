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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.control.ArchiveCheckLine;
import de.planmarshall.api.control.EpicResource;
import de.planmarshall.api.control.WorkActions;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.operator.actions.HoldActs;
import de.planmarshall.operator.actions.WorkActionsClient;
import de.planmarshall.operator.dialogue.ChoicePrompt;
import de.planmarshall.operator.epicview.EpicViewFormatting;
import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.Style;

/**
 * One action of a plan or an epic, run as its dialogue ({@code doc/design/terminal-client/19-actions.adoc}).
 *
 * <p>It first asks the runtime what the state offers: an action the state does not allow is refused
 * with the state and the actions it allows, and one that applies but cannot run now is refused with
 * the runtime's reason. Then the dialogue runs: pausing with its point, cancelling or abandoning
 * with the reason and the pull request, a plan's settings, the review, the chat, the archive check,
 * the epic's next plan, automatic mode, and the common files.
 */
final class WorkActionDialogue {

    private static final String STATE_ID = "control.action";
    private static final String PLAN = "plan";
    private static final String EPIC = "epic";
    private static final String RUNNING = "running";
    private static final String SCOPE = "scope";
    private static final String STAGED = "staged";
    private static final String COUNT = "count";
    private static final String WITH_PLANS = "with_plans";
    private static final String KEY_STATE = "state";
    private static final String KEY_ACTION = "action";
    private static final String KEY_REASON = "reason";
    private static final String ACTION_ABORT = "abort";
    private static final String ACTION_CANCEL = "cancel";
    private static final String ACTION_ABANDON = "abandon";
    private static final Set<String> HOLD_ACTS = Set.of("retry", "recycle", "grant", "add_credential",
                        "raise_budget", "accept", ACTION_ABORT, "end_plan", "cancel_epic", "show_pr",
                        "give_up_removal", HoldActs.OBSERVE_NOW, HoldActs.CANCEL_RUN);

    private final OperatorContext context;
    private final PrintWriter out;
    private final StartPrompt prompt;
    private final WorkActionsClient client;
    private final String kind;
    private final String id;
    private final @Nullable Boolean raiseAnswer;

    private WorkActionDialogue(OperatorContext context, PrintWriter out, String kind, String id,
                        boolean noInput, @Nullable Boolean raiseAnswer) {
        this.context = context;
        this.out = out;
        this.kind = kind;
        this.id = id;
        this.raiseAnswer = raiseAnswer;
        this.prompt = new StartPrompt(context, out, context.clientEnvironment().locale(), noInput);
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
        if (HOLD_ACTS.contains(action) && PLAN.equals(kind)) {
            return HoldDialogue.run(context, out, id, holdId, action, noInput);
        }
        var dialogue = new WorkActionDialogue(context, out, kind, id, noInput, null);
        return dialogue.guarded(action, () -> dialogue.execute(action, epic));
    }

    /**
     * Runs {@code epic next} as the verb does: it reads the epic and takes the one decision path of
     * the menu's {@code next} (19-actions.adoc). With no plan launchable and the scope full, or the
     * count of running plans unknown, the raise is asked; a flag answers it before it is asked, and
     * {@code --no-input} without one stops. {@code raise_scope} is sent only as that answer.
     *
     * @param context     the operator context
     * @param out         the verb's output
     * @param epicId      the epic
     * @param raiseAnswer {@code true} for {@code --raise-scope}, {@code false} for {@code --no-raise},
     *                    {@code null} to ask
     * @param noInput     whether the verb may ask nothing
     * @return the exit code
     * @throws IOException on transport failure, or when the runtime refuses the read or the act
     */
    static int next(OperatorContext context, PrintWriter out, String epicId, @Nullable Boolean raiseAnswer,
                        boolean noInput) throws IOException {
        var dialogue = new WorkActionDialogue(context, out, EPIC, epicId, noInput, raiseAnswer);
        return dialogue.guarded("next", () -> dialogue.next(dialogue.client.epic(epicId)));
    }

    @FunctionalInterface
    private interface Step {
        int run() throws IOException;
    }

    private int guarded(String action, Step step) throws IOException {
        try {
            return step.run();
        } catch (StartPrompt.MissingInputException _) {
            out.println(MessageCatalogue.format(prompt.locale(), "operator.actions.stopped", Map.of()));
            out.flush();
            return StartDialogue.EXIT_MISSING_INPUT;
        } catch (StartPrompt.InterruptException interrupt) {
            return interrupt.leave(out, prompt.locale(), dialogueLabel(action));
        } catch (StartPrompt.StartLeftException _) {
            return 0;
        }
    }

    private int execute(String action, @Nullable EpicResource epic) throws IOException {
        var actions = client.actions(kind, id);
        if (EPIC.equals(kind) && HOLD_ACTS.contains(action)) {
            if ("cancel_epic".equals(action)) {
                return endEpic();
            }
            return HoldActs.CANCEL_RUN.equals(action) ? cancelRun() : generic(action);
        }
        var availability = actions.action(action);
        if (availability == null) {
            prompt.line(Style.Role.DANGER, "operator.actions.refused",
                                Map.of("name", id, KEY_STATE, actions.state(),
                                                    "actions", allowed(actions)));
            return 1;
        }
        if (!availability.available()) {
            prompt.line(Style.Role.DANGER, "control.action.disabled",
                                Map.of(KEY_ACTION, action, KEY_REASON, availability.reason() != null
                                                    ? availability.reason() : ""));
            return 1;
        }
        return switch (action) {
            case "pause" -> pause(actions);
            case "start" -> start();
            case ACTION_CANCEL, ACTION_ABANDON -> EPIC.equals(kind) ? endEpic() : end(action, actions);
            case "chat" -> chat();
            case "settings" -> settings();
            case "next" -> next(epic);
            case "auto" -> auto(epic);
            case "common_files" -> commonFiles();
            case "decompose" -> decompose(epic);
            case "findings" ->
                ReviewDialogue.run(context, out, id, ReviewDialogue.REGISTER_FINDINGS, !prompt.asks());
            case "watches" ->
                ReviewDialogue.run(context, out, id, ReviewDialogue.REGISTER_WATCHES, !prompt.asks());
            case "archive" -> archive();
            default -> {
                prompt.line(Style.Role.DANGER, "operator.actions.refused",
                                    Map.of("name", id, KEY_STATE, actions.state(),
                                                        "actions", allowed(actions)));
                yield 1;
            }
        };
    }

    /**
     * Runs the settings dialogue. It is one of the view's other dialogues — beside the chat, a start
     * and a confirmation — so a {@code Ctrl+C} in it leaves back to the view as {@code q} does
     * ({@code 04-console.adoc#console-dialogue-handoff}), never ending the view with {@code 130}.
     *
     * @return the exit code the action leaves with
     * @throws IOException on transport failure
     */
    private int settings() throws IOException {
        var code = PlanSettingsDialogue.run(context, out, id, null, !prompt.asks());
        return code == StartPrompt.EXIT_INTERRUPTED ? 0 : code;
    }

    /**
     * Cancels the awaited run of an epic's overdue wait. The act cannot be undone, so what follows it
     * is named and it is confirmed before anything is sent ({@code 19-actions.adoc#holds}).
     */
    private int cancelRun() throws IOException {
        prompt.raw("  " + MessageCatalogue.format(prompt.locale(), "operator.actions.hold.confirm_cancel_run",
                            Map.of()));
        var question = MessageCatalogue.format(prompt.locale(), "operator.actions.hold.confirm",
                            Map.of(KEY_ACTION, HoldActs.label(prompt.locale(), HoldActs.CANCEL_RUN)));
        var answer = prompt.askRaw(question, "control.hold", HoldActs.CANCEL_RUN, id);
        return Answers.isYes(answer) ? generic(HoldActs.CANCEL_RUN) : 0;
    }

    private int generic(String action) throws IOException {
        client.perform(kind, id, action, Map.of());
        prompt.line(Style.Role.DONE, "operator.actions.result.done", Map.of(KEY_ACTION, action, "subject", id));
        return 0;
    }

    private int pause(WorkActions actions) throws IOException {
        var choice = ActionSupport.pausePrompt(prompt, id, actions.epicId()).ask();
        var point = choice.key();
        client.perform(kind, id, "pause", Map.of("point", point));
        if ("now".equals(point)) {
            prompt.line(Style.Role.ATTENTION, "operator.actions.result.paused", Map.of(PLAN, id));
        } else {
            prompt.line(Style.Role.ATTENTION, "operator.actions.result.pausing", Map.of(PLAN, id, "point", point));
        }
        return 0;
    }

    private int start() throws IOException {
        client.perform(kind, id, "start", Map.of());
        prompt.line(Style.Role.DONE, "operator.actions.result.started", Map.of(PLAN, id));
        return 0;
    }

    private int end(String action, WorkActions actions) throws IOException {
        var outcome = integrityHeld(actions) ? ACTION_ABORT : action;
        prompt.raw(Style.Role.PLACE, MessageCatalogue.format(prompt.locale(), "operator.actions.end.title",
                            Map.of(KEY_ACTION, outcome, PLAN, id)));
        if (actions.epicId() != null) {
            prompt.raw(Style.Role.MUTED, "  " + MessageCatalogue.format(prompt.locale(),
                                "operator.actions.end.its_epic", Map.of())
                                + "   " + MessageCatalogue.format(prompt.locale(), "operator.actions.end.told",
                                Map.of("epic", actions.epicId())));
        }
        prompt.raw(Style.Role.DANGER, "  " + MessageCatalogue.format(prompt.locale(),
                            "operator.actions.end.afterwards", Map.of())
                            + "   " + MessageCatalogue.format(prompt.locale(), "operator.actions.end.afterwards_text",
                            Map.of("outcome", afterwardsWord(action, outcome))));
        var reason = ActionSupport.askEndReason(prompt, STATE_ID, dialogueLabel(action), id);
        if (reason == null) {
            return 0;
        }
        var pullRequest = new ChoicePrompt(prompt, STATE_ID).leaveLabel(dialogueLabel(action));
        pullRequest.title(MessageCatalogue.format(prompt.locale(), "operator.actions.end.pull_request", Map.of()));
        pullRequest.explanation(MessageCatalogue.format(prompt.locale(), "operator.actions.end.pr_explain",
                            Map.of()));
        pullRequest.addChoice("close", MessageCatalogue.format(prompt.locale(), "operator.actions.end.pr_close",
                            Map.of()));
        pullRequest.addChoice("keep", MessageCatalogue.format(prompt.locale(), "operator.actions.end.pr_keep",
                            Map.of()));
        var closePr = "close".equals(pullRequest.ask().key());
        var confirmTitle = MessageCatalogue.format(prompt.locale(), "operator.actions.cancel.confirm",
                            Map.of(KEY_ACTION, outcome)) + "?";
        var consent = new ChoicePrompt(prompt, STATE_ID).leaveLabel(dialogueLabel(action));
        consent.title(confirmTitle);
        consent.explanation(MessageCatalogue.format(prompt.locale(), "operator.actions.end.consent_explain",
                            Map.of()));
        if (!consent.askConsent()) {
            return 0;
        }
        var payload = new LinkedHashMap<String, Object>();
        payload.put(KEY_REASON, reason);
        payload.put("close_pr", closePr);
        client.perform(kind, id, action, payload);
        prompt.line("operator.actions.result.ended",
                            Map.of(PLAN, id, "outcome", endedOutcome(action)));
        if (actions.epicId() != null) {
            prompt.line("operator.actions.result.epic_told", Map.of("epic", actions.epicId()));
        }
        return 0;
    }

    /**
     * @param action  the action the dialogue ends the plan with
     * @param outcome the action as it is performed: the abort of an integrity hold, or the action
     * @return the word the afterwards text names the outcome with
     */
    private static String afterwardsWord(String action, String outcome) {
        if (ACTION_ABORT.equals(outcome)) {
            return "aborted";
        }
        return ACTION_CANCEL.equals(action) ? "cancelled" : "abandoned";
    }

    /**
     * @param action the action the plan was ended with
     * @return the word the result line names the outcome with
     */
    private static String endedOutcome(String action) {
        if (ACTION_CANCEL.equals(action)) {
            return "cancelled";
        }
        return ACTION_ABANDON.equals(action) ? "abandoned" : "aborted";
    }

    private int endEpic() throws IOException {
        var locale = prompt.locale();
        prompt.raw(MessageCatalogue.format(locale, "operator.actions.epic.cancel.title", Map.of("epic", id)));
        prompt.raw("  " + MessageCatalogue.format(locale, "operator.actions.epic.cancel.afterwards", Map.of())
                            + "   " + MessageCatalogue.format(locale, "operator.actions.epic.cancel.afterwards_text",
                            Map.of()));
        var plans = new ChoicePrompt(prompt, STATE_ID).leaveLabel(dialogueLabel(ACTION_CANCEL));
        plans.title(MessageCatalogue.format(locale, "operator.actions.epic.cancel.plans", Map.of()));
        plans.explanation(MessageCatalogue.format(locale, "operator.actions.epic.cancel.plans_explain", Map.of()));
        plans.addChoice(WITH_PLANS, MessageCatalogue.format(locale, "operator.actions.epic.cancel.plans_with",
                                                Map.of()), null,
                            MessageCatalogue.format(locale, "operator.actions.epic.cancel.plans_with_explain",
                                                Map.of()),
                            false);
        plans.addChoice("keep_plans", MessageCatalogue.format(locale, "operator.actions.epic.cancel.plans_keep",
                                                Map.of()), null,
                            MessageCatalogue.format(locale, "operator.actions.epic.cancel.plans_keep_explain",
                                                Map.of()),
                            false);
        var withPlans = WITH_PLANS.equals(plans.ask().key());
        var reason = ActionSupport.askEndReason(prompt, STATE_ID, dialogueLabel(ACTION_CANCEL), id);
        if (reason == null) {
            return 0;
        }
        var consent = new ChoicePrompt(prompt, STATE_ID).leaveLabel(dialogueLabel(ACTION_CANCEL));
        consent.title(MessageCatalogue.format(locale, "operator.actions.epic.cancel.title", Map.of("epic", id)));
        consent.explanation(MessageCatalogue.format(locale, "operator.actions.end.consent_explain", Map.of()));
        if (!consent.askConsent()) {
            return 0;
        }
        var payload = new LinkedHashMap<String, Object>();
        payload.put(KEY_REASON, reason);
        payload.put(WITH_PLANS, withPlans);
        client.perform(EPIC, id, ACTION_CANCEL, payload);
        prompt.line(Style.Role.DANGER, "operator.actions.epic.cancel.done", Map.of("epic", id));
        return 0;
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
        boolean scopeFull = running != null && running >= epic.scope();
        if (scopeFull || (running == null && launchable == null)) {
            var candidate = launchable != null ? launchable : nextScopeBlocked(epic);
            if (candidate != null) {
                if (!askRaise(epic, running, candidate)) {
                    prompt.line(Style.Role.MUTED, "operator.dialogue.left_raise_scope", Map.of());
                    return 0;
                }
                client.perform(kind, id, "next", Map.of("raise_scope", true));
                return started(epic, candidate, ((long) epic.scope()) + 1);
            }
        }
        client.perform(kind, id, "next", Map.of("raise_scope", false));
        return started(epic, launchable, epic.scope());
    }

    private boolean askRaise(EpicResource epic, @Nullable Integer running, String plan) {
        if (raiseAnswer != null) {
            // --raise-scope or --no-raise answered the question before it was asked.
            return raiseAnswer;
        }
        var question = running != null
                            ? MessageCatalogue.format(prompt.locale(), "control.epic.scope_full",
                            Map.<String, Object>of(EPIC, id, RUNNING, running, SCOPE, epic.scope(), PLAN, plan))
                            : MessageCatalogue.format(prompt.locale(), "control.epic.scope_unknown",
                            Map.<String, Object>of(EPIC, id, SCOPE, epic.scope(), PLAN, plan));
        var raiseKey = MessageCatalogue.format(prompt.locale(),
                            "operator.actions.key.raise_and_start", Map.of());
        var leaveKey = MessageCatalogue.format(prompt.locale(),
                            "operator.actions.key.leave_scope", Map.of());
        var need = MessageCatalogue.format(prompt.locale(), "control.epic.next_raise",
                            Map.of(COUNT, ((long) epic.scope()) + 1));
        var promptText = question
                            + "   " + raiseKey
                            + ") " + need
                            + "   " + leaveKey
                            + ") " + MessageCatalogue.format(prompt.locale(), "control.epic.next_leave", Map.of());
        while (true) {
            var answer = prompt.askRaw(promptText, STATE_ID, need, id);
            if (answer.equalsIgnoreCase(raiseKey)) {
                return true;
            }
            if (answer.equalsIgnoreCase(leaveKey)) {
                return false;
            }
            prompt.line(Style.Role.ATTENTION, "control.epic.next_invalid", Map.of("raise", raiseKey, "leave", leaveKey));
        }
    }

    private int started(EpicResource epic, @Nullable String plan, long scope) {
        if (plan != null) {
            var running = epic.running();
            prompt.line(Style.Role.DONE, "operator.actions.result.next_started",
                                Map.<String, Object>of(PLAN, plan,
                                                    RUNNING, running != null ? ((long) running) + 1 : EpicViewFormatting.UNKNOWN_COUNT,
                                                    SCOPE, scope));
        } else {
            prompt.line(Style.Role.ATTENTION, "control.epic.next_none",
                                Map.of("reasons", String.join(", ", waitReasons(epic))));
        }
        return 0;
    }

    private static List<String> waitReasons(EpicResource epic) {
        var reasons = new ArrayList<String>();
        for (var workstream : epic.workstreams()) {
            for (var row : workstream.rows()) {
                if (STAGED.equals(normalize(row.status())) && row.waitReason() != null
                                    && !"none".equals(row.waitReason())) {
                    reasons.add(row.planId() + " " + row.waitReason());
                }
            }
        }
        return reasons;
    }

    private int auto(@Nullable EpicResource epic) throws IOException {
        var resource = epic != null ? epic : client.epic(id);
        boolean enabled = !resource.autoStart();
        client.perform(kind, id, "auto", Map.of("enabled", enabled));
        if (enabled) {
            prompt.line(Style.Role.DONE, "operator.actions.result.auto_on", Map.of("epic", id));
        } else {
            prompt.line(Style.Role.ATTENTION, "control.epic.auto_off_done", Map.of("epic", id));
        }
        return 0;
    }

    private int commonFiles() throws IOException {
        var answer = prompt.askRaw(MessageCatalogue.format(prompt.locale(), "operator.actions.common_files.ask",
                                                Map.of("epic", id)), STATE_ID,
                            MessageCatalogue.format(prompt.locale(), "control.epic.overlap", Map.of(COUNT, 0)),
                            id);
        int count;
        try {
            count = Integer.parseInt(answer);
        } catch (NumberFormatException _) {
            count = -1;
        }
        // The count of files two plans may share is a number of files: a negative one is no answer.
        if (count < 0) {
            prompt.line(Style.Role.ATTENTION, "operator.actions.common_files.invalid", Map.of());
            return 1;
        }
        client.perform(kind, id, "common_files", Map.of(COUNT, count));
        prompt.line(Style.Role.DONE, "control.epic.overlap_done",
                            Map.of("epic", id, COUNT, count, "started", "none"));
        return 0;
    }

    private int decompose(@Nullable EpicResource epic) throws IOException {
        var resource = epic != null ? epic : client.epic(id);
        try {
            return new EpicDecompositionDialogue(context, prompt, resource.projectId(), id,
                                EpicDecompositionDialogue.Place.LATER_RUN).run((String) null);
        } catch (StartPrompt.InterruptException interrupt) {
            throw interrupt;
        } catch (StartPrompt.StartLeftException left) {
            // The dialogue said itself that the draft is kept.
            return left.exitCode();
        }
    }

    private int archive() throws IOException {
        var check = client.archiveCheck(id);
        prompt.raw(Style.Role.PLACE, MessageCatalogue.format(prompt.locale(),
                            "operator.actions.archive.title", Map.of("epic", id)));
        if (check.completionReviewFirst()) {
            prompt.raw(Style.Role.ATTENTION,
                                "  " + MessageCatalogue.format(prompt.locale(), "control.archive.review_first",
                                                    Map.of()));
            return 0;
        }
        for (var line : check.lines()) {
            prompt.raw(checkLine(line));
        }
        prompt.raw(Style.Role.MUTED,
                            "  " + MessageCatalogue.format(prompt.locale(), "operator.actions.archive.carried",
                                                Map.of("findings", check.carriedFindings(),
                                                                    "watches", check.carriedWatches())));
        if (!check.passed()) {
            prompt.line(Style.Role.DANGER, "operator.actions.result.not_archivable", Map.of("epic", id));
            return 1;
        }
        var answer = prompt.askRaw(MessageCatalogue.format(prompt.locale(), "control.archive.action", Map.of())
                            + "   " + MessageCatalogue.format(prompt.locale(), "operator.actions.yes_no",
                            Map.of()), STATE_ID,
                            MessageCatalogue.format(prompt.locale(), "control.archive.action", Map.of()), id);
        if (!Answers.isYes(answer)) {
            return 0;
        }
        client.perform(kind, id, "archive", Map.of());
        prompt.line(Style.Role.DONE, "operator.actions.result.archived", Map.of("epic", id));
        return 0;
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
            labels.add(availability.action());
        }
        return String.join(", ", labels);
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
                                    && (row.waitReason() == null || "none".equals(row.waitReason()))) {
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
