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
import java.time.Clock;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.chat.ChatContext;
import de.planmarshall.api.chat.ChatEndedEvent;
import de.planmarshall.api.chat.ChatMessageKeys;
import de.planmarshall.api.chat.ChatProposal;
import de.planmarshall.api.chat.ChatResource;
import de.planmarshall.api.chat.ChatScopeKind;
import de.planmarshall.api.chat.ChatSubject;
import de.planmarshall.api.chat.ChatTurn;
import de.planmarshall.api.chat.MessageText;
import de.planmarshall.api.chat.NarrativeLine;
import de.planmarshall.api.chat.ProposalKind;
import de.planmarshall.api.chat.ProposalState;
import de.planmarshall.api.chat.TurnKind;
import de.planmarshall.api.chat.TurnRef;
import de.planmarshall.api.chat.TurnStatus;
import de.planmarshall.api.control.HoldRecord;
import de.planmarshall.api.display.Display;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.resource.ApiErrorCode;
import de.planmarshall.api.resource.ErrorTexts;
import de.planmarshall.operator.actions.WorkActionsClient;
import de.planmarshall.operator.dialogue.ChoicePrompt;
import de.planmarshall.operator.dialogue.PromptKeys;
import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.Style;
import de.planmarshall.operator.tui.TerminalCapability;

/**
 * The chat with a plan's, an epic's, or a start entry's planning role ({@code chat.open},
 * {@code chat.turn}, {@code chat.read-back}, {@code chat.apply}, {@code chat.end}).
 *
 * <p>One dialogue wherever it is opened; here it is the one of a plan's or an epic's actions, of a
 * start entry, and of ended work. A message is never interpreted or read back: the role answers it,
 * and only a change
 * the role proposes is read back, old against new, and applied only when the operator accepts it.
 * The chat about ended work never changes the archive; its one proposal is a follow-up plan's
 * description, and answering it accepts it on the runtime, which opens the start and names no way
 * to the entry — the terminal says so and starts nothing a second time.
 */
final class WorkChatDialogue {

    private static final String STATE_ID = "control.chat";
    private static final String CHAT_SCOPE_KEY = "control.chat.scope";
    private static final String OTHER_PARAM = "other";
    private static final String KEY_SUBJECT = "subject";
    private static final String KEY_SCOPE = "scope";
    private static final String KEY_PLAN = "plan";
    private static final String KEY_VERSION = "version";
    private static final String KEY_PROJECT = "project";
    private static final String KEY_ENTRY = "entry";
    private static final String KEY_CHAT_LEFT = "operator.actions.chat.left";
    private static final String KEY_CHAT_NEW_COMMAND = "operator.actions.chat.new_command";
    private static final String FINDING_CHANGED_SINCE = "chat.finding.changed_since";
    private static final String FINDING_ALREADY_QUEUED = "chat.finding.already_queued";
    private static final String ROLE_OPERATOR = ChatTurn.AUTHOR_OPERATOR;
    private static final String ON_START = "on_start";
    private static final String DOT = Glyphs.SEP;

    private enum ProposalDecision {
        ACCEPT,
        REJECT,
        NEW
    }

    private enum ReservedLine {
        LEAVE,
        NEW,
        OLDER,
        CHANGES,
        OPEN,
        OPEN_ID
    }

    private static final class ChatLoopState {

        private final boolean endedChat;
        private final Set<String> printedTurnIds = new HashSet<>();
        private final Set<String> partialTurnIds = new HashSet<>();
        private final Set<String> readBackTurnIds = new HashSet<>();
        private final Set<String> acceptedProposalTurnIds = new HashSet<>();
        private final Set<String> reportedAppliedTurnIds = new HashSet<>();
        private final Set<String> reportedLapsedTurnIds = new HashSet<>();
        private final Set<String> overtakenTurnIds = new HashSet<>();
        private final Set<String> statusTurnIds = new HashSet<>();
        private boolean saidNoProposal;
        private final Deque<String> heldLines = new ArrayDeque<>();
        /** Whether the last held line was not entered yet, so that what is typed next belongs to it. */
        private boolean halfTyped;
        private @Nullable String before;
        private List<String> starters = List.of();
        private boolean startersActive;
        private final Map<String, NoticeProgress> noticeProgress = new LinkedHashMap<>();
        private final Map<String, List<String>> foldedNoticeLines = new LinkedHashMap<>();
        private final Map<String, OpenTarget> statusTargets = new LinkedHashMap<>();
        private @Nullable OpenTarget lastStatusTarget;

        /**
         * How much of one notice turn the dialogue has printed: the runtime re-emits a turn with
         * every line so far, so the counts are what makes a re-emission print only its news.
         */
        private static final class NoticeProgress {

            private int rendered;
            private int narrative;
            private boolean folded;
        }

        private ChatLoopState(boolean endedChat) {
            this.endedChat = endedChat;
        }

        /**
         * Holds what was typed while the role wrote. Where nothing was, a part begun earlier can still be
         * the last line held.
         */
        private void hold(List<String> lines, boolean lastIsHalfTyped) {
            heldLines.addAll(lines);
            halfTyped = lines.isEmpty() ? halfTyped && !heldLines.isEmpty() : lastIsHalfTyped;
        }

        private void reset(ChatResource chat) {
            printedTurnIds.clear();
            partialTurnIds.clear();
            readBackTurnIds.clear();
            acceptedProposalTurnIds.clear();
            reportedAppliedTurnIds.clear();
            reportedLapsedTurnIds.clear();
            overtakenTurnIds.clear();
            statusTurnIds.clear();
            noticeProgress.clear();
            foldedNoticeLines.clear();
            statusTargets.clear();
            lastStatusTarget = null;
            startersActive = false;
            starters = List.of();
            before = chat.before();
            seedPrintedTurns(chat, printedTurnIds);
            seedAcceptedProposal(chat, acceptedProposalTurnIds);
            saidNoProposal = false;
        }

        private static void seedPrintedTurns(ChatResource chat, Set<String> printedTurnIds) {
            for (var turn : chat.turns()) {
                if (turn.status() != TurnStatus.STREAMING) {
                    printedTurnIds.add(turn.turnId());
                }
            }
        }
    }

    private final StartPrompt prompt;
    private final WorkActionsClient client;
    private final OperatorContext context;
    private final String kind;
    private final String subjectId;
    private final String displaySubject;
    /** The subject in the case the carrier messages need (German dative), or the display subject. */
    private final String carrierSubject;
    private final boolean ended;
    private final Clock clock;
    private @Nullable OpenTarget openRequest;
    private @Nullable String proposedAnswer;
    private boolean decisionClosed;
    /** Whether a message of the operator was sent in this chat. */
    private boolean sent;
    private @Nullable String subjectRole;
    private @Nullable String lastKnowsItems;
    private @Nullable ChatLoopState activeLoop;
    private @Nullable String openChatId;
    private final Map<String, ChatStreamFollower.NoticeTurn> earlyNotices = new LinkedHashMap<>();
    private volatile boolean endedWhileIdle;
    private @Nullable ChatEndedEvent endedWhileIdleEvent;
    private boolean endedCausePrinted;
    private boolean statusAbove;
    private final ChatStreamFollower.Listener streamListener = new ChatStreamFollower.Listener() {

        @Override
        public void notice(ChatStreamFollower.NoticeTurn notice) {
            synchronized (WorkChatDialogue.this) {
                var loop = activeLoop;
                if (loop == null) {
                    earlyNotices.put(notice.turnId(), notice);
                    return;
                }
                if (!notice.chatId().equals(openChatId)) {
                    return;
                }
                showNoticeNow(notice.turnId(), notice.lines(), loop);
            }
        }

        @Override
        public boolean ended(ChatEndedEvent ended) {
            synchronized (WorkChatDialogue.this) {
                if (activeLoop == null || !ended.chatId().equals(openChatId)) {
                    return false;
                }
                endedWhileIdle = true;
                endedWhileIdleEvent = ended;
                showEndedCauseOnce(ended, true);
                return true;
            }
        }
    };

    private WorkChatDialogue(OperatorContext context, StartPrompt prompt, String kind, String subjectId,
                        @Nullable String displaySubject, @Nullable String carrierSubject, boolean ended) {
        this.context = context;
        this.kind = kind;
        this.subjectId = subjectId;
        this.displaySubject = displaySubject != null && !displaySubject.isBlank() ? displaySubject : subjectId;
        this.carrierSubject = carrierSubject != null && !carrierSubject.isBlank()
                            ? carrierSubject : this.displaySubject;
        this.ended = ended;
        this.clock = context.clock();
        this.prompt = prompt;
        this.client = new WorkActionsClient(context);
    }

    /**
     * The target an {@code o} asked to open.
     *
     * @param kind  the target's kind: {@code decision}, {@code hold}, {@code plan} or {@code epic}
     * @param id    the target's id, or the plan an epic act belongs to
     * @param subId the hold's id, or {@code null}
     */
    record OpenTarget(String kind, String id, @Nullable String subId) {
    }

    /**
     * The outcome of one chat: its exit code, the target an {@code o} asked to open, the answer the
     * operator accepted from a decision chat's proposal, and whether the decision was closed while the
     * chat ran.
     *
     * @param exitCode          the dialogue's exit code
     * @param openTarget        the target {@code o} opens, or {@code null}
     * @param proposedAnswer    the answer the operator accepted in the chat, or {@code null}
     * @param decisionClosed whether the decision was answered elsewhere or withdrawn and the chat ended with it
     * @param sent           whether a message of the operator was sent in this chat
     */
    record Outcome(int exitCode, @Nullable OpenTarget openTarget, @Nullable String proposedAnswer,
    boolean decisionClosed, boolean sent) {
    }

    /**
     * Runs one chat.
     *
     * @param context   the operator context
     * @param out       the verb's output
     * @param kind      the subject kind: {@code plan} or {@code epic}
     * @param subjectId the subject
     * @param ended     {@code true} for the read-only chat about ended work
     * @param noInput   whether the verb may ask nothing
     * @return the dialogue's exit code ({@code 0}, {@link StartDialogue#EXIT_MISSING_INPUT})
     * @throws IOException on transport failure
     */
    static int run(OperatorContext context, PrintWriter out, String kind, String subjectId,
                        boolean ended, boolean noInput) throws IOException {
        return run(context, new StartPrompt(context, out, context.clientEnvironment().locale(), noInput), kind,
                            subjectId, null, null, ended);
    }

