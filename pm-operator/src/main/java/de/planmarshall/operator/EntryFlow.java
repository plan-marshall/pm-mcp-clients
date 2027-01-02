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
import java.net.InetAddress;
import java.net.URLDecoder;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.jline.reader.EndOfFileException;
import org.jline.reader.LineReader;
import org.jline.reader.UserInterruptException;
import org.jline.utils.NonBlockingReader;
import org.jline.utils.Signals;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.display.Display;
import de.planmarshall.api.entry.PairingRequest;
import de.planmarshall.api.entry.PairingResource;
import de.planmarshall.api.entry.PairingVerb;
import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.json.JsonNumber;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.onboarding.OnboardingAspect;
import de.planmarshall.api.overview.NeedsOperatorKind;
import de.planmarshall.api.project.BeingAddedProject;
import de.planmarshall.api.report.ReportsPage;
import de.planmarshall.api.runtime.RuntimeClient;
import de.planmarshall.api.runtime.RuntimeRecord;
import de.planmarshall.operator.dialogue.ChoicePrompt;
import de.planmarshall.operator.dialogue.OnboardingSource;
import de.planmarshall.operator.dialogue.PromptKeys;
import de.planmarshall.operator.dialogue.PromptWrap;
import de.planmarshall.operator.dialogue.StateDialogue;
import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.TerminalCapability;

/**
 * Evaluates the runtime and machine onboarding status upon entering {@code pm-operator}
 * without a verb (01-cli-and-installer.adoc#start, 05-transcripts-entry.adoc#t-entry).
 * <p>
 * The machine's onboarding has two entry points and no verb of its own: the bare
 * {@code pm-operator}, which runs it from where it stands while it is not complete, and
 * {@code config <aspect>}, which runs one of its steps again as a later change
 * (01-commands.adoc#command-tree).
 */
public final class EntryFlow {

    static final int DEFAULT_WEB_PORT = 7420;
    private static final String REASON = "reason";
    /** The two ways in the entry question offers: the web app and here. */
    private static final List<String> WHERE_CHOICES = List.of("w", "h");
    private static final int MAX_PORT = 65_535;
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm");
    private static final String LOOPBACK_URL_PREFIX = "http://127.0.0.1:";
    private static final String VERSION = "version";
    private static final String PAIR_CODE = "/pair#code=";
    private static final String KEY_LABEL = "label";
    private static final String STEP_NAME_PREFIX = "onboard.step.";
    private static final Pattern ENTRY_LINK = Pattern.compile("/entries/([^/?#]+)");

    private final OperatorContext context;
    private final List<OnboardingAspect> aspects;
    private boolean dialogueStopped;
    private boolean dialogueRan;

    /**
     * @param context the operator context
     */
    public EntryFlow(OperatorContext context) {
        this(context, List.of(OnboardingAspect.values()));
    }

    /**
     * @param context the operator context
     * @param aspects the machine onboarding aspects
     */
    public EntryFlow(OperatorContext context, List<OnboardingAspect> aspects) {
        this.context = Objects.requireNonNull(context, "context");
        this.aspects = List.copyOf(Objects.requireNonNull(aspects, "aspects"));
    }

    /**
     * @return the machine onboarding aspects
     */
    public List<OnboardingAspect> aspects() {
        return aspects;
    }

    /**
     * @return whether the entry ran the machine's onboarding, whose last lines say how to go on
     */
    boolean dialogueRan() {
        return dialogueRan;
    }

    /**
     * The result of running the entry evaluation.
     *
     * @param status         the fetched status map
     * @param initialBadges  initial prompt badges
     * @param activePairing  the open pairing code with its validity, if one was issued
     * @param activeUrl      active web or pairing URL
     * @param consoleBadges  structured prompt badges
     */
    public record EntryResult(Map<String, Object> status, List<String> initialBadges,
    @Nullable PairingCode activePairing, @Nullable String activeUrl, List<ConsoleBadge> consoleBadges) {

        /**
         * @return the open pairing code, or {@code null} when none was issued
         */
        public @Nullable String activeCode() {
            return activePairing == null ? null : activePairing.code();
        }
    }

    /**
     * A pairing code the runtime issued, with the moment its validity ends. That moment is fixed
     * when the code is issued, from the {@code expires_in_seconds} of the runtime's answer, so every
     * later display of the code shows the same time and never one counted from the display
     * (link:../../specification/cli-and-security/01-cli-and-installer.adoc#fresh-code).
     *
     * @param code      pairing code
     * @param url       pairing URL
     * @param expiresAt the moment the code stops being valid
     */
    public record PairingCode(String code, String url, Instant expiresAt) {

        /**
         * The code and the URL are the runtime's text and are printed, copied and drawn as a QR
         * code: they are held without control sequences.
         */
        public PairingCode {
            code = TerminalSanitizer.sanitizeLine(Objects.requireNonNull(code, "code"));
            url = TerminalSanitizer.sanitizeLine(Objects.requireNonNull(url, "url"));
            Objects.requireNonNull(expiresAt, "expiresAt");
        }

        /**
         * The same code with the pairing URL of another listener: the runtime answers a pairing with
         * the URL of the loopback listener, which a device on the network does not reach.
         *
         * @param listenerUrl the URL of the listener, as {@code https://host:7421}
         * @return this code with the pairing URL of that listener
         */
        PairingCode at(String listenerUrl) {
            var base = listenerUrl.endsWith("/") ? listenerUrl.substring(0, listenerUrl.length() - 1) : listenerUrl;
            return new PairingCode(code, base + PAIR_CODE + code, expiresAt);
        }

        /**
         * The code as it is at the moment the runtime answered.
         *
         * @param code         pairing code
         * @param url          pairing URL
         * @param validSeconds the {@code expires_in_seconds} of the answer, or {@code null} when it
         *                     names none, which is the lifetime the contract gives a code
         *                     ({@link PairingResource#DEFAULT_LIFETIME_SECONDS})
         * @param clock        the clock that reads the moment of the answer
         * @return the code with the moment its validity ends
         */
        public static PairingCode issued(String code, String url, @Nullable Integer validSeconds, Clock clock) {
            long seconds = validSeconds != null && validSeconds > 0
                                ? validSeconds
                                : PairingResource.DEFAULT_LIFETIME_SECONDS;
            return new PairingCode(code, url, clock.instant().plusSeconds(seconds));
        }

