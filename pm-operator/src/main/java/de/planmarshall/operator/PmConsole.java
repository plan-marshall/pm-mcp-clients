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
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.locks.ReentrantLock;
import org.jline.keymap.KeyMap;
import org.jline.reader.EndOfFileException;
import org.jline.reader.LineReader;
import org.jline.reader.LineReaderBuilder;
import org.jline.reader.Reference;
import org.jline.reader.UserInterruptException;
import org.jline.reader.Widget;
import org.jline.terminal.Terminal;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.MachineApiPaths;
import de.planmarshall.api.PmVersion;
import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.http.SseEvent;
import de.planmarshall.api.http.SseReader;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.overview.NeedsOperatorItem;
import de.planmarshall.api.overview.NeedsOperatorKind;
import de.planmarshall.api.overview.NeedsOperatorPage;
import de.planmarshall.api.runtime.RuntimeClient;
import de.planmarshall.operator.dialogue.ChoicePrompt;
import de.planmarshall.operator.dialogue.OnboardingSource;
import de.planmarshall.operator.dialogue.StateDialogue;
import de.planmarshall.operator.overview.OverviewFormatting;
import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.Style;
import de.planmarshall.operator.tui.TerminalCapability;
import de.planmarshall.operator.tui.TuiLayout;
import de.planmarshall.operator.tui.TuiScreenDriver;

/**
 * The operator's interactive console REPL (04-console.adoc#console).
 * Manages the needs-count prompt, pushed runtime events via {@code LineReader.printAbove(...)},
 * history persistence, and built-in navigation/control verbs.
 *
 * <p>The prompt, the badges, and every notice come from the message catalogue, and every text the
 * runtime supplies passes through {@link TerminalSanitizer} before it is rendered or placed in the
 * window title. The window title is set with {@link TerminalTitle}, which neutralizes the text it
 * is given; a text that reaches the console therefore cannot move the cursor, write the clipboard,
 * or fake a prompt.
 */
public final class PmConsole {

    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm");

    private static final String PLANS = "plans";
    private static final String NEEDS = "needs";
    private static final String ANSWER = "answer";
    private static final String STATE_RUNNING = "running";
    private static final String PARAM_COUNT = "count";
    private static final String PARAM_REASON = "reason";
    private static final String PARAM_VERSION = "version";
    private static final String UNKNOWN = "common.unknown";
    private static final String RESET_EVENT = "reset";
    private static final String STALE_UNREADABLE = "operator.needs.stale.unreadable";
    private static final String REPORT_READ_EVENT = "report.read";
    private static final long RESYNC_RETRY_MILLIS = 500L;
    private static final Set<String> ANSWER_VALUE_OPTIONS = Set.of("--note", "--reason", "--action", "--plan");
    private static final Set<String> PLAN_VALUE_OPTIONS = Set.of("--depth", "--task", "--activity", "--file");
    private static final Set<String> RESOLVE_VALUE_OPTIONS = Set.of("--act", "--reason");

    /** The notice kind of a question, named once for the switch labels and the badge-text scan. */
    private static final String KIND_QUESTION = "question";
    private static final String KIND_WAIVER = "waiver";
    private static final String PROJECT = "project";
    private static final String SETUP = "setup";
    private static final String EPIC = "epic";
    private static final String ENTRY = "entry";
    private static final String WORKSPACE = "workspace";
    private static final String PLAN = "plan";
    private static final String OTHER = "other";
    private static final String PARAM_SCOPE = "scope";
    private static final String PARAM_NAME = "name";
    private static final String PARAM_EPIC_ID = "epic_id";
    private static final String PARAM_PLAN_ID = "plan_id";
    private static final String PARAM_PROJECT_ID = "project_id";
    private static final String SUBJECT_KIND = "subject_kind";
    private static final String DECISION = "decision";
    private static final String BLOCKS = "blocks";
    private static final String FINDINGS = "findings";
    private static final String HELD = "held";
    private static final String LANDING_FAILED = "landing_failed";
    private static final String EPIC_PREFIX = "epic ";
    private static final String SETUP_OF_PREFIX = "setup of ";
    private static final String START_PREFIX = "start ";
    private static final String ENTRY_PREFIX = "entry ";
    private static final String PROJECT_PREFIX = "project ";
    private static final String PLAN_PREFIX = "plan ";
    private static final String IN_PREFIX = "in ";

    /** The verbs that draw their full-screen view on the terminal the console already owns. */
    private static final Set<String> FULL_SCREEN_VERBS = Set.of(PLANS, PLAN, "projects", "system");

    /** The columns a help line keeps clear, so a terminal of 80 columns never cuts a word. */
    private static final int HELP_WIDTH = 78;

    /** The kinds that only report or withdraw something: nothing is put in front of the operator. */
    private static final Set<String> UNNOTIFIED_KINDS = Set.of("report", "answered_elsewhere", "paired",
                        "fresh_code");

    private final OperatorContext context;

    /** How long {@link #stopAndJoin(Thread, long)} waits in {@link #run} for background threads. */
    private static final long THREAD_JOIN_MILLIS = 2_000L;

    /** How long one refresh of the badges may take, unless the console is built with its own bound. */
    static final Duration REFRESH_BOUND = Duration.ofSeconds(5);
    private final Duration refreshBound;
    private final EntryFlow entryFlow;
    private final ReentrantLock badgeRefreshLock = new ReentrantLock();
    private final AtomicBoolean running = new AtomicBoolean(true);
    private final AtomicBoolean reconnecting = new AtomicBoolean(false);
    private final AtomicBoolean resyncPending = new AtomicBoolean(false);
    private final AtomicInteger leaveRequests = new AtomicInteger();
    /** The badges of the waiting items, replaced as a whole so a draw never sees a half-updated set. */
    private final AtomicReference<List<ConsoleBadge>> badges = new AtomicReference<>(List.of());
    private final ConsoleNoticeBuffer noticeBuffer;
    private final ConsoleNoticeHold noticeHold;
    private final NeedsOperatorNotices needsNotices = new NeedsOperatorNotices();
    /** The runtime's last status read, from which the status block, prompt and title are drawn. */
    private final AtomicReference<Map<String, Object>> lastStatus = new AtomicReference<>(Map.of());
    /** The runtime's lifecycle state, as the status read last reported it. */
    private final AtomicReference<String> lifecycle = new AtomicReference<>(STATE_RUNNING);
    private final AtomicInteger runningPlans = new AtomicInteger();
    private final AtomicInteger pausedPlans = new AtomicInteger();
    private final AtomicInteger unreadReports = new AtomicInteger();
    /** The last event id the stream delivered, sent as {@code Last-Event-ID} on reconnect. */
    private volatile @Nullable String lastEventId;
    /** How many consecutive reconnects failed, for the exponential backoff. */
    private int reconnectAttempts;
    /** The retry delay the stream last named, kept across a failed read of the same stream. */
    private volatile long namedRetryMillis;

    /** The completer the console installed in its line reader, read back by the pin in the test. */
    private @Nullable ConsoleCompleter installedCompleter;
    private final AtomicReference<@Nullable Thread> resyncThread = new AtomicReference<>();

    private volatile @Nullable String activePairingCode;
    private volatile @Nullable String activePairingUrl;
    private volatile int webPort = EntryFlow.DEFAULT_WEB_PORT;
    private final int machineSteps;

    /**
     * @param context the operator context
     */
    public PmConsole(OperatorContext context) {
        this(context, new EntryFlow(context));
    }

    /**
     * @param context   the operator context
     * @param entryFlow the entry flow the console runs and takes its machine step count from
     */
    public PmConsole(OperatorContext context, EntryFlow entryFlow) {
        this(context, entryFlow, REFRESH_BOUND);
    }

    /**
     * @param context      the operator context
     * @param entryFlow    the entry flow the console runs and takes its machine step count from
     * @param refreshBound how long one refresh of the badges may take before it keeps what it had
     */
    PmConsole(OperatorContext context, EntryFlow entryFlow, Duration refreshBound) {
        this.context = Objects.requireNonNull(context, "context");
        this.noticeBuffer = context.noticeBuffer();
        this.noticeHold = context.noticeHold();
        this.entryFlow = Objects.requireNonNull(entryFlow, "entryFlow");
        this.machineSteps = entryFlow.aspects().size();
        this.refreshBound = Objects.requireNonNull(refreshBound, "refreshBound");
    }

    private String locale() {
        return context.clientEnvironment().locale();
    }

    /**
     * @return the completer {@link #run()} installed in its line reader, or {@code null} before the
     *         console ran
     */
    @Nullable
    ConsoleCompleter installedCompleter() {
        return installedCompleter;
    }

    /**
     * Runs the console entry flow and main REPL loop.
     *
     * @return exit code (0 on normal exit)
     * @throws IOException on fatal console or terminal error
     */
    public int run() throws IOException {
        context.setConsoleActive(true);
        var terminal = context.createTerminal();
        var out = AsciiOutput.of(new PrintWriter(terminal.writer(), true),
                            context.clientEnvironment().buildEnvironment());

        var historyFile = context.stateDirectory().historyFile();
        try {
            context.stateDirectory().ensureFile(historyFile);
        } catch (IOException _) {
            // best-effort history file
        }

        // The console commands and the verbs of the design's command tree (01-commands.adoc) come
        // from picocli's model, never from a second copy of the list.
        var completer = new ConsoleCompleter(context);
        installedCompleter = completer;
        var capability = TerminalCapability.forEnvironment(context.isInteractiveTerminal(), context.environment(),
                            terminal.getType());
        var variables = completionVariables(locale());
        variables.put(LineReader.HISTORY_FILE, historyFile);
        var readerBuilder = LineReaderBuilder.builder()
                            .terminal(terminal)
                            .completer(completer)
                            .completionMatcher(new ConsoleCompletionMatcher())
                            .option(LineReader.Option.COMPLETE_MATCHER_TYPO, true)
                            .variables(variables);
        if (!capability.bellEnabled()) {
            // A dumb terminal carries no audible or visible bell; JLine silences every beep.
            readerBuilder.variable(LineReader.BELL_STYLE, "none");
        }
        if (!capability.attributesEnabled()) {
            // A dumb terminal has no completion menu that draws a cursor: Tab completes the
            // catalogue verbs in place instead of inserting a literal tab.
            readerBuilder.option(LineReader.Option.INSERT_TAB, false);
        }
        var reader = readerBuilder.build();
        if (!capability.attributesEnabled()) {
            var widget = (Widget) () -> {
                reader.printAbove(MessageCatalogue.format(locale(), "operator.console.dumb.history_search", Map.of()));
                return true;
            };
            reader.getWidgets().put("pm-dumb-history-search", widget);
            var keyMap = reader.getKeyMaps().get(LineReader.MAIN);
            if (keyMap != null) {
                // JLine's dumb keymap binds every control key to self-insert and has no history
                // keys: bind completion, history and the search notice explicitly on the active map.
                keyMap.bind(new Reference(LineReader.COMPLETE_WORD), "\t");
                var esc = KeyMap.esc();
                keyMap.bind(new Reference(LineReader.UP_HISTORY), esc + "[A", esc + "OA", KeyMap.ctrl('P'));
                keyMap.bind(new Reference(LineReader.DOWN_HISTORY), esc + "[B", esc + "OB", KeyMap.ctrl('N'));
                keyMap.bind(widget, "\u0012");
            }
        }

        reader.getWidgets().put(ConsoleHistorySearch.NAME, new ConsoleHistorySearch(context, reader));
        var mainKeyMap = reader.getKeyMaps().get(LineReader.MAIN);
        if (mainKeyMap != null && capability.attributesEnabled()) {
            mainKeyMap.bind(new Reference(ConsoleHistorySearch.NAME), "\u0012");
        }
        var entryResult = inDialogue(reader, out, () -> entryFlow.run(out, reader));

        activePairingCode = entryResult.activeCode();
        activePairingUrl = entryResult.activeUrl();
        webPort = EntryFlow.getWebPort(entryResult.status());
        // What the start's status read showed was badged before: only items beyond it are announced.
        needsNotices.seedFromStatus(entryResult.status());
        List<ConsoleBadge> initialBadges = entryResult.consoleBadges();
        if (initialBadges.isEmpty() && !entryResult.initialBadges().isEmpty()) {
            initialBadges = entryResult.initialBadges().stream()
                                .map(t -> ConsoleBadge.waiting("unknown", 0, t))
                                .toList();
        }
        badges.set(List.copyOf(initialBadges));
        lastStatus.set(entryResult.status());
        lifecycle.set(lifecycleOf(entryResult.status()));
        readStatusExtras(System.nanoTime(), context.runtime(false));
        printStatusBlock(out, terminal);
        updateWindowTitle(terminal);
        printFullScreenHint(out, terminal);

        Thread sseThread = startEventListener(reader, terminal);

        try {
            runRepl(out, reader, terminal);
        } finally {
            context.setConsoleActive(false);
            stopAndJoin(sseThread, THREAD_JOIN_MILLIS);
            out.flush();
        }

        return 0;
    }