    /**
     * Runs one chat sharing an existing dialogue prompt.
     *
     * @param context        the operator context
     * @param prompt         the caller's prompt
     * @param kind           the subject kind: {@code plan}, {@code epic}, or {@code entry}
     * @param subjectId      the subject id
     * @param displaySubject the human label shown for the subject, or {@code null} to use
     *                       {@code subjectId}
     * @param ended          {@code true} for the read-only chat about ended work
     * @return the dialogue's exit code ({@code 0}, {@link StartDialogue#EXIT_MISSING_INPUT})
     * @throws IOException on transport failure
     */
    static int run(OperatorContext context, StartPrompt prompt, String kind, String subjectId,
                        @Nullable String displaySubject, boolean ended) throws IOException {
        return run(context, prompt, kind, subjectId, displaySubject, null, ended);
    }

    /**
     * Runs one chat sharing an existing dialogue prompt, with the subject's carrier case.
     *
     * @param context        the operator context
     * @param prompt         the caller's prompt
     * @param kind           the subject kind
     * @param subjectId      the subject id
     * @param displaySubject the human label shown for the subject, or {@code null}
     * @param carrierSubject the label in the case the carrier messages need (German dative), or
     *                       {@code null} for {@code displaySubject}
     * @param ended          {@code true} for the read-only chat about ended work
     * @return the dialogue's exit code
     * @throws IOException on transport failure
     */
    static int run(OperatorContext context, StartPrompt prompt, String kind, String subjectId,
                        @Nullable String displaySubject, @Nullable String carrierSubject, boolean ended)
                        throws IOException {
        var outcome = runDetailed(context, prompt, kind, subjectId, displaySubject, carrierSubject, ended);
        var target = outcome.openTarget();
        if (target != null) {
            ActionSupport.open(context, prompt.out(), prompt.reader().getTerminal(), target);
        }
        return outcome.exitCode();
    }

    /**
     * Runs one chat and reports its outcome, including the answer a decision's chat proposed and the
     * operator accepted as own words.
     *
     * @param context        the operator context
     * @param prompt         the caller's prompt
     * @param kind           the subject kind
     * @param subjectId      the subject id
     * @param displaySubject the human label shown for the subject, or {@code null}
     * @return the outcome
     * @throws IOException on transport failure
     */
    static Outcome runOutcome(OperatorContext context, StartPrompt prompt, String kind, String subjectId,
                        @Nullable String displaySubject) throws IOException {
        return runDetailed(context, prompt, kind, subjectId, displaySubject, null, false);
    }

    /**
     * Runs one chat and reports its outcome, with the subject's carrier case.
     *
     * @param context        the operator context
     * @param prompt         the caller's prompt
     * @param kind           the subject kind
     * @param subjectId      the subject id
     * @param displaySubject the human label shown for the subject, or {@code null}
     * @param carrierSubject the label in the case the carrier messages need, or {@code null}
     * @return the outcome
     * @throws IOException on transport failure
     */
    static Outcome runOutcome(OperatorContext context, StartPrompt prompt, String kind, String subjectId,
                        @Nullable String displaySubject, @Nullable String carrierSubject) throws IOException {
        return runDetailed(context, prompt, kind, subjectId, displaySubject, carrierSubject, false);
    }

    /**
     * Runs one chat and reports the target an {@code o} asked to open, so the caller can open it.
     *
     * @param context   the operator context
     * @param out       the verb's output
     * @param kind      the subject kind: {@code plan} or {@code epic}
     * @param subjectId the subject
     * @param ended     {@code true} for the read-only chat about ended work
     * @param noInput   whether the verb may ask nothing
     * @return the exit code and the target to open, if any
     * @throws IOException on transport failure
     */
    static Outcome runDetailed(OperatorContext context, PrintWriter out, String kind, String subjectId,
                        boolean ended, boolean noInput) throws IOException {
        return runDetailed(context, new StartPrompt(context, out, context.clientEnvironment().locale(), noInput),
                            kind, subjectId, null, null, ended);
    }

    private static Outcome runDetailed(OperatorContext context, StartPrompt prompt, String kind, String subjectId,
                        @Nullable String displaySubject, @Nullable String carrierSubject, boolean ended)
                        throws IOException {
        var dialogue = new WorkChatDialogue(context, prompt, kind, subjectId, displaySubject, carrierSubject, ended);
        try {
            return new Outcome(dialogue.execute(), dialogue.openRequest, dialogue.proposedAnswer,
                                dialogue.decisionClosed, dialogue.sent);
        } catch (StartPrompt.MissingInputException _) {
            prompt.out().println(MessageCatalogue.format(prompt.locale(), "operator.actions.chat.no_input",
                                Map.of()));
            prompt.out().flush();
            return new Outcome(StartDialogue.EXIT_MISSING_INPUT, null, null, false, false);
        } catch (StartPrompt.InterruptException interrupt) {
            // Whoever opened the chat reads on, so the key of that Ctrl+C must not reach it as a second one.
            InterruptKey.takeAfterInterrupt(prompt.reader().getTerminal());
            dialogue.sayLeft();
            return new Outcome(interrupt.exitCode(), dialogue.openRequest, dialogue.proposedAnswer,
                                dialogue.decisionClosed, dialogue.sent);
        } catch (StartPrompt.StartLeftException _) {
            // A chat owes nothing: leaving it is how it is done.
            dialogue.sayLeft();
            return new Outcome(0, dialogue.openRequest, dialogue.proposedAnswer, dialogue.decisionClosed,
                                dialogue.sent);
        }
    }

    private void sayLeft() {
        prompt.line(KEY_CHAT_LEFT, Map.of(KEY_SUBJECT, OutputSafety.stripControlSequences(carrierSubject)));
    }

    /**
     * Prints a chat's head, its transcript, and its open proposal without asking anything: the
     * accessible form of the chat for a terminal that cannot run the dialogue.
     *
     * @param context the operator context
     * @param out     the verb's output
     * @param chat    the chat read-back
     */
    static void render(OperatorContext context, PrintWriter out, ChatResource chat) {
        var dialogue = new WorkChatDialogue(context,
                            new StartPrompt(context, out, context.clientEnvironment().locale(), true),
                            chat.subject().kind().wireValue(), chat.subject().id(), null, null, false);
        boolean endedChat = chat.scope() == ChatScopeKind.ARCHIVE;
        dialogue.showTranscript(chat, new ChatLoopState(endedChat), false);
        var proposal = chat.proposal();
        if (proposal != null && chat.hasProposal()) {
            out.println(dialogue.proposalHeading(proposal, endedChat));
            out.println("  + " + OutputSafety.stripControlSequences(proposal.summary()));
            if (proposal.before() != null) {
                out.println("  - " + OutputSafety.stripControlSequences(proposal.before()));
            }
            if (proposal.after() != null) {
                out.println("  + " + OutputSafety.stripControlSequences(proposal.after()));
            }
            var applies = dialogue.appliesText(proposal);
            if (applies != null) {
                out.println("  " + OutputSafety.stripControlSequences(applies));
            }
        }
        out.flush();
    }

    private record TurnSubmission(@Nullable ChatResource updatedChat, @Nullable ChatEndedEvent ended,
    List<TurnRef> completedRefs, @Nullable String replyTurnId) {
    }

    private int execute() throws IOException {
        if (!prompt.asks()) {
            throw new StartPrompt.MissingInputException(STATE_ID, "turn", subjectId);
        }
        try (var follower = ChatStreamFollower.open(client, kind, subjectId, prompt.locale(),
                                 this::reprintKnows, streamListener, cursorControl())) {
            var chat = client.openChat(kind, subjectId);
            // Decided once: the transcript leaves out the text of a reply only where the reply is followed.
            var writing = isWriting(chat, follower);
            var settled = follower.settleQueuedPieces(chat.id(), writing ? chat.turns().getLast() : null);
            var loop = new ChatLoopState(ended || chat.scope() == ChatScopeKind.ARCHIVE);
            synchronized (this) {
                openChatId = chat.id();
                activeLoop = loop;
                showEarlyNotices(loop);
            }
            showTranscript(chat, loop, writing);
            seedAcceptedProposal(chat, loop.acceptedProposalTurnIds);
            try {
                converse(writing ? followOpenReply(chat, follower, settled, loop) : chat, follower, loop);
            } finally {
                // However the chat ends or is left, no message follows that could carry what is still held.
                tellHeldLinesNotSent(loop);
            }
            return 0;
        }
    }

    /**
     * Follows a reply the role is still writing when the chat opens: its text so far stands above, and it
     * can be stopped or left as one that was asked for here.
     */
    private @Nullable ChatResource followOpenReply(ChatResource chat, ChatStreamFollower follower,
                        ChatStreamFollower.OpenReply settled, ChatLoopState loop) {
        var writing = chat.turns().getLast();
        var outcome = follower.followOpenReply(prompt.reader(), chat.id(), writing, settled, loop.printedTurnIds);
        holdOrLeave(outcome, loop);
        return applySubmission(new TurnSubmission(client.readChatQuietly(kind, subjectId, chat), outcome.endedEvent(),
                            outcome.completedRefs(), writing.turnId()), chat, loop);
    }

    private static boolean isWriting(ChatResource chat, ChatStreamFollower follower) {
        return !chat.turns().isEmpty() && chat.turns().getLast().status() == TurnStatus.STREAMING && follower.isActive();
    }

    /** Keeps what was typed while the role wrote, and leaves where the operator left meanwhile. */
    private static void holdOrLeave(ChatStreamFollower.Outcome outcome, ChatLoopState loop) {
        // Held before anything else can end the step: a chat that is left still tells what it did not send.
        loop.hold(outcome.heldLines(), outcome.halfTyped());
        if (outcome.interrupted()) {
            throw new StartPrompt.InterruptException();
        }
        if (outcome.leftDialogue()) {
            throw new StartPrompt.StartLeftException();
        }
    }