        /**
         * @param clock the clock whose zone the time is shown in
         * @return the time of day the validity ends, as the lines {@code valid until} show it
         */
        public String validUntil(Clock clock) {
            return LocalTime.ofInstant(expiresAt, clock.getZone()).format(TIME_FORMATTER);
        }

        /**
         * @param clock the clock that reads now
         * @return whether the validity has ended, so that no device can pair with the code any more
         */
        public boolean expired(Clock clock) {
            return !clock.instant().isBefore(expiresAt);
        }

        /**
         * @param clock the clock that reads now
         * @return the minutes the code stays valid from now, rounded up, never below zero
         */
        public long validMinutes(Clock clock) {
            var left = Duration.between(clock.instant(), expiresAt);
            return left.isPositive() ? (left.toMillis() + 59_999) / 60_000 : 0L;
        }
    }

    /**
     * Runs the entry flow and outputs status, onboarding prompts, or pairing directions.
     *
     * @param out    the output print writer
     * @param reader the interactive line reader
     * @return the entry result
     * @throws IOException on I/O or transport failure
     */
    public EntryResult run(PrintWriter out, LineReader reader) throws IOException {
        var runtimeRecord = RuntimeRecord.read(context.paths().runtimeRecord());
        boolean wasAlive = runtimeRecord.isPresent() && runtimeRecord.get().processAlive();

        var runtime = context.runtime(true);
        var status = StatusCommand.fetch(runtime);
        // A runtime that names no version is given none, the client's least of all.
        var named = JsonTree.string(status, VERSION);
        var version = named != null && !named.isBlank() ? TerminalSanitizer.sanitizeLine(named) : "none";

        var locale = context.clientEnvironment().locale();
        boolean onboarded = isMachineOnboarded(status);
        if (!onboarded) {
            if (wasAlive) {
                out.println(OperatorStyle.done(MessageCatalogue.format(locale, "operator.entry.runtime_running", Map.of(VERSION, version)), OperatorStyle.of(context)));
            } else {
                out.println(OperatorStyle.done(MessageCatalogue.format(locale, "operator.entry.runtime_started", Map.of(VERSION, version)), OperatorStyle.of(context)));
            }
            out.flush();
        }

        boolean isSsh = context.clientEnvironment().sshSession();
        int webPort = getWebPort(status);

        if (!onboarded) {
            return runUnonboarded(runtime, status, out, reader, isSsh, webPort);
        } else {
            return runOnboarded(runtime, status, out, isSsh, webPort);
        }
    }

    private EntryResult runUnonboarded(RuntimeClient runtime, Map<String, Object> status,
                        PrintWriter out, LineReader reader, boolean isSsh, int webPort) throws IOException {
        int completedStep = getCompletedOnboardStep(status);
        var locale = context.clientEnvironment().locale();
        printUnonboardedHeader(out, locale, completedStep);
        // The web app is preselected only where a browser can open: not over SSH, not without a screen.
        boolean hereFirst = isSsh || !context.canOpenBrowser();

        String promptKey;
        if (completedStep == 0) {
            promptKey = hereFirst ? "operator.entry.where_prompt_ssh" : "operator.entry.where_prompt";
        } else {
            promptKey = hereFirst ? "operator.entry.where_prompt_resume_ssh" : "operator.entry.where_prompt_resume";
        }
        var prompt = MessageCatalogue.format(locale, promptKey, Map.of());

        var choice = readWhere(reader, context, out, locale, prompt, hereFirst);
        if (choice == null) {
            out.println(MessageCatalogue.format(locale, "operator.dialogue.left_onboarding", Map.of("state",
                                MessageCatalogue.format(locale, "operator.dialogue.label.machine_setup", Map.of()))));
            out.flush();
            // Leaving the entry prompt keeps the block list and takes every badge the runtime
            // offers, the open project setups included.
            var cBadges = consoleBadges(locale, status,
                                readProjectSetupConsoleBadgesQuiet(locale, runtime));
            var strBadges = cBadges.stream().map(ConsoleBadge::text).toList();
            return new EntryResult(status, strBadges, null, null, cBadges);
        }

        var cBadges = new ArrayList<ConsoleBadge>();
        cBadges.add(machineSetupBadge(locale, completedStep));
        cBadges.addAll(readProjectSetupConsoleBadgesQuiet(locale, runtime));
        var badges = cBadges.stream().map(ConsoleBadge::text).toList();

        if ("w".equals(choice) && context.gate().permits()) {
            var pairing = openWebAccess(runtime, status, out, locale, new WebTarget(isSsh, webPort));
            if (pairing == null) {
                // Without a code no device can pair: the console opens without one, and web pair
                // asks for one again.
                return new EntryResult(status, badges, null, null, cBadges);
            }
            return new EntryResult(status, badges, pairing, pairing.url(), cBadges);
        }
        if ("w".equals(choice)) {
            // The web app is offered by opening the listener and issuing a pairing code, both acts:
            // where the gate refuses an act the setup continues here instead, and the refusal
            // appears when one is typed.
            out.println(MessageCatalogue.format(locale, "operator.entry.setup_here_only", Map.of()));
        } else {
            out.println();
        }
        out.flush();
        var activeLocale = runOnboardingDialogue(runtime, out, reader, locale, completedStep == 0);
        return afterOnboardingDialogue(runtime, status, out, reader, new WebTarget(isSsh, webPort),
                            activeLocale, cBadges);
    }

    /**
     * @param ssh  whether the entry runs over SSH
     * @param port the web app port
     */
    private record WebTarget(boolean ssh, int port) {
    }

    private EntryResult afterOnboardingDialogue(RuntimeClient runtime, Map<String, Object> status,
                        PrintWriter out, LineReader reader, WebTarget web,
                        String activeLocale, List<ConsoleBadge> cBadges) throws IOException {
        var refreshed = refreshedAfterDialogue(runtime, status, cBadges, activeLocale);
        if (dialogueStopped) {
            // The operator stopped the setup; without a word the flow does not go on to the web consent.
            return refreshed;
        }
        if (isMachineOnboarded(refreshed.status()) && context.gate().permits()
                            && askConnectWebApp(reader, context, out, activeLocale)) {
            return openWebAccess(runtime, refreshed.status(), out, activeLocale, web,
                                refreshed.initialBadges(), refreshed.consoleBadges());
        }
        return refreshed;
    }

