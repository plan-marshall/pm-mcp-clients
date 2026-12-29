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

import java.io.IOError;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.locks.LockSupport;
import java.util.function.Consumer;
import org.jline.reader.EndOfFileException;
import org.jline.reader.LineReader;
import org.jline.reader.UserInterruptException;
import org.jline.reader.Widget;
import org.jline.terminal.Terminal;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.chat.ChatContext;
import de.planmarshall.api.chat.ChatEndedEvent;
import de.planmarshall.api.chat.ChatMessageKeys;
import de.planmarshall.api.chat.ChatTurn;
import de.planmarshall.api.chat.ChatTurnCompletedEvent;
import de.planmarshall.api.chat.ChatTurnDeltaEvent;
import de.planmarshall.api.chat.ChatTurnProgressEvent;
import de.planmarshall.api.chat.ChatTurnStartedEvent;
import de.planmarshall.api.chat.MessageText;
import de.planmarshall.api.chat.NarrativeLine;
import de.planmarshall.api.chat.TurnKind;
import de.planmarshall.api.chat.TurnRef;
import de.planmarshall.api.chat.TurnStatus;
import de.planmarshall.api.event.EventEnvelope;
import de.planmarshall.api.http.HttpExchange;
import de.planmarshall.api.http.SseEvent;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.operator.actions.WorkActionsClient;
import de.planmarshall.operator.dialogue.ChoicePrompt;
import de.planmarshall.operator.tui.Glyphs;

/**
 * Follows a chat subject's SSE stream from before the chat is opened so live reply steps,
 * completed lines, worker replacements, and failures print above JLine's writing prompt via
 * {@link LineReader#printAbove(String)} while input stays line-based ({@code s} + Enter stops,
 * {@code q} + Enter leaves, any other line is held for the next first line). A line not yet entered
 * when the reply ends is held the same way.
 */
final class ChatStreamFollower implements AutoCloseable {

    private static final String EVENT_STARTED = "chat.turn.started";
    private static final String EVENT_PROGRESS = "chat.turn.progress";
    private static final String EVENT_DELTA = "chat.turn.delta";
    private static final String EVENT_COMPLETED = "chat.turn.completed";
    private static final String EVENT_ENDED = "chat.ended";
    private static final Set<String> ROUTED_EVENTS = Set.of(
                        EVENT_STARTED, EVENT_PROGRESS, EVENT_DELTA, EVENT_COMPLETED, EVENT_ENDED);
    private static final long INTERRUPT_JOIN_TIMEOUT_NANOS = TimeUnit.MILLISECONDS.toNanos(500);
    private static final long INTERRUPT_POLL_NANOS = TimeUnit.MILLISECONDS.toNanos(10);

    private record StartResult(boolean hadPrevious, boolean stopRequested) {
    }

    private enum StreamSignal {
        EVENT,
        STREAM_CLOSED,
        WAKEUP
    }

    private record StreamItem(StreamSignal signal, @Nullable String eventName, @Nullable Map<String, Object> payload) {
        static final StreamItem CLOSED = new StreamItem(StreamSignal.STREAM_CLOSED, null, null);
        static final StreamItem WAKEUP = new StreamItem(StreamSignal.WAKEUP, null, null);
    }

    record Outcome(
    boolean completedViaStream,
    List<String> heldLines,
    boolean halfTyped,
    boolean leftDialogue,
    boolean interrupted,
    @Nullable ChatEndedEvent endedEvent,
    List<TurnRef> completedRefs
    ) {
    }

    /**
     * One notice turn as the stream carried it: the runtime re-emits the same turn id with every
     * line so far, so the turn id is what tells a re-emission from a new notice.
     *
     * @param chatId the chat the notice belongs to, which the open chat must match
     * @param turnId the notice turn's id
     * @param lines  the notice's lines, as many as the runtime has written for it so far
     */
    record NoticeTurn(String chatId, String turnId, List<NarrativeLine> lines) {
    }

    /**
     * What the dialogue hears from the stream while it follows no reply: a notice to print at once,
     * and the chat's end, which it may show at once or leave to the next prompt.
     */
    interface Listener {

        /**
         * @param notice the notice turn the stream carried
         */
        void notice(NoticeTurn notice);

        /**
         * @param ended the chat's end
         * @return whether the dialogue showed it; {@code false} leaves it in the queue for the next
         *         prompt, so an end that arrives where the dialogue cannot show it is never lost
         */
        boolean ended(ChatEndedEvent ended);
    }

    /**
     * What the stream carried that the dialogue prints between its prompts: the notices written
     * while no reply was followed, and a chat that ended meanwhile.
     *
     * @param notices the notice turns, in arrival order
     * @param ends    the chats that ended meanwhile, one per chat, in arrival order
     */
    record PendingNotices(List<ChatTurnCompletedEvent> notices, List<ChatEndedEvent> ends) {
    }

    private final WorkActionsClient client;
    private final String kind;
    private final String subjectId;
    private final String locale;
    private final Consumer<ChatContext> replyContext;
    private final Listener listener;
    private final boolean immediateNotices;
    private final @Nullable HttpExchange exchange;
    private final BlockingQueue<StreamItem> queue = new LinkedBlockingQueue<>();
    private final AtomicBoolean closed = new AtomicBoolean();
    private final AtomicBoolean streamEnded = new AtomicBoolean();
    private final List<ChatTurnCompletedEvent> pendingNotices = new ArrayList<>();
    private final Map<String, ChatEndedEvent> idleEnds = new ConcurrentHashMap<>();
    private final Set<String> endSeen = ConcurrentHashMap.newKeySet();
    private volatile boolean following;
    private final @Nullable Thread sseThread;