    /** Goes on with the chat step by step until it ends. */
    private void converse(@Nullable ChatResource opened, ChatStreamFollower follower, ChatLoopState loop) throws IOException {
        var chat = opened;
        while (chat != null) {
            reportProposalStateUpdates(chat, loop);
            chat = runSingleStep(chat, follower, loop);
        }
    }

    /** Prints the notices the stream carried before the chat was open, each of this chat's. */
    private void showEarlyNotices(ChatLoopState loop) {
        for (var notice : earlyNotices.values()) {
            if (!openChatId.equals(notice.chatId())) {
                continue;
            }
            if (cursorControl()) {
                showNoticeNow(notice.turnId(), notice.lines(), loop);
            } else {
                showNotice(notice.turnId(), notice.lines(), loop);
            }
        }
        earlyNotices.clear();
    }

    private @Nullable ChatResource runSingleStep(ChatResource chat, ChatStreamFollower follower,
                        ChatLoopState loop) throws IOException {
        if (flushNotices(follower, chat, loop) || endedWhileIdle) {
            return null;
        }
        var proposal = chat.proposal();
        if (proposal != null && proposal.isOpen(false)) {
            var proposalOutcome = handleProposal(chat, proposal, loop);
            if (proposalOutcome != null && proposalOutcome.turns().isEmpty()) {
                loop.printedTurnIds.clear();
            }
            return proposalOutcome;
        }
        var message = askMessageOrNew(loop);
        if (endedWhileIdle) {
            return null;
        }
        if (message == null) {
            var reset = confirmAndStartNew(null, loop);
            return reset != null ? reset : chat;
        }
        var submission = sendTurn(message, follower, chat, loop);
        return submission == null ? chat : applySubmission(submission, chat, loop);
    }

    /**
     * Takes what the runtime answered to a message: the status lines, the turns the read-back did not
     * carry, the chat's end if it ended meanwhile, and the no-proposal notice.
     *
     * @return the chat after the submission, or {@code null} when it ended
     */
    private @Nullable ChatResource applySubmission(TurnSubmission submission, ChatResource chat,
                        ChatLoopState loop) {
        var replyTurnId = submission.replyTurnId();
        if (replyTurnId != null && !submission.completedRefs().isEmpty() && loop.statusTurnIds.add(replyTurnId)) {
            // The completion carries the references; the read-back may not. Render them once, here.
            showStatusLines(submission.completedRefs(), loop);
        }
        var updated = submission.updatedChat();
        if (updated != null) {
            showUnprintedTurns(updated, loop);
        } else {
            updated = chat;
        }
        var endedEvent = submission.ended();
        if (endedEvent != null) {
            showEndedCauseOnce(endedEvent, false);
            return null;
        }
        loop.saidNoProposal = reportNoProposalOnce(updated, loop.saidNoProposal);
        return updated;
    }

    /**
     * @return the end the listener accepted for the open chat, if any, read under the monitor
     */
    private @Nullable ChatEndedEvent idleEnd() {
        synchronized (this) {
            return endedWhileIdle ? endedWhileIdleEvent : null;
        }
    }

    private @Nullable TurnSubmission sendTurn(String message, ChatStreamFollower follower, ChatResource currentChat,
                        ChatLoopState loop) throws IOException {
        var clientTurnId = UUID.randomUUID().toString();
        while (true) {
            var endedBeforePosting = idleEnd();
            if (endedBeforePosting != null) {
                // The end arrived after the message was read, or while a retry was asked: post nothing.
                return new TurnSubmission(currentChat, endedBeforePosting, List.of(), null);
            }
            prompt.raw(Style.Role.MUTED, "    " + MessageCatalogue.format(prompt.locale(), "operator.actions.chat.sending",
                                Map.of("role", OutputSafety.stripControlSequences(currentChat.role().name()))));
            try {
                if (follower.isActive()) {
                    return followActiveTurn(message, follower, currentChat, loop, clientTurnId);
                }
                var updated = client.chatTurn(kind, subjectId, message, clientTurnId, currentChat);
                sent = true;
                return new TurnSubmission(updated, null, List.of(), null);
            } catch (IOException failure) {
                prompt.raw(OperatorRefusedException.screenText(failure, prompt.locale()));
                var retryTitle = MessageCatalogue.format(prompt.locale(), "common.action.retry", Map.of()) + "?";
                if (!new ChoicePrompt(prompt, STATE_ID).leavingQuietly().title(retryTitle).askConsent()) {
                    return null;
                }
            }
        }
    }

    private TurnSubmission followActiveTurn(String message, ChatStreamFollower follower, ChatResource currentChat,
                        ChatLoopState loop, String clientTurnId) throws IOException {
        follower.drainQueuedEvents();
        var endedMeanwhile = follower.takePendingEnded(currentChat.id());
        if (endedMeanwhile == null) {
            // The listener may have taken the end while the queue was drained: re-check the flag.
            endedMeanwhile = idleEnd();
        }
        if (endedMeanwhile != null && currentChat.id().equals(endedMeanwhile.chatId())) {
            // The chat ended while the message was typed: show the cause, post nothing.
            return new TurnSubmission(currentChat, endedMeanwhile, List.of(), null);
        }
        var accepted = client.postTurn(kind, subjectId, message, clientTurnId);
        sent = true;
        loop.printedTurnIds.add(accepted.turnId());
        var outcome = follower.followReply(prompt.reader(), currentChat.id(), accepted.turnId(),
                            currentChat.role().name(), loop.printedTurnIds);
        holdOrLeave(outcome, loop);
        var refreshed = outcome.completedViaStream() || outcome.endedEvent() != null
                            ? client.readChatQuietly(kind, subjectId, currentChat)
                            : client.awaitReply(kind, subjectId, accepted.turnId(), currentChat);
        return new TurnSubmission(refreshed, outcome.endedEvent(), outcome.completedRefs(), accepted.turnId());
    }

    private void showTranscript(ChatResource chat, ChatLoopState loop, boolean lastIsFollowed) {
        showHead(chat, loop.endedChat);
        loop.before = chat.before();
        if (chat.turns().isEmpty()) {
            showStarters(chat, loop);
        }
        for (var turn : chat.turns()) {
            if (turn.status() == TurnStatus.STREAMING) {
                loop.partialTurnIds.add(turn.turnId());
                if (!lastIsFollowed || turn != chat.turns().getLast()) {
                    showTurn(turn, loop);
                }
            } else if (turn.kind() == TurnKind.NOTICE) {
                // A notice is cumulative: the per-turn renderer shows its news and its references,
                // even when the live listener already printed an earlier emission of the turn.
                showTurn(turn, loop);
            } else if (loop.printedTurnIds.add(turn.turnId())) {
                renderStatusOnce(turn, loop);
                showTurn(turn, loop);
            }
        }
    }

    /**
     * Reads one message (one or more non-empty lines, sent on an empty line), or returns
     * {@code null} when the operator typed {@code new}/{@code neu} on the first line. An empty
     * first line, the localized leave key, or {@code Ctrl+D} throws
     * {@link StartPrompt.StartLeftException} so the dialogue leaves without closing the chat.
     *
     * <p>The first line is read as typed: the reserved first lines ({@code q}, {@code new},
     * {@code older}, {@code changes}, {@code o}) are recognized only as the whole line, and a
     * reserved word typed with one leading space is the message it names without that space.
     */
    private @Nullable String askMessageOrNew(ChatLoopState loop) throws IOException {
        var leaveHint = MessageCatalogue.format(prompt.locale(), "operator.actions.chat_leave", Map.of());
        var youPrompt = MessageCatalogue.format(prompt.locale(), "operator.actions.chat.you", Map.of())
                            + StartPrompt.SUFFIX;
        var first = prompt.askInlineRaw(youPrompt, STATE_ID, leaveHint, subjectId, loop.heldLines.pollFirst());
        var starter = starterPrefill(first, loop);
        if (starter != null) {
            // The line editor shows the starter; Enter takes it as it stands, any other text edits it.
            first = prompt.askInlineRaw(youPrompt, STATE_ID, leaveHint, subjectId, starter);
        }
        if (first.isBlank()) {
            throw new StartPrompt.StartLeftException();
        }
        var reserved = reservedLine(first);
        if (reserved == ReservedLine.OPEN_ID && !namesStatusTarget(first, loop)) {
            // `o <word>` that names no status line is the message it is, never a swallowed act.
            reserved = null;
        }
        if (reserved != null && handleReserved(reserved, first, loop)) {
            return askMessageOrNew(loop);
        }
        if (reserved != null) {
            return null;
        }
        var lines = new ArrayList<String>();
        loop.startersActive = false;
        lines.add(escapedMessage(first));
        while (true) {
            var hint = lines.size() == 1
                                ? MessageCatalogue.format(prompt.locale(), "operator.actions.chat.empty_sends", Map.of()) : "";
            var next = prompt.askInline("  " + hint + StartPrompt.SUFFIX, STATE_ID, leaveHint, subjectId);
            if (next.isBlank()) {
                return String.join("\n", lines);
            }
            lines.add(next);
        }
    }

    /**
     * Handles one reserved first line.
     *
     * @return {@code true} when the chat goes on and the next line is read, {@code false} where the
     *         line opens no new one
     */
    private boolean handleReserved(ReservedLine reserved, String line, ChatLoopState loop) throws IOException {
        switch (reserved) {
            case LEAVE -> throw new StartPrompt.StartLeftException();
            case NEW -> {
                return false;
            }
            case OLDER -> {
                showOlderPage(loop);
                return true;
            }
            case CHANGES -> {
                showChanges(loop);
                return true;
            }
            case OPEN, OPEN_ID -> {
                var opened = openTarget(reserved == ReservedLine.OPEN ? null
                                    : line.substring(openKey().length()).trim(), loop);
                if (opened) {
                    throw new StartPrompt.StartLeftException();
                }
                return true;
            }
        }
        return true;
    }