    /**
     * Asks one {@code y}/{@code n} consent before the entry connects the web app after the last
     * onboarding step. {@code Enter} never grants; only {@code y} (German {@code j}) does.
     *
     * @return {@code true} only when the operator answered yes
     */
    private boolean askConnectWebApp(LineReader reader, OperatorContext context, PrintWriter out,
                        String locale) {
        var yes = MessageCatalogue.format(locale, "operator.key.yes", Map.of());
        var keys = PromptKeys.of(locale).lead(MessageCatalogue.format(locale, "operator.entry.web_consent", Map.of()))
                            .key(yes, MessageCatalogue.format(locale, "operator.dialogue.yes", Map.of()))
                            .key(MessageCatalogue.format(locale, "operator.key.no", Map.of()),
                                                MessageCatalogue.format(locale, "operator.dialogue.no", Map.of()));
        try {
            return yes.equals(StartPrompt.sharing(context, out, reader, locale).askOnce(keys,
                                "operator.dialogue.label.web_app",
                                MessageCatalogue.format(locale, "operator.dialogue.no_explanation", Map.of())));
        } catch (StartPrompt.StartLeftException _) {
            // The console opens either way; the question's own line says that it was left.
            return false;
        }
    }

    /** The cells of a step's name in the list of the setup's steps, with the blank behind it. */
    private static final int STEP_NAME_COLUMNS = 13;

    private void printUnonboardedHeader(PrintWriter out, String locale, int completedStep) {
        out.println();
        if (completedStep == 0) {
            out.println(MessageCatalogue.format(locale, "operator.entry.unonboarded.title", Map.of()));
            out.println();
            out.println(MessageCatalogue.format(locale, "operator.entry.unonboarded.intro",
                                Map.of("total", OnboardingAspect.FIRST_RUN_STEPS)));
            out.println();
            // One row for every step of the count, also for the one whose aspect is not served yet.
            for (int step = 1; step <= OnboardingAspect.FIRST_RUN_STEPS; step++) {
                var nameKey = Objects.requireNonNull(OnboardingAspect.stepNameKeyOf(step), "step name");
                var name = MessageCatalogue.format(locale, nameKey, Map.of());
                var whatKey = "operator.entry.step.what." + nameKey.substring(STEP_NAME_PREFIX.length());
                // The name fills its column as it is written, and what the step does continues below
                // its own column where the terminal is narrower than the row.
                var head = MessageCatalogue.format(locale, "operator.entry.step_line", Map.of(
                                    "number", step,
                                    "name", AsciiOutput.pad(out, name, STEP_NAME_COLUMNS - 1) + " ",
                                    "what", ""));
                AsciiOutput.printHanging(out, head + MessageCatalogue.format(locale, whatKey, Map.of()),
                                    AsciiOutput.cells(out, head));
            }
            out.println();
        } else {
            // The run goes on with the next step that has an aspect: a step nobody is asked is not
            // where it stopped.
            int total = OnboardingAspect.FIRST_RUN_STEPS;
            int nextStep = Math.min(OnboardingAspect.stepAfter(completedStep), total);
            out.println(MessageCatalogue.format(locale, "operator.entry.stopped_at", Map.of(
                                "done", completedStep, "total", total,
                                "step", "[" + nextStep + "/" + total + "] " + stepName(locale, nextStep))));
            out.println();
        }
        out.flush();
    }

    private @Nullable PairingCode openWebAccess(RuntimeClient runtime, Map<String, Object> status, PrintWriter out,
                        String locale, WebTarget web) {
        var webPort = web.port();
        if (!webAccessOpen(runtime, status, webPort, out, locale)) {
            out.flush();
            return null;
        }
        var pairing = issueOrReport(runtime, webPort, web.ssh() ? PairingVerb.PAIR : PairingVerb.OPEN, out, locale);
        if (pairing == null) {
            out.flush();
            return null;
        }
        if (!web.ssh()) {
            tryOpenBrowser(out, pairing, webPort, locale);
        } else {
            printSshWaysIn(out, webPort, pairing, locale);
        }
        out.println(MessageCatalogue.format(locale, "operator.entry.web_opens_setup", Map.of()));
        out.flush();
        return pairing;
    }

    /**
     * Reads the answer to {@code entry.where-to-onboard}: {@code Enter} takes the preselection
     * ({@code h} where no browser can open, {@code w} on a desktop), {@code w} and {@code h} choose, and
     * {@code q}, {@code Ctrl+C} or the end of input leave to the console prompt. Any other input is
     * answered with one line and asked again (design <em>Dialogues</em>, links as keys).
     *
     * @return {@code "w"} or {@code "h"}, or {@code null} when the operator leaves
     */
    private static @Nullable String readWhere(LineReader reader, OperatorContext context, PrintWriter out,
                        String locale, String prompt, boolean hereFirst) {
        var dumb = !TerminalCapability.forEnvironment(context.isInteractiveTerminal(), context.environment())
                            .attributesEnabled();
        while (true) {
            var line = readWhereLine(reader, context, out, prompt, dumb);
            if (line == null) {
                return null;
            }
            var answer = line.trim().toLowerCase(Locale.ROOT);
            if (answer.isEmpty()) {
                return preselectedWhere(hereFirst);
            }
            if (isWhereChoice(answer)) {
                return answer;
            }
            if (ChoicePrompt.isLeave(locale, answer)) {
                return null;
            }
            out.println(notOfferedWhere(locale, answer, line, hereFirst));
            out.flush();
        }
    }

    /**
     * Reads one line of the where prompt on the terminal's capability rule.
     *
     * @param reader the line reader whose terminal is read
     * @param context the operator context
     * @param out     where the prompt is printed
     * @param prompt  the prompt text
     * @param dumb    whether the dumb-terminal reader applies
     * @return the typed line, or {@code null} when the operator left or the input ended
     */
    private static @Nullable String readWhereLine(LineReader reader, OperatorContext context, PrintWriter out,
                        String prompt, boolean dumb) {
        if (dumb) {
            return readDumbLine(reader, context, out, prompt);
        }
        try {
            return reader.readLine(PromptKeys.drawn(AsciiOutput.text(context,
                                PromptWrap.betweenKeys(prompt, reader.getTerminal().getColumns()))));
        } catch (EndOfFileException | UserInterruptException _) {
            return null;
        }
    }