    /**
     * How the follower presents what the stream carries.
     *
     * @param locale           the interface locale
     * @param replyContext     what a reply started with
     * @param listener         where a notice and the chat's end go while no reply is followed
     * @param immediateNotices whether a notice, and the chat's end, go to the listener at once,
     *                         {@code false} to print them at the next prompt (a terminal without
     *                         cursor control)
     */
    private record Presentation(String locale, Consumer<ChatContext> replyContext,
    Listener listener, boolean immediateNotices) {
    }

    private ChatStreamFollower(WorkActionsClient client, String kind, String subjectId,
                        Presentation presentation, @Nullable HttpExchange exchange) {
        this.client = client;
        this.kind = kind;
        this.subjectId = subjectId;
        this.locale = presentation.locale();
        this.replyContext = presentation.replyContext();
        this.listener = presentation.listener();
        this.immediateNotices = presentation.immediateNotices();
        this.exchange = exchange;
        if (exchange != null) {
            this.sseThread = Thread.ofPlatform().daemon(true)
                                .name("chat-sse-" + subjectId)
                                .start(this::readStream);
        } else {
            this.sseThread = null;
        }
    }

    /**
     * Opens the subject's SSE stream before the chat is read, and reports the context every reply
     * of the role carries and every notice written while no reply is followed.
     *
     * @param client          the actions client
     * @param kind            the subject kind
     * @param subjectId       the subject id
     * @param locale          the interface locale
     * @param replyContext    what a reply started with
     * @param listener        where a notice and the chat's end go while no reply is followed
     * @param immediateNotices whether a notice, and the chat's end, go to the listener at once,
     *                        {@code false} to print them at the next prompt (a terminal without
     *                        cursor control)
     * @return the follower
     */
    static ChatStreamFollower open(WorkActionsClient client, String kind, String subjectId, String locale,
                        Consumer<ChatContext> replyContext, Listener listener,
                        boolean immediateNotices) {
        HttpExchange opened = null;
        var presentation = new Presentation(locale, replyContext, listener, immediateNotices);
        try {
            opened = client.openEvents(kind, subjectId);
            if (opened.status() == 200) {
                return new ChatStreamFollower(client, kind, subjectId, presentation, opened);
            }
            opened.close();
        } catch (IOException _) {
            if (opened != null) {
                closeQuietly(opened);
            }
        }
        return new ChatStreamFollower(client, kind, subjectId, presentation, null);
    }

    boolean isActive() {
        return exchange != null && !closed.get() && !streamEnded.get();
    }

    /**
     * Takes the events of a reply that was not followed out of the queue, keeping the subject's
     * notices: they belong to no reply and are printed between the prompts. The first end the
     * stream carried is the chat's end, as in {@link #drainNotices()}.
     */
    void drainQueuedEvents() {
        while (takeQueuedEvent()) {
            // takeQueuedEvent takes one event, until a signal or an empty queue stops it
        }
    }

    /**
     * Takes one queued event, keeping a notice or the first end it carries.
     *
     * @return whether an event was taken
     */
    private boolean takeQueuedEvent() {
        var next = queue.peek();
        if (next == null || next.signal() != StreamSignal.EVENT) {
            return false;
        }
        queue.poll();
        if (EVENT_COMPLETED.equals(next.eventName())) {
            keepNotice(next.payload());
        } else if (EVENT_ENDED.equals(next.eventName())) {
            keepEnd(next.payload());
        }
        return true;
    }

    private void keepNotice(@Nullable Map<String, Object> payload) {
        var completed = completedNotice(payload);
        if (completed != null) {
            synchronized (this) {
                pendingNotices.add(completed);
            }
        }
    }

    private void keepEnd(@Nullable Map<String, Object> payload) {
        var ended = endedEvent(payload);
        if (ended != null) {
            // One end per chat: another chat's end never displaces this chat's first end.
            idleEnds.putIfAbsent(ended.chatId(), ended);
        }
    }

    /**
     * Takes the end of one chat that arrived while no reply was followed, clearing it.
     *
     * @param chatId the chat whose end is taken
     * @return the end, or {@code null}
     */
    @Nullable
    ChatEndedEvent takePendingEnded(String chatId) {
        // One end per chat, taken once: the map holds what arrived while no reply was followed.
        return idleEnds.remove(chatId);
    }

    /**
     * Takes what the stream carried while no reply was followed: the notices to print between two
     * prompts, and the chats that ended meanwhile. Events of a reply that is not followed belong
     * to nobody and are dropped.
     *
     * @return the notices and the ends, in arrival order
     */
    synchronized PendingNotices drainNotices() {
        var notices = new ArrayList<>(pendingNotices);
        pendingNotices.clear();
        var ends = new ArrayList<>(idleEnds.values());
        idleEnds.clear();
        while (true) {
            var item = queue.peek();
            if (item == null || item.signal() != StreamSignal.EVENT) {
                break;
            }
            queue.poll();
            if (EVENT_COMPLETED.equals(item.eventName())) {
                var completed = completedNotice(item.payload());
                if (completed != null) {
                    notices.add(completed);
                }
            } else if (EVENT_ENDED.equals(item.eventName())) {
                var ended = endedEvent(item.payload());
                if (ended != null) {
                    addEnd(ends, ended);
                }
            }
        }
        return new PendingNotices(List.copyOf(notices), List.copyOf(ends));
    }

    /** Adds an end unless the list already holds the first end of that chat. */
    private static void addEnd(List<ChatEndedEvent> ends, ChatEndedEvent ended) {
        boolean known = ends.stream().anyMatch(other -> other.chatId().equals(ended.chatId()));
        if (!known) {
            ends.add(ended);
        }
    }