    private @Nullable ReservedLine reservedLine(String line) {
        if (line.equals(leaveKey()) || ChoicePrompt.isLeave(prompt.locale(), line)) {
            return ReservedLine.LEAVE;
        }
        if (line.equals(newCommand())) {
            return ReservedLine.NEW;
        }
        if (line.equals(command("operator.actions.chat.older_command", "older"))) {
            return ReservedLine.OLDER;
        }
        if (line.equals(command("operator.actions.chat.changes_command", "changes"))) {
            return ReservedLine.CHANGES;
        }
        if (line.equals(openKey())) {
            return ReservedLine.OPEN;
        }
        if (line.startsWith(openKey() + " ")) {
            var id = line.substring(openKey().length() + 1);
            if (!id.isBlank() && id.indexOf(' ') < 0 && !id.contains("\t")) {
                return ReservedLine.OPEN_ID;
            }
        }
        return null;
    }

    /**
     * @param line the line the operator typed
     * @param loop the active chat loop state
     * @return whether an {@code o <id>} line names a target an {@code o} can open
     */
    private boolean namesStatusTarget(String line, ChatLoopState loop) {
        var id = line.substring(openKey().length() + 1).trim();
        return statusTarget(id, loop) != null;
    }

    /** @return the target a status line named, by its id as it is kept or, of a decision, by its id alone */
    private @Nullable OpenTarget statusTarget(String id, ChatLoopState loop) {
        var target = loop.statusTargets.get(id);
        return target != null ? target : loop.statusTargets.get(decisionAddress(id));
    }

    private String escapedMessage(String first) {
        if (first.startsWith(" ") && reservedLine(first.substring(1)) != null) {
            return first.substring(1);
        }
        return first;
    }

    private @Nullable String starterPrefill(String line, ChatLoopState loop) {
        if (!loop.startersActive || loop.starters.isEmpty()) {
            return null;
        }
        var trimmed = line.trim();
        if (trimmed.isEmpty() || !trimmed.chars().allMatch(Character::isDigit)) {
            return null;
        }
        try {
            var number = Integer.parseInt(trimmed);
            return number >= 1 && number <= loop.starters.size() ? loop.starters.get(number - 1) : null;
        } catch (NumberFormatException _) {
            return null;
        }
    }

    private void showStarters(ChatResource chat, ChatLoopState loop) {
        prompt.line("control.chat.empty", scopeArgs(chat));
        loop.starters = startersFor(chat);
        loop.startersActive = true;
        var numbered = new ArrayList<String>();
        for (int index = 0; index < loop.starters.size(); index++) {
            numbered.add((index + 1) + ") " + loop.starters.get(index));
        }
        if (!numbered.isEmpty()) {
            prompt.raw("  " + String.join("   ", numbered));
        }
    }

    private List<String> startersFor(ChatResource chat) {
        var key = "control.chat.starter." + chat.scope().wireValue();
        var texts = new ArrayList<String>();
        for (int n = 1; n <= 3; n++) {
            var text = MessageCatalogue.format(prompt.locale(), key, Map.of("n", n));
            if (texts.contains(text)) {
                break;
            }
            texts.add(text);
        }
        return texts;
    }

    private Map<String, Object> scopeArgs(ChatResource chat) {
        var args = new LinkedHashMap<String, Object>();
        args.put("role", OutputSafety.stripControlSequences(chat.role().name()));
        args.put(KEY_SCOPE, chat.scope().wireValue());
        if (chat.scope() == ChatScopeKind.ITEM || chat.scope() == ChatScopeKind.DECISION) {
            args.put("item", OutputSafety.stripControlSequences(questionIdPart()));
        }
        return args;
    }

    private void showOlderPage(ChatLoopState loop) throws IOException {
        if (loop.before == null) {
            prompt.line("operator.actions.chat.no_older", Map.of());
            return;
        }
        ChatResource page;
        try {
            page = client.chatPage(kind, subjectId, loop.before);
        } catch (IOException _) {
            // An unreadable page is not the end of the chat: the operator can ask again.
            prompt.line("operator.actions.chat.older_unreadable", Map.of());
            return;
        }
        for (var turn : page.turns()) {
            showTurn(turn, loop);
            if (turn.status() != TurnStatus.STREAMING) {
                renderStatusOnce(turn, loop);
            }
        }
        loop.before = page.before();
    }

    private void showChanges(ChatLoopState loop) {
        List<String> snapshot;
        synchronized (this) {
            var all = new ArrayList<String>();
            loop.foldedNoticeLines.values().forEach(all::addAll);
            snapshot = List.copyOf(all);
        }
        if (snapshot.isEmpty()) {
            prompt.line("operator.actions.chat.no_changes", Map.of());
            return;
        }
        snapshot.forEach(prompt::raw);
    }

    /**
     * Prints what the subject's stream carried while no reply was followed: the notices between two
     * prompts, and the cause of a chat that ended meanwhile.
     *
     * @return {@code true} when the chat ended, so the dialogue leaves
     */
    private boolean flushNotices(ChatStreamFollower follower, ChatResource chat, ChatLoopState loop) {
        var pending = follower.drainNotices();
        var ends = pending.ends();
        synchronized (this) {
            for (var notice : pending.notices()) {
                if (chat.id().equals(notice.chatId())) {
                    showNotice(notice.turnId(), notice.lines(), loop);
                }
            }
        }
        for (var endedEvent : ends) {
            if (chat.id().equals(endedEvent.chatId())) {
                showEndedCauseOnce(endedEvent, false);
                return true;
            }
        }
        return false;
    }

    /**
     * Prints one notice turn: a line per thing that happened, with its time, or the fold of more
     * than three lines, which {@code changes} prints. A re-emission of a turn prints only the lines
     * it has not printed yet, and folds it once.
     */
    private synchronized void showNotice(String turnId, List<NarrativeLine> lines, ChatLoopState loop) {
        var rendered = renderNotice(lines);
        if (rendered.isEmpty()) {
            return;
        }
        var progress = progressFor(turnId, loop);
        loop.printedTurnIds.add(turnId);
        var fresh = unprintedText(rendered, progress);
        var narrative = unprintedNarrative(lines, progress);
        if (rendered.size() > 3) {
            foldNotice(turnId, rendered, progress, loop, false);
        } else {
            for (var line : fresh) {
                prompt.raw("  " + line);
            }
        }
        statusAbove = false;
        showNoticeStatusLines(narrative, loop);
    }

    private synchronized void showNoticeNow(String turnId, List<NarrativeLine> lines, ChatLoopState loop) {
        var rendered = renderNotice(lines);
        if (rendered.isEmpty()) {
            return;
        }
        var progress = progressFor(turnId, loop);
        loop.printedTurnIds.add(turnId);
        var fresh = unprintedText(rendered, progress);
        var narrative = unprintedNarrative(lines, progress);
        statusAbove = true;
        try {
            if (rendered.size() > 3) {
                foldNotice(turnId, rendered, progress, loop, true);
            } else {
                for (var line : fresh) {
                    prompt.above("  " + line);
                }
            }
            showNoticeStatusLines(narrative, loop);
        } finally {
            statusAbove = false;
        }
    }

    private static ChatLoopState.NoticeProgress progressFor(String turnId, ChatLoopState loop) {
        return loop.noticeProgress.computeIfAbsent(turnId, _ -> new ChatLoopState.NoticeProgress());
    }

    /**
     * @param rendered the whole turn as it renders now
     * @param progress what of the turn was printed already, advanced past this emission
     * @return the rendered lines this emission adds
     */
    private static List<String> unprintedText(List<String> rendered, ChatLoopState.NoticeProgress progress) {
        var fresh = List.copyOf(rendered.subList(Math.min(progress.rendered, rendered.size()), rendered.size()));
        progress.rendered = rendered.size();
        return fresh;
    }

    /**
     * @param lines    the whole turn as the stream carries it now
     * @param progress what of the turn was shown already, advanced past this emission
     * @return the narrative lines this emission adds, whose references still need their status line
     */
    private static List<NarrativeLine> unprintedNarrative(List<NarrativeLine> lines,
                        ChatLoopState.NoticeProgress progress) {
        var fresh = List.copyOf(lines.subList(Math.min(progress.narrative, lines.size()), lines.size()));
        progress.narrative = lines.size();
        return fresh;
    }

    /**
     * Folds a notice turn of more than three lines: the design's one fold line, printed once however
     * often the runtime re-emits the turn, and the lines {@code changes} prints, kept current.
     */
    private void foldNotice(String turnId, List<String> rendered, ChatLoopState.NoticeProgress progress,
                        ChatLoopState loop, boolean above) {
        loop.foldedNoticeLines.put(turnId, List.copyOf(rendered));
        if (progress.folded) {
            return;
        }
        progress.folded = true;
        var line = "  " + Glyphs.DASH + " " + foldedNotice(rendered.size());
        if (above) {
            prompt.above(line);
        } else {
            prompt.raw(line);
        }
    }

    private boolean cursorControl() {
        var capability = TerminalCapability.forEnvironment(context.isInteractiveTerminal(),
                            context.environment());
        return context.environment().get("TERM") != null && !capability.dumb();
    }

    private void showNoticeStatusLines(List<NarrativeLine> lines, ChatLoopState loop) {
        for (var line : lines) {
            for (var ref : line.refs()) {
                switch (ref.kind()) {
                    case DECISION -> showDecisionStatus(Objects.requireNonNull(ref.id()), loop);
                    case HOLD -> showHoldStatus(Objects.requireNonNull(ref.id()), loop);
                    default -> {
                        // a task, file or plan in a notice needs no status line of its own
                    }
                }
            }
        }
    }

    private List<String> renderNotice(List<NarrativeLine> lines) {
        var rendered = new ArrayList<String>();
        for (var line : lines) {
            if (!ChatMessageKeys.maps(line.key())) {
                continue;
            }
            var message = ChatMessageKeys.render(new MessageText(line.key(), line.args()));
            rendered.add(Glyphs.DASH + " " + OutputSafety.stripControlSequences(
                                MessageCatalogue.format(prompt.locale(), message.key(), message.args()))
                                + DOT + Display.eventTime(line.at(), clock));
        }
        return rendered;
    }

    private String foldedNotice(int count) {
        return MessageCatalogue.format(prompt.locale(), "operator.actions.chat.lines_folded",
                            Map.of("count", count, KEY_SUBJECT,
                                                OutputSafety.stripControlSequences(carrierSubject)));
    }