    /**
     * Ends the console's own loops, so the event stream stops reconnecting and the prompt loop
     * leaves at its next turn. Idempotent.
     */
    void stop() {
        running.set(false);
        var resync = resyncThread.get();
        if (resync != null) {
            resync.interrupt();
        }
    }

    /**
     * Stops the console's loops, interrupts the event-stream and resync threads, and waits up to
     * {@code timeoutMillis} total for both threads to finish before the caller closes the terminal.
     *
     * @param sseThread     the thread returned by {@link #startEventListener(LineReader, Terminal)}
     * @param timeoutMillis the maximum total wait in milliseconds
     */
    void stopAndJoin(Thread sseThread, long timeoutMillis) {
        stop();
        sseThread.interrupt();
        var deadlineNanos = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeoutMillis);
        joinUntil(sseThread, deadlineNanos);
        var resync = resyncThread.getAndSet(null);
        if (resync != null) {
            resync.interrupt();
            joinUntil(resync, deadlineNanos);
        }
    }

    private static void joinUntil(Thread thread, long deadlineNanos) {
        var remainingMillis = TimeUnit.NANOSECONDS.toMillis(deadlineNanos - System.nanoTime());
        if (remainingMillis <= 0) {
            return;
        }
        try {
            thread.join(remainingMillis);
        } catch (InterruptedException _) {
            Thread.currentThread().interrupt();
        }
    }

    private void runRepl(PrintWriter out, LineReader reader, Terminal terminal) {
        var locale = locale();
        while (running.get()) {
            var line = readCommand(reader, out, locale);
            if (line == null) {
                break;
            }
            if ("exit".equalsIgnoreCase(line)) {
                if (leaveConfirmed(out)) {
                    break;
                }
                continue;
            }
            // Whatever the operator does at the prompt other than leaving starts the count again: the
            // next exit or Ctrl+D names what stays open once more (04-console.adoc#console-keys).
            leaveRequests.set(0);
            if (line.isEmpty()) {
                handleEmptyEnter(out, reader, terminal);
            } else {
                dispatchCommand(line, out, reader, terminal);
            }
        }
    }

    /**
     * Reads one line at the prompt and answers the interrupt keys: {@code Ctrl+C} on an empty line
     * prints the hint, {@code Ctrl+D} names the questions that stay open once before it leaves, as
     * {@code exit} does.
     *
     * @return the trimmed line, or {@code null} when the console is to leave
     */
    @Nullable
    String readCommand(LineReader reader, PrintWriter out, String locale) {
        while (running.get()) {
            try {
                // JLine reads `%` in a prompt as its own escape introducer (`%{...%}` is zero-width
                // text): a checkout directory such as `%{repo%}` must reach the screen as typed, so
                // the prompt text is escaped here, where the prompt is built, and never in the
                // catalogue text itself.
                var prompt = ConsolePrompt.format(locale, ConsoleStatusBlock.needsCount(lastStatus.get()),
                                    lifecycle.get(), reconnecting.get(),
                                    OperatorStyle.of(context, reader.getTerminal())).replace("%", "%%");
                var line = reader.readLine(ascii(prompt));
                return line == null ? null : line.trim();
            } catch (UserInterruptException e) {
                InterruptKey.take(reader.getTerminal());
                var partial = e.getPartialLine();
                if (partial == null || partial.isBlank()) {
                    out.println(MessageCatalogue.format(locale, "operator.console.ctrl_c_hint", Map.of()));
                    out.flush();
                } else {
                    // Ctrl+C clears the typed line, and Up brings it back (04-console.adoc#console-keys):
                    // JLine keeps no interrupted line in the history, so the console puts it there.
                    reader.getHistory().add(partial);
                }
            } catch (EndOfFileException _) {
                var handled = handleControlD(out);
                if (handled == null) {
                    return null;
                }
            }
        }
        return null;
    }

    @Nullable
    String handleControlD(PrintWriter out) {
        return leaveConfirmed(out) ? null : "";
    }

    /**
     * Answers {@code exit} and {@code Ctrl+D}, which count together: while questions are open the
     * first of them names what stays open and the console stays, the next one leaves. Without an
     * open question the console is left at once.
     *
     * @param out the console's writer
     * @return whether the console is to be left
     */
    boolean leaveConfirmed(PrintWriter out) {
        if (!hasOpenQuestions() || leaveRequests.getAndIncrement() > 0) {
            return true;
        }
        out.println(MessageCatalogue.format(locale(), "operator.console.exit_open",
                            Map.of(PARAM_COUNT, questionCount())));
        out.flush();
        return false;
    }

    boolean hasOpenQuestions() {
        for (var badge : badges.get()) {
            if (badge.isQuestion()) {
                return true;
            }
        }
        return false;
    }

    int questionCount() {
        int total = 0;
        for (var badge : badges.get()) {
            if (badge.isQuestion()) {
                total += badge.count();
            }
        }
        return total;
    }

    void handleEmptyEnter(PrintWriter out, LineReader reader, Terminal terminal) {
        var locale = locale();
        for (var b : badges.get()) {
            // Enter on the empty prompt takes what the badge offers first (04-console.adoc#prompt):
            // an unfinished onboarding continues where it stopped, the machine's first while it is
            // not complete, then an open project's.
            if (b.kind() == ConsoleBadge.Kind.MACHINE_SETUP) {
                continueOnboarding(out, reader, locale, terminal);
                return;
            }
            // A run without an address (its contract carries no continue link) offers no
            // continuation; EntryFlow.entryId never answers an empty address.
            var pid = b.projectId();
            if (b.kind() == ConsoleBadge.Kind.PROJECT_SETUP && pid != null) {
                continueProjectOnboarding(pid, out, reader, terminal);
                return;
            }
        }
        // Enter on the empty prompt prints the status block of the agreed console design.
        printStatusBlock(out, terminal);
        out.flush();
    }

    /**
     * @param locale the interface locale
     * @return the line reader's completion variables: the typo menu's group headings in the
     *         product's language and headings without a role colour
     */
    static Map<String, Object> completionVariables(String locale) {
        var typoHeading = MessageCatalogue.format(locale, "operator.completion.heading.typo", Map.of());
        var variables = new LinkedHashMap<String, Object>();
        variables.put(LineReader.OTHERS_GROUP_NAME, typoHeading);
        variables.put(LineReader.ORIGINAL_GROUP_NAME, typoHeading);
        variables.put(LineReader.COMPLETION_STYLE_GROUP, "bold");
        variables.put(LineReader.COMPLETION_STYLE_LIST_GROUP, "bold");
        return variables;
    }

    static void setDialogueMode(LineReader reader, boolean dialogue) {
        reader.setVariable(LineReader.DISABLE_HISTORY, dialogue);
        reader.setVariable(LineReader.DISABLE_COMPLETION, dialogue);
    }

    private void continueProjectOnboarding(String address, PrintWriter out, LineReader reader, Terminal terminal) {
        context.useTerminal(terminal);
        try {
            // The address travels as an argument, never through a command line the console would
            // have to quote and parse back: an id with a quote or a backslash reaches the verb as it is.
            // Passing -- ensures that an entry id starting with -- is never read as an option or project selector.
            runOperatorVerb(List.of(PROJECT, SETUP, "--entry", "--", address), out, reader, terminal);
        } finally {
            try {
                context.clearTerminal(terminal);
            } catch (IllegalStateException _) {
                // Scope already cleared
            }
        }
    }

    /**
     * Continues the open onboarding on the empty prompt: the one state dialogue reads the state the
     * runtime reports and follows it ({@code CLI-UC-S-06}).
     *
     * @param out    the console's writer
     * @param reader the console's line reader
     * @param locale the interface locale
     * @param terminal the terminal whose window title carries the badges
     */
    private void continueOnboarding(PrintWriter out, LineReader reader, String locale, Terminal terminal) {
        inDialogue(reader, out, () -> {
            runOnboarding(out, reader, locale, terminal);
            return true;
        });
    }

    private void runOnboarding(PrintWriter out, LineReader reader, String locale, Terminal terminal) {
        try {
            var runtime = context.runtime(true);
            var style = OperatorStyle.of(context, terminal);
            var dialogue = new StateDialogue(new OnboardingSource(runtime, context.gate(), entryFlow.aspects()), out,
                                locale, stateId -> new ChoicePrompt(reader, out, locale, stateId).style(style))
                                .style(style);
            dialogue.run();
        } catch (StartPrompt.StartLeftException | StartPrompt.MissingInputException _) {
            // leaving the dialogue sends nothing; the runtime keeps the state it reports, and the
            // badge still follows whatever the dialogue left behind
        } catch (OperatorRefusedException e) {
            RefusalRenderer.render(out, locale, e, OperatorStyle.of(context, terminal));
            out.flush();
        } catch (IOException _) {
            out.println(MessageCatalogue.format(locale, "onboard.error.no_state", Map.of()));
            out.flush();
        } finally {
            // Every way out of the dialogue ends here, `q` included: the badge and the title never
            // state a step the operator has already left. (PR 275 called this low value; the lane
            // does it rather than answering it: one refresh closes the window either way.)
            refreshSetupBadge(locale, terminal);
        }
    }

    /**
     * Replaces the setup badge and the window title after the dialogue, so a completed onboarding
     * leaves no badge, a stopped one names the step it stopped at, and the title never carries a
     * badge the console no longer has.
     *
     * @param locale   the interface locale
     * @param terminal the terminal whose window title carries the badges
     */
    void refreshSetupBadge(String locale, Terminal terminal) {
        long startNanos = System.nanoTime();
        try {
            if (!badgeRefreshLock.tryLock(refreshBound.toNanos(), TimeUnit.NANOSECONDS)) {
                return;
            }
        } catch (InterruptedException _) {
            Thread.currentThread().interrupt();
            return;
        }
        try {
            long remainingNanos = refreshBound.toNanos() - (System.nanoTime() - startNanos);
            if (remainingNanos <= 0) {
                return;
            }
            var bound = Duration.ofNanos(remainingNanos);
            // Never starts the runtime: a refresh after `runtime stop` must not start it again.
            var runtime = context.runtime(false);
            var status = EntryFlow.bounded(() -> StatusCommand.fetch(runtime), bound, "status-read");

            remainingNanos = refreshBound.toNanos() - (System.nanoTime() - startNanos);
            List<ConsoleBadge> projectBadges = remainingNanos > 0
                                ? fetchProjectBadgesSafe(locale, runtime, Duration.ofNanos(remainingNanos))
                                : previousProjectBadges();
            badges.set(List.copyOf(EntryFlow.consoleBadges(locale, status, projectBadges, machineSteps)));
            lastStatus.set(status);
            lifecycle.set(lifecycleOf(status));
            readStatusExtras(startNanos, runtime);
        } catch (IOException _) {
            // the badge keeps what the entry flow reported
            return;
        } finally {
            badgeRefreshLock.unlock();
        }
        updateWindowTitle(terminal);
    }

    private void dispatchCommand(String line, PrintWriter out, LineReader reader, Terminal terminal) {
        var locale = locale();
        var parts = line.split("\\s+");
        var verb = parts[0];

        if (verb.matches("\\d+")) {
            out.println(MessageCatalogue.format(locale, "operator.console.number_not_a_command",
                                Map.of("input", verb)));
            out.flush();
            return;
        }

        // `/` at the prompt opens the find field (shared/needs-and-find.adoc#terminal): the text
        // after it, or what the field takes, is the verb `find`'s text. `/` is free at the prompt
        // and is no verb of its own; inside the overview it stays the list filter.
        if (line.startsWith("/")) {
            openFind(line.substring(1).strip(), out, reader, terminal);
            return;
        }

        // `tui` is the alias of `plans`; `!` is the alias of `needs`. The rewrite keeps trailing arguments.
        String command = line;
        if ("tui".equals(verb)) {
            command = PLANS + line.substring(verb.length());
        } else if ("!".equals(verb)) {
            command = NEEDS + line.substring(verb.length());
        }
        if (OperatorActs.isAct(line) && !checkAct(out, verb, terminal)) {
            return;
        }
        var resolved = resolveNumberedArgument(command, out, terminal);
        if (resolved == null) {
            return;
        }
        command = resolved;
        switch (verb) {
            case "help" -> printHelp(out, parts, terminal);
            case "web" -> handleWebCommand(command, out, parts, reader, terminal);
            default -> runOperatorVerb(command, out, reader, terminal);
        }
        out.flush();
    }

    /**
     * Resolves a number typed after {@code answer}, {@code plan} or {@code plan resolve} against
     * the needs list printed last in this console session: an unchanged list substitutes the id,
     * a changed list is refused with the three texts and printed again, and a number without a
     * list in this session is refused the same way over a fresh print.
     *
     * @param line     the command line as typed
     * @param out      the console's writer
     * @param terminal the console's terminal
     * @return the line to run, the original line when no number was addressed, or {@code null}
     *         when the verb was refused and handled here
     */
    @Nullable
    String resolveNumberedArgument(String line, PrintWriter out, Terminal terminal) {
        List<String> args = parseArgs(line);
        if (args.isEmpty()) {
            return line;
        }
        int index = numberedArgumentIndex(args);
        if (index < 0) {
            return line;
        }
        Integer number = parsePositiveNumber(args.get(index));
        if (number == null) {
            return line;
        }
        var session = context.needsListSession();
        return resolveNumber(session.snapshot(), number, args, index, out, terminal);
    }

    private static @Nullable Integer parsePositiveNumber(String text) {
        try {
            int number = Integer.parseInt(text);
            return number > 0 ? number : null;
        } catch (NumberFormatException _) {
            return null;
        }
    }

    private @Nullable String resolveNumber(NeedsListSession.@Nullable Snapshot snapshot,
                        int number, List<String> args, int index, PrintWriter out,
                        Terminal terminal) {
        if (snapshot == null) {
            return refuseStaleAndReprint(null, null, number, out, terminal);
        }
        var live = readLiveNeeds(snapshot.page(), snapshot.all());
        if (live == null) {
            return refuseUnreadable(out, terminal);
        }
        if (context.needsListSession().isStale(live)) {
            return refuseStaleAndReprint(snapshot, live, number, out, terminal);
        }
        var entry = snapshot.entry(number);
        if (entry == null) {
            return joinArgs(args);
        }
        var item = entry.item();
        if (ANSWER.equals(args.getFirst())) {
            var derived = OverviewFormatting.needsItemCommand(item);
            if (derived.size() < 2 || !ANSWER.equals(derived.getFirst())) {
                return joinArgs(args);
            }
            args.set(index, derived.get(1));
        } else {
            var planId = item.plan() != null && !item.plan().id().isBlank()
                                ? item.plan().id()
                                : NeedsListSession.idOf(item);
            if (planId.isBlank()) {
                return joinArgs(args);
            }
            args.set(index, planId);
        }
        return joinArgs(args);
    }

    private static int numberedArgumentIndex(List<String> args) {
        var verb = args.getFirst();
        if (ANSWER.equals(verb)) {
            return numberedPositional(args, positionalAfterOptions(args, 1, ANSWER_VALUE_OPTIONS));
        }
        if ("plan".equals(verb)) {
            int index = positionalAfterOptions(args, 1, PLAN_VALUE_OPTIONS);
            if (index >= 0 && index < args.size() && "resolve".equals(args.get(index))) {
                index = positionalAfterOptions(args, index + 1, RESOLVE_VALUE_OPTIONS);
            }
            return numberedPositional(args, index);
        }
        return -1;
    }

    private static int numberedPositional(List<String> args, int index) {
        return index >= 0 && index < args.size() && isNumber(args.get(index)) ? index : -1;
    }

    private static int positionalAfterOptions(List<String> args, int start, Set<String> valueOptions) {
        int index = start;
        while (index < args.size()) {
            var token = args.get(index);
            if ("--".equals(token)) {
                return index + 1;
            }
            if (!token.startsWith("-")) {
                return index;
            }
            if (!token.contains("=") && valueOptions.contains(token)) {
                index += 2;
            } else {
                index++;
            }
        }
        return -1;
    }

    private static boolean isNumber(String text) {
        if (text.isEmpty()) {
            return false;
        }
        for (int i = 0; i < text.length(); i++) {
            if (!Character.isDigit(text.charAt(i))) {
                return false;
            }
        }
        return true;
    }

    private static String joinArgs(List<String> args) {
        var line = new StringBuilder();
        for (var arg : args) {
            if (!line.isEmpty()) {
                line.append(' ');
            }
            if (arg.isEmpty() || arg.chars().anyMatch(c -> Character.isWhitespace(c) || c == '"' || c == '\\')) {
                line.append('"').append(arg.replace("\\", "\\\\").replace("\"", "\\\"")).append('"');
            } else {
                line.append(arg);
            }
        }
        return line.toString();
    }

    private @Nullable String refuseStaleAndReprint(NeedsListSession.@Nullable Snapshot snapshot,
                        @Nullable List<NeedsOperatorItem> live, int number,
                        PrintWriter out, Terminal terminal) {
        var locale = locale();
        var style = OperatorStyle.of(context, terminal);
        int changed = snapshot == null || live == null ? 0 : context.needsListSession().changedCount(live);
        out.println(style.paint(Style.Role.DANGER,
                            Glyphs.CROSS + " " + MessageCatalogue.format(locale, "operator.needs.stale.title", Map.of())));
        if (snapshot == null) {
            out.println("  " + MessageCatalogue.format(locale, "operator.needs.stale.none", Map.of()));
        } else {
            out.println("  " + MessageCatalogue.format(locale, "operator.needs.stale.cause",
                                Map.of(PARAM_COUNT, changed, "time", snapshot.printedAt().format(TIME_FORMATTER))));
        }
        var entry = snapshot == null ? null : snapshot.entry(number);
        var id = entry != null ? NeedsListSession.idOf(entry.item()) : "";
        if (id.isBlank()) {
            id = MessageCatalogue.format(locale, UNKNOWN, Map.of());
        }
        var reprint = reprintNeeds(snapshot);
        if (reprint == null) {
            out.println("  " + MessageCatalogue.format(locale, STALE_UNREADABLE, Map.of()));
        } else {
            out.println("  " + style.paint(Style.Role.RUNNING,
                                Glyphs.ARROW_RIGHT + " " + MessageCatalogue.format(locale, "operator.needs.stale.fix",
                                                    Map.of("id", id))));
            out.print(reprint);
        }
        out.flush();
        return null;
    }

    private @Nullable String reprintNeeds(NeedsListSession.@Nullable Snapshot snapshot) {
        var command = new NeedsCommand(context);
        command.json = false;
        if (snapshot != null && snapshot.all()) {
            command.all = true;
        } else if (snapshot != null && snapshot.page() > 1) {
            command.page = snapshot.page();
        }
        var buffer = new StringWriter();
        var writer = new PrintWriter(buffer);
        var deadlineNanos = System.nanoTime() + refreshBound.toNanos();
        try {
            var runtime = context.runtime(false);
            command.executeNeeds(request -> {
                long remainingNanos = deadlineNanos - System.nanoTime();
                if (remainingNanos <= 0) {
                    throw new IOException("needs reprint deadline exceeded");
                }
                return EntryFlow.bounded(() -> runtime.send(request), Duration.ofNanos(remainingNanos),
                                    "needs-reprint");
            }, writer, locale());
            writer.flush();
            return buffer.toString();
        } catch (IOException _) {
            return null;
        }
    }

    private @Nullable String refuseUnreadable(PrintWriter out, Terminal terminal) {
        var locale = locale();
        var style = OperatorStyle.of(context, terminal);
        out.println(style.paint(Style.Role.DANGER,
                            Glyphs.CROSS + " " + MessageCatalogue.format(locale, "operator.needs.stale.title", Map.of())));
        out.println("  " + MessageCatalogue.format(locale, STALE_UNREADABLE, Map.of()));
        out.flush();
        return null;
    }

    private @Nullable List<NeedsOperatorItem> readLiveNeeds(int page, boolean all) {
        try {
            return EntryFlow.bounded(() -> readLiveNeedsNow(page, all), refreshBound, "needs-validation");
        } catch (IOException _) {
            return null;
        }
    }

    private @Nullable List<NeedsOperatorItem> readLiveNeedsNow(int page, boolean all) throws IOException {
        var runtime = context.runtime(false);
        var items = new ArrayList<NeedsOperatorItem>();
        int current = all ? 1 : page;
        NeedsOperatorPage result;
        do {
            var path = current <= 1 ? MachineApiPaths.NEEDS_OPERATOR
                                : MachineApiPaths.NEEDS_OPERATOR + "?page=" + current;
            var response = runtime.send(HttpRequest.get(path));
            if (response.status() != 200) {
                return null;
            }
            result = NeedsOperatorPage.fromJson(response.bodyText());
            items.addAll(result.items());
            current++;
        } while (all && result.hasOlder() && !result.items().isEmpty() && current <= result.totalPages());
        return List.copyOf(items);
    }

    /**
     * Runs the console's {@code /} field: the text already typed after the slash, or the field the
     * prompt opens, plus the verb {@code find} (shared/needs-and-find.adoc#terminal).
     *
     * <p>{@code Esc} at the field returns to the prompt with nothing sent, and an empty text is
     * refused with the catalogue's own text, never with a usage line: the operator typed a name,
     * not a syntax.
     *
     * @param text     the text typed after the slash, empty when the field is to open
     * @param out      the console's writer
     * @param reader   the console's line reader, which draws the field
     * @param terminal the terminal the console owns
     */
    private void openFind(String text, PrintWriter out, LineReader reader, Terminal terminal) {
        var locale = locale();
        var query = text;
        if (query.isEmpty()) {
            out.println(MessageCatalogue.format(locale, "overview.find.title", Map.of()));
            out.flush();
            query = inDialogue(reader, out, () -> FindCommand.readField(reader, context.environment(),
                                MessageCatalogue.format(locale, "overview.find.hint", Map.of())
                                                    + StartPrompt.SUFFIX));
            if (query == null) {
                // Esc leaves the field: nothing is sent, and the console draws its prompt again.
                return;
            }
        }
        if (query.isBlank()) {
            out.println(MessageCatalogue.format(locale, "overview.find.no_text", Map.of()));
            out.flush();
            return;
        }
        // `--` ends the options: the typed text is a name, so one that starts with `-` is never read
        // as an option or as the project selector.
        runOperatorVerb(List.of("find", "--", query), out, reader, terminal);
    }

    /**
     * Checks the operator gate for one act the console is about to dispatch (PM-SEC-3). The console
     * is entered without the gate, so the act is where the refusal belongs: the operator reads why
     * the act is refused and the console stays open.
     *
     * @param out      the console's writer
     * @param act      the verb the operator typed
     * @param terminal the active console terminal, or {@code null}
     * @return {@code true} when the act may run
     */
    private boolean checkAct(PrintWriter out, String act, @Nullable Terminal terminal) {
        try {
            context.gate().verify();
            return true;
        } catch (OperatorSecurityException e) {
            var refusalKey = e.refusalKey();
            if (refusalKey != null) {
                var params = new LinkedHashMap<String, Object>(e.refusalParams());
                params.put("act", act);
                RefusalRenderer.renderParts(out, locale(), OperatorStyle.of(context, terminal), refusalKey, params);
            } else {
                out.println(e.getMessage());
                out.flush();
            }
            return false;
        }
    }

    /**
     * Runs one operator verb of the console, with the project selector in front of it.
     *
     * <p>A full-screen verb draws on the console's own terminal: the terminal is scoped on the
     * context, so the nested command never opens a second JLine terminal (which would fall back to
     * a dumb 0&times;0 terminal and refuse the view). While the view is open the notice buffer holds
     * what the runtime pushes; leaving it prints one coalesced meanwhile line. {@code --json} and a
     * terminal that cannot open the view run without the notice hold.
     *
     * @param line     the command line to run
     * @param out      the console's writer
     * @param reader   the line reader
     * @param terminal the terminal the console owns
     */
    private void runOperatorVerb(String line, PrintWriter out, LineReader reader, Terminal terminal) {
        runOperatorVerb(parseArgs(line), out, reader, terminal);
    }

    private void runOperatorVerb(List<String> args, PrintWriter out, LineReader reader, Terminal terminal) {
        inDialogue(reader, out, () -> {
            executeOperatorVerb(args, out, reader, terminal);
            return true;
        });
    }

    /**
     * What a line dialogue of the console does between its first prompt and its end.
     *
     * @param <T> what the dialogue answers
     * @param <X> the failure the dialogue may end with
     */
    @FunctionalInterface
    interface Dialogue<T extends @Nullable Object, X extends Exception> {

        /**
         * @return what the dialogue answers
         * @throws X when the dialogue fails
         */
        T run() throws X;
    }

    /**
     * Runs one line dialogue of the console: every read the console starts goes through here. While
     * it runs, the line reader keeps no history and completes nothing, and what the event stream
     * would print is held ({@link ConsoleNoticeHold}); however the dialogue ends, also by an
     * exception or {@code Ctrl+C}, what was held is printed, so it stands above the next prompt, and
     * the key of a {@code Ctrl+C} that left the dialogue is taken from the input ({@link InterruptKey}).
     *
     * @param <T>      what the dialogue answers
     * @param <X>      the failure the dialogue may end with
     * @param reader   the console's line reader
     * @param out      the console's writer, which prints what was held
     * @param dialogue the dialogue
     * @return what the dialogue answers
     * @throws X when the dialogue fails
     */
    <T extends @Nullable Object, X extends Exception> T inDialogue(LineReader reader, PrintWriter out,
                        Dialogue<T, X> dialogue) throws X {
        setDialogueMode(reader, true);
        noticeHold.enter();
        try {
            return dialogue.run();
        } finally {
            // A dialogue left with Ctrl+C can leave the key in the input; the prompt that reads next
            // would take it for a second one and print its own hint.
            InterruptKey.take(reader.getTerminal());
            noticeHold.leave(locale(), out::println);
            out.flush();
            setDialogueMode(reader, noticeHold.isActive());
        }
    }

    private void executeOperatorVerb(List<String> args, PrintWriter out, LineReader reader, Terminal terminal) {
        var selection = ProjectSelector.rewrite(context, out, out, args.toArray(String[]::new), reader);
        if (!selection.proceed()) {
            return;
        }
        var effective = selection.args().toArray(String[]::new);
        if (!isFullScreenVerb(effective)) {
            context.useTerminal(terminal);
            try {
                PmOperator.execute(context, out, out, effective);
            } finally {
                try {
                    context.clearTerminal(terminal);
                } catch (IllegalStateException _) {
                    // Scope already cleared
                }
            }
            // A verb can change what waits (a project setup advances, an onboarding completes):
            // the badge and the title follow what the runtime says after it, not before it.
            refreshSetupBadge(locale(), terminal);
            return;
        }
        var json = PmOperator.machineReadable(effective);
        var hold = !json
                            && TuiScreenDriver.availability(context, terminal,
                            TuiLayout.needed(TuiLayout.View.OVERVIEW)).available();
        context.useTerminal(terminal);
        if (hold) {
            enterFullScreen();
        }
        try {
            PmOperator.execute(context, out, out, effective);
        } finally {
            if (hold) {
                leaveFullScreen(out);
            }
            try {
                context.clearTerminal(terminal);
            } catch (IllegalStateException _) {
                // Scope already cleared
            }
            // A view's acts can change what waits too: the prompt and the title are rebuilt from
            // the state the runtime reports once the view is gone.
            refreshSetupBadge(locale(), terminal);
            out.flush();
        }
    }

    private static boolean isFullScreenVerb(String[] args) {
        return args.length > 0 && FULL_SCREEN_VERBS.contains(args[0]);
    }

    /**
     * Runs {@code web}: {@code qr}, {@code copy ssh} and {@code pair} are the console's own, every
     * other form is the verb, run as every verb of the console is — from the typed line, on the
     * console's terminal.
     */
    private void handleWebCommand(String line, PrintWriter out, String[] parts, LineReader reader,
                        Terminal terminal) {
        if (parts.length == 1) {
            out.println(MessageCatalogue.format(locale(), "operator.web.ways_in", Map.of()));
            out.flush();
            return;
        }
        if (parts.length >= 2 && "qr".equals(parts[1])) {
            printWebQr(out);
            return;
        }
        if (parts.length >= 3 && "copy".equals(parts[1]) && "ssh".equals(parts[2])) {
            copySshCommand(out, terminal);
            return;
        }
        if (parts.length >= 2 && "pair".equals(parts[1])) {
            issueNewPairingCode(out);
            return;
        }
        runOperatorVerb(line, out, reader, terminal);
    }

    private void printWebQr(PrintWriter out) {
        var url = activePairingUrl != null ? activePairingUrl : "http://127.0.0.1:" + webPort;
        var validUntil = LocalTime.now(ZoneId.systemDefault()).plusMinutes(10).format(TIME_FORMATTER);
        var sideLines = new ArrayList<String>();
        sideLines.add(url);
        if (activePairingCode != null) {
            sideLines.add(MessageCatalogue.format(locale(), "operator.web.code_valid_until",
                                Map.of("code", activePairingCode, "time", validUntil)));
        }
        out.println(QrCodeRenderer.render(url, sideLines,
                            Glyphs.asciiMode(context.clientEnvironment().buildEnvironment())));
    }

    /**
     * @param text the prompt text
     * @return the text rendered through the ASCII table when the locale is not UTF-8, so a prompt
     *         JLine writes itself carries no byte above {@code 0x7F}
     */
    private String ascii(String text) {
        return Glyphs.asciiMode(context.clientEnvironment().buildEnvironment()) ? Glyphs.ascii(text) : text;
    }

    private void copySshCommand(PrintWriter out, Terminal terminal) {
        var user = context.environment().getOrDefault("USER", System.getProperty("user.name", "user"));
        var host = getHostname();
        var sshCmd = MessageCatalogue.format(locale(), "operator.entry.ssh_command",
                            Map.of("port", webPort, "user", user, "host", host)).strip();
        if (TerminalCapability.forEnvironment(context.isInteractiveTerminal(), context.environment(),
                            terminal.getType()).oscEnabled()) {
            // ANSI OSC 52 clipboard escape sequence
            var base64 = Base64.getEncoder().encodeToString(sshCmd.getBytes(StandardCharsets.UTF_8));
            out.print("\033]52;c;" + base64 + "\007");
        } else {
            // The clipboard is unreachable on the degraded rule: print the command for copying.
            out.println(sshCmd);
        }
        out.flush();
        out.println(MessageCatalogue.format(locale(), "operator.console.copy_done", Map.of()));
    }

    private void issueNewPairingCode(PrintWriter out) {
        var locale = locale();
        try {
            var pairing = new EntryFlow(context).issuePairingCode(context.runtime(true), webPort);
            activePairingCode = pairing.code();
            activePairingUrl = pairing.url();
            var validUntil = LocalTime.now(ZoneId.systemDefault()).plusMinutes(10).format(TIME_FORMATTER);
            out.println(MessageCatalogue.format(locale, "operator.console.new_code",
                                Map.of("code", pairing.code(), "time", validUntil)));
            out.println(MessageCatalogue.format(locale, "operator.console.url_indent",
                                Map.of("url", pairing.url())));
        } catch (IOException e) {
            out.println(MessageCatalogue.format(locale, "operator.console.code_failed",
                                Map.of(PARAM_REASON,
                                                    TerminalSanitizer.sanitize(OperatorRefusedException.screenText(e, locale)))));
        }
    }

    private void printHelp(PrintWriter out, String[] parts, @Nullable Terminal terminal) {
        var locale = locale();
        if (parts.length >= 2) {
            printVerbUsage(out, parts[1]);
            return;
        }
        var width = helpWidth(terminal);
        out.println(MessageCatalogue.format(locale, "operator.console.help.title", Map.of()));
        for (var line : MessageCatalogue.format(locale, "operator.console.help.body", Map.of()).split("\n", -1)) {
            printWrapped(out, line, width);
        }
        printWrapped(out, OperatorVerbs.helpMore(locale), width);
        printWrapped(out, MessageCatalogue.format(locale, "operator.help.designer", Map.of()), width);
    }

    private static int helpWidth(@Nullable Terminal terminal) {
        var columns = terminal != null ? terminal.getColumns() : 0;
        return columns > 4 ? columns - 2 : HELP_WIDTH;
    }

    /**
     * Prints one verb's own usage, the text {@code pm-operator <verb> --help} prints: the registered
     * subcommand with the operator's texts, never a sentence about a {@code --help} the verb has no
     * option for ({@code doc/design/terminal-client/01-commands.adoc:141}). A word the program does
     * not register is answered with the console's own refusal.
     *
     * @param out  the console's writer
     * @param verb the word the operator typed after {@code help}
     */
    private void printVerbUsage(PrintWriter out, String verb) {
        var locale = locale();
        if ("exit".equals(verb) || "tui".equals(verb) || "help".equals(verb)) {
            out.println(MessageCatalogue.format(locale, "operator.console.help." + verb, Map.of()));
            return;
        }
        if (!OperatorVerbs.registered().contains(verb)) {
            out.println(MessageCatalogue.format(locale, "operator.console.not_a_command", Map.of("input", verb)));
            return;
        }
        PmOperator.rootCommandLine(context, out, out).getSubcommands().get(verb).usage(out);
    }

    /**
     * Prints a line of text wrapped at its words to the terminal's width, so that a narrow terminal
     * prints it without cutting a word at the edge
     * ({@code doc/design/terminal-client/04-console.adoc#prompt}).
     *
     * @param out   the console's writer
     * @param text  the line to print
     * @param width the widest line in cells
     */
    private static void printWrapped(PrintWriter out, String text, int width) {
        if (text.isBlank()) {
            out.println();
            return;
        }
        int indentEnd = 0;
        while (indentEnd < text.length() && text.charAt(indentEnd) == ' ') {
            indentEnd++;
        }
        var continuation = continuationPrefix(text, indentEnd);
        var rest = text;
        while (TuiLayout.displayWidth(rest) > width) {
            int cut = lastBreak(rest, width);
            if (cut <= continuation.length()) {
                break;
            }
            out.println(rest.substring(0, cut).stripTrailing());
            rest = continuation + rest.substring(cut).stripLeading();
        }
        out.println(rest);
    }

    private static String continuationPrefix(String text, int indentEnd) {
        var indent = text.substring(0, indentEnd);
        int i = indentEnd;
        while (i < text.length() - 1) {
            if (text.charAt(i) == ' ' && text.charAt(i + 1) == ' ') {
                while (i < text.length() && text.charAt(i) == ' ') {
                    i++;
                }
                return text.substring(0, i);
            }
            i++;
        }
        return indent;
    }

    /**
     * @param text  the line to break
     * @param width the widest line in cells
     * @return the index after the last blank fitting into the width, or the text's end
     */
    private static int lastBreak(String text, int width) {
        int cut = 0;
        for (int i = 1; i < text.length(); i++) {
            if (text.charAt(i) == ' ' && TuiLayout.displayWidth(text.substring(0, i)) <= width) {
                cut = i;
            }
        }
        return cut;
    }

    /**
     * Starts the event stream the console follows, on a daemon thread.
     *
     * @param reader   the console's line reader the events act on
     * @param terminal the terminal whose window title carries the badges
     * @return the thread, so the caller can stop and join it
     */
    Thread startEventListener(LineReader reader, Terminal terminal) {
        var thread = new Thread(() -> {
            while (running.get()) {
                if (!followEventStream(reader, terminal)) {
                    return;
                }
            }
        }, "pm-console-sse");
        thread.setDaemon(true);
        thread.start();
        startResyncLoop(terminal);
        return thread;
    }

    private void startResyncLoop(Terminal terminal) {
        var thread = new Thread(() -> {
            while (running.get()) {
                try {
                    Thread.sleep(RESYNC_RETRY_MILLIS);
                } catch (InterruptedException _) {
                    Thread.currentThread().interrupt();
                    return;
                }
                if (running.get() && resyncPending.get()) {
                    refreshBadges(terminal);
                }
            }
        }, "pm-console-resync");
        thread.setDaemon(true);
        resyncThread.set(thread);
        thread.start();
    }

    /**
     * Follows the event stream until it ends or the console leaves.
     *
     * @param reader          the console's line reader the events act on
     * @param terminal        the terminal whose window title carries the badges
     * @return {@code true} when the console may follow the stream again, {@code false} when it
     *         leaves
     */
    private boolean followEventStream(LineReader reader, Terminal terminal) {
        var request = HttpRequest.get("/api/v1/events");
        if (lastEventId != null && !lastEventId.isBlank()) {
            request = request.withHeader("Last-Event-ID", lastEventId);
        }
        try (var exchange = context.runtime(false).open(request)) {
            if (exchange.status() != 200 || !exchange.isEventStream()) {
                throw new IOException("event stream refused (HTTP " + exchange.status() + ")");
            }
            // A stream may have missed every event held before it opened — including answers given
            // while it was unreachable, and the first connection's own: read the state now.
            if (!running.get()) {
                return false;
            }
            refreshBadges(terminal);
            var wasReconnecting = reconnecting.getAndSet(false);
            reconnectAttempts = 0;
            if (wasReconnecting && running.get()) {
                printReconnected(reader);
            }
            var sseReader = exchange.events();
            try {
                followStream(sseReader, reader);
            } finally {
                var streamRetry = sseReader.retryMillis();
                if (streamRetry > 0) {
                    namedRetryMillis = streamRetry;
                }
            }
            return reconnectDelay(reader, null, namedRetryMillis);
        } catch (IOException e) {
            var reason = e.getMessage() != null && !e.getMessage().isBlank()
                                ? e.getMessage() : e.getClass().getSimpleName();
            return reconnectDelay(reader, reason, namedRetryMillis);
        }
    }

    private void followStream(SseReader sseReader, LineReader reader) throws IOException {
        SseEvent event;
        while (running.get() && (event = sseReader.next()) != null) {
            applyStreamEvent(event, reader);
        }
    }

    private void applyStreamEvent(SseEvent event, LineReader reader) {
        var previousEventId = lastEventId;
        handleSseEvent(event, reader);
        if (!resyncPending.get() && event.id() != null) {
            // An empty id clears the cursor; the request guard omits an empty Last-Event-ID header.
            lastEventId = event.id();
        } else {
            // The cursor only advances while a state read has succeeded, so a failed replay reset
            // cannot be resumed past by later events that inherit its id.
            lastEventId = previousEventId;
        }
    }

    /**
     * Prints the reconnect line above the prompt once the event stream is back.
     *
     * @param reader the line reader the line is printed above
     */
    void printReconnected(LineReader reader) {
        var status = lastStatus.get();
        var version = JsonTree.string(status, PARAM_VERSION);
        var time = LocalTime.now(ZoneId.systemDefault()).format(TIME_FORMATTER);
        var questions = countKinds(status, NeedsOperatorKind.DECISION,
                            NeedsOperatorKind.WAIVER);
        var line = MessageCatalogue.format(locale(), "operator.console.connection.back", Map.of(
                            PARAM_VERSION, version != null && !version.isBlank()
                                                ? TerminalSanitizer.sanitizeLine(version)
                                                : MessageCatalogue.format(locale(), UNKNOWN, Map.of()),
                            "time", time, "questions", questions, PLANS, runningPlans.get()));
        printOwnLines(reader, List.of(line));
    }

    void printAboveIfOpen(LineReader reader, String line) {
        if (!running.get()) {
            return;
        }
        try {
            reader.printAbove(ascii(line));
        } catch (IllegalStateException exception) {
            if (running.get()) {
                throw exception;
            }
        }
    }

    private static int countKinds(@Nullable Map<String, Object> status,
                        NeedsOperatorKind... kinds) {
        if (status == null || !(status.get("needs_operator") instanceof Map<?, ?> needs)) {
            return 0;
        }
        var wanted = Set.of(kinds);
        int total = 0;
        for (var entry : needs.entrySet()) {
            var kind = NeedsOperatorKind.fromWireOrOther(String.valueOf(entry.getKey()));
            if (wanted.contains(kind)) {
                total += ConsoleNotice.wholeCount(entry.getValue());
            }
        }
        return total;
    }

    /**
     * Waits out the back-off before the next connection, reporting the loss once above the prompt.
     *
     * @param reader      the line reader the lost-connection line is printed above
     * @param reason      the reason the connection failed, or {@code null} when the stream ended
     * @param retryMillis the delay the runtime named in a {@code retry:} field, {@code 0} for none
     * @return {@code true} while the console still runs, {@code false} when it leaves
     */
    private boolean reconnectDelay(LineReader reader, @Nullable String reason, long retryMillis) {
        if (!running.get()) {
            return false;
        }
        printConnectionLost(reader, reason);
        reconnectAttempts++;
        var delay = reconnectDelayMillis(reconnectAttempts, retryMillis,
                            ThreadLocalRandom.current());
        try {
            Thread.sleep(delay);
            return true;
        } catch (InterruptedException _) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    /**
     * Reports the lost connection once, above the prompt, until the stream is back.
     *
     * @param reader the line reader the line is printed above
     * @param reason the reason the connection failed, or {@code null} when the stream ended
     */
    void printConnectionLost(LineReader reader, @Nullable String reason) {
        if (!reconnecting.getAndSet(true)) {
            var text = MessageCatalogue.format(locale(), "operator.console.connection.lost", Map.of(
                                PARAM_REASON, reason != null && !reason.isBlank()
                                                    ? TerminalSanitizer.sanitizeLine(reason)
                                                    : MessageCatalogue.format(locale(), UNKNOWN, Map.of())));
            printOwnLines(reader, List.of(text));
        }
    }

    /**
     * Computes the wait before the next reconnection attempt: the runtime's own retry delay or one
     * second, doubled up to thirty seconds per consecutive failure, plus up to a quarter of jitter.
     *
     * @param attempt     the consecutive failure count, starting at 1
     * @param retryMillis the delay the runtime named, or {@code 0} for none
     * @param random      the source of the jitter
     * @return the delay in milliseconds
     */
    static long reconnectDelayMillis(int attempt, long retryMillis, Random random) {
        long base = retryMillis > 0 ? Math.min(retryMillis, 30_000L) : 1000L;
        int shift = Math.clamp(attempt - 1L, 0, 5);
        long delay = Math.min(30_000L, base << shift);
        long jitter = random.nextLong(Math.max(1L, delay / 4 + 1));
        return delay + jitter;
    }

    /**
     * Applies one event of the stream: data that is no JSON object (empty, malformed, or another
     * value) is dropped, and the stream goes on.
     *
     * @param event  the event as the stream delivered it
     * @param reader the line reader the notices are printed above
     */
    void handleSseEvent(SseEvent event, LineReader reader) {
        Map<String, Object> eventMap;
        try {
            eventMap = JsonTree.asObject(JsonTree.parse(event.data()));
        } catch (IOException _) {
            // empty or invalid json in the event stream: drop this event, keep the stream
            return;
        }
        if (eventMap != null) {
            applyConsoleEvent(event.event(), eventMap, reader);
        }
    }

    /**
     * Applies one parsed console event: the arrival notices, and the pairing events the entry
     * follows ({@code device.paired} with a fresh code, the legacy {@code paired}/{@code fresh_code}
     * notices).
     *
     * @param eventName the SSE event name, or {@code null}
     * @param eventMap  the parsed event payload
     * @param reader    the line reader the notices are printed above
     */
    void applyConsoleEvent(@Nullable String eventName, Map<String, Object> eventMap, LineReader reader) {
        var locale = locale();
        var style = OperatorStyle.of(context, reader.getTerminal());
        if (RESET_EVENT.equals(eventName)) {
            resyncPending.set(true);
        }
        var notices = noticesOf(locale, eventName, eventMap, style);
        printNotices(notices, eventMap, reader);
        if (resyncPending.get() || !notices.isEmpty() || changesWaitingItems(eventName)
                            || REPORT_READ_EVENT.equals(eventName)
                            || NeedsOperatorNotices.isNeedsOperatorChanged(eventName, eventMap)
                            || isRuntimeLifecycleEvent(eventName)) {
            refreshBadges(reader.getTerminal());
        }
        var name = eventName != null ? eventName : "";
        handlePairingEvent(name, notices.isEmpty() ? "" : notices.getFirst().kind(),
                            ConsoleNotice.payloadOf(eventMap), locale, style, reader);
    }

    private void printNotices(List<NeedsOperatorNotices.Notice> notices,
                        Map<String, Object> eventMap, LineReader reader) {
        for (var notice : notices) {
            var category = categoryOf(notice.kind());
            if (!noticeBuffer.hold(category, countOf(eventMap, category))) {
                noticeHold.offer(ConsoleNoticeHold.Held.notice(notice.text(), itemOf(notice, eventMap)),
                                    line -> printAboveIfOpen(reader, line));
            }
            notifyOperator(reader.getTerminal(), notice.kind(), eventMap, notice.place());
        }
    }

    /**
     * @param notice   the notice
     * @param eventMap the event that raised it
     * @return the question or waiver request the notice is about, by its scope and id, or
     *         {@code null} for a notice a dialogue's own answer cannot concern
     */
    private static ConsoleNoticeHold.@Nullable Item itemOf(NeedsOperatorNotices.Notice notice,
                        Map<String, Object> eventMap) {
        var kind = notice.kind();
        return KIND_QUESTION.equals(kind) || KIND_WAIVER.equals(kind) ? ConsoleNotice.decisionItemOf(eventMap) : null;
    }

    private void handlePairingEvent(String name, String type, Map<String, Object> payload, String locale,
                        Style style, LineReader reader) {
        if ("device.paired".equals(name)) {
            // A legacy paired notice above already named the device; the line is printed once.
            if (!"paired".equals(type)) {
                var label = JsonTree.string(payload, "label");
                printOwnLinesOrBuffer(reader, List.of(ConsoleNotice.formatPairedNotice(locale,
                                    label != null && !label.isBlank()
                                                        ? label
                                                        : MessageCatalogue.format(locale, UNKNOWN, Map.of()),
                                    style)));
            }
            issueFreshCodeAbove(reader);
        } else if ("fresh_code".equals(type)) {
            activePairingCode = JsonTree.string(payload, "code");
            activePairingUrl = JsonTree.string(payload, "url");
        }
    }

    /**
     * The notices one event raises: the single notice of an event that announces one thing itself,
     * or one notice per item a {@code needs_operator} change adds of a kind no other event announces.
     *
     * @param locale    the interface locale
     * @param eventName the SSE event name, or {@code null}
     * @param eventMap  the parsed event payload
     * @return the notices, empty when the event raises none
     */
    private List<NeedsOperatorNotices.Notice> noticesOf(String locale, @Nullable String eventName,
                        Map<String, Object> eventMap, Style style) {
        var notice = ConsoleNotice.fromEventMap(locale, eventName, eventMap, style);
        if (notice != null) {
            var kind = ConsoleNotice.noticeKindOf(eventName, eventMap);
            return List.of(new NeedsOperatorNotices.Notice(kind != null ? kind.notice() : "",
                                notice, ConsoleNotice.scopeOf(eventMap)));
        }
        return needsNotices.noticesOf(locale, eventName, eventMap, style);
    }

    /**
     * Rebuilds the prompt badges from the runtime's {@code needs_operator} summary after an event,
     * so a question answered in the web app leaves the badge at once (04-console.adoc#prompt). The
     * counts stay the runtime's; the client never counts them itself.
     *
     * <p>JLine offers no way to replace the prompt of a line that is already being read, so the
     * prompt shows the refreshed needs count at its next draw; the window title, which carries
     * the refreshed badges, is updated here and now.
     *
     * @param terminal the terminal whose window title carries the badges
     */
    void refreshBadges(Terminal terminal) {
        if (!refreshBadgesNow(terminal)) {
            resyncPending.set(true);
        }
    }

    private boolean refreshBadgesNow(Terminal terminal) {
        long startNanos = System.nanoTime();
        try {
            if (!badgeRefreshLock.tryLock(refreshBound.toNanos(), TimeUnit.NANOSECONDS)) {
                return false;
            }
        } catch (InterruptedException _) {
            Thread.currentThread().interrupt();
            return false;
        }
        boolean completed = false;
        try {
            long remainingNanos = refreshBound.toNanos() - (System.nanoTime() - startNanos);
            if (remainingNanos > 0) {
                var bound = Duration.ofNanos(remainingNanos);
                var runtime = context.runtime(false);
                var status = EntryFlow.bounded(() -> StatusCommand.fetch(runtime), bound, "status-read");

                remainingNanos = refreshBound.toNanos() - (System.nanoTime() - startNanos);
                List<ConsoleBadge> projectBadges = remainingNanos > 0
                                    ? fetchProjectBadgesSafe(locale(), runtime, Duration.ofNanos(remainingNanos))
                                    : previousProjectBadges();
                var refreshed = EntryFlow.consoleBadges(locale(), status, projectBadges, machineSteps);
                if (!refreshed.equals(badges.get())) {
                    badges.set(List.copyOf(refreshed));
                }
                lastStatus.set(status);
                lifecycle.set(lifecycleOf(status));
                readStatusExtras(startNanos, runtime);
                completed = true;
            }
        } catch (IOException _) {
            // the runtime did not answer this read: keep the badges it last gave us
        } finally {
            resyncPending.set(!completed);
            badgeRefreshLock.unlock();
        }
        if (completed && running.get()) {
            updateWindowTitle(terminal);
        }
        return true;
    }

    /**
     * Reads the plan counts and the unread report count the status block shows. A read that fails
     * or runs past the remaining refresh deadline keeps the last counts, so a stopped or unreachable
     * runtime never clears the figures in the greeting.
     *
     * @param startNanos when the refresh that owns these reads began
     * @param runtime    the runtime client to read from
     */
    private void readStatusExtras(long startNanos, RuntimeClient runtime) {
        readPlanCounts(startNanos, runtime);
        readUnreadReports(startNanos, runtime);
    }

    private void readPlanCounts(long startNanos, RuntimeClient runtime) {
        var remainingNanos = remainingRefreshNanos(startNanos);
        if (remainingNanos <= 0) {
            return;
        }
        try {
            var response = EntryFlow.bounded(() -> runtime.send(HttpRequest.get("/api/v1/plans")),
                                Duration.ofNanos(remainingNanos), "plans-read");
            if (response.status() != 200) {
                return;
            }
            var body = JsonTree.asObject(JsonTree.parse(response.body()));
            if (body == null || !(body.get(PLANS) instanceof List<?> plans)) {
                return;
            }
            int runningCount = 0;
            int paused = 0;
            for (var plan : plans) {
                var map = JsonTree.asObject(plan);
                var state = map != null ? JsonTree.string(map, "state") : null;
                if (STATE_RUNNING.equalsIgnoreCase(state) || "pausing".equalsIgnoreCase(state)) {
                    runningCount++;
                } else if ("paused".equalsIgnoreCase(state)) {
                    paused++;
                }
            }
            runningPlans.set(runningCount);
            pausedPlans.set(paused);
        } catch (IOException _) {
            // keep the last counts
        }
    }

    private void readUnreadReports(long startNanos, RuntimeClient runtime) {
        var remainingNanos = remainingRefreshNanos(startNanos);
        if (remainingNanos <= 0) {
            return;
        }
        try {
            var response = EntryFlow.bounded(() -> runtime.send(HttpRequest.get("/api/v1/reports")),
                                Duration.ofNanos(remainingNanos), "reports-read");
            if (response.status() == 200) {
                var body = JsonTree.asObject(JsonTree.parse(response.body()));
                if (body != null) {
                    unreadReports.set(ConsoleNotice.wholeCount(body.get("unread_count")));
                }
            }
        } catch (IOException _) {
            // keep the last count
        }
    }

    private long remainingRefreshNanos(long startNanos) {
        return refreshBound.toNanos() - (System.nanoTime() - startNanos);
    }

    private void printStatusBlock(PrintWriter out, @Nullable Terminal terminal) {
        var terminalWidth = terminal != null ? terminal.getColumns() : 0;
        var block = ConsoleStatusBlock.format(locale(), lastStatus.get(), runningPlans.get(), pausedPlans.get(),
                            unreadReports.get(), terminalWidth, OperatorStyle.of(context, terminal));
        for (var line : block.split("\n")) {
            out.println(AsciiOutput.text(context, line));
        }
        var statusVersion = JsonTree.string(lastStatus.get(), PARAM_VERSION);
        var ownVersion = PmVersion.current();
        if (statusVersion != null && !statusVersion.isBlank() && !statusVersion.equals(ownVersion)) {
            out.println(AsciiOutput.text(context, MessageCatalogue.format(locale(), "operator.system.console_older",
                                Map.of("runtime", TerminalSanitizer.sanitizeLine(statusVersion),
                                                    "console", ownVersion))));
        }
        out.flush();
    }

    private static String lifecycleOf(@Nullable Map<String, Object> status) {
        if (status == null) {
            return STATE_RUNNING;
        }
        var raw = JsonTree.string(status, "lifecycle_state");
        return raw == null || raw.isBlank() ? STATE_RUNNING : raw.toLowerCase(Locale.ROOT);
    }

    private List<ConsoleBadge> fetchProjectBadgesSafe(String locale, RuntimeClient runtime, Duration bound) {
        try {
            return EntryFlow.readProjectSetupConsoleBadges(locale, runtime, bound);
        } catch (IOException _) {
            return previousProjectBadges();
        }
    }

    private List<ConsoleBadge> previousProjectBadges() {
        return badges.get().stream()
                            .filter(b -> b.kind() == ConsoleBadge.Kind.PROJECT_SETUP)
                            .toList();
    }

    /**
     * @param kind the notice kind
     * @return the catalogue key of the label a desktop notification names the kind by, normalised
     *         through the shared reason list and the fallback reason for a kind this version does
     *         not know
     */
    private static String notificationLabelKey(String kind) {
        var normalised = "operator_wait".equals(kind) ? "waits_for_you" : kind;
        var key = "overview.needs." + normalised;
        return MessageCatalogue.hasKey(key) ? key : "overview.needs.other";
    }

    /**
     * @param eventName the SSE event name, or {@code null}
     * @return {@code true} when the event can change what waits for the operator
     */
    private static boolean changesWaitingItems(@Nullable String eventName) {
        return eventName != null && (eventName.startsWith("decision.") || eventName.startsWith("hold.")
                            || eventName.startsWith("condition.") || eventName.startsWith("needs_operator."));
    }

    /**
     * @param eventName the SSE event name, or {@code null}
     * @return {@code true} when the event can change the runtime's lifecycle state
     */
    private static boolean isRuntimeLifecycleEvent(@Nullable String eventName) {
        return eventName != null && eventName.startsWith("runtime.");
    }

    private static int countOf(Map<String, Object> eventMap, ConsoleNoticeBuffer.Category category) {
        var payload = ConsoleNotice.payloadOf(eventMap);
        var count = ConsoleNotice.wholeCount(payload.get(PARAM_COUNT));
        if (category == ConsoleNoticeBuffer.Category.REPORT && count > 1) {
            return Math.min(count, 10_000);
        }
        return 1;
    }

    /**
     * Prints lines of the console itself (a paired device, a fresh code) above the prompt, or keeps
     * them for the end of the full-screen view or of the dialogue that is open.
     *
     * @param reader the line reader
     * @param lines  the lines, which stay together
     */
    private void printOwnLinesOrBuffer(LineReader reader, List<String> lines) {
        // The buffer answers for each line whether it took it, in one step with the view's state: a
        // view that leaves between two lines takes the first and lets the second be printed.
        var open = lines.stream().map(this::ascii).filter(line -> !noticeBuffer.holdLine(line)).toList();
        if (!open.isEmpty()) {
            printOwnLines(reader, open);
        }
    }

    /**
     * Prints lines of the console itself above the prompt, or keeps them until the dialogue that is
     * open ends.
     *
     * @param reader the line reader
     * @param lines  the lines, which stay together
     */
    private void printOwnLines(LineReader reader, List<String> lines) {
        noticeHold.offer(ConsoleNoticeHold.Held.own(lines), line -> printAboveIfOpen(reader, line));
    }

    private static ConsoleNoticeBuffer.Category categoryOf(@Nullable String kind) {
        return switch (kind != null ? kind : "") {
            case KIND_QUESTION, DECISION, KIND_WAIVER, "answered_elsewhere" -> ConsoleNoticeBuffer.Category.DECISION;
            case "report" -> ConsoleNoticeBuffer.Category.REPORT;
            default -> ConsoleNoticeBuffer.Category.NEED;
        };
    }

    /**
     * @return the buffer that holds notices while a full-screen view is open
     */
    public ConsoleNoticeBuffer noticeBuffer() {
        return noticeBuffer;
    }

    /** Marks the start of a full-screen view: notices are held instead of printed above it. */
    public void enterFullScreen() {
        noticeBuffer.activate();
    }

    /**
     * Marks the end of a full-screen view and prints one line of what arrived meanwhile.
     *
     * @param out the console's writer
     */
    public void leaveFullScreen(PrintWriter out) {
        noticeBuffer.deactivate();
        var drained = noticeBuffer.drain(locale());
        if (!drained.summary().isEmpty()) {
            out.println(drained.summary());
        }
        for (var line : drained.lines()) {
            out.println(line);
        }
        out.flush();
    }

    /**
     * Sends the desktop notification of one notice where the terminal shows one and
     * {@code console.notify} allows it, and nothing everywhere else, never a bell
     * ({@code 04-console.adoc#notifications}): the scope and the kind, never the text of a question,
     * and never the item's own content.
     *
     * @param terminal the terminal to notify on
     * @param kind     the notice kind, or {@code null}
     * @param eventMap the event frame
     * @param scope    the scope to name, or {@code null} to read it from the event frame
     */
    private void notifyOperator(Terminal terminal, @Nullable String kind, Map<String, Object> eventMap,
                        @Nullable String scope) {
        if (kind == null || UNNOTIFIED_KINDS.contains(kind) || !TerminalNotifier.shows(context, terminal)) {
            return;
        }
        var named = TerminalSanitizer.sanitizeLine(namedScope(scope, eventMap));
        if (named.isBlank()) {
            return;
        }
        TerminalNotifier.send(context, terminal, notificationPayload(kind, eventMap, named));
    }

    /**
     * Builds the text of one desktop notification from the three designed lines of the console
     * catalogue: a question and a waiver name their subject, every other kind names its scope and
     * the shared word of the kind, never the content of the item
     * ({@code 04-console.adoc#notifications}).
     *
     * @param kind     the notice kind
     * @param eventMap the event frame
     * @param named    the sanitized scope or subject of the notice
     * @return the notification text
     */
    private String notificationPayload(String kind, Map<String, Object> eventMap, String named) {
        var payload = ConsoleNotice.payloadOf(eventMap);
        if (KIND_QUESTION.equals(kind)) {
            return MessageCatalogue.format(locale(), "operator.console.notification.question",
                                notificationSubject(eventMap, payload, named));
        }
        if (KIND_WAIVER.equals(kind)) {
            var subject = notificationSubject(eventMap, payload, named);
            var subjectName = subject.get(PARAM_NAME);
            var plan = subjectName.isBlank() ? subject.get(PROJECT) : subjectName;
            return MessageCatalogue.format(locale(), "operator.console.notification.waiver",
                                Map.of(PLAN, plan));
        }
        var label = MessageCatalogue.format(locale(), notificationLabelKey(kind), Map.of());
        var scope = notificationScope(kind, eventMap, payload, named);
        return MessageCatalogue.format(locale(), "operator.console.notification.needs",
                            Map.of(PARAM_SCOPE, scope.get(PARAM_SCOPE), PARAM_NAME, scope.get(PARAM_NAME),
                                                "kind", TerminalSanitizer.sanitizeLine(label)));
    }

    /** The selector and the name and project parts a notification subject resolves to. */
    private record SubjectParts(String selector, String name, String project) {
    }

    /**
     * Resolves the subject parameters of a question or waiver notification from the subject the
     * event names, in the same closed spelling the web app reads: an epic, a project's setup, a
     * start's entry, or else a plan.
     *
     * @param eventMap the event frame
     * @param payload  the event data
     * @param named    the sanitized subject or scope
     * @return the {@code scope}, {@code name}, and {@code project} parameters, sanitized
     */
    private static Map<String, String> notificationSubject(Map<String, Object> eventMap,
                        Map<String, Object> payload, String named) {
        var parts = subjectParts(named, scopeKind(eventMap, payload), eventMap, payload);
        var selector = parts.selector();
        var name = parts.name();
        var project = parts.project();
        if (!EPIC.equals(selector) && !SETUP.equals(selector) && !ENTRY.equals(selector)) {
            project = "";
        }
        if (name.isBlank() && !SETUP.equals(selector) && !ENTRY.equals(selector)) {
            name = firstNonBlank(scopeValue(eventMap, payload, "id"), named);
        }
        if (project.isBlank() && (SETUP.equals(selector) || ENTRY.equals(selector))) {
            project = firstNonBlank(scopeProject(eventMap, payload), named);
        }
        return Map.of(PARAM_SCOPE, selector,
                            PARAM_NAME, TerminalSanitizer.sanitizeLine(name),
                            PROJECT, TerminalSanitizer.sanitizeLine(project));
    }

    private static SubjectParts subjectParts(String named, @Nullable String declared,
                        Map<String, Object> eventMap, Map<String, Object> payload) {
        if (named.startsWith(EPIC_PREFIX)) {
            return new SubjectParts(EPIC, named.substring(EPIC_PREFIX.length()), "");
        }
        if (named.startsWith(SETUP_OF_PREFIX)) {
            return new SubjectParts(SETUP, "", named.substring(SETUP_OF_PREFIX.length()));
        }
        if (named.startsWith(START_PREFIX)) {
            var project = named.substring(START_PREFIX.length());
            if (project.startsWith(IN_PREFIX)) {
                project = project.substring(IN_PREFIX.length());
            }
            return new SubjectParts(ENTRY, "", project);
        }
        if (named.startsWith(ENTRY_PREFIX)) {
            return new SubjectParts(ENTRY, "", named.substring(ENTRY_PREFIX.length()));
        }
        if (EPIC.equals(declared)) {
            return new SubjectParts(EPIC, scopeValue(eventMap, payload, "id"), "");
        }
        if (ENTRY.equals(declared)) {
            return new SubjectParts(ENTRY, "", firstNonBlank(scopeProject(eventMap, payload), named));
        }
        if (SETUP.equals(declared) || WORKSPACE.equals(declared)
                            || SETUP.equals(blocksOf(eventMap, payload))) {
            return new SubjectParts(SETUP, "",
                                firstNonBlank(scopeProject(eventMap, payload), stripPrefix(named, PLAN_PREFIX)));
        }
        return new SubjectParts(OTHER, stripPrefix(named, PLAN_PREFIX), "");
    }

    /**
     * Resolves the scope parameters of a notifications line for a hold, a wait, or an item that
     * waits: an epic, a project, or else a plan.
     *
     * @param kind     the notice kind
     * @param eventMap the event frame
     * @param payload  the event data
     * @param named    the sanitized scope or name
     * @return the {@code scope} and {@code name} parameters, sanitized
     */
    private static Map<String, String> notificationScope(String kind, Map<String, Object> eventMap,
                        Map<String, Object> payload, String named) {
        var declared = scopeKind(eventMap, payload);
        var epicId = firstNonBlank(field(eventMap, payload, PARAM_EPIC_ID), "");
        var planId = firstNonBlank(field(eventMap, payload, PARAM_PLAN_ID), "");
        var projectId = firstNonBlank(field(eventMap, payload, PARAM_PROJECT_ID), "");
        var epic = named.startsWith(EPIC_PREFIX) || EPIC.equals(declared) || !epicId.isBlank()
                            || FINDINGS.equals(kind) || HELD.equals(kind) || LANDING_FAILED.equals(kind);
        var project = !epic && (named.startsWith(SETUP_OF_PREFIX) || named.startsWith(PROJECT_PREFIX)
                            || SETUP.equals(kind) || WORKSPACE.equals(declared) || PROJECT.equals(declared)
                            || (!projectId.isBlank() && planId.isBlank()));
        String selector;
        if (epic) {
            selector = EPIC;
        } else if (project) {
            selector = PROJECT;
        } else {
            selector = OTHER;
        }
        String name;
        if (epic) {
            name = firstNonBlank(stripPrefix(named, EPIC_PREFIX), epicId);
        } else if (project) {
            name = firstNonBlank(stripPrefix(stripPrefix(named, SETUP_OF_PREFIX), PROJECT_PREFIX), projectId);
        } else {
            name = firstNonBlank(stripPrefix(named, PLAN_PREFIX), planId);
        }
        return Map.of(PARAM_SCOPE, selector, PARAM_NAME, TerminalSanitizer.sanitizeLine(firstNonBlank(name, named)));
    }

    private static @Nullable String scopeKind(Map<String, Object> eventMap, Map<String, Object> payload) {
        for (var map : List.of(eventMap, payload)) {
            var scope = JsonTree.object(map, PARAM_SCOPE);
            if (scope != null) {
                var kind = JsonTree.string(scope, "kind");
                if (kind != null && !kind.isBlank()) {
                    return kind;
                }
            }
        }
        var payloadKind = JsonTree.string(payload, SUBJECT_KIND);
        return payloadKind != null ? payloadKind : JsonTree.string(eventMap, SUBJECT_KIND);
    }

    private static @Nullable String blocksOf(Map<String, Object> eventMap, Map<String, Object> payload) {
        for (var map : List.of(payload, eventMap)) {
            var source = JsonTree.object(map, DECISION);
            if (source == null) {
                source = JsonTree.object(map, KIND_QUESTION);
            }
            if (source != null) {
                var blocks = JsonTree.string(source, BLOCKS);
                if (blocks != null) {
                    return blocks;
                }
            }
        }
        var blocks = JsonTree.string(payload, BLOCKS);
        return blocks != null ? blocks : JsonTree.string(eventMap, BLOCKS);
    }

    private static String scopeValue(Map<String, Object> eventMap, Map<String, Object> payload, String key) {
        for (var map : List.of(eventMap, payload)) {
            var scope = JsonTree.object(map, PARAM_SCOPE);
            if (scope != null) {
                var value = JsonTree.string(scope, key);
                if (value != null && !value.isBlank()) {
                    return value;
                }
            }
        }
        return "";
    }

    private static String scopeProject(Map<String, Object> eventMap, Map<String, Object> payload) {
        return firstNonBlank(scopeValue(eventMap, payload, PARAM_PROJECT_ID),
                            firstNonBlank(field(eventMap, payload, PARAM_PROJECT_ID),
                                                field(eventMap, payload, PROJECT)));
    }

    private static @Nullable String field(Map<String, Object> eventMap, Map<String, Object> payload, String key) {
        var value = JsonTree.string(payload, key);
        return value != null && !value.isBlank() ? value : JsonTree.string(eventMap, key);
    }

    private static String stripPrefix(String text, String prefix) {
        return text.startsWith(prefix) ? text.substring(prefix.length()) : text;
    }

    private static String firstNonBlank(@Nullable String first, @Nullable String second) {
        if (first != null && !first.isBlank()) {
            return first;
        }
        return second != null ? second : "";
    }

    /**
     * Asks for a fresh pairing code after a redemption and reports it above the prompt, so the
     * first device to pair never uses the code up for the other ways in
     * (03-web-server.adoc#fresh-code).
     *
     * @param reader the line reader the notice is printed above
     */
    private void issueFreshCodeAbove(LineReader reader) {
        // Issuing a pairing code is an operator act: a replayed pairing event gets the same gate
        // as one typed or received live, and a refused environment asks for no code.
        if (!context.gate().permits()) {
            return;
        }
        var locale = locale();
        try {
            var pairing = new EntryFlow(context).issuePairingCode(context.runtime(true), webPort);
            activePairingCode = pairing.code();
            activePairingUrl = pairing.url();
            var validUntil = LocalTime.now(ZoneId.systemDefault()).plusMinutes(10).format(TIME_FORMATTER);
            printOwnLinesOrBuffer(reader, List.of(
                                MessageCatalogue.format(locale, "operator.console.new_code_above",
                                                    Map.of("code", pairing.code(), "time", validUntil)),
                                MessageCatalogue.format(locale, "operator.console.url_indent",
                                                    Map.of("url", pairing.url()))));
        } catch (IOException e) {
            printOwnLinesOrBuffer(reader, List.of(MessageCatalogue.format(locale, "operator.console.code_failed_fresh",
                                Map.of(PARAM_REASON,
                                                    TerminalSanitizer.sanitize(OperatorRefusedException.screenText(e, locale))))));
        }
    }

    private void updateWindowTitle(Terminal terminal) {
        var badgeTexts = badges.get().stream().map(ConsoleBadge::text).toList();
        TerminalTitle.set(terminal, context.environment(), context.isInteractiveTerminal(),
                            fitTitle(badgeTexts, terminal.getColumns()));
    }

    /**
     * Fits the window title to the terminal width by whole badges, never cutting a badge.
     *
     * @param badges the whole badge texts, in order
     * @param width  the terminal width in cells, or {@code 0} when unknown
     * @return the window title: {@code pm-operator} with the badges that fit
     */
    static String fitTitle(List<String> badges, int width) {
        var chosen = new ArrayList<String>();
        for (var badge : badges) {
            var candidate = "pm-operator [" + String.join(Glyphs.SEP, append(chosen, badge)) + "]";
            if (width > 0 && TuiLayout.displayWidth(candidate) > width) {
                break;
            }
            chosen.add(badge);
        }
        return chosen.isEmpty() ? "pm-operator" : "pm-operator [" + String.join(Glyphs.SEP, chosen) + "]";
    }

    private static List<String> append(List<String> chosen, String next) {
        var copy = new ArrayList<>(chosen);
        copy.add(next);
        return copy;
    }

    private static String namedScope(@Nullable String scope, Map<String, Object> eventMap) {
        if (scope != null) {
            return scope;
        }
        return ConsoleNotice.scopeOf(eventMap);
    }

    /**
     * Tells the operator once, in the greeting, that the full-screen overview is one word away.
     * The hint is left out where the view cannot open, so it never names a verb that falls back.
     *
     * @param out      the console's writer
     * @param terminal the terminal the console runs on
     */
    private void printFullScreenHint(PrintWriter out, Terminal terminal) {
        if (TuiScreenDriver.availability(context, terminal,
                            TuiLayout.needed(TuiLayout.View.OVERVIEW)).available()) {
            out.println(MessageCatalogue.format(locale(), "operator.console.hint.tui", Map.of()));
            out.flush();
        }
    }

    /**
     * Reads a password or secret masked with {@code '*'} without echo.
     *
     * @param reader the line reader
     * @param prompt the prompt message
     * @return the entered secret
     */
    public static String readPassword(LineReader reader, String prompt) {
        return Objects.requireNonNull(reader, "reader").readLine(AsciiOutput.text(System.getenv(), prompt), '*');
    }

    /**
     * Splits a typed console line into arguments. Quoted text stays one argument, and a
     * backslash escapes the next character inside a quote only: text typed outside quotes, such as
     * a path or a label, keeps its backslashes. As in a shell, a quoted empty text is an argument
     * of its own ({@code config set key ""} gives the verb an empty value), while whitespace alone
     * separates and gives none.
     *
     * @param line the typed line
     * @return the arguments
     */
    static List<String> parseArgs(@Nullable String line) {
        if (line == null) {
            return List.of();
        }
        var args = new ArrayList<String>();
        var sb = new StringBuilder();
        boolean inQuotes = false;
        boolean escaped = false;
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (escaped) {
                appendEscaped(sb, c);
                escaped = false;
            } else if (c == '\\' && inQuotes) {
                escaped = true;
            } else if (c == '"') {
                inQuotes = !inQuotes;
                quoted = true;
            } else if (Character.isWhitespace(c) && !inQuotes) {
                flushToken(args, sb, quoted);
                quoted = false;
            } else {
                sb.append(c);
            }
        }
        if (escaped) {
            sb.append('\\');
        }
        flushToken(args, sb, quoted);
        return args;
    }

    /**
     * @param sb the argument being built
     * @param c  the character that followed a backslash inside a quote
     */
    private static void appendEscaped(StringBuilder sb, char c) {
        // Only a quote and a backslash are escapes; any other backslash is a literal one, so a
        // quoted path keeps its separators.
        if (c != '\\' && c != '"') {
            sb.append('\\');
        }
        sb.append(c);
    }

    /**
     * @param args   the arguments read so far
     * @param sb     the argument being built
     * @param quoted whether the argument had a quote, which makes even an empty one an argument
     */
    private static void flushToken(List<String> args, StringBuilder sb, boolean quoted) {
        if (quoted || !sb.isEmpty()) {
            args.add(sb.toString());
            sb.setLength(0);
        }
    }

    private String getHostname() {
        var host = context.environment().get("HOSTNAME");
        if (host != null && !host.isBlank()) {
            return host;
        }
        try {
            return InetAddress.getLocalHost().getHostName();
        }
        catch (UnknownHostException _) {
            return "localhost";
        }
    }

    List<String> currentBadges() {
        return badges.get().stream().map(ConsoleBadge::text).toList();
    }
}