    private static @Nullable ChatTurnCompletedEvent completedNotice(@Nullable Map<String, Object> payload) {
        if (payload == null) {
            return null;
        }
        try {
            var completed = ChatTurnCompletedEvent.fromMap(stripEnvelope(payload));
            return completed.kind() == TurnKind.NOTICE ? completed : null;
        } catch (IOException _) {
            return null;
        }
    }

    private static @Nullable ChatEndedEvent endedEvent(@Nullable Map<String, Object> payload) {
        if (payload == null) {
            return null;
        }
        try {
            return ChatEndedEvent.fromMap(stripEnvelope(payload));
        } catch (IOException _) {
            return null;
        }
    }

    Outcome followReply(LineReader reader, String chatId, String operatorTurnId, String fallbackRole,
                        Set<String> printedTurnIds) {
        return following(new FollowSession(reader, writingPrompt(), stopKey(), chatId, operatorTurnId,
                            new ReplyRenderState(reader, fallbackRole, printedTurnIds)));
    }

    /**
     * What the stream held of the reply that was being written when the chat was read, against the text
     * the chat showed.
     *
     * @param past       what the stream brought beyond that text, to be shown after it
     * @param awaited    the end of that text the stream had not brought yet, which is skipped when it comes
     * @param sinceStart whether the awaited text is counted from a start of the reply in the stream: a
     *                   piece that then differs from it belongs to a reply begun again after the chat was read
     */
    record OpenReply(String past, String awaited, boolean sinceStart) {

        /** Nothing held and nothing awaited. */
        static final OpenReply NONE = new OpenReply("", "", false);

        /**
         * Holds the queued pieces of a reply against the text the chat showed of it.
         *
         * <p>With the start of the reply in the queue the pieces are the reply from its beginning, so the
         * comparison is exact: the one is the beginning of the other, or the start began the reply again
         * after the chat was read. A start that no piece follows yet can be either; the text is then awaited
         * from that start, and the first piece that differs from it shows that the reply was begun again.
         * Without it the stream was opened in the middle of the reply and names no
         * position, so the pieces are placed where they fit the text: inside it where it holds them, else
         * at the longest overlap of its end with their beginning. A piece that only repeats the end of the
         * text (a second empty line, say) is then taken as held; the finished reply closes that gap as far
         * as whole lines go.
         *
         * @param snapshot the reply's text as the chat showed it
         * @param queued   the pieces the stream brought before the chat was read, joined in their order
         * @param anchored whether the start of the reply was in the queue before them
         * @return what to show and what to skip, or {@code null} where the pieces are those of a reply
         *         begun again after the chat was read
         */
        static @Nullable OpenReply of(String snapshot, String queued, boolean anchored) {
            if (queued.startsWith(snapshot)) {
                return new OpenReply(queued.substring(snapshot.length()), "", false);
            }
            if (anchored) {
                return snapshot.startsWith(queued) ? new OpenReply("", snapshot.substring(queued.length()), true) : null;
            }
            var inside = queued.isEmpty() ? -1 : snapshot.lastIndexOf(queued);
            if (inside >= 0) {
                return new OpenReply("", snapshot.substring(inside + queued.length()), false);
            }
            var overlap = Math.min(snapshot.length(), queued.length());
            while (overlap > 0 && !snapshot.endsWith(queued.substring(0, overlap))) {
                overlap--;
            }
            return new OpenReply(queued.substring(overlap), "", false);
        }
    }

    /**
     * Settles what arrived of replies before the chat was read. The stream is opened before the chat is
     * read, so what waits in the queue then is older than the chat or newer than it by a few pieces, and
     * the chat as it was read is what the dialogue shows. The pieces of every finished reply are dropped:
     * the transcript holds them. The pieces of the reply that is still being written are held against its
     * text ({@link OpenReply#of}) and leave the queue with the start they follow, so that no piece is shown
     * twice and none is lost. Where they do not agree with the text, the reply was begun again after the
     * chat was read: that start and its pieces stay in the queue, and following them says so.
     *
     * <p>The stream and the chat are read over two connections, so a piece older than the chat can still
     * arrive after this. The end of the text the stream has not brought is therefore remembered and skipped
     * when it comes; only where the stream was opened in the middle of the reply and brought nothing before
     * the chat was read is there nothing to hold such a piece against.
     *
     * @param chatId  the chat
     * @param writing the reply the chat shows as still being written, or {@code null} where it shows none
     * @return what the stream held of that reply; {@link OpenReply#NONE} where there is none
     */
    OpenReply settleQueuedPieces(String chatId, @Nullable ChatTurn writing) {
        var items = List.copyOf(queue);
        var lastStart = -1;
        var queued = new StringBuilder();
        for (int i = 0; writing != null && i < items.size(); i++) {
            var item = items.get(i);
            if (EVENT_STARTED.equals(item.eventName()) && startsReply(item.payload(), chatId, writing.turnId())) {
                lastStart = i;
                queued.setLength(0);
            } else if (EVENT_DELTA.equals(item.eventName())) {
                queued.append(Objects.requireNonNullElse(pieceOf(item.payload(), chatId, writing.turnId()), ""));
            }
        }
        var settled = writing == null ? OpenReply.NONE
                            : OpenReply.of(writing.text(), queued.toString(), lastStart >= 0);
        // A reply begun again keeps its start and what follows it; everything else of the reply is settled.
        takeSettled(items, settled == null ? lastStart : items.size(), chatId, writing);
        return Objects.requireNonNullElse(settled, OpenReply.NONE);
    }