    /**
     * Reads the where prompt on a dumb terminal (the shared dumb rule), where JLine's line reader
     * would be killed by the line discipline's {@code Ctrl+C} signal: the terminal's interrupt
     * handler turns it into the same {@code null} the line reader's interrupt answers, and a typed
     * line is read through the terminal's non-blocking reader, so the console stays open.
     *
     * @param reader the line reader whose terminal is read
     * @param context the operator context
     * @param out     where the prompt is printed
     * @param prompt  the prompt text
     * @return the typed line, or {@code null} when the operator left or the input ended
     */
    private static @Nullable String readDumbLine(LineReader reader, OperatorContext context, PrintWriter out,
                        String prompt) {
        var terminal = reader.getTerminal();
        var interrupted = new AtomicBoolean();
        var previous = Signals.register("INT", () -> interrupted.set(true));
        out.print(AsciiOutput.text(context, prompt));
        out.flush();
        try {
            var input = terminal.reader();
            var line = new StringBuilder();
            while (true) {
                if (interrupted.get()) {
                    out.println();
                    out.flush();
                    return null;
                }
                int character = input.read(100L);
                if (character == NonBlockingReader.READ_EXPIRED) {
                    continue;
                }
                if (character < 0) {
                    return null;
                }
                if (character == '\n' || character == '\r') {
                    out.flush();
                    return line.toString();
                }
                if (character == 3) {
                    out.println();
                    out.flush();
                    return null;
                }
                if (character >= 32) {
                    line.append((char) character);
                }
            }
        } catch (IOException _) {
            return null;
        } finally {
            Signals.unregister("INT", previous);
        }
    }

    /** @return {@code "h"} where no browser can open, {@code "w"} on a desktop */
    private static String preselectedWhere(boolean hereFirst) {
        return hereFirst ? "h" : "w";
    }

    private static boolean isWhereChoice(String answer) {
        return WHERE_CHOICES.contains(answer);
    }

    private static String notOfferedWhere(String locale, String answer, @Nullable String line, boolean hereFirst) {
        if ("?".equals(answer)) {
            return MessageCatalogue.format(locale, "operator.entry.where_help", Map.of());
        }
        // The keys that are taken, the preselected one first: the same list the answer is matched against.
        var preselected = preselectedWhere(hereFirst);
        var offered = "Enter, " + preselected + ", "
                            + WHERE_CHOICES.stream().filter(choice -> !choice.equals(preselected))
                            .collect(Collectors.joining(", "))
                            + ", " + ChoicePrompt.leaveKey(locale) + ", ?";
        return MessageCatalogue.format(locale, "operator.dialogue.not_offered", Map.of(
                            "input", TerminalSanitizer.sanitizeLine(line), "offered", offered));
    }

    /**
     * Re-reads the status after the dialogue, so the badge the console keeps matches the state the
     * dialogue left: no setup badge once the machine is onboarded, the completed step otherwise.
     * A refresh that cannot be read keeps what the entry flow already had: the dialogue does not
     * make the entry result worse, so the console still opens with a status and badges.
     *
     * @param runtime       the runtime client
     * @param status        the status the entry flow read before the dialogue
     * @param consoleBadges the badges the entry flow built before the dialogue
     * @param loc           the interface locale the dialogue ended with: its first step may have changed it
     * @return the entry result with the refreshed status and badges, or the pre-dialogue ones
     */
    private EntryResult refreshedAfterDialogue(RuntimeClient runtime, Map<String, Object> status,
                        List<ConsoleBadge> consoleBadges, String loc) {
        var strBadges = consoleBadges.stream().map(ConsoleBadge::text).toList();
        try {
            var refreshed = StatusCommand.fetch(runtime);
            var projectBadges = readProjectBadgesOrFallback(loc, runtime, consoleBadges);
            var cBadges = consoleBadges(loc, refreshed, projectBadges);
            return new EntryResult(refreshed, cBadges.stream().map(ConsoleBadge::text).toList(),
                                null, null, cBadges);
        } catch (IOException _) {
            return new EntryResult(status, strBadges, null, null, consoleBadges);
        }
    }

    private List<ConsoleBadge> readProjectBadgesOrFallback(String locale, RuntimeClient runtime,
                        List<ConsoleBadge> fallback) {
        try {
            return readProjectSetupConsoleBadges(locale, runtime);
        } catch (IOException _) {
            return fallback.stream()
                                .filter(b -> b.kind() == ConsoleBadge.Kind.PROJECT_SETUP)
                                .toList();
        }
    }

    /**
     * Hands the guided path over to the one state dialogue ({@code CLI-UC-S-06}): the operator
     * follows the runtime's onboarding states until the machine is ready or leaves with {@code q}.
     *
     * @param runtime the runtime client
     * @param out     the output
     * @param reader  the console's line reader
     * @param locale  the interface locale
     */
    private String runOnboardingDialogue(RuntimeClient runtime, PrintWriter out, LineReader reader,
                        String locale, boolean introAlreadyShown) {
        var style = OperatorStyle.of(context);
        var dialogue = new StateDialogue(new OnboardingSource(runtime, context.gate(), this.aspects), out, locale,
                            (loc, stateId) -> new ChoicePrompt(reader, out, loc, stateId).style(style)).style(style)
                            .suppressEntryIntro(introAlreadyShown);
        dialogueStopped = false;
        dialogueRan = true;
        try {
            dialogue.run();
        } catch (StartPrompt.StartLeftException | StartPrompt.MissingInputException _) {
            // leaving the dialogue sends nothing; the runtime keeps the state it reports
            dialogueStopped = true;
        } catch (OperatorRefusedException e) {
            RefusalRenderer.render(out, context, e);
            out.flush();
        } catch (IOException _) {
            out.println(MessageCatalogue.format(locale, "onboard.error.no_state", Map.of()));
            out.flush();
        }
        return dialogue.locale();
    }

    private EntryResult runOnboarded(RuntimeClient runtime, Map<String, Object> status,
                        PrintWriter out, boolean isSsh, int webPort) throws IOException {
        var loc = context.clientEnvironment().locale();
        var cBadges = consoleBadges(loc, status,
                            readProjectSetupConsoleBadgesQuiet(loc, runtime));
        var badges = cBadges.stream().map(ConsoleBadge::text).toList();
        var result = context.gate().permits()
                            ? openWebAccess(runtime, status, out, loc, new WebTarget(isSsh, webPort),
                            badges, cBadges)
                            : new EntryResult(status, badges, null, null, cBadges);
        printReportsArrivalNotice(runtime, out);
        out.flush();
        return result;
    }