    /**
     * Prints why the chat ended, in the words of its cause, before the dialogue returns to the
     * prompt. A chat that ends while the operator sits at an idle prompt says it above that prompt.
     */
    private void showEndedCause(ChatEndedEvent ended, boolean above) {
        var cleanSubject = OutputSafety.stripControlSequences(carrierSubject);
        switch (ended.endedBy()) {
            case OPERATOR -> printEnded(ended.device() != null || ended.channel() != null
                                                    ? "control.chat.ended_elsewhere" : "control.chat.ended",
                                Map.of(KEY_SUBJECT, cleanSubject,
                                                    "channel", OutputSafety.stripControlSequences(
                                                                        Objects.requireNonNullElse(ended.channel(), "")),
                                                    "device", OutputSafety.stripControlSequences(
                                                                        Objects.requireNonNullElse(ended.device(), ""))),
                                above);
            case PROPOSAL_CARRIED -> printEnded("control.chat.carried", Map.of(KEY_SUBJECT, cleanSubject), above);
            case ANSWERED_ELSEWHERE -> {
                decisionClosed = true;
                printEnded("decision.chat.answered", Map.of(
                                    "id", OutputSafety.stripControlSequences(questionOrSubjectId())), above);
            }
            case SUBJECT_ENDED -> {
                // A decision that is gone is closed; its plan, which the subject names, runs on.
                decisionClosed = isDecisionChat();
                printEnded(decisionClosed ? "operator.decision.chat_closed" : "control.chat.subject_ended",
                                    decisionClosed
                                                        ? Map.of("id", OutputSafety.stripControlSequences(questionOrSubjectId()))
                                                        : Map.of(KEY_SUBJECT, OutputSafety.stripControlSequences(displaySubject)),
                                    above);
            }
            case ENTRY_CLOSED -> printEnded("control.chat.entry_closed", Map.of("outcome", OTHER_PARAM), above);
        }
    }

    /**
     * Prints the cause once per chat, however the end reached the dialogue.
     */
    private synchronized void showEndedCauseOnce(ChatEndedEvent ended, boolean above) {
        if (endedCausePrinted) {
            return;
        }
        endedCausePrinted = true;
        showEndedCause(ended, above);
    }

    private void printEnded(String key, Map<String, Object> args, boolean above) {
        var text = MessageCatalogue.format(prompt.locale(), key, args);
        if (above) {
            prompt.above(text);
        } else {
            prompt.line(key, args);
        }
    }

    private String command(String key, String fallback) {
        var text = MessageCatalogue.format(prompt.locale(), key, Map.of());
        return text.isBlank() ? fallback : text;
    }

    private String openKey() {
        return command("operator.actions.key.open", "o");
    }

    private boolean isNewCommand(String trimmedInput) {
        return newCommand().equalsIgnoreCase(trimmedInput);
    }

    private String newCommand() {
        return MessageCatalogue.format(prompt.locale(), KEY_CHAT_NEW_COMMAND, Map.of());
    }

    private @Nullable ChatResource confirmAndStartNew(@Nullable ChatProposal openProposal, ChatLoopState loop)
                        throws IOException {
        if (openProposal != null && openProposal.isOpen()) {
            var kindText = MessageCatalogue.format(prompt.locale(), "control.chat.proposal.kind",
                                Map.of("kind", openProposal.kind().wireValue()));
            prompt.line("control.chat.new_confirm.body", Map.of(
                                "kind", kindText,
                                KEY_SUBJECT, OutputSafety.stripControlSequences(carrierSubject)));
        }
        var title = MessageCatalogue.format(prompt.locale(), "control.chat.new_confirm.title", Map.of());
        var yes = MessageCatalogue.format(prompt.locale(), "operator.key.yes", Map.of());
        var keys = PromptKeys.of(prompt.locale()).lead(title)
                            .key(yes, MessageCatalogue.format(prompt.locale(), "operator.dialogue.yes", Map.of()))
                            .onEnter(MessageCatalogue.format(prompt.locale(), "operator.key.no", Map.of()),
                                                MessageCatalogue.format(prompt.locale(), "operator.dialogue.no", Map.of()));
        var answer = prompt.askKeys(keys, STATE_ID, title, subjectId,
                            MessageCatalogue.format(prompt.locale(), "operator.actions.chat.explain_new", Map.of()));
        return yes.equals(answer) ? startNew(loop) : null;
    }

    private ChatResource startNew(ChatLoopState loop) throws IOException {
        synchronized (this) {
            // This end is the operator's own and is said once, below: the stream's word of it is no news.
            endedCausePrinted = true;
        }
        try {
            client.endChat(kind, subjectId);
        } catch (IOException failure) {
            synchronized (this) {
                endedCausePrinted = false;
            }
            throw failure;
        }
        // What was typed for the chat that is over is no message of the new one.
        tellHeldLinesNotSent(loop);
        var reopened = client.openChat(kind, subjectId);
        synchronized (this) {
            // The loop and the end state are reset before the id is published, so a notice or
            // an end of the new chat is neither read against the old id nor cleared again.
            endedWhileIdle = false;
            endedWhileIdleEvent = null;
            endedCausePrinted = false;
            loop.reset(reopened);
            openChatId = reopened.id();
        }
        prompt.line("control.chat.ended", Map.of(KEY_SUBJECT, OutputSafety.stripControlSequences(carrierSubject)));
        showStarters(reopened, loop);
        return reopened;
    }

    private static void seedAcceptedProposal(ChatResource chat, Set<String> acceptedProposalTurnIds) {
        var proposal = chat.proposal();
        if (proposal != null && proposal.state() == ProposalState.ACCEPTED) {
            acceptedProposalTurnIds.add(proposal.turnId());
        }
    }

    private void reportProposalStateUpdates(ChatResource chat, ChatLoopState loop) {
        var proposal = chat.proposal();
        if (proposal == null) {
            return;
        }
        var cleanSubject = OutputSafety.stripControlSequences(displaySubject);
        if (proposal.state() == ProposalState.LAPSED && loop.reportedLapsedTurnIds.add(proposal.turnId())) {
            printProposalReadBack(proposal, loop.endedChat, loop.readBackTurnIds);
            prompt.line(Style.Role.ATTENTION, "control.chat.lapsed", Map.of(KEY_PLAN, cleanSubject));
        } else if (!loop.endedChat && proposal.state() == ProposalState.APPLIED
                            && loop.acceptedProposalTurnIds.contains(proposal.turnId())
                            && loop.reportedAppliedTurnIds.add(proposal.turnId())) {
            showAppliedOutcome(chat, proposal.kind());
        }
    }

    private boolean reportNoProposalOnce(ChatResource chat, boolean saidNoProposal) {
        if (!chat.hasProposal() && !saidNoProposal && proposalMayCome(chat)) {
            prompt.line("operator.actions.chat.no_proposal",
                                Map.of(KEY_SUBJECT, OutputSafety.stripControlSequences(displaySubject)));
            return true;
        }
        return saidNoProposal;
    }

    /**
     * @param chat the chat
     * @return whether the role may still propose a revision: a running plan's chat in a phase outside
     *         the revision window. The window is {@code execute} and {@code finalize} before the merge
     *         ({@code 08-dynamic-re-planning.adoc} of the engine), so {@code sanity-check}, the phase
     *         between them, lies outside it
     */
    private boolean proposalMayCome(ChatResource chat) {
        if (ended || !"plan".equals(kind) || chat.scope() != ChatScopeKind.PLAN) {
            return false;
        }
        var phase = phaseOf(chat.context());
        return phase == null || (!"execute".equals(phase) && !"finalize".equals(phase));
    }

    private static @Nullable String phaseOf(ChatContext context) {
        for (var entry : context.knows()) {
            if ("chat.knows.phase".equals(entry.key())) {
                var phase = entry.args().get("phase");
                return phase != null ? String.valueOf(phase) : null;
            }
        }
        return null;
    }

    /**
     * Answers the proposal the chat holds, as the operator answered it.
     *
     * @param chat     the chat with an open or refused proposal
     * @param proposal the open or refused proposal
     * @param loop     the active chat loop state
     * @return the chat as the runtime answered it, or {@code null} to leave the chat
     * @throws IOException on transport failure
     */
    private @Nullable ChatResource handleProposal(ChatResource chat, ChatProposal proposal,
                        ChatLoopState loop) throws IOException {
        if (printProposalReadBack(proposal, loop.endedChat, loop.readBackTurnIds)) {
            holdTypedAhead(loop);
        }
        if (proposal.state() == ProposalState.OPEN && proposal.kind() == ProposalKind.ANSWER) {
            return handleAnswerProposal(chat, proposal, loop);
        }
        if (proposal.state() == ProposalState.REFUSED || loop.overtakenTurnIds.contains(proposal.turnId())) {
            if (proposal.state() == ProposalState.REFUSED) {
                printFinding(chat, proposal.finding());
            }
            return handleRejectOnlyProposal(chat, proposal, loop);
        }
        var decision = askProposal(loop, false);
        if (endedWhileIdle) {
            // The chat ended while the proposal was asked: submit nothing.
            return null;
        }
        if (decision == ProposalDecision.NEW) {
            var reset = confirmAndStartNew(proposal, loop);
            return reset != null ? reset : chat;
        }
        if (decision == ProposalDecision.ACCEPT) {
            return acceptProposal(chat, proposal, loop);
        }
        return reject(proposal, loop);
    }

    /**
     * A decision chat's proposed answer: <em>Enter</em> accepts it and the chat ends with it, so the
     * caller sends the words to {@code interpret}; {@code r) reject} drops it and the chat goes on.
     *
     * @param chat     the chat
     * @param proposal the open answer proposal
     * @param loop     the active chat loop state
     * @return the chat as the runtime left it, or {@code null} to leave when the answer was accepted
     * @throws IOException on transport failure
     */
    private @Nullable ChatResource handleAnswerProposal(ChatResource chat, ChatProposal proposal,
                        ChatLoopState loop) throws IOException {
        var decision = askProposal(loop, true);
        if (endedWhileIdle) {
            return null;
        }
        if (decision == ProposalDecision.ACCEPT) {
            client.chatProposal(kind, subjectId, proposal.turnId(), true);
            proposedAnswer = proposal.after();
            tellHeldLinesNotSent(loop);
            prompt.line("control.chat.carried",
                                Map.of(KEY_SUBJECT, OutputSafety.stripControlSequences(carrierSubject)));
            return null;
        }
        if (decision == ProposalDecision.REJECT) {
            return reject(proposal, loop);
        }
        var reset = confirmAndStartNew(proposal, loop);
        return reset != null ? reset : chat;
    }