    /**
     * Takes from the queue what the chat as it was read stands for: the pieces of every other reply, and
     * of the reply that is being written its starts and pieces before {@code keptFrom}. The items are
     * taken as the ones they are, so that an equal piece further back stays.
     */
    private void takeSettled(List<StreamItem> items, int keptFrom, String chatId, @Nullable ChatTurn writing) {
        Set<StreamItem> taken = Collections.newSetFromMap(new IdentityHashMap<>());
        for (int i = 0; i < items.size(); i++) {
            var item = items.get(i);
            var ofWriting = writing != null && (startsReply(item.payload(), chatId, writing.turnId())
                                || pieceOf(item.payload(), chatId, writing.turnId()) != null);
            if (EVENT_DELTA.equals(item.eventName()) && !ofWriting
                                || ofWriting && i < keptFrom && isStartOrPiece(item)) {
                taken.add(item);
            }
        }
        queue.removeIf(taken::contains);
    }

    private static boolean isStartOrPiece(StreamItem item) {
        return EVENT_STARTED.equals(item.eventName()) || EVENT_DELTA.equals(item.eventName());
    }

    /** Whether a queued event is the start of one reply of one chat. */
    private static boolean startsReply(@Nullable Map<String, Object> payload, String chatId, String turnId) {
        if (payload == null) {
            return false;
        }
        try {
            var started = ChatTurnStartedEvent.fromMap(stripEnvelope(payload));
            return chatId.equals(started.chatId()) && turnId.equals(started.turnId());
        } catch (IOException _) {
            return false;
        }
    }

    /** The text of a queued piece of one reply of one chat, or {@code null} for anything else. */
    private static @Nullable String pieceOf(@Nullable Map<String, Object> payload, String chatId, String turnId) {
        if (payload == null) {
            return null;
        }
        try {
            var delta = ChatTurnDeltaEvent.fromMap(stripEnvelope(payload));
            return chatId.equals(delta.chatId()) && turnId.equals(delta.turnId()) ? delta.text() : null;
        } catch (IOException _) {
            return null;
        }
    }

    /**
     * Follows a reply the role began before the chat was opened: its text so far is printed as every
     * reply's, line by line, and what the stream adds goes on from there.
     *
     * @param reader         the line editor
     * @param chatId         the chat
     * @param writing        the reply as it stands
     * @param settled        what the stream held of the reply when the chat was read
     * @param printedTurnIds the turns printed so far
     * @return how the reply ended
     */
    Outcome followOpenReply(LineReader reader, String chatId, ChatTurn writing, OpenReply settled,
                        Set<String> printedTurnIds) {
        var state = new ReplyRenderState(reader, writing.author(), printedTurnIds);
        var session = new FollowSession(reader, writingPrompt(), stopKey(), chatId, "", state);
        session.beginReplyTurn(writing.turnId());
        state.open = true;
        state.beginReply(writing.author(), writing.untrusted());
        if (!writing.text().isEmpty()) {
            state.appendDelta(writing.text());
        }
        if (!settled.past().isEmpty()) {
            state.appendDelta(settled.past());
        }
        state.awaited = settled.awaited();
        state.awaitedSinceStart = settled.sinceStart();
        if (settled.sinceStart()) {
            // What the queue held since that start agreed with the text: a reply begun again begins with it too.
            state.matchedSinceStart.append(writing.text(), 0, writing.text().length() - settled.awaited().length());
        }
        var outcome = following(session);
        if (!state.completed) {
            // The chat showed this text and the transcript left it to the follower: it is not lost with the stream.
            state.printTail();
        }
        return outcome;
    }

    /** @return how many events of the stream wait to be followed or settled */
    int waiting() {
        return queue.size();
    }

    private Outcome following(FollowSession session) {
        following = true;
        try {
            return followUntilDone(session);
        } finally {
            following = false;
        }
    }

    private String stopKey() {
        return MessageCatalogue.format(locale, "operator.actions.key.stop", Map.of());
    }

    private String writingPrompt() {
        return AsciiOutput.text(client.context(), MessageCatalogue.format(locale, "operator.actions.chat.writing",
                            Map.of("stop", stopKey(), "leave", ChoicePrompt.leaveKey(locale))) + StartPrompt.SUFFIX);
    }

    private Outcome followUntilDone(FollowSession session) {
        var terminal = session.reader.getTerminal();
        var previousInt = terminal.handle(Terminal.Signal.INT, Terminal.SignalHandler.SIG_IGN);
        var inputThread = Thread.ofPlatform().daemon(true).name("chat-writing-input")
                            .start(() -> readWritingInput(session));

        try {
            drainReplyEvents(session);
        } finally {
            session.finished.set(true);
            joinInputThread(terminal, inputThread, previousInt);
        }

        return new Outcome(session.state.completed, session.heldLinesSnapshot(), session.halfTyped.get(),
                            session.leftDuringReply.get(), session.interruptedByUser.get(),
                            session.state.endedEvent, session.state.completedRefs);
    }

    private void drainReplyEvents(FollowSession session) {
        while (!session.finished.get()) {
            StreamItem item;
            try {
                item = queue.take();
            } catch (InterruptedException _) {
                Thread.currentThread().interrupt();
                session.finished.set(true);
                return;
            }
            if (!processNextItem(item, session)) {
                return;
            }
        }
    }

    private boolean processNextItem(StreamItem item, FollowSession session) {
        if (item.signal() == StreamSignal.WAKEUP || item.signal() == StreamSignal.STREAM_CLOSED) {
            return false;
        }
        handleEvent(item.eventName(), item.payload(), session);
        return true;
    }

    /**
     * Closes a prompt another thread reads, and gives the interrupt back to its former handler.
     *
     * @param terminal    the terminal the prompt is read from
     * @param inputThread the thread that reads it
     * @param previousInt the handler of the interrupt before the prompt
     */
    static void joinInputThread(Terminal terminal, Thread inputThread,
                        Terminal.SignalHandler previousInt) {
        var intDeadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(150);
        var deadline = System.nanoTime() + INTERRUPT_JOIN_TIMEOUT_NANOS;
        while (inputThread.isAlive() && System.nanoTime() < deadline) {
            terminal.raise(Terminal.Signal.INT);
            if (System.nanoTime() >= intDeadline) {
                inputThread.interrupt();
            }
            LockSupport.parkNanos(INTERRUPT_POLL_NANOS);
        }
        terminal.handle(Terminal.Signal.INT, previousInt);
    }