    /**
     * Offers the web app and a pairing code: enabling the loopback listener and issuing a code are
     * acts, so the entry flow offers them only where the operator gate would let an act run. A
     * refused act leaves the console a read-only view, and the refusal appears when one is typed.
     *
     * @param runtime       the runtime client
     * @param status        the status the entry flow read
     * @param out           the console's writer
     * @param locale        the interface locale in effect after the dialogue
     * @param web           whether this is an SSH session and the web port
     * @param badges        the prompt badges
     * @param consoleBadges the structured prompt badges
     * @return the entry result carrying the pairing code, or none where web access is not open
     */
    private EntryResult openWebAccess(RuntimeClient runtime, Map<String, Object> status, PrintWriter out,
                        String locale, WebTarget web, List<String> badges,
                        List<ConsoleBadge> consoleBadges) {
        var webPort = web.port();
        if (!webAccessOpen(runtime, status, webPort, out, locale)) {
            return new EntryResult(status, badges, null, null, consoleBadges);
        }

        EntryResult result;
        if (web.ssh()) {
            out.println(OperatorStyle.done(MessageCatalogue.format(locale, "operator.entry.web_access",
                                Map.of("url", LOOPBACK_URL_PREFIX + webPort)), OperatorStyle.of(context)));
            var pairing = issueOrReport(runtime, webPort, PairingVerb.PAIR, out, locale);
            if (pairing == null) {
                return new EntryResult(status, badges, null, null, consoleBadges);
            }
            printSshWaysIn(out, webPort, pairing, locale);
            result = new EntryResult(status, badges, pairing, pairing.url(), consoleBadges);
        } else {
            var pairedDevice = findPairedBrowser(runtime, locale);
            if (pairedDevice != null) {
                out.println(OperatorStyle.done(MessageCatalogue.format(locale, "operator.entry.web_app_paired",
                                    Map.of("url", LOOPBACK_URL_PREFIX + webPort,
                                                        KEY_LABEL, TerminalSanitizer.sanitizeLine(pairedDevice))), OperatorStyle.of(context)));
                result = new EntryResult(status, badges, null, LOOPBACK_URL_PREFIX + webPort, consoleBadges);
            } else {
                out.println(OperatorStyle.done(MessageCatalogue.format(locale, "operator.entry.web_access",
                                    Map.of("url", LOOPBACK_URL_PREFIX + webPort)), OperatorStyle.of(context)));
                var pairing = issueOrReport(runtime, webPort, PairingVerb.OPEN, out, locale);
                if (pairing == null) {
                    return new EntryResult(status, badges, null, null, consoleBadges);
                }
                tryOpenBrowser(out, pairing, webPort, locale);
                result = new EntryResult(status, badges, pairing, pairing.url(), consoleBadges);
            }
        }
        return result;
    }

    private void printReportsArrivalNotice(RuntimeClient runtime, PrintWriter out) {
        try {
            var response = runtime.send(HttpRequest.get("/api/v1/reports"));
            if (response.status() == 200) {
                var page = ReportsPage.fromJson(response.bodyText());
                if (page.unreadCount() > 0) {
                    // The line names the moment in the display layer's short style, the design's
                    // `since yesterday 18:40`, never the wire's ISO instant, and never a relative age
                    // that `seit` cannot take (doc/design/terminal-client/24-reports.adoc#arrival). A
                    // read that names no time has no moment to name: the catalogue's count-only line,
                    // so no dangling `since` stands where the time would be.
                    var locale = context.clientEnvironment().locale();
                    var arrivalLine = page.oldestUnreadTime() == null
                                        ? MessageCatalogue.format(locale, "report.arrival.line_now",
                                        Map.of("count", page.unreadCount()))
                                        : MessageCatalogue.format(locale, "report.arrival.line",
                                        Map.of("count", page.unreadCount(), "time",
                                                            Display.time(locale,
                                                                                page.oldestUnreadTime(),
                                                                                Display.TimeStyle.SHORT,
                                                                                context.clock())));
                    var hint = MessageCatalogue.get(locale, "operator.reports.arrival_hint");
                    out.println(Glyphs.SQUARE + " " + arrivalLine + Glyphs.SEP + hint);
                }
            }
        } catch (IOException _) {
            // best-effort arrival notice
        }
    }

    private void tryOpenBrowser(PrintWriter out, PairingCode pairing, int port, String locale) {
        var url = pairing.url();
        // The address is the runtime's text and goes to the program that opens the browser: only a web
        // address is handed over, as `web open` does it.
        var address = WebAddress.of(url);
        if (address.isEmpty()) {
            out.println(MessageCatalogue.format(locale, "operator.entry.no_browser",
                                Map.of(REASON, MessageCatalogue.get(locale, "operator.entry.no_web_address"))));
            printWaysIn(out, port, pairing, locale);
            return;
        }
        try {
            context.openBrowser(address.get());
            out.println(OperatorStyle.done(MessageCatalogue.format(locale, "operator.entry.browser_opened",
                                Map.of("minutes", pairing.validMinutes(context.clock()))), OperatorStyle.of(context)));
            out.println(MessageCatalogue.format(locale, "operator.entry.browser_url", Map.of("url", url)));
            out.println(MessageCatalogue.format(locale, "operator.entry.browser_code",
                                Map.of("code", pairing.code(), "time", pairing.validUntil(context.clock()))));
        } catch (IOException | IllegalArgumentException e) {
            out.println(MessageCatalogue.format(locale, "operator.entry.no_browser",
                                Map.of(REASON, TerminalSanitizer.sanitizeLine(e.getMessage() != null
                                                    ? e.getMessage() : e.getClass().getSimpleName()))));
            printWaysIn(out, port, pairing, locale);
        }
    }

    private void printSshWaysIn(PrintWriter out, int port, PairingCode pairing, String locale) {
        out.println(MessageCatalogue.format(locale, "operator.entry.ssh_session", Map.of()));
        printWaysIn(out, port, pairing, locale);
    }

    private void printWaysIn(PrintWriter out, int port, PairingCode pairing, String locale) {
        var code = pairing.code();
        var validUntil = pairing.validUntil(context.clock());
        out.println(MessageCatalogue.format(locale, "operator.entry.ways_in", Map.of()));
        out.println(MessageCatalogue.format(locale, "operator.entry.forward", Map.of()));
        // A command the operator copies: the writer never breaks it, so the copy is one line.
        var command = AsciiOutput.verbatim(out);
        command.println(sshCommandLine(locale, port));
        command.flush();
        out.println(MessageCatalogue.format(locale, "operator.entry.open", Map.of()));
        out.println(MessageCatalogue.format(locale, "operator.entry.open_url",
                            Map.of("url", LOOPBACK_URL_PREFIX + port + PAIR_CODE + code)));
        out.println(MessageCatalogue.format(locale, "operator.entry.code",
                            Map.of("code", code, "time", validUntil)));
    }