    private ChatResource reject(ChatProposal proposal, ChatLoopState loop) throws IOException {
        var rejected = client.chatProposal(kind, subjectId, proposal.turnId(), false);
        prompt.raw(Style.Role.MUTED, "  " + Glyphs.DASH + " "
                            + MessageCatalogue.format(prompt.locale(), "control.chat.rejected", Map.of()));
        showUnprintedTurns(rejected, loop);
        return rejected;
    }

    private @Nullable ChatResource acceptProposal(ChatResource chat, ChatProposal proposal,
                        ChatLoopState loop) throws IOException {
        var cleanSubject = OutputSafety.stripControlSequences(displaySubject);
        if (loop.endedChat) {
            var applied = client.chatProposal(kind, subjectId, proposal.turnId(), true).proposal();
            var openedEntry = applied != null ? applied.entryId() : null;
            var resolvedProject = client.endedProject(kind, subjectId);
            if (resolvedProject != null && !resolvedProject.isBlank() && openedEntry != null) {
                // The runtime names the entry the follow-up opened: the id is what `plan add --entry` takes.
                prompt.line("control.chat.follow_up.opened_entry",
                                    Map.of(KEY_PROJECT, OutputSafety.stripControlSequences(resolvedProject),
                                                        KEY_ENTRY, OutputSafety.stripControlSequences(openedEntry)));
            } else if (resolvedProject != null && !resolvedProject.isBlank()) {
                prompt.line("control.chat.follow_up.opened",
                                    Map.of(KEY_PROJECT, OutputSafety.stripControlSequences(resolvedProject)));
            } else if (openedEntry != null) {
                prompt.line("operator.actions.chat.follow_up_opened_entry_no_project",
                                    Map.of(KEY_ENTRY, OutputSafety.stripControlSequences(openedEntry)));
            } else {
                prompt.line("operator.actions.chat.follow_up_opened_no_project", Map.of());
            }
            tellHeldLinesNotSent(loop);
            sayLeft();
            return null;
        }
        ChatResource answered;
        try {
            answered = client.chatProposal(kind, subjectId, proposal.turnId(), true);
        } catch (OperatorRefusedException refusal) {
            var refused = handleAcceptConflict(chat, proposal, refusal, loop, cleanSubject);
            if (refused != null) {
                return refused;
            }
            throw refusal;
        }
        showUnprintedTurns(answered, loop);
        var updated = answered.proposal();
        if (updated != null) {
            reportAcceptedOutcome(answered, updated, loop, cleanSubject);
        }
        return answered;
    }

    private @Nullable ChatResource handleAcceptConflict(ChatResource chat, ChatProposal proposal,
                        OperatorRefusedException refusal, ChatLoopState loop, String cleanSubject)
                        throws IOException {
        if (refusal.code() != ApiErrorCode.CONFLICT) {
            return null;
        }
        var serverMessage = refusal.serverMessage();
        if (FINDING_CHANGED_SINCE.equals(serverMessage)) {
            loop.overtakenTurnIds.add(proposal.turnId());
            prompt.line("control.chat.changed_since",
                                Map.of(KEY_PLAN, cleanSubject, KEY_VERSION, resolveVersion(chat)));
            return handleRejectOnlyProposal(chat, proposal, loop);
        }
        if (FINDING_ALREADY_QUEUED.equals(serverMessage)) {
            prompt.line("control.chat.already_queued", Map.of(KEY_PLAN, cleanSubject));
            return chat;
        }
        return null;
    }

    private void reportAcceptedOutcome(ChatResource answered, ChatProposal updated, ChatLoopState loop,
                        String cleanSubject) {
        switch (updated.state()) {
            case ACCEPTED -> printAcceptedNotice(updated, loop);
            case APPLIED -> reportAppliedOutcome(answered, updated, loop);
            case LAPSED -> reportLapsedOutcome(updated, loop, cleanSubject);
            case REFUSED -> {
                // Remains ProposalState.REFUSED: the next loop iteration prints the finding and
                // offers r) reject only without repeating the read-back diff.
            }
            default -> {
                // Other states need no accept confirmation line.
            }
        }
    }

    private void reportAppliedOutcome(ChatResource answered, ChatProposal updated, ChatLoopState loop) {
        if (loop.reportedAppliedTurnIds.add(updated.turnId())) {
            showAppliedOutcome(answered, updated.kind());
        }
    }

    private void showAppliedOutcome(ChatResource chat, ProposalKind proposalKind) {
        if (proposalKind == ProposalKind.DESCRIPTION) {
            prompt.line(Style.Role.DONE, "start.chat.stored", Map.of());
            return;
        }
        prompt.line(Style.Role.DONE, "operator.actions.chat.applied",
                            Map.of(KEY_SUBJECT, OutputSafety.stripControlSequences(displaySubject),
                                                KEY_VERSION, resolveVersion(chat)));
    }

    private void reportLapsedOutcome(ChatProposal updated, ChatLoopState loop, String cleanSubject) {
        if (loop.reportedLapsedTurnIds.add(updated.turnId())) {
            loop.readBackTurnIds.add(updated.turnId());
            prompt.line(Style.Role.ATTENTION, "control.chat.lapsed", Map.of(KEY_PLAN, cleanSubject));
        }
    }

    private void printAcceptedNotice(ChatProposal updated, ChatLoopState loop) {
        loop.acceptedProposalTurnIds.add(updated.turnId());
        var applies = updated.applies();
        if (applies != null && applies.key().endsWith(ON_START)) {
            var onStart = appliesText(updated);
            if (onStart != null) {
                prompt.raw(Style.Role.DONE, "  " + OutputSafety.stripControlSequences(onStart));
            }
            showQueuedRevisionStatus(updated, loop);
            return;
        }
        var boundary = applies != null && applies.key().endsWith("after_task");
        prompt.line(Style.Role.DONE, "operator.actions.chat.accepted",
                            Map.of("when", boundary ? "boundary" : OTHER_PARAM));
        if (boundary) {
            showQueuedRevisionStatus(updated, loop);
        }
    }

    /**
     * Shows the plan's queued revision as the target it is: the line its view carries, and the way to
     * that view through {@code o}.
     */
    private void showQueuedRevisionStatus(ChatProposal proposal, ChatLoopState loop) {
        var applies = proposal.applies();
        if (applies == null) {
            return;
        }
        var args = new LinkedHashMap<String, Object>();
        applies.args().forEach((name, value) -> args.put(name,
                            value instanceof String text ? OutputSafety.stripControlSequences(text) : value));
        args.putIfAbsent(KEY_PLAN, OutputSafety.stripControlSequences(subjectId));
        args.put("applies", applies.key().endsWith(ON_START) ? ON_START : "after_task");
        var line = MessageCatalogue.format(prompt.locale(), "control.chat.revision_queued", args);
        printStatusLine(Glyphs.REFRESH, line, openHint());
        var target = new OpenTarget("plan", subjectId, null);
        loop.statusTargets.put(subjectId, target);
        loop.lastStatusTarget = target;
    }

    private @Nullable ChatResource handleRejectOnlyProposal(ChatResource chat, ChatProposal proposal,
                        ChatLoopState loop) throws IOException {
        var decision = askRejectOnly(loop.endedChat);
        if (endedWhileIdle) {
            // The chat ended while the rejection was asked: submit nothing.
            return null;
        }
        if (decision == ProposalDecision.NEW) {
            var reset = confirmAndStartNew(proposal, loop);
            return reset != null ? reset : chat;
        }
        return reject(proposal, loop);
    }

    /**
     * Keeps what was typed before the read-back was printed for the next messages: the operator had
     * not seen the proposal, so it is no answer to it. What follows a half-typed line belongs to it.
     */
    private void holdTypedAhead(ChatLoopState loop) {
        var begun = loop.halfTyped ? loop.heldLines.peekLast() : null;
        var typed = TypedAhead.take(prompt.reader().getTerminal(), begun != null ? begun : "");
        if (typed.isEmpty()) {
            return;
        }
        if (begun != null) {
            loop.heldLines.removeLast();
        }
        loop.halfTyped = !typed.getLast().isBlank();
        typed.stream().filter(line -> !line.isBlank()).forEach(loop.heldLines::add);
    }

    /**
     * @return whether the proposal was printed; one read back before is not printed again
     */
    private boolean printProposalReadBack(ChatProposal proposal, boolean endedChat, Set<String> readBackTurnIds) {
        if (!readBackTurnIds.add(proposal.turnId())) {
            return false;
        }
        prompt.raw(Style.Role.PLACE, proposalHeading(proposal, endedChat));
        if (proposal.before() == null && proposal.after() == null) {
            // Only a proposal without its change in full shows the summary in its place.
            prompt.raw(Style.Role.PLACE, "  + " + OutputSafety.stripControlSequences(proposal.summary()));
        }
        if (proposal.before() != null) {
            prompt.raw(Style.Role.DANGER, "  - " + OutputSafety.stripControlSequences(proposal.before()));
        }
        if (proposal.after() != null) {
            prompt.raw(Style.Role.DONE, "  + " + OutputSafety.stripControlSequences(proposal.after()));
        }
        var applies = appliesText(proposal);
        if (applies != null) {
            prompt.raw(Style.Role.MUTED, "  " + OutputSafety.stripControlSequences(applies));
        }
        return true;
    }

    private void printFinding(ChatResource chat, @Nullable MessageText finding) {
        if (finding == null) {
            return;
        }
        var rendered = ChatMessageKeys.render(finding);
        var args = new LinkedHashMap<String, Object>(rendered.args());
        args.putIfAbsent(KEY_PLAN, OutputSafety.stripControlSequences(subjectId));
        if ("control.chat.changed_since".equals(rendered.key())) {
            args.putIfAbsent(KEY_VERSION, resolveVersion(chat));
        }
        if ("control.chat.check_failed".equals(rendered.key()) && !args.containsKey("reason")) {
            args.put("reason", ErrorTexts.title(prompt.locale(), ApiErrorCode.CONFLICT));
        }
        prompt.raw(OutputSafety.stripControlSequences(
                            MessageCatalogue.format(prompt.locale(), rendered.key(), args)));
    }