    private void readWritingInput(FollowSession session) {
        markingInterrupts(session.reader, session::giveUpUnlessFinished, () -> readWritingLines(session));
    }

    /**
     * Reads with every interrupt of the operator marked when it arrives.
     *
     * @param reader    the line editor
     * @param interrupt marks an interrupt, before the line editor acts on it
     * @param read      reads the lines
     */
    static void markingInterrupts(LineReader reader, Runnable interrupt, Runnable read) {
        var widgets = reader.getWidgets();
        // Ctrl+C reaches the line editor as a signal, or as a key where the terminal sends none.
        var restoreInit = runFirst(widgets, LineReader.CALLBACK_INIT,
                            () -> markInterruptSignals(reader.getTerminal(), interrupt));
        var restoreInterrupt = runFirst(widgets, LineReader.INTERRUPT, interrupt);
        try {
            read.run();
        } finally {
            restoreInit.run();
            restoreInterrupt.run();
        }
    }

    /**
     * Puts an action before a widget of the line editor.
     *
     * @param widgets the widgets of the editor
     * @param name    the name of the widget
     * @param first   what runs before it
     * @return puts the widget back, unless something else has taken the name since
     */
    private static Runnable runFirst(Map<String, Widget> widgets, String name, Runnable first) {
        var before = widgets.get(name);
        Widget installed = () -> {
            first.run();
            return before == null || before.apply();
        };
        widgets.put(name, installed);
        // A null value removes the name.
        return () -> widgets.computeIfPresent(name, (_, current) -> current == installed ? before : current);
    }

    /**
     * Marks the interrupt signals of the operator and passes them on to the line editor. It runs
     * once per line, when the editor has set its own handler.
     */
    private static void markInterruptSignals(Terminal terminal, Runnable interrupt) {
        var editor = terminal.handle(Terminal.Signal.INT, Terminal.SignalHandler.SIG_IGN);
        terminal.handle(Terminal.Signal.INT, signal -> {
            interrupt.run();
            editor.handle(signal);
        });
    }

    private void readWritingLines(FollowSession session) {
        while (!session.finished.get()) {
            var line = readWritingLine(session);
            if (line == null) {
                if (session.finished.get()) {
                    return;
                }
                continue;
            }
            if (!handleWritingLine(line, session)) {
                return;
            }
        }
    }

    /**
     * Reads one line at the writing prompt.
     *
     * <p>The interrupt has two senders: the operator's {@code Ctrl+C} while the role writes, which
     * interrupts the chat and gives up what was typed, and the end of the reply, which closes the
     * prompt ({@link #joinInputThread}). At the end of the reply nobody gave the line up, so its
     * part typed so far is held behind the entered lines, its spaces included. The exception does
     * not name its sender, and the reply can end while a {@code Ctrl+C} is handled: the
     * interrupt is marked when it arrives, and one that arrives before the end is the operator's.
     *
     * @param session the followed reply
     * @return the entered line, or {@code null} when the prompt was closed without one
     */
    private @Nullable String readWritingLine(FollowSession session) {
        try {
            return session.reader.readLine(session.writingPrompt);
        } catch (UserInterruptException e) {
            if (session.finished.compareAndSet(false, true)) {
                session.interruptedByUser.set(true);
                enqueue(StreamItem.WAKEUP);
            } else if (!session.givenUp.get()) {
                session.halfTyped.set(session.hold(e.getPartialLine()));
            }
            return null;
        } catch (EndOfFileException | IOError _) {
            if (session.finished.compareAndSet(false, true)) {
                session.leftDuringReply.set(true);
                enqueue(StreamItem.WAKEUP);
            }
            return null;
        }
    }

    private boolean handleWritingLine(String line, FollowSession session) {
        var trimmed = line.trim();
        if (trimmed.equalsIgnoreCase(session.stopKey)) {
            var replyTurnId = session.requestStop();
            if (replyTurnId != null) {
                stopQuietly(session, replyTurnId);
            }
        } else if (ChoicePrompt.isLeave(locale, trimmed)) {
            session.leftDuringReply.set(true);
            session.finished.set(true);
            enqueue(StreamItem.WAKEUP);
            return false;
        } else {
            session.hold(line);
        }
        return true;
    }

    private void handleEvent(@Nullable String eventName, @Nullable Map<String, Object> payload,
                        FollowSession session) {
        if (eventName == null || payload == null) {
            return;
        }
        switch (eventName) {
            case EVENT_STARTED -> onStarted(payload, session);
            case EVENT_PROGRESS -> onProgress(payload, session.chatId, session.currentReplyTurnId(), session.state);
            case EVENT_DELTA -> onDelta(payload, session.chatId, session.currentReplyTurnId(), session.state);
            case EVENT_COMPLETED -> onCompleted(payload, session);
            case EVENT_ENDED -> onEnded(payload, session.chatId, session.finished, session.state);
            default -> {
                // Other subject events belong to the background tree, not this chat turn.
            }
        }
    }