    /**
     * @param locale the interface locale
     * @param port   the port of the loopback listener
     * @return the command that forwards the port from the operator's own computer, without the
     *         indentation the ways in print it with
     */
    String sshCommand(String locale, int port) {
        return sshCommandLine(locale, port).strip();
    }

    private String sshCommandLine(String locale, int port) {
        var user = context.environment().getOrDefault("USER", System.getProperty("user.name", "user"));
        return MessageCatalogue.format(locale, "operator.entry.ssh_command",
                            Map.of("port", port, "user", user, "host", getHostname()));
    }

    /**
     * Opens web access where the status does not name it open, and says why where it stays closed: the
     * console opens either way, without an address nobody answers on.
     *
     * @return whether web access is open
     */
    private boolean webAccessOpen(RuntimeClient runtime, Map<String, Object> status, int port, PrintWriter out,
                        String locale) {
        var before = WebAccess.of(status);
        if (Boolean.TRUE.equals(before.open())) {
            return true;
        }
        Boolean open;
        try {
            open = WebAccess.openLoopback(runtime, before, port);
        } catch (IOException refused) {
            out.println(OperatorStyle.paintByLeadingGlyph(MessageCatalogue.format(locale, "operator.entry.web_failed",
                                Map.of(REASON, TerminalSanitizer.sanitizeLine(reasonOf(refused, locale)))),
                                OperatorStyle.of(context)));
            return false;
        }
        if (Boolean.TRUE.equals(open)) {
            return true;
        }
        out.println(OperatorStyle.paintByLeadingGlyph(CommandWords.here(context, MessageCatalogue.format(locale,
                            open == null ? "operator.web.not_confirmed" : "operator.web.not_open", Map.of())),
                            OperatorStyle.of(context)));
        return false;
    }

    /** @return the runtime's own words for the refusal, which name the port, or the catalogue's without them */
    private static String reasonOf(IOException refused, String locale) {
        if (refused instanceof OperatorRefusedException refusal) {
            var message = refusal.serverMessage();
            if (message != null && !message.isBlank()) {
                return message;
            }
        }
        var text = OperatorRefusedException.screenText(refused, locale);
        return text.isBlank() ? refused.getClass().getSimpleName() : text;
    }

    /**
     * Issues a pairing code via runtime {@code POST /api/v1/web/pairings}. Only the runtime issues
     * a code: an answer that carries none is refused, never replaced by a code of the client's own,
     * which no device could redeem.
     *
     * @param runtime the runtime client
     * @param port    the web port
     * @param verb    the verb the code is issued for, which the runtime records with the device
     * @return the issued pairing code and url
     * @throws IOException on transport failure, or when the runtime issues no code; a refusal whose
     *                     body names a code or a message is an {@link OperatorRefusedException}, so
     *                     the screen shows the runtime's reason in the operator's locale
     */
    public PairingCode issuePairingCode(RuntimeClient runtime, int port, PairingVerb verb) throws IOException {
        return issuePairingCode(runtime, port, verb, null);
    }

    /**
     * Issues a pairing code that carries the label the device is to be recorded with.
     *
     * @param runtime the runtime client
     * @param port    the web port
     * @param verb    the verb the code is issued for, which the runtime records with the device
     * @param label   the label of the device, or {@code null} when the operator named none
     * @return the issued pairing code, its url and the moment its validity ends
     * @throws IOException on transport failure, or when the runtime issues no code, as
     *                     {@link #issuePairingCode(RuntimeClient, int, PairingVerb)} has it
     */
    public PairingCode issuePairingCode(RuntimeClient runtime, int port, PairingVerb verb, @Nullable String label)
                        throws IOException {
        return issuePairingCode(runtime, port, verb, label, context.clientEnvironment().locale());
    }

    private PairingCode issuePairingCode(RuntimeClient runtime, int port, PairingVerb verb, @Nullable String label,
                        String locale) throws IOException {
        var response = runtime.send(HttpRequest.json("POST", "/api/v1/web/pairings",
                            pairingRequest(verb, label).toJson()));
        if (response.status() >= 400) {
            var refusal = new OperatorRefusedException("web pair", response);
            var message = refusal.serverMessage();
            if (refusal.rawCode() != null || message != null && !message.isBlank()) {
                throw refusal;
            }
        }
        if (response.status() == 200 || response.status() == 201) {
            var json = JsonTree.asObject(JsonTree.parse(response.body()));
            if (json != null && json.get("code") instanceof String code && !code.isBlank()) {
                var url = json.get("url") instanceof String given && !given.isBlank()
                                    ? given
                                    : LOOPBACK_URL_PREFIX + port + PAIR_CODE + code;
                var pairing = PairingCode.issued(code, url, JsonTree.integer(json, "expires_in_seconds"),
                                    context.clock());
                context.pairingIssued(pairing);
                return pairing;
            }
        }
        throw new IOException(MessageCatalogue.format(locale,
                            "operator.entry.no_code", Map.of("status", response.status())));
    }

    private static PairingRequest pairingRequest(PairingVerb verb, @Nullable String label) {
        return new PairingRequest(verb,
                            label != null && !label.isBlank() ? TerminalSanitizer.sanitizeLine(label) : null);
    }

    /**
     * Issues a pairing code for the entry, which opens the console with or without one: a code the
     * runtime does not issue is reported with the console's own line, and the entry goes on without it.
     *
     * @param runtime the runtime client
     * @param port    the web port
     * @param verb    {@code open} where the entry opens the browser itself, {@code pair} where it does not
     * @param out     the entry's writer
     * @return the issued code, or {@code null} when the runtime issued none
     */
    private @Nullable PairingCode issueOrReport(RuntimeClient runtime, int port, PairingVerb verb, PrintWriter out,
                        String locale) {
        try {
            return issuePairingCode(runtime, port, verb, null, locale);
        } catch (IOException e) {
            var reason = OperatorRefusedException.screenText(e, locale);
            out.println(MessageCatalogue.format(locale, "operator.console.code_failed",
                                Map.of(REASON, TerminalSanitizer.sanitizeLine(reason.isEmpty()
                                                    ? e.getClass().getSimpleName() : reason))));
            return null;
        }
    }