    private String proposalHeading(ChatProposal proposal, boolean endedChat) {
        if (proposal.kind() == ProposalKind.DESCRIPTION) {
            return MessageCatalogue.format(prompt.locale(), "start.chat.proposed",
                                Map.of("change", proposal.before() != null ? "rewrite" : "addition"));
        }
        if (proposal.kind() == ProposalKind.ANSWER) {
            return MessageCatalogue.format(prompt.locale(), "control.chat.proposal.kind",
                                Map.of("kind", ProposalKind.ANSWER.wireValue()));
        }
        return MessageCatalogue.format(prompt.locale(), endedChat
                            ? "operator.actions.chat.proposed_follow_up"
                            : "operator.actions.chat.proposed", Map.of());
    }

    private String resolveVersion(ChatResource chat) {
        if ("plan".equals(kind)) {
            var version = client.planVersion(subjectId);
            if (version != null) {
                return String.valueOf(version);
            }
        }
        for (var knows : chat.context().knows()) {
            if ("chat.knows.version".equals(knows.key())) {
                var value = knows.args().get(KEY_VERSION);
                if (value != null) {
                    return String.valueOf(value);
                }
            }
        }
        return "?";
    }

    /**
     * Asks for the open proposal. {@code Enter} accepts it only while nothing typed before the
     * read-back is held: such an {@code Enter} was meant for the message. The key of <em>yes</em>
     * accepts always.
     *
     * @return the operator's choice at the open proposal
     */
    private ProposalDecision askProposal(ChatLoopState loop, boolean answerProposal) {
        var held = !loop.heldLines.isEmpty();
        var question = MessageCatalogue.format(prompt.locale(), questionKey(loop, answerProposal), Map.of());
        var rejectKey = MessageCatalogue.format(prompt.locale(), "operator.actions.key.reject", Map.of());
        var yesKey = MessageCatalogue.format(prompt.locale(), "operator.key.yes", Map.of());
        var keys = PromptKeys.of(prompt.locale());
        if (held) {
            keys.lead(question).key(yesKey, MessageCatalogue.format(prompt.locale(), "operator.dialogue.yes", Map.of()))
                                .accepting(this::isNewCommand)
                                .refusing(MessageCatalogue.format(prompt.locale(), "operator.actions.chat.held_not_accepted",
                                                    Map.of("key", rejectKey, "yes", yesKey, "leave", leaveKey())));
        } else {
            // The yes of the language accepts too, as it does while a typed line is held.
            keys.asking(question).accepting(line -> line.equalsIgnoreCase(yesKey) || isNewCommand(line))
                                .refusing(answerFirst("enter", rejectKey, yesKey));
        }
        var answer = askProposalKeys(keys, rejectKey, question);
        if (rejectKey.equals(answer)) {
            return ProposalDecision.REJECT;
        }
        return isNewCommand(answer) ? ProposalDecision.NEW : ProposalDecision.ACCEPT;
    }

    private String askProposalKeys(PromptKeys keys, String rejectKey, String need) {
        return prompt.askKeys(keys.key(rejectKey, MessageCatalogue.format(prompt.locale(), "operator.actions.chat.reject",
                                                Map.of())), STATE_ID, need, subjectId,
                            MessageCatalogue.format(prompt.locale(), "operator.actions.chat.explain_proposal", Map.of()));
    }

    private String answerFirst(String accept, String rejectKey, String yesKey) {
        return MessageCatalogue.format(prompt.locale(), "operator.actions.chat.answer_first",
                            Map.of("accept", accept, "key", rejectKey, "yes", yesKey, "leave", leaveKey()));
    }

    private static String questionKey(ChatLoopState loop, boolean answerProposal) {
        if (answerProposal) {
            return "operator.decision.chat_use_words";
        }
        return loop.endedChat ? "operator.actions.chat.follow_up" : "operator.actions.chat.accept";
    }

    /** Prints the held lines where the chat ends, is left or gives way to a new one: no message carries them. */
    private void tellHeldLinesNotSent(ChatLoopState loop) {
        loop.heldLines.forEach(line -> prompt.line(Style.Role.ATTENTION, "operator.actions.chat.held_not_sent",
                            Map.of("text", OutputSafety.stripControlSequences(line))));
        loop.heldLines.clear();
        loop.halfTyped = false;
    }

    private ProposalDecision askRejectOnly(boolean endedChat) {
        var title = MessageCatalogue.format(prompt.locale(), endedChat
                            ? "operator.actions.chat.follow_up"
                            : "operator.actions.chat.accept", Map.of());
        var rejectKey = MessageCatalogue.format(prompt.locale(), "operator.actions.key.reject", Map.of());
        var answer = askProposalKeys(PromptKeys.of(prompt.locale()).accepting(this::isNewCommand)
                            .refusing(answerFirst(OTHER_PARAM, rejectKey, "")), rejectKey, title);
        return isNewCommand(answer) ? ProposalDecision.NEW : ProposalDecision.REJECT;
    }

    private String leaveKey() {
        return ChoicePrompt.leaveKey(prompt.locale());
    }

    private boolean isDecisionChat() {
        return kind.endsWith("-decision");
    }

    /**
     * @return the decision's own question id where the chat is a decision's, else the subject id: the
     *         messages that name the decision never print the composite routing id
     */
    private String questionOrSubjectId() {
        return isDecisionChat() ? questionIdPart() : subjectId;
    }

    /**
     * @return the id the chat's work belongs to: a decision chat's scope id (a plan's holds are the
     *         plan's), else the subject id
     */
    private String ownerId() {
        return isDecisionChat() ? scopeIdPart() : subjectId;
    }

    /** Whether the chat's work is an epic's: the epic's own chat, one of its registers or items, or its decision. */
    private boolean ofEpic() {
        return kind.startsWith("epic");
    }

    /**
     * @return the id whose holds the chat shows: of a chat about an epic's register or item the epic,
     *         the part of the subject {@code <epic>/<register>[/<item>]} before its first slash
     */
    private String holdOwner() {
        if (isDecisionChat() || !ofEpic()) {
            return ownerId();
        }
        var slash = subjectId.indexOf('/');
        return slash > 0 ? subjectId.substring(0, slash) : subjectId;
    }

    /**
     * @return the scope's id of a decision chat's subject {@code <scope id>/<question id>}, or the
     *         whole subject id when it names none
     */
    private String scopeIdPart() {
        var slash = subjectId.lastIndexOf('/');
        return slash > 0 ? subjectId.substring(0, slash) : subjectId;
    }

    /**
     * @return the question's id of a decision chat's subject {@code <scope id>/<question id>}
     */
    private String questionIdPart() {
        var slash = subjectId.lastIndexOf('/');
        return slash >= 0 ? subjectId.substring(slash + 1) : subjectId;
    }

    private void showHead(ChatResource chat, boolean endedChat) {
        subjectRole = chat.role().name();
        var scope = switch (chat.scope()) {
            case EPIC -> MessageCatalogue.format(prompt.locale(), "operator.actions.chat.scope.epic", Map.of());
            case ARCHIVE -> MessageCatalogue.format(prompt.locale(), "operator.actions.chat.scope.archive", Map.of());
            case ENTRY -> MessageCatalogue.format(prompt.locale(), CHAT_SCOPE_KEY,
                                Map.of(KEY_SCOPE, ChatScopeKind.ENTRY.wireValue()));
            case DECISION -> MessageCatalogue.format(prompt.locale(), CHAT_SCOPE_KEY,
                                Map.of(KEY_SCOPE, ChatScopeKind.DECISION.wireValue(), "item", questionIdPart()));
            case DRAFT, REGISTER, ITEM -> MessageCatalogue.format(prompt.locale(), CHAT_SCOPE_KEY,
                                Map.of(KEY_SCOPE, chat.scope().wireValue(), "item",
                                                    OutputSafety.stripControlSequences(questionIdPart())));
            case PLAN -> MessageCatalogue.format(prompt.locale(), "operator.actions.chat.scope.plan", Map.of());
        };
        var headSubject = switch (kind) {
            case KEY_ENTRY -> displaySubject;
            case "plan-decision", "epic-decision", "entry-decision", "workspace-decision",
                "epic-register" -> scopeIdPart();
            case "epic-draft" -> subjectId;
            case "epic-item" -> subjectId.substring(0, subjectId.indexOf('/'));
            default -> chat.subject().id();
        };
        prompt.raw(Style.Role.PLACE, MessageCatalogue.format(prompt.locale(), "operator.actions.chat.head",
                            Map.of(KEY_SUBJECT, OutputSafety.stripControlSequences(headSubject),
                                                "role", OutputSafety.stripControlSequences(chat.role().name()),
                                                KEY_SCOPE, scope)) + leaveHint(chat));
        showKnows(chat.role().name(), chat.context());
        if (endedChat) {
            prompt.raw(Style.Role.MUTED, "  " + MessageCatalogue.format(prompt.locale(),
                                "operator.actions.chat.read_only", Map.of()));
        }
    }

    /** What leaves the chat; while a proposal is open an empty line accepts it, and its prompt names the key. */
    private String leaveHint(ChatResource chat) {
        var proposal = chat.proposal();
        return proposal != null && proposal.isOpen(false) ? ""
                            : "   " + prompt.paint(Style.Role.MUTED,
                            MessageCatalogue.format(prompt.locale(), "operator.actions.chat_leave", Map.of()));
    }

    /**
     * Prints the knows line of a context under the head, and keeps it as the last one shown, so a
     * turn whose context names something else reprints it above its reply.
     *
     * @param role    the role the chat is routed to
     * @param context what the role knows
     */
    private void showKnows(String role, @Nullable ChatContext context) {
        var line = knowsLine(role, context);
        if (line == null) {
            return;
        }
        lastKnowsItems = knowsItems(context);
        prompt.raw("  " + line);
    }

    private @Nullable String knowsLine(String role, @Nullable ChatContext context) {
        var items = knowsItems(context);
        if (items == null) {
            return null;
        }
        return MessageCatalogue.format(prompt.locale(), "control.chat.knows", Map.of(
                            "role", OutputSafety.stripControlSequences(role),
                            "items", items,
                            "time", Display.eventTime(context.asOf(), clock)));
    }