    private void onStarted(Map<String, Object> payload, FollowSession session) {
        ChatTurnStartedEvent started;
        try {
            started = ChatTurnStartedEvent.fromMap(stripEnvelope(payload));
        } catch (IOException _) {
            return;
        }
        if (!session.chatId.equals(started.chatId()) || started.kind() != TurnKind.MESSAGE
                            || ChatTurn.AUTHOR_OPERATOR.equals(started.author())) {
            return;
        }
        var context = started.context();
        if (context != null) {
            replyContext.accept(context);
        }
        var result = session.beginReplyTurn(started.turnId());
        if (result.hadPrevious()) {
            session.state.resetForReplacement();
            session.state.printAbove(
                                "  " + MessageCatalogue.format(locale, "operator.actions.chat.restarted", Map.of()));
        }
        session.state.beginReply(started.author(), started.untrusted());
        if (result.stopRequested()) {
            stopQuietly(session, started.turnId());
        }
    }

    private void onProgress(Map<String, Object> payload, String chatId, @Nullable String replyTurnId,
                        ReplyRenderState state) {
        ChatTurnProgressEvent progress;
        try {
            progress = ChatTurnProgressEvent.fromMap(stripEnvelope(payload));
        } catch (IOException _) {
            return;
        }
        if (!chatId.equals(progress.chatId()) || (replyTurnId != null && !replyTurnId.equals(progress.turnId()))) {
            return;
        }
        state.ensureHeader();
        var rendered = ChatMessageKeys.render(progress.step());
        var text = MessageCatalogue.format(locale, rendered.key(), rendered.args());
        state.printAbove("       " + OutputSafety.stripControlSequences(text));
    }

    private void onDelta(Map<String, Object> payload, String chatId, @Nullable String replyTurnId,
                        ReplyRenderState state) {
        ChatTurnDeltaEvent delta;
        try {
            delta = ChatTurnDeltaEvent.fromMap(stripEnvelope(payload));
        } catch (IOException _) {
            return;
        }
        if (!chatId.equals(delta.chatId()) || (replyTurnId != null && !replyTurnId.equals(delta.turnId()))) {
            return;
        }
        state.appendStreamed(delta.text());
    }

    private void onCompleted(Map<String, Object> payload, FollowSession session) {
        ChatTurnCompletedEvent completed;
        try {
            completed = ChatTurnCompletedEvent.fromMap(stripEnvelope(payload));
        } catch (IOException _) {
            return;
        }
        if (!session.chatId.equals(completed.chatId())) {
            return;
        }
        if (completed.kind() == TurnKind.NOTICE) {
            // A notice of the subject: printed between the prompts, never inside the reply.
            synchronized (this) {
                pendingNotices.add(completed);
            }
            return;
        }
        if (completed.kind() != TurnKind.MESSAGE || session.operatorTurnId.equals(completed.turnId())) {
            return;
        }
        var expected = session.currentReplyTurnId();
        if (expected == null && session.state.printedTurnIds.contains(completed.turnId())) {
            return;
        }
        if (expected != null && !expected.equals(completed.turnId())) {
            return;
        }
        session.state.completeReply(completed, locale);
        session.finished.set(true);
    }

    private static void onEnded(Map<String, Object> payload, String chatId, AtomicBoolean finished,
                        ReplyRenderState state) {
        try {
            var event = ChatEndedEvent.fromMap(stripEnvelope(payload));
            if (chatId.equals(event.chatId())) {
                state.endedEvent = event;
                finished.set(true);
            }
        } catch (IOException _) {
            // Ignore unrelated or malformed chat.ended payloads.
        }
    }

    private void stopQuietly(FollowSession session, String turnId) {
        try {
            client.stopReply(kind, subjectId, turnId);
        } catch (IOException failure) {
            // Keep the writing stream open so the operator can retry stop or leave cleanly.
            session.state.printAbove("  " + OutputSafety.stripControlSequences(
                                OperatorRefusedException.screenText(failure, locale)));
        }
    }

    private void readStream() {
        var activeExchange = exchange;
        if (activeExchange == null) {
            return;
        }
        try {
            var sse = activeExchange.events();
            SseEvent event;
            while (!closed.get() && (event = sse.next()) != null) {
                route(event);
            }
        } catch (IOException _) {
            // Stream closed or broken; signal completion loop below.
        } finally {
            streamEnded.set(true);
            enqueue(StreamItem.CLOSED);
        }
    }

    /**
     * Routes one stream event: an idle notice goes straight to the listener, and so does the chat's
     * end while the dialogue can show it; everything else, and an end the listener refused, waits in
     * the queue for the dialogue.
     */
    private void route(SseEvent event) {
        var parsed = parseMap(event.data());
        if (parsed == null) {
            return;
        }
        var name = eventName(event, parsed);
        if (name == null || !ROUTED_EVENTS.contains(name)) {
            return;
        }
        if (EVENT_ENDED.equals(name)) {
            routeEnd(parsed);
        } else if (!deliveredNow(name, parsed)) {
            enqueue(new StreamItem(StreamSignal.EVENT, name, parsed));
        }
    }

    /**
     * Routes one chat's end: the FIRST end of a chat is shown at once when the dialogue can, every
     * later end of that chat waits in the queue, where the drain keeps the first. So an end that
     * arrived earlier is never displaced by a later delivery of a different path.
     */
    private void routeEnd(Map<String, Object> parsed) {
        var ended = endedEvent(parsed);
        if (ended == null) {
            return;
        }
        if (endSeen.add(ended.chatId()) && immediateNotices && !following && listener.ended(ended)) {
            return;
        }
        enqueue(new StreamItem(StreamSignal.EVENT, EVENT_ENDED, parsed));
    }

    /**
     * @param event an event of the stream
     * @return what it carries without its envelope, or {@code null} for data that is no object
     */
    static @Nullable Map<String, Object> payload(SseEvent event) {
        var parsed = parseMap(event.data());
        return parsed == null ? null : stripEnvelope(parsed);
    }