    /**
     * Finds the browser of this machine among the paired devices of {@code GET /api/v1/web/devices}:
     * a device that {@code web open} or the desktop entry paired ({@code paired_by: open}).
     * <p>
     * The listener a pairing arrived on does not tell: a browser on another computer that pairs
     * through an SSH forward arrives on the loopback listener as well, with the code {@code web pair}
     * or the SSH entry issued, and the desktop entry must still issue a code for the browser here
     * ({@code 01-cli-and-installer.adoc}, <em>Open on the same machine</em>).
     *
     * @param runtime the runtime client
     * @return the label of that device, or {@code null} when none was paired from this machine or
     *         the devices cannot be read
     */
    public @Nullable String findPairedBrowser(RuntimeClient runtime) {
        return findPairedBrowser(runtime, context.clientEnvironment().locale());
    }

    private @Nullable String findPairedBrowser(RuntimeClient runtime, String locale) {
        try {
            var response = runtime.send(HttpRequest.get("/api/v1/web/devices"));
            if (response.status() == 200 && JsonTree.parse(response.body()) instanceof List<?> list) {
                for (var item : list) {
                    if (item instanceof Map<?, ?> dev && PairingVerb.OPEN.wireValue().equals(dev.get("paired_by"))) {
                        return dev.get(KEY_LABEL) instanceof String label && !label.isBlank()
                                            ? label
                                            : MessageCatalogue.format(locale,
                                            "operator.entry.local_browser", Map.of());
                    }
                }
            }
        } catch (IOException _) {
            // not reachable
        }
        return null;
    }

    static boolean isMachineOnboarded(Map<String, Object> status) {
        if (Boolean.TRUE.equals(status.get("onboarded"))) {
            return true;
        }
        if (status.get("machine") instanceof Map<?, ?> machine && Boolean.TRUE.equals(machine.get("onboarded"))) {
            return true;
        }
        return status.get("onboard") instanceof Map<?, ?> onboard
                            && ("onboard.completed".equals(onboard.get("state"))
                            || Boolean.TRUE.equals(onboard.get("completed")));
    }

    static int getCompletedOnboardStep(Map<String, Object> status) {
        if (status.get("onboard") instanceof Map<?, ?> onboard) {
            var step = wholeNumber(onboard.get("step"));
            if (step >= 0) {
                return step;
            }
            var completedSteps = wholeNumber(onboard.get("completed_steps"));
            if (completedSteps >= 0) {
                return completedSteps;
            }
        }
        return 0;
    }

    /**
     * Reads a count, a step or a port the runtime reports: a whole number from {@code 0} to
     * {@link Integer#MAX_VALUE}, as the wire's {@link JsonNumber} or a Java number.
     *
     * @param value the value as the status carries it
     * @return the number, or {@code -1} when the value is no such number (a fraction, a negative or
     *         too large a number, or no number at all)
     */
    static int wholeNumber(@Nullable Object value) {
        long number;
        if (value instanceof JsonNumber json) {
            try {
                number = json.longValue();
            } catch (NumberFormatException _) {
                return -1;
            }
        } else if (value instanceof Integer || value instanceof Long || value instanceof Short || value instanceof Byte) {
            number = ((Number) value).longValue();
        } else {
            return -1;
        }
        return number >= 0 && number <= Integer.MAX_VALUE ? (int) number : -1;
    }

    String stepName(String locale, int step) {
        var nameKey = OnboardingAspect.stepNameKeyOf(step);
        if (nameKey != null) {
            return MessageCatalogue.format(locale, nameKey, Map.of());
        }
        return MessageCatalogue.format(locale, "operator.entry.step_unknown", Map.of("step", step));
    }

    static int getWebPort(Map<String, Object> status) {
        if (status.get("web") instanceof Map<?, ?> web) {
            var port = wholeNumber(web.get("port"));
            // A TCP port is 1 to 65535; anything else is no port to address, and the default applies.
            if (port >= 1 && port <= MAX_PORT) {
                return port;
            }
        }
        return DEFAULT_WEB_PORT;
    }

    static final Duration PROJECT_BADGES_BOUND = Duration.ofSeconds(5);

    @FunctionalInterface
    interface IoCallable<T> {
        T call() throws IOException;
    }

    static <T> T bounded(IoCallable<T> task, Duration bound, String threadName) throws IOException {
        var result = new AtomicReference<T>();
        var failure = new AtomicReference<IOException>();
        var thrown = new AtomicReference<Throwable>();
        var thread = new Thread(() -> {
            try {
                result.set(task.call());
            } catch (IOException e) {
                failure.set(e);
            }
        }, threadName);
        thread.setDaemon(true);
        // A worker that dies on an unexpected exception would otherwise leave `result` unset and
        // the caller to dereference `null`: the handler marks the read failed instead.
        thread.setUncaughtExceptionHandler((_, error) -> thrown.set(error));
        thread.start();
        try {
            // A bound below a millisecond rounds to 0, which joins forever: the clamp keeps the
            // call bounded.
            thread.join(Math.max(1L, bound.toMillis()));
        } catch (InterruptedException e) {
            thread.interrupt();
            Thread.currentThread().interrupt();
            throw new IOException("interrupted while waiting for " + threadName, e);
        }
        if (thread.isAlive()) {
            thread.interrupt();
            throw new IOException("the runtime did not answer within " + bound.toMillis() + " ms");
        }
        if (thrown.get() != null) {
            throw new IOException("the read failed in " + threadName, thrown.get());
        }
        if (failure.get() != null) {
            throw failure.get();
        }
        var value = result.get();
        if (value == null) {
            throw new IOException("the read in " + threadName + " answered nothing");
        }
        return value;
    }

    /**
     * Builds structured prompt badges for console consumption. A machine that is set up carries no
     * setup badge.
     *
     * @param locale        the interface locale
     * @param status        the runtime's status
     * @param projectBadges the structured project setup badges
     * @return structured badges
     */
    static List<ConsoleBadge> consoleBadges(String locale, Map<String, Object> status,
                        List<ConsoleBadge> projectBadges) {
        var badges = new ArrayList<ConsoleBadge>();
        if (!isMachineOnboarded(status)) {
            badges.add(machineSetupBadge(locale, getCompletedOnboardStep(status)));
        }
        badges.addAll(projectBadges);
        badges.addAll(extractWaitingConsoleBadges(locale, status));
        return badges;
    }

