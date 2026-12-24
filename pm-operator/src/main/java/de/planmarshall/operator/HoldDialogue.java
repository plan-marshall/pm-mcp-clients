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
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.control.AwaitedRecord;
import de.planmarshall.api.control.HoldRecord;
import de.planmarshall.api.control.HoldResolutionResult;
import de.planmarshall.api.display.Display;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.operator.actions.HoldActs;
import de.planmarshall.operator.actions.WorkActionsClient;
import de.planmarshall.operator.dialogue.ChoicePrompt;
import de.planmarshall.operator.dialogue.PromptWrap;
import de.planmarshall.operator.tui.Glyphs;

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
    private static final String KEY_HELP = "?";
    private static final String INDENT = "  ";
    private static final String GAP = "   ";
    private static final String ARG_SPAN = "span";
    private static final int DIGEST_END = 4;

    private final StartPrompt prompt;
    private final WorkActionsClient client;
    private final Clock clock;
    private final String planId;
    private final @Nullable String preselectedAct;

    private HoldDialogue(OperatorContext context, PrintWriter out, String planId, boolean noInput,
                        @Nullable String preselectedAct) {
        this.planId = planId;
        this.preselectedAct = preselectedAct;
        this.clock = context.clock();
        this.prompt = new StartPrompt(context, out, context.clientEnvironment().locale(), noInput);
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
        return run(context, out, planId, holdId, null, noInput);
    }

    /**
     * Runs the dialogue of what holds a plan, with the act an actions menu already chose.
     *
     * @param context the operator context
     * @param out     the verb's output
     * @param planId  the plan
     * @param holdId  the hold to resolve, or {@code null} for the first
     * @param act     the act the menu chose, or {@code null} to ask it
     * @param noInput whether the verb may ask nothing
     * @return the exit code
     * @throws IOException on transport failure
     */
    static int run(OperatorContext context, PrintWriter out, String planId, @Nullable String holdId,
                        @Nullable String act, boolean noInput) throws IOException {
        var dialogue = new HoldDialogue(context, out, planId, noInput, act);
        try {
            return dialogue.execute(holdId);
        } catch (StartPrompt.MissingInputException _) {
            return StartDialogue.EXIT_MISSING_INPUT;
        } catch (StartPrompt.InterruptException interrupt) {
            return interrupt.leave(out, dialogue.prompt.locale(), MessageCatalogue.format(dialogue.prompt.locale(),
                                "operator.dialogue.label.hold", Map.of("plan", OutputSafety.stripControlSequences(planId))));
        } catch (StartPrompt.StartLeftException _) {
            return 0;
        }
    }

    private int execute(@Nullable String holdId) throws IOException {
        var holds = client.holds(planId);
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
            if (act == null) {
                return 0;
            }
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
            showPullRequest(hold);
            return new StepOutcome(0, hold);
        }
        var reason = confirm(hold, act);
        if (reason == null) {
            return new StepOutcome(0, null);
        }
        var result = resolve(hold, act, reason);
        if (result == null) {
            return new StepOutcome(1, null);
        }
        if (result.released()) {
            return new StepOutcome(released(act, result), null);
        }
        return new StepOutcome(0, afterStillHeld(hold, result));
    }

    private record StepOutcome(int exitCode, @Nullable HoldRecord nextHold) {
    }

    private @Nullable HoldResolutionResult resolve(HoldRecord hold, String act, String reason) {
        try {
            return client.resolveHold(planId, hold.holdId(), act, reason);
        } catch (IOException refused) {
            prompt.raw(MessageCatalogue.format(prompt.locale(), "operator.hold.refused",
                                Map.of("reason", OutputSafety.stripControlSequences(
                                                    OperatorRefusedException.screenText(refused, prompt.locale())))));
            return null;
        }
    }

    private int released(String act, HoldResolutionResult result) {
        prompt.line("control.hold.released", Map.of("subject", OutputSafety.stripControlSequences(
                            result.subject())));
        if (ACT_ACCEPT.equals(act)) {
            prompt.line("operator.actions.hold.goes_on", Map.of("plan", planId));
        }
        return 0;
    }

    private @Nullable HoldRecord afterStillHeld(HoldRecord hold, HoldResolutionResult result) throws IOException {
        prompt.line("control.hold.still_held",
                            Map.of("cause", OutputSafety.stripControlSequences(
                                                result.cause() != null ? result.cause() : "")));
        var holds = client.holds(planId);
        if (holds.isEmpty()) {
            prompt.line("control.hold.released", Map.of("subject", planId));
            return null;
        }
        return select(holds, hold.holdId());
    }

    private void show(HoldRecord hold) {
        var kind = hold.kind() != null ? hold.kind() : "";
        var awaited = hold.awaited();
        var title = MessageCatalogue.format(prompt.locale(), "control.hold.title",
                            Map.of("name", OutputSafety.stripControlSequences(hold.subjectId()), "kind", kind,
                                                "awaited", awaited != null ? awaited.kind() : ""));
        var since = hold.since();
        prompt.raw(since == null ? title : text("operator.actions.hold.since",
                            Map.of("title", title, "time", timeOrEmpty(since))));
        indented("operator.actions.hold.cause",
                            Map.of("cause", OutputSafety.stripControlSequences(hold.cause())));
        if (hold.attempts() > 0) {
            indented("control.hold.tried",
                                Map.of("count", hold.attempts(),
                                                    "time", timeOrEmpty(hold.lastTriedAt())));
        }
        if (awaited != null) {
            indented("operator.actions.hold.awaits", Map.of("what", awaits(hold, awaited)));
        }
        if ("integrity_hold".equals(kind)) {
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
        parts.add(lastChange != null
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
            return text("operator.actions.hold.awaits.checks",
                                Map.of("number", number(OutputSafety.stripControlSequences(url))));
        }
        var kindKey = "operator.actions.hold.awaits.kind." + awaited.kind();
        // A kind this version does not know is printed as the runtime sent it.
        var kind = MessageCatalogue.hasKey(prompt.locale(), kindKey) ? text(kindKey, Map.of())
                            : OutputSafety.stripControlSequences(awaited.kind());
        return text("operator.actions.hold.awaits.object",
                            Map.of("kind", kind, "id", OutputSafety.stripControlSequences(awaited.id())));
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
     * Wraps the acts between their keys at the terminal's width, each row indented like the frame;
     * a run that asks nothing opens no terminal and keeps the one row.
     */
    private String wrapped(String row) {
        if (!prompt.asks()) {
            return INDENT + row;
        }
        return PromptWrap.indented(row, prompt.reader().getTerminal().getColumns(), INDENT);
    }

    /**
     * Asks the act by its key. An empty line or the leave key ({@code q}, German {@code v}) leaves,
     * {@code ?} explains and asks again; any other input the hold does not offer is answered with one
     * line and the same prompt, and nothing is sent ({@code 03-dialogues.adoc#keys}).
     */
    private @Nullable String askAct(HoldRecord hold) {
        var options = new StringBuilder();
        var keys = new ArrayList<String>();
        for (var act : hold.acts()) {
            var key = actKey(act);
            keys.add(key);
            options.append(key).append(") ").append(actLabel(act)).append(GAP);
        }
        // The catalogue's prompt mark is the mark the line ends with; the shared suffix would draw it twice.
        options.append(KEY_HELP).append(GAP)
                            .append(text("operator.actions.hold.prompt", Map.of()));
        var row = wrapped(options.toString()) + ' ';
        var leave = prompt.locale().toLowerCase(Locale.ROOT).startsWith("de") ? "v" : "q";
        keys.add(KEY_HELP);
        keys.add(leave);
        while (true) {
            var answer = prompt.askInline(row, STATE_ID,
                                text("control.hold.resolve", Map.of()), planId);
            if (answer.isEmpty() || ChoicePrompt.isLeave(prompt.locale(), answer)) {
                return null;
            }
            if (KEY_HELP.equals(answer)) {
                indented("operator.actions.hold.explain", Map.of("leave", leave));
                continue;
            }
            for (var act : hold.acts()) {
                if (actKey(act).equalsIgnoreCase(answer)) {
                    return act;
                }
            }
            prompt.line("operator.dialogue.not_offered", Map.of("input",
                                OutputSafety.stripControlSequences(answer), "offered", String.join(", ", keys)));
        }
    }

    private String actKey(String act) {
        return MessageCatalogue.format(prompt.locale(), "operator.actions.key." + keyName(act), Map.of());
    }

    /**
     * @return the reason to send with the act, an empty string when the act needs none, or
     *         {@code null} when the operator declined
     */
    private @Nullable String confirm(HoldRecord hold, String act) {
        String reason = "";
        if (ACT_ACCEPT.equals(act)) {
            var answer = prompt.askRaw(MessageCatalogue.format(prompt.locale(),
                                                    "operator.actions.hold.accept_prompt",
                                                    Map.of("file", OutputSafety.stripControlSequences(
                                                                        hold.filePath() != null ? hold.filePath() : ""))),
                                STATE_ID, MessageCatalogue.format(prompt.locale(),
                                                    "operator.actions.hold.confirm_accept", Map.of()), planId);
            if (!Answers.isYes(answer)) {
                return null;
            }
        } else if (irreversible(act)) {
            if (HoldActs.CANCEL_RUN.equals(act)) {
                // What follows the act is named before it is confirmed (19-actions.adoc#holds).
                indented("operator.actions.hold.confirm_cancel_run", Map.of());
            }
            var question = MessageCatalogue.format(prompt.locale(), "operator.actions.hold.confirm",
                                Map.of("action", actLabel(act)));
            var answer = prompt.askRaw(question, STATE_ID, act, planId);
            if (!Answers.isYes(answer)) {
                return null;
            }
        }
        if (ends(act)) {
            // An act that ends the work takes its reason as every end does: a blank one is refused
            // and nothing is sent.
            reason = ActionSupport.askEndReason(prompt, STATE_ID, actLabel(act), planId);
        }
        return reason;
    }

    private static boolean ends(String act) {
        return HoldActs.END_PLAN.equals(act) || HoldActs.ABORT.equals(act) || HoldActs.CANCEL_EPIC.equals(act);
    }

    private void showPullRequest(HoldRecord hold) {
        var url = hold.pullRequestUrl();
        if (url == null || url.isBlank()) {
            prompt.line("operator.actions.hold.act.show_pr", Map.of());
            return;
        }
        var clean = OutputSafety.stripControlSequences(url);
        prompt.line("operator.actions.pr_open", Map.of("number", number(clean), "url", clean));
    }

    private String actLabel(String act) {
        return HoldActs.label(prompt.locale(), act);
    }

    private static String keyName(String act) {
        return HoldActs.keyName(act);
    }

    /**
     * @return whether the act is confirmed by the plain yes or no; {@code accept} has a confirmation of
     *         its own and is asked before this is
     */
    private static boolean irreversible(String act) {
        return ends(act) || HoldActs.GIVE_UP_REMOVAL.equals(act) || HoldActs.CANCEL_RUN.equals(act);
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
        var slash = url.lastIndexOf('/');
        return slash >= 0 && slash + 1 < url.length() ? url.substring(slash + 1) : "";
    }

    private String timeOrEmpty(@Nullable Instant instant) {
        return instant == null ? "" : DateTimeFormatter.ofPattern("HH:mm")
                            .format(instant.atZone(clock.getZone()));
    }
}