    /**
     * @param event an event of the stream
     * @return its name, or {@code null} for an event that names none
     */
    static @Nullable String eventName(SseEvent event) {
        var parsed = parseMap(event.data());
        return eventName(event, parsed == null ? Map.of() : parsed);
    }

    private static @Nullable String eventName(SseEvent event, Map<String, Object> parsed) {
        return event.event().isBlank()
                            ? stringMember(parsed, EventEnvelope.FIELD_EVENT)
                            : event.event();
    }

    /**
     * @param name   the routed event's name
     * @param parsed the event's payload
     * @return whether the listener took the event now, so it needs no queue entry
     */
    private boolean deliveredNow(String name, Map<String, Object> parsed) {
        if (!immediateNotices || following) {
            return false;
        }
        if (EVENT_COMPLETED.equals(name)) {
            var completed = completedNotice(parsed);
            if (completed == null) {
                return false;
            }
            listener.notice(new NoticeTurn(completed.chatId(), completed.turnId(), completed.lines()));
            return true;
        }
        return false;
    }

    private void enqueue(StreamItem item) {
        if (!queue.offer(item)) {
            closed.set(true);
        }
    }

    private static @Nullable Map<String, Object> parseMap(@Nullable String data) {
        if (data == null || data.isBlank()) {
            return null;
        }
        try {
            return JsonTree.asObject(JsonTree.parse(data));
        } catch (IOException _) {
            return null;
        }
    }

    private static @Nullable String stringMember(Map<String, Object> map, String key) {
        return map.get(key) instanceof String text ? text : null;
    }

    /** Takes off what the envelope adds to the data line; an {@code id} there is the payload's own. */
    private static Map<String, Object> stripEnvelope(Map<String, Object> raw) {
        var stripped = new LinkedHashMap<String, Object>(raw);
        stripped.remove(EventEnvelope.FIELD_EVENT);
        stripped.remove(EventEnvelope.FIELD_AT);
        stripped.remove(EventEnvelope.FIELD_SCOPE);
        return stripped;
    }

    static void closeQuietly(HttpExchange target) {
        try {
            target.close();
        } catch (IOException _) {
            // Closing best-effort on cleanup.
        }
    }

    @Override
    public void close() {
        if (closed.compareAndSet(false, true)) {
            if (exchange != null) {
                closeQuietly(exchange);
            }
            if (sseThread != null) {
                sseThread.interrupt();
            }
            enqueue(StreamItem.CLOSED);
        }
    }

    private static final class FollowSession {

        private final LineReader reader;
        private final String writingPrompt;
        private final String stopKey;
        private final String chatId;
        private final String operatorTurnId;
        private final ReplyRenderState state;
        private final AtomicBoolean finished = new AtomicBoolean(false);
        private final AtomicBoolean leftDuringReply = new AtomicBoolean(false);
        private final AtomicBoolean interruptedByUser = new AtomicBoolean(false);
        /** Whether a {@code Ctrl+C} arrived before the reply ended, which gives up what is typed. */
        private final AtomicBoolean givenUp = new AtomicBoolean(false);
        /** Whether the last held line was not entered when the reply ended. */
        private final AtomicBoolean halfTyped = new AtomicBoolean(false);
        private final List<String> heldLines = new ArrayList<>();
        private boolean stopRequested;
        private @Nullable String activeReplyTurnId;

        private FollowSession(LineReader reader, String writingPrompt, String stopKey, String chatId,
                            String operatorTurnId, ReplyRenderState state) {
            this.reader = reader;
            this.writingPrompt = writingPrompt;
            this.stopKey = stopKey;
            this.chatId = chatId;
            this.operatorTurnId = operatorTurnId;
            this.state = state;
        }

        private synchronized @Nullable String requestStop() {
            if (activeReplyTurnId != null) {
                return activeReplyTurnId;
            }
            stopRequested = true;
            return null;
        }

        private synchronized StartResult beginReplyTurn(String turnId) {
            boolean hadPrevious = activeReplyTurnId != null;
            activeReplyTurnId = turnId;
            boolean pendingStop = stopRequested;
            stopRequested = false;
            return new StartResult(hadPrevious, pendingStop);
        }

        private synchronized @Nullable String currentReplyTurnId() {
            return activeReplyTurnId;
        }

        /** Marks the interrupt that just arrived as the operator's, unless the reply ended before it. */
        private void giveUpUnlessFinished() {
            if (!finished.get()) {
                givenUp.set(true);
            }
        }

        /**
         * Keeps what was typed for the next first line; a blank text is nothing to keep.
         *
         * @return whether the text was kept
         */
        private synchronized boolean hold(@Nullable String text) {
            return text != null && !text.isBlank() && heldLines.add(text);
        }

        private synchronized List<String> heldLinesSnapshot() {
            return List.copyOf(heldLines);
        }
    }

    private final class ReplyRenderState {

        private final LineReader reader;
        private final Set<String> printedTurnIds;
        private final StringBuilder pendingLine = new StringBuilder();
        private String role;
        private boolean untrusted;
        private boolean headerPrinted;
        private boolean sawDelta;
        private boolean firstLinePrinted;
        private boolean completed;
        /** Whether the reply was begun before the chat was opened, so a piece of it can be missing here. */
        private boolean open;
        private int printedLines;
        /** The end of the text the chat showed that the stream has not brought yet. */
        private String awaited = "";
        /** Whether a piece that differs from the awaited text is one of a reply begun again. */
        private boolean awaitedSinceStart;
        /** What the stream brought of the awaited text since that start; a reply begun again begins with it. */
        private final StringBuilder matchedSinceStart = new StringBuilder();
        private @Nullable ChatEndedEvent endedEvent;
        private List<TurnRef> completedRefs = List.of();