    /**
     * The badge of a machine whose setup is not complete: the step the run stopped at, which is the
     * one it goes on with after the last step done ({@code setup 3/8} beside {@code [3/8] Harnesses}).
     *
     * @param locale    the interface locale
     * @param completed the number of the last step done, {@code 0} before the first
     * @return the badge
     */
    private static ConsoleBadge machineSetupBadge(String locale, int completed) {
        return ConsoleBadge.machineSetup(ConsolePrompt.formatMachineSetupBadge(locale,
                            OnboardingAspect.stepAfter(completed), OnboardingAspect.FIRST_RUN_STEPS));
    }

    static List<ConsoleBadge> readProjectSetupConsoleBadges(String locale, RuntimeClient runtime) throws IOException {
        return readProjectSetupConsoleBadges(locale, runtime, PROJECT_BADGES_BOUND);
    }

    static List<ConsoleBadge> readProjectSetupConsoleBadges(String locale, RuntimeClient runtime, Duration bound) throws IOException {
        return bounded(() -> {
            var response = runtime.send(HttpRequest.get("/api/v1/project-onboardings"));
            if (response.status() != 200) {
                throw new IOException("HTTP " + response.status() + " from /api/v1/project-onboardings");
            }
            var body = JsonTree.asObject(JsonTree.parse(response.body()));
            if (body == null || !(body.get("onboardings") instanceof List<?> items)) {
                throw new IOException("Missing onboardings in /api/v1/project-onboardings response");
            }
            var badges = new ArrayList<ConsoleBadge>();
            for (var item : items) {
                var badge = parseProjectOnboardingItem(item, locale);
                if (badge != null) {
                    badges.add(badge);
                }
            }
            return List.copyOf(badges);
        }, bound, "project-onboardings-read");
    }

    private static @Nullable ConsoleBadge parseProjectOnboardingItem(Object item, String locale) {
        var map = JsonTree.asObject(item);
        if (map == null) {
            return null;
        }
        try {
            var being = BeingAddedProject.fromMap(map);
            // A pre-enrolment run is entry-scoped and has no project id: the contract carries the
            // address in its continue link (project-onboarding.adoc#several). A run whose contract
            // carries no link still shows as a badge, named by its checkout, but offers no
            // continuation: the directory name is not an entry id.
            var display = checkoutDirectoryName(being.checkoutPath());
            if (display != null) {
                var text = ConsolePrompt.formatProjectSetupBadge(locale,
                                    display, being.stepNumber(), being.totalSteps());
                return ConsoleBadge.projectSetup(entryAddress(being), text);
            }
        } catch (IOException _) {
            // skip malformed entries
        }
        return null;
    }

    /**
     * Reads the address a being-added project's run is continued by: the entry id the contract's
     * {@code continue_link} names. A run whose contract carries no link has no address the daemon
     * serves — the checkout directory name is not an entry id — so it gets none and the badge stops
     * offering a continuation (`project add <path>` still continues it).
     *
     * @param being the run as the runtime reports it
     * @return the entry id, or {@code null} when the contract carries no link
     */
    static @Nullable String entryAddress(BeingAddedProject being) {
        return entryId(being.continueLink());
    }

    /**
     * @param continueLink the contract's continuation link ({@code /api/v1/entries/{entry_id}/continue})
     * @return the id the link addresses, decoded, or {@code null} when the link names none
     */
    static @Nullable String entryId(@Nullable String continueLink) {
        if (continueLink == null || continueLink.isBlank()) {
            return null;
        }
        var match = ENTRY_LINK.matcher(continueLink);
        if (!match.find()) {
            return null;
        }
        var raw = match.group(1);
        try {
            // A path segment keeps `+` as a plus; URLDecoder would read it as a space. Decoding it
            // as `%2B` first keeps an id such as `ent+a` intact on its way back to the runtime.
            var decoded = URLDecoder.decode(raw.replace("+", "%2B"), StandardCharsets.UTF_8);
            return decoded.isBlank() ? null : decoded;
        } catch (IllegalArgumentException _) {
            // A segment that is not valid percent-encoding is taken as it stands.
            return raw;
        }
    }

    static List<ConsoleBadge> readProjectSetupConsoleBadgesQuiet(String locale, RuntimeClient runtime) {
        try {
            return readProjectSetupConsoleBadges(locale, runtime);
        } catch (IOException _) {
            return List.of();
        }
    }

    private static @Nullable String checkoutDirectoryName(String checkoutPath) {
        if (checkoutPath.isBlank()) {
            return null;
        }
        try {
            var name = Path.of(checkoutPath).getFileName();
            return name == null || name.toString().isBlank() ? null : name.toString();
        } catch (InvalidPathException _) {
            return null;
        }
    }

    static List<String> extractWaitingBadges(Map<String, Object> status) {
        return extractWaitingBadges("en", status);
    }

    static List<String> extractWaitingBadges(String locale, Map<String, Object> status) {
        return extractWaitingConsoleBadges(locale, status).stream()
                            .map(ConsoleBadge::text)
                            .toList();
    }

    static List<ConsoleBadge> extractWaitingConsoleBadges(String locale, Map<String, Object> status) {
        if (!(status.get("needs_operator") instanceof Map<?, ?> needs)) {
            return List.of();
        }
        var badges = new ArrayList<ConsoleBadge>();
        for (var entry : needs.entrySet()) {
            var count = wholeNumber(entry.getValue());
            if (count < 0) {
                continue;
            }
            var kind = badgeKindOf(String.valueOf(entry.getKey()));
            var badgeText = ConsolePrompt.formatBadge(locale, kind, count);
            if (badgeText != null) {
                badges.add(ConsoleBadge.waiting(kind, count, badgeText));
            }
        }
        return badges;
    }

    /**
     * @param wireKind the kind the status names a count by
     * @return the contract's kind {@code waiver} for every spelling {@link NeedsOperatorKind} reads as
     *         the waiver (the specification's one included), so a runtime that still sends it badges a
     *         waiver; every other kind as it stands
     */
    private static String badgeKindOf(String wireKind) {
        return NeedsOperatorKind.fromValue(wireKind) == NeedsOperatorKind.WAIVER
                            ? NeedsOperatorKind.WAIVER.value()
                            : wireKind;
    }

    private String getHostname() {
        var host = context.environment().get("HOSTNAME");
        if (host != null && !host.isBlank()) {
            return host;
        }
        try {
            return InetAddress.getLocalHost().getHostName();
        } catch (UnknownHostException _) {
            return "localhost";
        }
    }
}