    private @Nullable String knowsItems(@Nullable ChatContext context) {
        if (context == null || context.knows().isEmpty()) {
            return null;
        }
        var items = new ArrayList<String>();
        for (var entry : context.knows()) {
            if (!ChatMessageKeys.maps(entry.key())) {
                continue;
            }
            var rendered = ChatMessageKeys.render(entry);
            items.add(OutputSafety.stripControlSequences(
                                MessageCatalogue.format(prompt.locale(), rendered.key(), rendered.args())));
        }
        return items.isEmpty() ? null : String.join(", ", items);
    }

    private void reprintKnows(ChatContext context) {
        var role = subjectRole;
        var items = knowsItems(context);
        if (role == null || items == null || items.equals(lastKnowsItems)) {
            return;
        }
        lastKnowsItems = items;
        var line = knowsLine(role, context);
        if (line != null) {
            prompt.above("  " + line);
        }
    }

    private boolean openTarget(@Nullable String id, ChatLoopState loop) {
        var target = id != null ? statusTarget(id, loop) : loop.lastStatusTarget;
        if (target == null) {
            prompt.line("operator.actions.chat.nothing_to_open", Map.of());
            return false;
        }
        openRequest = target;
        return true;
    }

    /**
     * Prints the status line of every target a turn names, and remembers it for {@code o}: the chat
     * shows the target with its state and offers only the way to it, never its own acts.
     */
    private void showStatusLines(ChatTurn turn, ChatLoopState loop) {
        showStatusLines(turn.refs(), loop);
    }

    /**
     * Prints the status line of every target a set of references names: the references of a turn read
     * back, and those a streamed reply carried in its completion, which the read-back may not hold.
     */
    private void showStatusLines(List<TurnRef> refs, ChatLoopState loop) {
        for (var ref : refs) {
            switch (ref.kind()) {
                case DECISION -> showDecisionStatus(Objects.requireNonNull(ref.id()), loop);
                case HOLD -> showHoldStatus(Objects.requireNonNull(ref.id()), loop);
                case ACT -> showActStatus(ref, loop);
                default -> {
                    // tasks, files and plans carry no status line of their own
                }
            }
        }
    }

    private void showDecisionStatus(String id, ChatLoopState loop) {
        var parts = new ArrayList<String>();
        parts.add(OutputSafety.stripControlSequences(id));
        parts.add(MessageCatalogue.format(prompt.locale(), "operator.actions.chat.status.open", Map.of()));
        var address = decisionAddress(id);
        var envelope = client.decision(address);
        if (envelope != null) {
            parts.add(DecisionBlockWords.text(prompt.locale(), envelope.blocks()));
        }
        printStatusLine(Glyphs.DIAMOND, String.join(DOT, parts), openHint());
        var target = new OpenTarget("decision", address, null);
        loop.statusTargets.put(address, target);
        loop.lastStatusTarget = target;
    }

    /**
     * A decision's id is unique within its scope only, so an id alone is one of the scope the chat is
     * about, and never the one another scope has under the same id.
     *
     * @param named the id or the address across scopes a line names
     * @return the address across scopes
     */
    private String decisionAddress(String named) {
        return named.contains("/") ? named : ownerId() + "/" + named;
    }

    private void showHoldStatus(String id, ChatLoopState loop) {
        var parts = new ArrayList<String>();
        parts.add(OutputSafety.stripControlSequences(id));
        for (var hold : holdsQuietly()) {
            if (hold.holdId().equals(id)) {
                parts.add(MessageCatalogue.format(prompt.locale(), "control.hold.kind." + hold.kind(),
                                    Map.of()));
                if (!hold.cause().isBlank()) {
                    parts.add(HoldCauseText.text(prompt.locale(), hold.kind(), hold.cause()));
                }
                break;
            }
        }
        printStatusLine(Glyphs.PAUSED, String.join(DOT, parts), openHint());
        var target = new OpenTarget(ofEpic() ? "epic-hold" : "hold", holdOwner(), id);
        loop.statusTargets.put(id, target);
        loop.lastStatusTarget = target;
    }

    private List<HoldRecord> holdsQuietly() {
        try {
            return client.holds(ofEpic() ? "epic" : kind, holdOwner());
        } catch (IOException _) {
            return List.of();
        }
    }

    private void showActStatus(TurnRef ref, ChatLoopState loop) {
        var act = Objects.requireNonNull(ref.act());
        var subject = Objects.requireNonNull(ref.subject());
        var title = actTitle(act);
        var subjectIdText = OutputSafety.stripControlSequences(subject.id());
        var acts = MessageCatalogue.format(prompt.locale(), "control.chat.card.act",
                            Map.of("act", title + " " + subjectIdText, KEY_SUBJECT, subjectIdText));
        var command = actCommand(act, subject);
        printStatusLine(Glyphs.PAUSED, acts, command == null ? "" : command);
        var target = new OpenTarget(subject.kind().wireValue(), subject.id(), null);
        loop.statusTargets.put(subject.id(), target);
        loop.lastStatusTarget = target;
    }

    private String actTitle(String act) {
        var key = "operator.actions.chat.act." + act;
        var text = MessageCatalogue.format(prompt.locale(), key, Map.of());
        // An unknown act is a runtime string: it reaches the terminal only stripped, like every other.
        return OutputSafety.stripControlSequences(text.startsWith("operator.actions.") ? act : text);
    }

    /**
     * @param act     the act the role named
     * @param subject the subject the act is offered on
     * @return the command that carries out the act, with no argument the reference does not name, or
     *         {@code null} where the reference names no command for it
     */
    static @Nullable String actCommand(String act, ChatSubject subject) {
        var id = OutputSafety.stripControlSequences(subject.id());
        return switch (act) {
            case "pause" -> "plan pause " + id;
            case "start" -> "plan start " + id;
            case "cancel" -> "plan cancel " + id;
            case "abandon" -> "plan abandon " + id;
            case "settings" -> "config <aspect> --plan " + id;
            case "next_plan" -> "epic next " + id;
            case "auto" -> "epic auto " + id + " on|off";
            case "decompose" -> "epic decompose " + id;
            case "archive" -> "epic archive " + id;
            case "cancel_epic" -> "epic cancel " + id;
            default -> null;
        };
    }

    private void printStatusLine(String mark, String text, String tail) {
        var role = statusRole(mark);
        var head = mark + " " + text;
        var line = "  " + (role == null ? head : prompt.paint(role, head));
        if (!tail.isBlank()) {
            line = line + "   " + prompt.paint(Style.Role.MUTED, tail);
        }
        if (statusAbove) {
            prompt.above(line);
        } else {
            prompt.raw(line);
        }
    }

    private static Style.@Nullable Role statusRole(String mark) {
        if (Glyphs.DIAMOND.equals(mark) || Glyphs.PAUSED.equals(mark)) {
            return Style.Role.ATTENTION;
        }
        if (Glyphs.REFRESH.equals(mark)) {
            return Style.Role.RUNNING;
        }
        return null;
    }

    private String openHint() {
        return MessageCatalogue.format(prompt.locale(), "operator.actions.chat.open_hint", Map.of());
    }

    private void showUnprintedTurns(ChatResource chat, ChatLoopState loop) {
        for (var turn : chat.turns()) {
            if (turn.status() == TurnStatus.STREAMING) {
                if (loop.partialTurnIds.add(turn.turnId())) {
                    showTurn(turn, loop);
                }
            } else if (turn.kind() == TurnKind.NOTICE) {
                // A notice grows under its turn id: the per-turn renderer prints only its news,
                // however often the read-back carries the whole turn; its top-level references
                // still need their status line.
                showTurn(turn, loop);
                renderStatusOnce(turn, loop);
            } else {
                if (loop.printedTurnIds.add(turn.turnId())) {
                    loop.partialTurnIds.remove(turn.turnId());
                    showTurn(turn, loop);
                }
                // The status line is not part of the text: a streamed reply adds its own id to the
                // printed turns, and its references still need their line.
                renderStatusOnce(turn, loop);
            }
        }
    }

    /**
     * Prints a turn's status line once, independently of whether its text was already printed: a
     * streamed reply adds its id to the printed turns itself, and its references still need the line.
     */
    private void renderStatusOnce(ChatTurn turn, ChatLoopState loop) {
        if (loop.statusTurnIds.add(turn.turnId())) {
            showStatusLines(turn, loop);
        }
    }

    private void showTurn(ChatTurn turn, ChatLoopState loop) {
        if (turn.kind() == TurnKind.PROPOSAL) {
            // The proposal is the read-back block's; a transcript line for it would say it twice.
            return;
        }
        if (turn.kind() == TurnKind.NOTICE) {
            // A notice turn has no reply text: its narrative lines are what it says, printed by the
            // per-turn renderer, which records what it showed and whose references get their line.
            showNotice(turn.turnId(), turn.lines(), loop);
            return;
        }
        var role = ROLE_OPERATOR.equals(turn.author())
                            ? MessageCatalogue.format(prompt.locale(), "operator.actions.chat.you", Map.of())
                            : OutputSafety.stripControlSequences(turn.author());
        var renderedRole = prompt.paint(Style.Role.PLACE, role);
        var text = OutputSafety.stripControlSequences(turn.text()).replace('\n', ' ');
        if (turn.untrusted()) {
            text = "\"" + text + "\"   "
                                + prompt.paint(Style.Role.ATTENTION,
                                MessageCatalogue.format(prompt.locale(),
                                                    "operator.actions.review.untrusted", Map.of()));
        }
        prompt.raw("  " + renderedRole + "  " + text);
    }

    /**
     * @param proposal the proposal the role read back
     * @return when it applies, read from the runtime's message key, or {@code null} where it names none
     */
    private @Nullable String appliesText(ChatProposal proposal) {
        var applies = proposal.applies();
        if (applies == null) {
            return null;
        }
        var key = applies.key();
        var point = key.substring(key.lastIndexOf('.') + 1);
        return MessageCatalogue.format(prompt.locale(), "operator.actions.chat.applies." + point, applies.args());
    }
}