        private ReplyRenderState(LineReader reader, String fallbackRole, Set<String> printedTurnIds) {
            this.reader = reader;
            this.role = Objects.requireNonNullElse(fallbackRole, "");
            this.printedTurnIds = printedTurnIds;
        }

        private void beginReply(String author, boolean untrustedFlag) {
            this.role = author;
            this.untrusted = untrustedFlag;
            this.headerPrinted = false;
            this.sawDelta = false;
            this.firstLinePrinted = false;
            ensureHeader();
        }

        private void resetForReplacement() {
            this.pendingLine.setLength(0);
            this.sawDelta = false;
            this.firstLinePrinted = false;
            this.headerPrinted = false;
            this.open = false;
            this.printedLines = 0;
            this.awaited = "";
            this.awaitedSinceStart = false;
            this.matchedSinceStart.setLength(0);
        }

        /** A piece the stream brings: what the chat showed already is passed over, the rest is appended. */
        private void appendStreamed(String piece) {
            if (!awaited.isEmpty() && awaited.startsWith(piece)) {
                awaited = awaited.substring(piece.length());
                matchedSinceStart.append(piece);
                return;
            }
            if (piece.startsWith(awaited)) {
                // A piece that goes past the awaited end is appended from there.
                var rest = piece.substring(awaited.length());
                awaited = "";
                appendDelta(rest);
            } else if (awaitedSinceStart) {
                // The start in the stream began the reply again: what the chat showed is taken back.
                // The pieces that agreed with it until now are the beginning of the new text.
                var again = matchedSinceStart + piece;
                var author = role;
                var untrustedFlag = untrusted;
                resetForReplacement();
                printAbove("  " + MessageCatalogue.format(locale, "operator.actions.chat.restarted", Map.of()));
                beginReply(author, untrustedFlag);
                appendDelta(again);
            } else {
                // Without a start to count from, a piece that differs only ends the wait.
                awaited = "";
                appendDelta(piece);
            }
        }

        private void ensureHeader() {
            if (!headerPrinted) {
                headerPrinted = true;
                var safeRole = OutputSafety.stripControlSequences(role);
                printAbove("    " + Glyphs.RUNNING + "  " + MessageCatalogue.format(locale,
                                    "operator.actions.chat.answers", Map.of("role", safeRole)));
            }
        }

        private void appendDelta(String piece) {
            sawDelta = true;
            ensureHeader();
            pendingLine.append(piece);
            int nl;
            while ((nl = pendingLine.indexOf("\n")) >= 0) {
                var rawLine = pendingLine.substring(0, nl);
                pendingLine.delete(0, nl + 1);
                printReplyLine(rawLine, false);
            }
        }

        /** Prints the begun line of a reply that ends here without its completion. */
        private void printTail() {
            if (!pendingLine.isEmpty()) {
                var tail = pendingLine.toString();
                pendingLine.setLength(0);
                printReplyLine(tail, untrusted);
            }
        }

        private void completeReply(ChatTurnCompletedEvent event, String activeLocale) {
            printedTurnIds.add(event.turnId());
            completedRefs = event.refs();
            this.untrusted = this.untrusted || event.untrusted();
            boolean isUntrusted = this.untrusted;
            if ((open || !sawDelta) && !event.text().isBlank()) {
                printRest(event.text(), isUntrusted);
            } else if (sawDelta) {
                if (!pendingLine.isEmpty()) {
                    var tail = pendingLine.toString();
                    pendingLine.setLength(0);
                    printReplyLine(tail, isUntrusted);
                } else if (isUntrusted && firstLinePrinted) {
                    var indent = " ".repeat(OutputSafety.stripControlSequences(role).length());
                    printAbove("  " + indent + "  \"" + untrustedTag(activeLocale));
                }
            }
            var reason = event.reason();
            if (event.status() == TurnStatus.STOPPED) {
                printAbove("  " + MessageCatalogue.format(activeLocale, "control.chat.stopped", Map.of()));
            } else if (event.status() == TurnStatus.FAILED && reason != null) {
                printFailureReason(reason, activeLocale);
            }
            completed = true;
        }

        /** Prints the lines of the whole reply that are not printed yet. */
        private void printRest(String text, boolean isUntrusted) {
            ensureHeader();
            var lines = text.split("\\R", -1);
            for (int i = printedLines; i < lines.length; i++) {
                printReplyLine(lines[i], isUntrusted && i == lines.length - 1);
            }
        }

        private void printFailureReason(MessageText reason, String activeLocale) {
            var rendered = ChatMessageKeys.render(reason);
            var args = new LinkedHashMap<String, Object>(rendered.args());
            args.putIfAbsent("role", OutputSafety.stripControlSequences(role));
            args.putIfAbsent("reason", "");
            var formatted = MessageCatalogue.format(activeLocale, rendered.key(), args);
            printAbove("  " + OutputSafety.stripControlSequences(formatted));
        }

        private void printReplyLine(String rawLine, boolean closingQuote) {
            var safeRole = OutputSafety.stripControlSequences(role);
            var safeLine = OutputSafety.stripControlSequences(rawLine);
            var openQuote = untrusted ? "\"" : "";
            var prefix = firstLinePrinted
                                ? "  " + " ".repeat(safeRole.length()) + "  "
                                : "  " + safeRole + "  " + openQuote;
            firstLinePrinted = true;
            printedLines++;
            var suffix = closingQuote && untrusted ? "\"" + untrustedTag(locale) : "";
            printAbove(prefix + safeLine + suffix);
        }

        private String untrustedTag(String activeLocale) {
            return "   " + MessageCatalogue.format(activeLocale, "operator.actions.review.untrusted", Map.of());
        }

        private void printAbove(String line) {
            reader.printAbove(AsciiOutput.text(client.context(), line));
        }
    }
}
