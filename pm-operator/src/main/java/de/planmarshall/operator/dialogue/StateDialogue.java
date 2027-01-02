/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator.dialogue;

import java.io.IOException;
import java.io.PrintWriter;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.locks.LockSupport;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.display.Display;
import de.planmarshall.api.interaction.OperatorStateResource;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.onboarding.ConsentAnswer;
import de.planmarshall.api.onboarding.OnboardingAspect;
import de.planmarshall.api.resource.ApiErrorCode;
import de.planmarshall.api.speech.SpeechMethod;
import de.planmarshall.api.speech.SpeechProvider;
import de.planmarshall.operator.AsciiOutput;
import de.planmarshall.operator.OperatorRefusedException;
import de.planmarshall.operator.PrintedLines;
import de.planmarshall.operator.StartPrompt;
import de.planmarshall.operator.TerminalSanitizer;
import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.Style;
import de.planmarshall.operator.tui.TuiLayout;

/**
 * One dialogue over the states a runtime reports ({@code CLI-UC-S-06}, {@code CLI-UC-P-01}): fetch
 * the state, render its frame (step line, content, prompt), read the choice, send the chosen link,
 * and repeat until the state is final or the operator leaves with {@code q}.
 *
 * <p>The texts of a frame come from the catalogue by state id: the title from
 * {@code onboard.<state id>.title} (or {@code project.<state id>.title}), the label of a reported
 * fact from the state's own label key, the label of a link from {@code onboard.link.<link id>}.
 * Nothing the runtime reports is ever printed as a raw identifier: a state without a catalogue
 * title shows the labelled fallback, a field without a label is not printed.
 *
 * <p>The same renderer serves the machine onboarding and the onboarding of a project; what differs
 * is the {@link Source} the dialogue reads, never the frame. A state with no link is a state whose
 * runtime is still working: the dialogue re-reads it after a bounded pause instead of asking.
 */
public final class StateDialogue {

    /**
     * The states a project's setup reports and the step each belongs to: the one table
     * {@link #projectStepOf} reads, so no second list mirrors it.
     */
    static final Map<String, String> PROJECT_STEP_BY_STATE = projectSteps();

    private static final long INITIAL_POLL_NANOS = 10_000_000L;
    private static final long MAX_POLL_NANOS = 500_000_000L;
    private static final String SPLIT = "[\\s,]+";
    private static final String SECRET = "secret";
    private static final String TOKEN = "token";
    private static final String PROVIDERS_CREDENTIALS = "providers.credentials";
    private static final String ENUM = "enum";
    /** What Enter does at a field whose value may stay open. */
    private static final String ENTER_SKIP = "operator.dialogue.enter_skip";
    /** What Enter does at a list that needs an answer and takes an empty one. */
    private static final String ENTER_NONE = "operator.dialogue.enter_none";

    /**
     * The clock and pause of a working wait; tests inject a fake clock so a wait holds past a bound
     * without sleeping.
     */
    public interface Pacer {

        /**
         * @param nanos the time to pause
         */
        void pauseNanos(long nanos);
    }

    private static final Pacer DEFAULT_PACER = LockSupport::parkNanos;
    private static final String PROJECT_PREFIX = "project.";
    private static final String SETUP_PREFIX = "setup.";
    private static final String TEAM_TITLE = "project.team.title";
    private static final String LANDING_TITLE = "project.landing.title";
    private static final String ARCHITECTURE_TITLE = "project.architecture.title";
    /** The titles of the states whose text the catalogue keeps under the step and not under the state's id. */
    private static final Map<String, String> PROJECT_TITLE_BY_STATE = Map.of(
                        "project.operator", "project.own.title",
                        "setup.project-settings", TEAM_TITLE,
                        "setup.seed-build-map", TEAM_TITLE,
                        "setup.detect-domains", ARCHITECTURE_TITLE,
                        "setup.discover-modules", ARCHITECTURE_TITLE,
                        "setup.select-providers", LANDING_TITLE,
                        "setup.configure-finalize", LANDING_TITLE,
                        "setup.qualify-consent", "project.qualify.consent.title",
                        "setup.enrich-consent", "project.enrich.consent.title",
                        "setup.commit-changes", "project.commit.title");
    private static final String ONBOARD_PREFIX = "onboard.";
    private static final String COMPLETED_KIND = "completed";
    private static final String NAME = "name";
    private static final String SUMMARY = "summary";
    private static final String VALUE = "value";
    private static final String REASON = "reason";
    private static final String PROVIDER = "provider";
    private static final String ASPECT = "aspect";
    private static final String STATE = "state";
    private static final String PARAMS = "params";
    private static final String STEP_SUMMARIES = "step_summaries";
    private static final String ONBOARD_FIELD = "onboard.field.";
    private static final String ROLE = "role";
    private static final String MODEL_ID = "model_id";
    private static final String HARNESS_ID = "harness_id";
    private static final String FACTS = "facts";
    private static final String LINKS = "links";
    private static final String STEP_KEY_PREFIX = "onboard.step.";
    private static final String STEP_OWN = "own";
    private static final String STEP_KIT = "kit";
    private static final String STEP_ENROLMENT = "enrolment";
    private static final String STEP_ARCHITECTURE = "architecture";
    private static final String STEP_LANDING = "landing";
    private static final String STEP_DESCRIPTIONS = "descriptions";
    private static final String STEP_COMMIT = "commit";
    private static final String OPERATOR = "operator";
    private static final String STEP_ROLES = "roles";
    private static final String STEP_PROVIDERS = "providers";
    private static final String AVAILABLE = "available";
    private static final String DONE = "done";
    private static final String ONBOARD_COMPLETED = "onboard.completed";
    private static final String LANGUAGE_CHOOSE = "language.choose";
    /** The implicit link of a later run's operator wait that returns to the settings. */
    static final String STEP_OUT = "step_out";
    /** The catalogue key of the fixed reason a step out carries, because the link requires one. */
    private static final String STEP_OUT_REASON_KEY = "onboard.step_out.reason";
    /** The member of a step out body that carries the client's fixed reason. */
    private static final String FIELD_REASON = "reason";
    private static final String PROJECT_COMPLETED = "project.completed";
    private static final String TOTAL_PARAM = "total";

    /** The step every project state of the checkout phase names. */
    private static final String CHECKOUT_STEP = "checkout";
    private static final String UNKNOWN = "onboard.state.unknown";
    private static final String LABEL = "label";
    private static final String TOTAL_STEPS_FIELD = "total_steps";
    private static final String STEP_FIELD = "step";
    private static final String COMPLETED_STEPS_FIELD = "completed_steps";
    private static final int CONTENT_WIDTH = 76;
    private static final String ID_FIELD = "id";
    private static final String EFFORT = "effort";
    private static final String VERSION = "version";
    private static final String CURRENT = "current";
    private static final String DEFAULT_FIELD = "default";
    private static final String CAUSE = "cause";
    private static final String FIX = "fix";
    private static final String PROJECT_FIELD = "project";
    private static final String TITLE_FIELD = "title";
    private static final String INDEX_FIELD = "index";
    private static final String STORE_FIELD = "store";
    private static final String ROLES_FIELD = "roles";
    private static final String HARNESSES_FIELD = "harnesses";
    private static final String KNOWN_FIELD = "known";
    private static final String NAMES = "names";
    private static final String STORES = "stores";
    private static final String HARNESS_FIELD = "harness";
    private static final String FIGURES = "figures";
    private static final String SUPPORTED = "supported";
    private static final String WORKER_ELIGIBLE = "worker_eligible";
    private static final String FOUND = "found";
    private static final String READY = "ready";
    private static final String RECOMMENDED = "recommended";
    private static final String TOKEN_USAGE = "token_usage";
    private static final String MISSING_FIGURES = "missing_figures";
    private static final String VERIFICATION = "verification";
    private static final String STAGES = "stages";
    private static final String FINDINGS = "findings";
    private static final String RESULT = "result";
    private static final String COVERAGE = "coverage";
    private static final String PASSED = "passed";
    private static final String FAILED = "failed";
    private static final String RUNNING = "running";
    private static final String NOT_REPORTED = "not_reported";
    private static final String ITEM = "item";
    private static final String PATH = "path";
    private static final String COUNT = "count";
    private static final String DIGEST = "digest";
    private static final int DIGEST_END = 6;
    private static final String DEPARTURE = "departure";
    private static final String TOKEN_STORED = "token_stored";
    private static final String NOT_AVAILABLE = "onboard.providers.select.not_available";
    private static final String HARNESS_NONE = "harness.none";
    private static final String JOB_KIND = "job";
    /** The outcomes a job reports to the runtime: nobody chooses them. */
    private static final Set<String> JOB_OUTCOMES = Set.of("submitted", "infeasible", "lost");
    private static final String ITEM_GAP = "   ";
    private static final String PARTIAL = "partial";
    private static final String USAGE = "usage";
    private static final String STAGE = "stage";
    private static final String FINDING = "finding";
    private static final String HINT = "install_hint";
    private static final String ITEM_HEADER_KEY = "onboard.state.item_header";
    private static final Set<String> FLAG_FIELDS = Set.of(FOUND, SUPPORTED, WORKER_ELIGIBLE,
                        AVAILABLE, READY, RECOMMENDED, DEFAULT_FIELD);

    /**
     * Creates one prompt whose locale the dialogue supplies, so a recorded language switch takes
     * effect on the next state's prompt at once.
     */
    @FunctionalInterface
    public interface PromptFactory {
        ChoicePrompt create(String locale, String stateId);
    }

    /**
     * One link a state offers.
     *
     * @param id          the link's id as the runtime reports it
     * @param rel         the link relation, if the runtime reports one
     * @param preselected whether Enter takes this link
     * @param params      the free-parameter descriptors of the link, by parameter name
     */
    public record Link(String id, @Nullable String rel, boolean preselected,
    Map<String, String> params) {

        public Link {
            Objects.requireNonNull(id, "id");
            params = Collections.unmodifiableMap(new LinkedHashMap<>(
                                Objects.requireNonNull(params, PARAMS)));
        }

        /**
         * A link that takes no parameters.
         *
         * @param id          the link's id
         * @param rel         the link relation
         * @param preselected whether Enter takes this link
         */
        public Link(String id, @Nullable String rel, boolean preselected) {
            this(id, rel, preselected, Map.of());
        }
    }

    /**
     * One state as the runtime reports it.
     *
     * @param stateId    the state id
     * @param kind       the state's kind, {@code completed} for a final state
     * @param step       the step the state belongs to, 1-based; 0 when the state has no step
     * @param totalSteps the number of steps of the run
     * @param summary    the summary the runtime reports, if any
     * @param facts      the scalar facts the state reports
     * @param links      the links the state offers, in the runtime's order
     */
    public record Frame(String stateId, @Nullable String kind, int step, int totalSteps,
    @Nullable String summary, Map<String, Object> facts, List<Link> links) {

        public Frame {
            Objects.requireNonNull(stateId, "stateId");
            facts = Collections.unmodifiableMap(new LinkedHashMap<>(
                                Objects.requireNonNull(facts, FACTS)));
            links = List.copyOf(Objects.requireNonNull(links, LINKS));
        }

        /**
         * @return whether this state ends the dialogue
         */
        public boolean isFinal() {
            return COMPLETED_KIND.equals(kind) || ONBOARD_COMPLETED.equals(stateId)
                                || PROJECT_COMPLETED.equals(stateId);
        }

        /**
         * @return the link Enter takes, or {@code null} when the state declares no preselection
         */
        public @Nullable Link primary() {
            for (var link : links) {
                if (link.preselected()) {
                    return link;
                }
            }
            return null;
        }
    }

    /**
     * The runtime a dialogue reads and acts on.
     */
    public interface Source {

        /**
         * @return the state the runtime reports now
         * @throws IOException on transport failure
         */
        Frame fetch() throws IOException;

        /**
         * Sends the chosen link.
         *
         * @param linkId the link's id
         * @return the state the runtime reports afterwards
         * @throws IOException on transport failure
         */
        Frame choose(String linkId) throws IOException;

        /**
         * Sends the chosen link together with the values a link with parameters carries.
         *
         * @param linkId the link's id
         * @param values the typed values, by parameter name
         * @return the state the runtime reports afterwards
         * @throws IOException on transport failure
         */
        default Frame choose(String linkId, Map<String, Object> values) throws IOException {
            return choose(linkId);
        }

        /**
         * @return whether the states this source reports are of a later run of one aspect of the
         *         machine's setup, which stands in the states of the first run and has a title of its
         *         own under each ({@code onboard.<state>.title_later})
         */
        default boolean laterRun() {
            return false;
        }

        /**
         * @return the project whose dialogue this is, or {@code null} for the machine level
         */
        default @Nullable String projectId() {
            return null;
        }

        /**
         * @return why an answer given in advance was not sent, so that the state it was meant for asks;
         *         {@code null} where every answer was taken
         */
        default @Nullable String refusal() {
            return null;
        }
    }

    /** One answered state: the link taken and the values typed into its parameters. */
    private record Chosen(Link link, Map<String, Object> values) {
    }

    private final Source source;
    private final PrintWriter out;
    private final @Nullable Function<String, ChoicePrompt> prompts;
    private final @Nullable PromptFactory localizedPrompts;
    private final List<OnboardingAspect> aspects;
    private final Pacer pacer;
    private String locale;
    private boolean suppressEntryIntro;
    private Style style = new Style(false, false);
    /** The choices of the state that stands on the screen, with what is marked in them. */
    private @Nullable MarkedChoices marks;
    /** What stands behind the progress line now: the way out of the wait, or nothing. */
    private String progressHint = "";
    private @Nullable Frame initialFrame;

    /**
     * Creates a dialogue that waits on a working state without a time limit.
     *
     * @param source  the runtime to read and act on
     * @param out     the output of the dialogue
     * @param locale  the interface locale
     * @param prompts creates the strict choice prompt of one state, by its state id
     */
    public StateDialogue(Source source, PrintWriter out, String locale,
                        Function<String, ChoicePrompt> prompts) {
        this(source, Objects.requireNonNull(out, "out"), locale, prompts, null,
                            source instanceof OnboardingSource onboardingSource
                                                ? onboardingSource.aspects()
                                                : List.of(OnboardingAspect.values()));
    }

    /**
     * Creates a dialogue whose prompts follow a language switch.
     *
     * @param source  the runtime to read and act on
     * @param out     the output of the dialogue
     * @param locale  the interface locale
     * @param prompts creates the strict choice prompt of one state, by locale and state id
     */
    public StateDialogue(Source source, PrintWriter out, String locale, PromptFactory prompts) {
        this(source, Objects.requireNonNull(out, "out"), locale, null,
                            Objects.requireNonNull(prompts, "prompts"),
                            source instanceof OnboardingSource onboardingSource
                                                ? onboardingSource.aspects()
                                                : List.of(OnboardingAspect.values()));
    }

    /**
     * Creates a dialogue that waits on a working state without a time limit.
     *
     * @param source  the runtime to read and act on
     * @param out     the output of the dialogue
     * @param locale  the interface locale
     * @param prompts creates the strict choice prompt of one state, by its state id
     * @param aspects the machine onboarding aspects
     */
    StateDialogue(Source source, PrintWriter out, String locale,
                        Function<String, ChoicePrompt> prompts,
                        List<OnboardingAspect> aspects) {
        this(source, out, locale, prompts, null, aspects);
    }

    /**
     * Creates a dialogue with the pacer that drives its working wait, as tests use it.
     *
     * @param source  the runtime to read and act on
     * @param out     the output of the dialogue
     * @param locale  the interface locale
     * @param prompts creates the strict choice prompt of one state, by locale and state id
     * @param pacer   the clock and pause of the working wait
     */
    StateDialogue(Source source, PrintWriter out, String locale, PromptFactory prompts, Pacer pacer) {
        this(source, out, locale, null, prompts,
                            source instanceof OnboardingSource onboardingSource
                                                ? onboardingSource.aspects()
                                                : List.of(OnboardingAspect.values()),
                            pacer);
    }

    /**
     * Creates a dialogue with the pacer that drives its working wait, as tests use it.
     *
     * @param source  the runtime to read and act on
     * @param out     the output of the dialogue
     * @param locale  the interface locale
     * @param prompts creates the strict choice prompt of one state, by its state id
     * @param pacer   the clock and pause of the working wait
     */
    StateDialogue(Source source, PrintWriter out, String locale, Function<String, ChoicePrompt> prompts,
                        Pacer pacer) {
        this(source, out, locale, prompts, null,
                            source instanceof OnboardingSource onboardingSource
                                                ? onboardingSource.aspects()
                                                : List.of(OnboardingAspect.values()),
                            pacer);
    }

    private StateDialogue(Source source, PrintWriter out, String locale,
                        @Nullable Function<String, ChoicePrompt> prompts,
                        @Nullable PromptFactory localizedPrompts, List<OnboardingAspect> aspects) {
        this(source, out, locale, prompts, localizedPrompts, aspects, DEFAULT_PACER);
    }

    private StateDialogue(Source source, PrintWriter out, String locale,
                        @Nullable Function<String, ChoicePrompt> prompts,
                        @Nullable PromptFactory localizedPrompts, List<OnboardingAspect> aspects,
                        Pacer pacer) {
        this.source = Objects.requireNonNull(source, "source");
        this.out = Objects.requireNonNull(out, "out");
        this.locale = Objects.requireNonNull(locale, "locale");
        this.prompts = prompts;
        this.localizedPrompts = localizedPrompts;
        if (prompts == null && localizedPrompts == null) {
            throw new NullPointerException("prompts");
        }
        this.aspects = List.copyOf(Objects.requireNonNull(aspects, "aspects"));
        this.pacer = Objects.requireNonNull(pacer, "pacer");
    }

    /**
     * @return the interface locale the dialogue speaks now
     */
    public String locale() {
        return locale;
    }

    /**
     * Suppresses the {@code onboard.mode} intro and step overview where the entry already printed
     * them, so a first entry never shows the intro twice.
     *
     * @param suppress whether the entry printed the intro
     * @return this dialogue
     */
    public StateDialogue suppressEntryIntro(boolean suppress) {
        this.suppressEntryIntro = suppress;
        return this;
    }

    private ChoicePrompt promptFor(String stateId) {
        var prompt = localizedPrompts != null ? localizedPrompts.create(locale, stateId)
                            : Objects.requireNonNull(prompts).apply(stateId);
        return prompt.style(style);
    }

    /**
     * @param style the colour roles and weights the terminal allows
     * @return this dialogue
     */
    public StateDialogue style(Style style) {
        this.style = Objects.requireNonNull(style, "style");
        return this;
    }

    /**
     * Starts the dialogue with a frame the caller already received instead of reading the state
     * again, so a step that was just chosen is not overtaken by another client.
     *
     * @param frame the first frame to show
     * @return this dialogue
     */
    public StateDialogue initialFrame(Frame frame) {
        this.initialFrame = Objects.requireNonNull(frame, "frame");
        return this;
    }

    /**
     * Runs the dialogue until the state is final or the operator leaves it.
     *
     * @return the final state
     * @throws IOException on transport failure
     */
    public Frame run() throws IOException {
        var frame = initialFrame != null ? initialFrame : source.fetch();
        var display = new DisplayState();
        var working = new WorkingState();
        var pollDelayNanos = INITIAL_POLL_NANOS;
        try {
            while (true) {
                updateDisplay(frame, display, working.prompt);
                if (frame.isFinal()) {
                    return frame;
                }
                if (!frame.links().isEmpty()) {
                    working.stop();
                    pollDelayNanos = INITIAL_POLL_NANOS;
                    var next = answerAndSend(frame);
                    if (next.redraw()) {
                        display.last = null;
                    }
                    frame = next.frame();
                    continue;
                }
                if ("operator_wait".equals(frame.kind())) {
                    // A non-final operator wait without links cannot advance on its own: that is said,
                    // and the dialogue ends instead of polling forever.
                    out.println("  " + MessageCatalogue.format(locale, "operator.dialogue.nothing_to_answer", Map.of()));
                    out.flush();
                    throw new StartPrompt.StartLeftException(true);
                }
                var awaited = awaitWorkingFor(working, frame, display, pollDelayNanos);
                pollDelayNanos = Math.min(pollDelayNanos * 2, MAX_POLL_NANOS);
                frame = awaited.frame();
                display.progressShown = awaited.progressShown();
            }
        } finally {
            working.stop();
        }
    }

    private WorkingStep awaitWorkingFor(WorkingState working, Frame frame, DisplayState display, long pollDelayNanos)
                        throws IOException {
        if (working.prompt == null) {
            working.prompt = promptFor(frame.stateId());
            working.attributes = working.prompt.interruptAsKey();
        }
        return awaitWorking(working.prompt, frame, display.progressShown, pollDelayNanos);
    }

    /** The open working-wait prompt and its interrupt watch, restored when the wait ends. */
    private final class WorkingState {
        private @Nullable ChoicePrompt prompt;
        private ChoicePrompt.@Nullable InterruptWatch attributes;

        void stop() {
            if (prompt != null) {
                prompt.restoreTerminal(attributes);
                prompt = null;
                attributes = null;
            }
        }
    }

    private void updateDisplay(Frame frame, DisplayState display, @Nullable ChoicePrompt workingPrompt) {
        if (SpeechDialogue.inWalk(frame.stateId())) {
            display.speechWalk = true;
        }
        if (frame.equals(display.last)) {
            return;
        }
        if (isWorkingUpdate(frame, display.last, workingPrompt != null)) {
            display.last = frame;
            return;
        }
        if (workingPrompt != null) {
            finishProgress(display.progressShown, !endedInFailure(frame));
            display.progressShown = null;
        }
        printSpeechResult(frame, display);
        render(frame);
        var refusal = source.refusal();
        if (refusal != null && !refusal.equals(display.refusal)) {
            display.refusal = refusal;
            out.println(style.paint(Style.Role.DANGER, "  " + Glyphs.CROSS + " " + refusal));
            out.flush();
        }
        display.last = frame;
    }

    private void printSpeechResult(Frame frame, DisplayState display) {
        if (!display.speechWalk || SpeechDialogue.inWalk(frame.stateId())) {
            return;
        }
        // The walk behind the sent choice is over: the state it returned to names what is allowed.
        display.speechWalk = false;
        for (var line : SpeechDialogue.resultLines(locale, frame)) {
            out.println(line);
        }
        out.flush();
    }

    private static boolean isWorkingUpdate(Frame frame, @Nullable Frame last, boolean working) {
        return working && last != null && !frame.isFinal() && frame.links().isEmpty()
                            && frame.stateId().equals(last.stateId());
    }

    /** The last frame drawn and the progress line currently open on the terminal. */
    private static final class DisplayState {
        private @Nullable Frame last;
        private @Nullable String progressShown;
        private @Nullable String refusal;
        private boolean speechWalk;
    }

    private record Next(Frame frame, boolean redraw) {
    }

    private record WorkingStep(Frame frame, @Nullable String progressShown) {
    }

    private WorkingStep awaitWorking(ChoicePrompt prompt, Frame frame, @Nullable String progressShown,
                        long pauseNanos) throws IOException {
        var progress = showProgress(frame, progressShown, prompt.leaveWhileWorking());
        endWhereLeft(prompt.cancelState(), frame, progress);
        pacer.pauseNanos(pauseNanos);
        var next = fetchInterruptibly(prompt, frame, progress);
        endWhereLeft(prompt.cancelState(), frame, progress);
        if (!next.links().isEmpty() || next.isFinal()) {
            finishProgress(progress, !endedInFailure(next));
            return new WorkingStep(next, null);
        }
        return new WorkingStep(next, progress);
    }

    /** Ends the dialogue where a wait was left: the work goes on in the runtime, and nobody is asked. */
    private void endWhereLeft(ChoicePrompt.CancelState state, Frame frame, @Nullable String progress) {
        if (state == ChoicePrompt.CancelState.NONE) {
            return;
        }
        breakProgress(progress);
        printStopLine(frame);
        throw state == ChoicePrompt.CancelState.INTERRUPT ? new StartPrompt.InterruptException(true)
                            : new StartPrompt.StartLeftException(true);
    }

    private void printStopLine(Frame frame) {
        out.println("  " + MessageCatalogue.format(locale, leaveMessageKey(),
                            Map.of(STATE, leaveLabel(frame))));
        out.flush();
    }

    private String leaveMessageKey() {
        return source.laterRun() ? "operator.dialogue.left_setting" : "operator.dialogue.left_onboarding";
    }

    /**
     * Fetches the next state on a virtual thread while the working wait keeps polling the terminal,
     * so Ctrl+C and the leave key end a pending runtime read instead of waiting for its response.
     *
     * @param prompt   the prompt that observes the keys
     * @param frame    the state that works
     * @param progress the progress line shown
     * @return the fetched state
     * @throws IOException on transport failure
     */
    private Frame fetchInterruptibly(ChoicePrompt prompt, Frame frame, @Nullable String progress) throws IOException {
        var task = new FutureTask<Frame>(source::fetch);
        Thread.ofVirtual().name("state-dialogue-fetch").start(task);
        while (true) {
            var state = prompt.cancelState();
            if (state != ChoicePrompt.CancelState.NONE) {
                task.cancel(true);
                endWhereLeft(state, frame, progress);
            }
            try {
                return task.get(ChoicePrompt.CANCEL_POLL_TIMEOUT_MILLIS, TimeUnit.MILLISECONDS);
            } catch (TimeoutException _) {
                // poll again while the runtime prepares the next state
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                task.cancel(true);
                throw new IOException("interrupted while reading the runtime state", interrupted);
            } catch (ExecutionException failure) {
                var cause = failure.getCause();
                if (cause instanceof IOException io) {
                    throw io;
                }
                if (cause instanceof Error error) {
                    throw error;
                }
                throw new IOException("the runtime state read failed: " + cause, cause);
            }
        }
    }

    private Next answerAndSend(Frame frame) throws IOException {
        var chosen = ask(frame);
        Frame next;
        try {
            next = source.choose(chosen.link().id(), chosen.values());
        } catch (OperatorRefusedException refused) {
            return new Next(presentAfter(refused, frame), true);
        }
        if (!next.stateId().equals(frame.stateId())) {
            // A value the runtime refused with 200 leaves the dialogue on the same state: it never
            // switches the interface language.
            updateLocale(chosen.values());
        }
        if (isConsent(frame) && "no".equals(chosen.link().id())
                            && next.stateId().equals(frame.stateId()) && !SpeechDialogue.inWalk(frame.stateId())) {
            out.println("  " + MessageCatalogue.format(locale, "common.consent.nothing_done", Map.of()));
            out.flush();
            return new Next(next, true);
        }
        return new Next(next, false);
    }

    /**
     * The state moved on while its prompt was open, by itself or through another client: the answer belongs
     * to a state that is gone, so the state is read again and shown. A refusal of the state that is still
     * there is the operator's to see; one that says that the other client answered is no error.
     */
    private Frame presentAfter(OperatorRefusedException refused, Frame frame) throws IOException {
        var elsewhere = refused.code() == ApiErrorCode.ALREADY_ANSWERED;
        if (!elsewhere && refused.code() != ApiErrorCode.ACT_NOT_AVAILABLE) {
            throw refused;
        }
        var present = source.fetch();
        if (elsewhere) {
            out.println("  " + answeredElsewhere(refused.arguments()));
            out.flush();
        } else if (present.stateId().equals(frame.stateId())) {
            throw refused;
        }
        return present;
    }

    /** Who answered, as far as the refusal says it: the client and the answer it gave. */
    private String answeredElsewhere(Map<String, String> refusal) {
        var channel = "operator.console.channel." + refusal.get("channel");
        if (!MessageCatalogue.hasKey(locale, channel)) {
            return format("operator.dialogue.answered_elsewhere_other", Map.of());
        }
        var client = format(channel, Map.of());
        var answer = refusal.get("answer");
        return answer == null ? format("operator.dialogue.answered_elsewhere_plain", Map.of("channel", client))
                            : format("operator.dialogue.answered_elsewhere", Map.of("channel", client,
                            "answer", TerminalSanitizer.sanitizeLine(answer)));
    }

    private @Nullable String showProgress(Frame frame, @Nullable String shown, String leave) {
        var line = "  " + Glyphs.SPINNER + " " + TerminalSanitizer.sanitizeLine(title(frame));
        if (!line.equals(shown)) {
            var hint = leave.isEmpty() ? "" : ITEM_GAP + leave;
            // A line longer than the terminal could not be rewritten in place.
            progressHint = AsciiOutput.cells(out, line + hint) < contentWidth() ? hint : "";
            out.print("\r" + line + progressHint);
            out.flush();
        }
        return line;
    }

    /** What a state that works recorded, in the words of the catalogue; {@code null} where it says none. */
    private @Nullable String recordedText(Frame frame) {
        if (!(frame.facts().get("recorded") instanceof Map<?, ?> noted)) {
            return null;
        }
        var arguments = new LinkedHashMap<String, Object>();
        noted.forEach((name, value) -> arguments.put(String.valueOf(name), value));
        if (noted.get(HARNESSES_FIELD) instanceof List<?> harnesses) {
            arguments.put(NAMES, recordedNames(harnesses));
        }
        if (noted.get(STEP_PROVIDERS) instanceof List<?> providers) {
            arguments.put(STEP_PROVIDERS, recordedNames(providers));
        }
        // The roles are written where they are validated; the catalogue keeps their sentence under the writing.
        var state = "roles.validate".equals(frame.stateId()) ? "roles.write" : frame.stateId();
        var key = ONBOARD_PREFIX + state + ".done";
        var text = MessageCatalogue.hasKey(locale, key) ? format(key, arguments) : "";
        return text.isBlank() || text.indexOf('{') >= 0 ? null : text;
    }

    private String recordedNames(List<?> items) {
        var names = new ArrayList<String>();
        for (var item : items) {
            if (item instanceof Map<?, ?> map) {
                var provider = stringOf(map, PROVIDER);
                var name = provider == null ? firstText(map, NAME, HARNESS_ID) : itemValue(PROVIDER, provider);
                var version = stringOf(map, VERSION);
                var variant = Boolean.TRUE.equals(map.get(DEFAULT_FIELD))
                                    ? format("onboard.harness.choose.default", Map.of()) : stringOf(map, "variant");
                names.add(name + (version == null ? "" : " " + version) + (variant == null ? "" : " (" + variant + ")"));
            }
        }
        return String.join(", ", names);
    }

    /**
     * @param next the state a working one led to
     * @return whether it says that the work did not succeed
     */
    private static boolean endedInFailure(Frame next) {
        var id = next.stateId();
        if (id.endsWith(FAILED) || id.endsWith(".blocked") || id.endsWith(".unavailable") || HARNESS_NONE.equals(id)) {
            return true;
        }
        if (next.facts().get(VERIFICATION) instanceof Map<?, ?> verification
                            && verification.get(STAGES) instanceof Map<?, ?> stages) {
            return stages.containsValue(FAILED);
        }
        return SpeechDialogue.checkFailed(next);
    }

    private void finishProgress(@Nullable String shown, boolean done) {
        endProgress(shown, done ? style.paint(Style.Role.DONE, Glyphs.CHECK)
                            : style.paint(Style.Role.DANGER, Glyphs.CROSS));
    }

    /** Ends the line of a wait nobody saw the end of: it keeps no mark of a result. */
    private void breakProgress(@Nullable String shown) {
        endProgress(shown, Glyphs.DOT);
    }

    private void endProgress(@Nullable String shown, String mark) {
        if (shown == null) {
            return;
        }
        var text = shown.stripLeading();
        var space = text.indexOf(' ');
        if (space >= 0) {
            text = text.substring(space + 1);
        }
        out.println("\r  " + mark + " " + text + " ".repeat(AsciiOutput.cells(out, progressHint)));
        progressHint = "";
        out.flush();
    }

    private void updateLocale(Map<String, Object> values) {
        Object chosen = values.get("interface");
        if (chosen == null) {
            chosen = values.get("language_interface");
        }
        if (chosen instanceof String code && ("en".equals(code) || "de".equals(code))) {
            locale = code;
        }
    }

    private String explanationFor(Frame frame) {
        var title = titleKey(frame.stateId());
        var key = title.substring(0, title.length() - TITLE_FIELD.length()) + "explain";
        if (MessageCatalogue.hasKey(locale, key)) {
            return MessageCatalogue.format(locale, key, Map.of());
        }
        if (frame.summary() != null && !frame.summary().isBlank() && !frame.summary().equals(title(frame))) {
            return TerminalSanitizer.sanitizeLine(frame.summary());
        }
        return format("onboard.state.explain_generic", Map.of());
    }

    private Chosen ask(Frame frame) {
        var prompt = promptFor(frame.stateId()).leaveLabel(leaveLabel(frame))
                            .leaveMessageKey(leaveMessageKey());
        prompt.explanation(explanationFor(frame));
        var tokenLink = tokenLink(frame);
        if (tokenLink != null) {
            return askTokenFirst(prompt, frame, tokenLink);
        }
        var review = RolesReview.of(this, frame);
        if (review != null) {
            return askRoles(prompt, frame, review);
        }
        prompt.explainingItems(number -> explainedItem(frame, number));
        var several = SeveralConsents.of(this, frame);
        if (several != null) {
            var answer = several.ask(prompt);
            return new Chosen(linkById(frame, answer.link()), STEP_OUT.equals(answer.link()) ? stepOutBody() : answer.value());
        }
        var consent = isConsent(frame);
        var choices = consent ? null : marksOf(frame);
        if (choices != null) {
            return askMarked(prompt, frame, choices);
        }
        return askLinks(prompt, frame, consent);
    }

    /** Asks for one of the links of a state, and for the values the chosen one takes. */
    private Chosen askLinks(ChoicePrompt prompt, Frame frame, boolean consent) {
        while (true) {
            var id = consent ? prompt.askStateConsent(consentChoices(frame))
                                : prompt.askState(stateChoices(frame), null);
            var link = linkById(frame, id);
            if (!refusesUnknownType(link)) {
                return new Chosen(link, consent && !STEP_OUT.equals(link.id()) ? SpeechDialogue.consentBody(frame)
                                    : readValues(prompt, link, frame));
            }
        }
    }

    /**
     * A client that does not know a type refuses the link instead of asking for a text: the type may mark a
     * value nothing may show. The state is asked again, so another link or leaving stays possible.
     */
    private boolean refusesUnknownType(Link link) {
        var unknown = parameterOfUnknownType(link);
        if (unknown == null) {
            return false;
        }
        out.println("  " + MessageCatalogue.format(locale, "operator.dialogue.unknown_type",
                            Map.of("field", TerminalSanitizer.sanitizeLine(fieldLabel(unknown)))));
        out.flush();
        return true;
    }

    /**
     * Asks for what stands marked above the prompt: a number marks another value, and Enter records what is
     * marked. What has no list of values, a text or a path, is asked for after it.
     */
    private Chosen askMarked(ChoicePrompt prompt, Frame frame, MarkedChoices choices) {
        var primary = Objects.requireNonNull(frame.primary(), "the choices are those of the primary link");
        while (true) {
            var typed = prompt.askKeys(markedKeys(frame, primary, choices), label(frame, primary.id()));
            if (choices.takes(typed)) {
                var changed = choices.take(typed);
                if (!choices.answeredByOneNumber()) {
                    changed.forEach(choice -> printContent(choiceLines(frame, choice)));
                    out.flush();
                    continue;
                }
                typed = PromptKeys.BY_ENTER;
            }
            if (PromptKeys.BY_ENTER.equals(typed)) {
                return new Chosen(primary, markedValues(prompt, primary, frame, choices));
            }
            var key = typed;
            var link = frame.links().stream().filter(other -> !other.equals(primary) && key.equals(keyOf(frame, other)))
                                .findFirst().orElseThrow();
            if (!refusesUnknownType(link)) {
                return new Chosen(link, readValues(prompt, link, frame));
            }
        }
    }

    private PromptKeys markedKeys(Frame frame, Link primary, MarkedChoices choices) {
        var keys = PromptKeys.of(locale).accepting(choices::takes);
        if (choices.complete()) {
            keys.enter(label(frame, primary.id()));
        }
        keys.values(choices.count(), format(choices.does(), Map.of("range", PromptKeys.rangeOf(choices.count()))));
        for (var link : frame.links()) {
            if (!link.equals(primary)) {
                keys.key(keyOf(frame, link), answer(frame, link));
            }
        }
        return keys;
    }

    private Map<String, Object> markedValues(ChoicePrompt prompt, Link link, Frame frame, MarkedChoices choices) {
        if (SpeechDialogue.isChoice(frame)) {
            return readSpeechChoice(prompt, frame, choices.values());
        }
        var values = new LinkedHashMap<>(choices.values());
        for (var entry : link.params().entrySet()) {
            var asked = choices.open().contains(entry.getKey())
                                ? askParam(prompt, frame, entry.getKey(), entry.getValue()) : SKIP;
            if (asked != SKIP) {
                values.put(entry.getKey(), asked);
            }
        }
        return values;
    }

    /** The key of a link beside the numbers of the choices; one the catalogue gives none goes by its own id. */
    private String keyOf(Frame frame, Link link) {
        var key = linkKey(frame, link);
        return key != null && !"Enter".equalsIgnoreCase(key) ? key : TerminalSanitizer.sanitizeLine(link.id());
    }

    private List<String> choiceLines(Frame frame, MarkedChoices.Choice choice) {
        if (SpeechDialogue.isChoice(frame)) {
            return choice.shown();
        }
        if (frame.facts().get(choice.field()) instanceof List<?> items && items.stream().anyMatch(Map.class::isInstance)) {
            var lines = new ArrayList<String>();
            addFactEntry(lines, frame, choice.field(), items);
            return lines;
        }
        return MarkedChoices.lines(choice, contentWidth());
    }

    private @Nullable MarkedChoices marksOf(Frame frame) {
        if (marks == null || !marks.belongTo(frame)) {
            marks = MarkedChoices.of(this, frame);
        }
        return marks;
    }

    /** The label of a choice: what the state calls its fact. */
    String choiceLabel(Frame frame, String field) {
        var label = factLabel(frame.stateId(), field);
        return label == null ? fieldLabel(field) : label;
    }

    /** One value of a parameter in the words of the catalogue, as the facts of the state are said. */
    String optionText(Frame frame, String name, String option) {
        var own = "onboard.defaults." + name + "." + option;
        if (MessageCatalogue.hasKey(locale, own)) {
            return format(own, Map.of());
        }
        if (Boolean.TRUE.toString().equals(option) || Boolean.FALSE.toString().equals(option)) {
            return format("onboard.state.boolean." + option, Map.of());
        }
        var text = rendered(frame, name, option);
        return TerminalSanitizer.sanitizeLine(text == null ? option : text);
    }

    /** A label behind its key: its first letter is small, unless it begins with an abbreviation. */
    static String inLowerCase(String label) {
        return label.length() < 2 || Character.isUpperCase(label.charAt(1)) ? label
                            : label.substring(0, 1).toLowerCase(Locale.ROOT) + label.substring(1);
    }

    /** What a key answers, as every dialogue writes it: in lower case, except the name of a part of the settings. */
    private String answer(Frame frame, Link link) {
        var label = label(frame, link.id());
        return NAMED_PARTS.contains(link.id()) || LISTS_OF_LINKS.contains(frame.stateId()) ? label : inLowerCase(label);
    }

    /**
     * @param frame the state
     * @return the link of a missing token that takes the token and nothing else, or {@code null}
     */
    private static @Nullable Link tokenLink(Frame frame) {
        var primary = frame.primary();
        return PROVIDERS_CREDENTIALS.equals(frame.stateId()) && primary != null
                            && primary.params().keySet().equals(Set.of(TOKEN))
                            && frame.links().stream().allMatch(link -> parameterOfUnknownType(link) == null) ? primary : null;
    }

    /**
     * @param frame a state
     * @return the verb that stores the token the state asks for, since no option takes a token; {@code null}
     *         where the state asks for none or names no provider
     */
    static @Nullable String tokenVerb(Frame frame) {
        return PROVIDERS_CREDENTIALS.equals(frame.stateId()) && frame.facts().get("provider_id") instanceof String provider
                            ? "pm-operator credentials set " + TerminalSanitizer.sanitizeLine(provider) : null;
    }

    /**
     * Asks for the token before the ways on, as the state says that one is needed: a token pasted at once
     * never reaches a prompt that shows it. An empty one leads to the ways on, where Enter asks again.
     */
    private Chosen askTokenFirst(ChoicePrompt prompt, Frame frame, Link tokenLink) {
        var type = Objects.requireNonNull(ParamType.parse(tokenLink.params().get(TOKEN)), "the link's type is known");
        var label = secretLabel(TOKEN, fieldLabel(TOKEN));
        var verb = tokenVerb(frame);
        if (prompt.noInput() && verb != null) {
            throw new StartPrompt.MissingInputException(frame.stateId(), verb, null);
        }
        while (true) {
            var token = prompt.readSecretLine(label);
            var refused = token.isBlank() ? null : refusedSecret(token, type);
            if (refused != null) {
                out.println("  " + refused);
                out.flush();
                continue;
            }
            var link = linkById(frame, prompt.askState(stateChoices(frame), null));
            if (!link.equals(tokenLink)) {
                return new Chosen(link, readParams(prompt, link, frame));
            }
            if (!token.isBlank()) {
                return new Chosen(link, Map.of(TOKEN, type.list() ? List.of(token.split(SPLIT)) : token));
            }
        }
    }

    /**
     * Asks for the assignment of the roles: each departure of the steward is accepted or rejected, a role
     * is given another harness, model and effort, and Enter sends all of it in one answer. While a role has
     * no harness or no model, nothing accepts the assignment.
     */
    private Chosen askRoles(ChoicePrompt prompt, Frame frame, RolesReview review) {
        review.changedRows().forEach(row -> out.println("  " + row));
        out.flush();
        while (true) {
            var typed = prompt.askKeys(rolesKeys(frame, review), review.need(label(frame, review.recording().id())));
            if (PromptKeys.BY_ENTER.equals(typed)) {
                return new Chosen(review.recording(), review.answer());
            }
            var line = review.toggled(typed);
            if (line != null) {
                out.println("  " + line);
                out.flush();
            } else if (typed.equals(review.adjustKey())) {
                adjustRoles(prompt, review);
            } else {
                var link = frame.links().stream().filter(other -> typed.equals(linkKey(frame, other))).findFirst().orElseThrow();
                if (!refusesUnknownType(link)) {
                    return new Chosen(link, readValues(prompt, link, frame));
                }
            }
        }
    }

    private PromptKeys rolesKeys(Frame frame, RolesReview review) {
        var keys = review.keys(PromptKeys.of(locale), label(frame, review.recording().id()));
        for (var link : frame.links()) {
            var key = linkKey(frame, link);
            if (!link.equals(review.recording()) && key != null) {
                keys.key(key, answer(frame, link));
            }
        }
        return keys;
    }

    private void adjustRoles(ChoicePrompt prompt, RolesReview review) {
        review.rows().forEach(row -> out.println("  " + row));
        out.flush();
        var chosen = review.chosenRoles(prompt, (line, offered) -> printNotOffered(prompt, line, offered));
        if (chosen.isEmpty()) {
            return;
        }
        var harness = pick(prompt, format("onboard.roles.review.harness", Map.of()), review.harnessNames());
        var model = pick(prompt, format("onboard.roles.review.model", Map.of()), review.modelsOf(harness));
        var effort = pick(prompt, format("onboard.roles.review.effort_field", Map.of()), review.effortNames());
        review.assign(chosen, harness, model, effort).forEach(row -> out.println("  " + row));
        out.flush();
    }

    /** Asks for one of the options; there is no default, so a choice is always a typed one. */
    private String pick(ChoicePrompt prompt, String label, List<String> options) {
        var keys = enumKeys(label, options, null, false);
        while (true) {
            var line = prompt.readField(keys).trim();
            var chosen = optionChoice(line, options);
            if (chosen != null) {
                return chosen;
            }
            printNotOffered(prompt, line, keys);
        }
    }

    /** What {@code ?n} says to an item of the state's list, or {@code null} where the row says all there is. */
    private @Nullable String explainedItem(Frame frame, int number) {
        if (frame.facts().get(HARNESSES_FIELD) instanceof List<?> harnesses && number <= harnesses.size()
                            && harnesses.get(number - 1) instanceof Map<?, ?> harness) {
            var digest = stringOf(harness, DIGEST);
            return digest == null ? null
                                : TerminalSanitizer.sanitizeLine(firstText(harness, NAME, HARNESS_ID)) + "   "
                                + format("onboard.field.digest", Map.of()) + " " + TerminalSanitizer.sanitizeLine(digest);
        }
        return null;
    }

    /** @return why the secret is refused, naming the range alone, never the value or its length; else {@code null} */
    private @Nullable String refusedSecret(String secret, ParamType type) {
        return SECRET.equals(type.scalar()) && !type.allowsLengthOf(secret)
                            ? MessageCatalogue.format(locale, "operator.dialogue.secret_length",
                            Map.of("min", type.min(), "max", type.max()))
                            : null;
    }

    private Map<String, Object> readValues(ChoicePrompt prompt, Link link, Frame frame) {
        return readParams(prompt, link, frame);
    }

    /** @return what goes with the way out of a later run: the client's fixed reason, which nobody is asked for */
    private Map<String, Object> stepOutBody() {
        return Map.of(FIELD_REASON, MessageCatalogue.format(locale, STEP_OUT_REASON_KEY, Map.of()));
    }

    private static @Nullable String parameterOfUnknownType(Link link) {
        if (STEP_OUT.equals(link.id())) {
            return null;
        }
        for (var entry : link.params().entrySet()) {
            if (ParamType.parse(entry.getValue()) == null) {
                return entry.getKey();
            }
        }
        return null;
    }

    /**
     * Reads what a chosen method of the speech role needs: the model file of a local model, the id, address, model and credential key
     * of a speech provider. The provider's token is not asked: it is stored with the credentials.
     *
     * @param prompt the prompt of the state
     * @param frame  the state of the choice
     * @param marked the methods that are marked, as the link takes them
     * @return the values the choice sends
     */
    private Map<String, Object> readSpeechChoice(ChoicePrompt prompt, Frame frame, Map<String, Object> marked) {
        var values = new LinkedHashMap<>(marked);
        var methods = marked.get(SpeechDialogue.PARAM_METHODS) instanceof List<?> list ? list : List.of();
        if (methods.contains(SpeechMethod.LOCAL.wireValue())) {
            values.put(SpeechDialogue.PARAM_MODEL_PATH, readModelFile(prompt, frame));
        }
        if (methods.contains(SpeechMethod.PROVIDER.wireValue())) {
            out.println("  " + format("onboard.roles.speech.credential_hint", Map.of()));
            for (var field : SpeechProvider.Field.values()) {
                values.put(field.wireValue(), readProviderField(prompt, frame, field));
            }
        }
        return values;
    }

    private String readModelFile(ChoicePrompt prompt, Frame frame) {
        return readRequired(prompt, format("onboard.roles.speech.model_file", Map.of()), SpeechDialogue.namedModelFile(frame));
    }

    private String readProviderField(ChoicePrompt prompt, Frame frame, SpeechProvider.Field field) {
        var recorded = frame.facts().get(field.wireValue()) instanceof String value ? value.trim() : "";
        while (true) {
            var value = readRequired(prompt, format(field.labelKey(), Map.of()), recorded);
            if (field.accepts(value)) {
                return value;
            }
            out.println("  " + SpeechDialogue.invalidProviderValue(locale, field));
            out.flush();
        }
    }

    /** Asks a text until there is one; an empty answer keeps the recorded value, which the label shows. */
    private String readRequired(ChoicePrompt prompt, String label, String recorded) {
        while (true) {
            var line = prompt.readPromptedLine(recorded.isEmpty() ? label
                                : label + " [" + TerminalSanitizer.sanitizeLine(recorded) + "]").trim();
            if (!line.isEmpty()) {
                return line;
            }
            if (!recorded.isEmpty()) {
                return recorded;
            }
            out.println("  " + MessageCatalogue.format(locale, "web.form.required", Map.of()));
            out.flush();
        }
    }

    private String leaveLabel(Frame frame) {
        var project = projectName(frame);
        if (frame.totalSteps() == 1) {
            var name = stepName(frame);
            return withProject(name.isEmpty() ? runName(frame) : name, project);
        }
        if (frame.step() >= 1 && frame.totalSteps() >= 1) {
            var name = stepName(frame);
            if (!name.isEmpty()) {
                return withProject("[" + frame.step() + "/" + frame.totalSteps() + "] " + name, project);
            }
        }
        return withProject(runName(frame), project);
    }

    /** The name of the run a state without a step belongs to: a title can be a question or a sentence. */
    private String runName(Frame frame) {
        var settings = source.laterRun() || frame.stateId().startsWith("settings.");
        if (settings) {
            return MessageCatalogue.format(locale, "operator.dialogue.label.machine_settings", Map.of());
        }
        return MessageCatalogue.format(locale, projectName(frame) == null ? "operator.dialogue.label.machine_setup"
                            : "operator.dialogue.label.project_setup", Map.of());
    }

    private String withProject(String label, @Nullable String project) {
        return project == null ? label
                            : format("project.setup.leave_label", Map.of(STATE, label, PROJECT_FIELD, project));
    }

    private Link linkById(Frame frame, String id) {
        for (var link : frame.links()) {
            if (link.id().equals(id)) {
                return link;
            }
        }
        throw new IllegalStateException("the prompt answered a choice the state does not offer");
    }

    private static boolean isConsent(Frame frame) {
        // A consent is a state with a kind and a yes or no link, or one whose links answer with
        // yes and no even when its facts carry no kind: answering it with an Enter default would
        // grant a consent nobody named.
        var hasYes = frame.links().stream().anyMatch(link -> "yes".equals(link.id()) || "yes_remember".equals(link.id()));
        var hasNo = frame.links().stream().anyMatch(link -> "no".equals(link.id()));
        var hasKind = frame.facts().get("kind") instanceof String;
        return (hasKind && (hasYes || hasNo)) || (hasYes && hasNo);
    }

    private List<ChoicePrompt.StateChoice> stateChoices(Frame frame) {
        var choices = new ArrayList<ChoicePrompt.StateChoice>();
        for (var link : frame.links()) {
            var key = linkKey(frame, link);
            var row = rowOf(frame, link.id());
            if (row > 0) {
                key = String.valueOf(row);
            } else if (LISTS_OF_LINKS.contains(frame.stateId()) || "Enter".equalsIgnoreCase(key) && !link.preselected()) {
                // Enter always takes the primary link; a second link and a row of a list carry their number.
                key = null;
            }
            choices.add(new ChoicePrompt.StateChoice(link.id(), link.preselected() ? label(frame, link.id())
                                : answer(frame, link), link.preselected() ? null : key, link.preselected()));
        }
        return choices;
    }

    /** The number of the store a link chooses, which is a row of the state's list; {@code 0} for any other link. */
    private static int rowOf(Frame frame, String linkId) {
        if (frame.facts().get(STORES) instanceof List<?> stores) {
            for (var index = 0; index < stores.size(); index++) {
                if (stores.get(index) instanceof Map<?, ?> store && linkId.equals(stringOf(store, "kind"))) {
                    return index + 1;
                }
            }
        }
        return 0;
    }

    static boolean roleUnmet(Map<?, ?> role) {
        return stringOf(role, HARNESS_ID) == null || stringOf(role, MODEL_ID) == null
                            || "unmet".equals(stringOf(role, "origin"));
    }

    /** The key of a link; beside a way back of the state's own, the way out of a later run goes by that of the settings. */
    private @Nullable String linkKey(Frame frame, Link link) {
        return STEP_OUT.equals(link.id()) && frame.links().stream().anyMatch(other -> "back".equals(other.id()))
                            ? MessageCatalogue.format(locale, "operator.key.settings", Map.of()) : linkKey(link);
    }

    private @Nullable String linkKey(Link link) {
        var candidates = new ArrayList<String>();
        candidates.add(link.id());
        if (link.rel() != null && !link.rel().isBlank()) {
            candidates.add(link.rel());
        }
        for (var candidate : candidates) {
            var relation = candidate;
            if (STEP_OUT.equals(candidate)) {
                relation = "back";
            } else if ("retry".equals(candidate) || "check_again".equals(candidate)) {
                relation = "recheck";
            }
            var key = "operator.key." + relation;
            if (MessageCatalogue.hasKey(locale, key)) {
                var text = MessageCatalogue.format(locale, key, Map.of());
                if (!text.isBlank()) {
                    return text;
                }
            }
        }
        return null;
    }

    private List<ChoicePrompt.StateChoice> consentChoices(Frame frame) {
        var byId = new LinkedHashMap<String, ChoicePrompt.StateChoice>();
        for (var link : frame.links()) {
            var key = linkKey(frame, link);
            byId.put(link.id(), new ChoicePrompt.StateChoice(link.id(), answer(frame, link),
                                key != null ? key : link.id(), false));
        }
        var choices = new ArrayList<ChoicePrompt.StateChoice>();
        for (var answer : ConsentAnswer.values()) {
            var choice = byId.remove(answer.wireValue());
            if (choice != null) {
                choices.add(choice);
            }
            if (ConsentAnswer.YES_REMEMBER == answer) {
                var remembered = byId.remove("remember");
                if (remembered != null) {
                    choices.add(remembered);
                }
            }
        }
        choices.addAll(byId.values());
        return choices;
    }

    private static final Object SKIP = new Object();
    /** Links that name a part of the settings and no answer: their words keep their capital. */
    private static final Set<String> NAMED_PARTS = Set.of("documents_mode", "plan_defaults", "cleanup_durations");
    /** The states whose links are the rows of a list, each with its number. */
    private static final Set<String> LISTS_OF_LINKS = Set.of("auto.result", "settings.choose");

    private Map<String, Object> readParams(ChoicePrompt prompt, Link link, Frame frame) {
        if (STEP_OUT.equals(link.id())) {
            return stepOutBody();
        }
        var values = new LinkedHashMap<String, Object>();
        for (var entry : link.params().entrySet()) {
            var result = askParam(prompt, frame, entry.getKey(), entry.getValue());
            if (result != SKIP) {
                values.put(entry.getKey(), result);
            }
        }
        return values;
    }

    private Object askParam(ChoicePrompt prompt, Frame frame, String name, String rawType) {
        var type = Objects.requireNonNull(ParamType.parse(rawType), "a link of an unknown type is refused");
        var label = fieldLabel(name);
        // The type says what is a secret; the name is the second guard, for a runtime that declares
        // such a value as a text.
        if (SECRET.equals(type.scalar()) || isSecret(name)) {
            return askSecret(prompt, secretLabel(name, label), type);
        }
        if (type.list()) {
            return askToggle(prompt, frame, name, label, type);
        }
        var enumValues = type.enumValues();
        if (enumValues != null) {
            return askEnum(prompt, frame, name, label, enumValues, type.optional());
        }
        return askScalar(prompt, label, type);
    }

    private Object askSecret(ChoicePrompt prompt, String label, ParamType type) {
        // A secret is never read through the line reader: its echo would show it and its
        // history would keep it. A list of tokens is read the same way, one secret per line.
        while (true) {
            var secret = prompt.readSecretLine(label);
            var refused = refusedSecret(secret, type);
            if (secret.isBlank()) {
                if (type.optional()) {
                    return SKIP;
                }
                out.println("  " + MessageCatalogue.format(locale, "operator.dialogue.empty_secret", Map.of()));
            } else if (refused != null) {
                out.println("  " + refused);
            } else {
                return type.list() ? List.of(secret.split(SPLIT)) : secret;
            }
            out.flush();
        }
    }

    private Object askScalar(ChoicePrompt prompt, String label, ParamType type) {
        if ("int".equals(type.scalar())) {
            return askInt(prompt, label, type.optional());
        }
        var line = readTyped(prompt, label, type.optional() ? ENTER_SKIP : null);
        if (line.isBlank() && type.optional()) {
            return SKIP;
        }
        if (!"schema".equals(type.scalar())) {
            return line;
        }
        try {
            var parsed = JsonTree.parse(line);
            return parsed != null ? parsed : line;
        } catch (IOException _) {
            return line;
        }
    }

    static boolean isSecret(String name) {
        var lower = name.toLowerCase(Locale.ROOT);
        if (lower.contains(TOKEN) || lower.contains(SECRET) || lower.contains("password")
                            || lower.contains("passphrase") || lower.contains("credential")
                            || lower.contains("api_key") || lower.contains("apikey")) {
            return true;
        }
        return "pat".equals(lower) || lower.endsWith("_pat") || lower.startsWith("pat_");
    }

    /** The label of a secret says that the value is not shown; the catalogue's own label of a token does so already. */
    private String secretLabel(String name, String label) {
        return TOKEN.equals(name)
                            ? label
                            : MessageCatalogue.format(locale, "operator.dialogue.secret_field",
                            Map.of("field", TerminalSanitizer.sanitizeLine(label)));
    }

    private String fieldLabel(String name) {
        for (var key : List.of(ONBOARD_FIELD + name, ONBOARD_FIELD + name.replace('_', '-'))) {
            if (MessageCatalogue.hasKey(locale, key)) {
                return MessageCatalogue.format(locale, key, Map.of());
            }
        }
        return TerminalSanitizer.sanitizeLine(name);
    }

    /**
     * Reads a typed value. Where an empty line is an answer of its own, the prompt says what
     * {@code Enter} does; a prompt without an {@code [Enter]} has nothing on it.
     */
    private String readTyped(ChoicePrompt prompt, String label, @Nullable String enterKey) {
        var keys = PromptKeys.of(locale).lead(label);
        return prompt.readField(enterKey == null ? keys : keys.enter(MessageCatalogue.format(locale, enterKey, Map.of())));
    }

    private Object askInt(ChoicePrompt prompt, String label, boolean optional) {
        while (true) {
            var line = readTyped(prompt, label, optional ? ENTER_SKIP : null).trim();
            if (line.isEmpty() && optional) {
                return SKIP;
            }
            try {
                return Integer.parseInt(line);
            } catch (NumberFormatException _) {
                out.println("  " + MessageCatalogue.format(locale, "operator.dialogue.enter_number", Map.of()));
                out.flush();
            }
        }
    }

    private Object askEnum(ChoicePrompt prompt, Frame frame, String name, String label, List<String> options,
                        boolean optional) {
        var defaultOption = defaultOption(frame, name, options);
        var keys = enumKeys(label, options, defaultOption, optional);
        while (true) {
            var line = prompt.readField(keys).trim();
            if (line.isEmpty() && defaultOption != null) {
                return defaultOption;
            }
            if (line.isEmpty() && optional) {
                return SKIP;
            }
            var chosen = optionChoice(line, options);
            if (chosen != null) {
                return chosen;
            }
            printNotOffered(prompt, line, keys);
        }
    }

    private PromptKeys enumKeys(String label, List<String> options, @Nullable String defaultOption,
                        boolean optional) {
        var keys = PromptKeys.of(locale).lead(label);
        for (int i = 0; i < options.size(); i++) {
            var number = String.valueOf(i + 1);
            if (options.get(i).equals(defaultOption)) {
                keys.preselected(number, TerminalSanitizer.sanitizeLine(options.get(i)));
            } else {
                keys.key(number, TerminalSanitizer.sanitizeLine(options.get(i)));
            }
        }
        if (optional && defaultOption == null) {
            // No value is marked, so the prompt says itself what Enter does.
            keys.enter(MessageCatalogue.format(locale, ENTER_SKIP, Map.of()));
        }
        return keys;
    }

    private void printNotOffered(ChoicePrompt prompt, String line, PromptKeys keys) {
        out.println("  " + prompt.notOffered(TerminalSanitizer.sanitizeLine(line), keys.offered()));
        out.flush();
    }

    /**
     * @param frame   the state whose facts carry the runtime's recommendation or current value
     * @param name    the parameter's name
     * @param options the offered options
     * @return the option the field's own fact, the recommendation or the current value names, or
     *         {@code null} when the state names none
     */
    static @Nullable String defaultOption(Frame frame, String name, List<String> options) {
        for (var key : defaultFactKeys(name)) {
            var raw = frame.facts().get(key);
            if (raw instanceof String value) {
                for (var option : options) {
                    if (option.equalsIgnoreCase(value)) {
                        return option;
                    }
                }
            }
        }
        return null;
    }

    /**
     * @param name the parameter's name
     * @return the facts keys that can carry its current value or recommendation
     */
    static List<String> defaultFactKeys(String name) {
        var keys = new ArrayList<String>();
        keys.add(name);
        if ("language_interface".equals(name)) {
            keys.add("interface");
        } else if ("language_model".equals(name)) {
            keys.add("model");
        }
        keys.add("recommendation");
        keys.add(CURRENT);
        return keys;
    }

    private Object askToggle(ChoicePrompt prompt, Frame frame, String name, String label, ParamType type) {
        var options = type.enumValues();
        if (options == null) {
            options = factList(frame, name);
        }
        if (options.isEmpty()) {
            return askPlainList(prompt, label, type);
        }
        var defaults = defaultSelection(frame, name, options);
        return readToggle(prompt, label, options, defaults, type);
    }

    private Object askPlainList(ChoicePrompt prompt, String label, ParamType type) {
        var line = readTyped(prompt, label, type.optional() ? ENTER_SKIP : ENTER_NONE).trim();
        if (line.isEmpty()) {
            return type.optional() ? SKIP : List.of();
        }
        return List.of(line.split(SPLIT));
    }

    private Object readToggle(ChoicePrompt prompt, String label, List<String> options, List<String> defaults,
                        ParamType type) {
        var keys = toggleKeys(label, options, defaults).enter(MessageCatalogue.format(locale,
                            enterOfAList(defaults.isEmpty(), type.optional()), Map.of()));
        while (true) {
            var line = prompt.readField(keys).trim();
            if (line.isEmpty()) {
                if (!defaults.isEmpty()) {
                    return defaults;
                }
                return type.optional() ? SKIP : List.of();
            }
            var selected = toggleChoice(line, options, defaults);
            if (selected != null) {
                return selected;
            }
            printNotOffered(prompt, line, keys);
        }
    }

    /**
     * @param frame   the state whose facts carry the runtime's current list or recommendation
     * @param name    the parameter's name
     * @param options the offered options
     * @return the options selected by default, in the order the prompt shows them
     */
    static List<String> defaultSelection(Frame frame, String name, List<String> options) {
        var candidates = new ArrayList<String>();
        for (var key : defaultFactKeys(name)) {
            addFactCandidates(candidates, name, frame.facts().get(key));
        }
        var selected = new ArrayList<String>();
        for (var option : options) {
            if (candidates.stream().anyMatch(candidate -> candidate.equalsIgnoreCase(option))) {
                selected.add(option);
            }
        }
        return selected;
    }

    private static void addFactCandidates(List<String> candidates, String name, @Nullable Object raw) {
        if (raw instanceof List<?> items) {
            items.forEach(item -> addItemCandidates(candidates, name, item));
        } else if (raw instanceof String text) {
            candidates.add(text);
        }
    }

    private static void addItemCandidates(List<String> candidates, String name, @Nullable Object item) {
        if (item instanceof Map<?, ?> map) {
            if (Boolean.FALSE.equals(map.get(RECOMMENDED))) {
                // The row is on offer, and the state says that it is not the proposal.
                return;
            }
            for (var field : factKeys(name)) {
                if (map.get(field) instanceof String text) {
                    candidates.add(text);
                    return;
                }
            }
        } else if (item != null) {
            candidates.add(String.valueOf(item));
        }
    }

    /** What Enter does at a list: it takes the marked values, and where none is marked none, or passes it by. */
    private static String enterOfAList(boolean noneMarked, boolean optional) {
        if (!noneMarked) {
            return "operator.dialogue.enter_marked";
        }
        return optional ? ENTER_SKIP : ENTER_NONE;
    }

    private PromptKeys toggleKeys(String label, List<String> options, List<String> selected) {
        var keys = PromptKeys.of(locale).lead(label);
        for (int i = 0; i < options.size(); i++) {
            var mark = selected.contains(options.get(i)) ? "[x] " : "[ ] ";
            keys.key(String.valueOf(i + 1), mark + TerminalSanitizer.sanitizeLine(options.get(i)));
        }
        return keys;
    }

    private static @Nullable List<String> toggleChoice(String line, List<String> options, List<String> defaults) {
        var selected = new LinkedHashSet<>(defaults);
        for (var token : line.split(SPLIT)) {
            var chosen = optionChoice(token, options);
            if (chosen == null) {
                return null;
            }
            if (!selected.add(chosen)) {
                selected.remove(chosen);
            }
        }
        var ordered = new ArrayList<String>();
        for (var option : options) {
            if (selected.contains(option)) {
                ordered.add(option);
            }
        }
        return ordered;
    }

    private static @Nullable String optionChoice(String line, List<String> options) {
        try {
            var number = Integer.parseInt(line);
            return number >= 1 && number <= options.size() ? options.get(number - 1) : null;
        } catch (NumberFormatException _) {
            for (var option : options) {
                if (option.equalsIgnoreCase(line)) {
                    return option;
                }
            }
            return null;
        }
    }

    static List<String> factList(Frame frame, String name) {
        var raw = frame.facts().get(name);
        if (!(raw instanceof List<?> items)) {
            return List.of();
        }
        var values = new ArrayList<String>();
        var keys = factKeys(name);
        for (var item : items) {
            if (item instanceof Map<?, ?> map) {
                if (Stream.of(AVAILABLE, FOUND, SUPPORTED, WORKER_ELIGIBLE).anyMatch(flag -> Boolean.FALSE.equals(map.get(flag)))) {
                    // What the machine cannot use is nothing to choose.
                    continue;
                }
                for (var key : keys) {
                    if (map.get(key) instanceof String text) {
                        values.add(text);
                        break;
                    }
                }
            } else if (item != null) {
                values.add(String.valueOf(item));
            }
        }
        return values;
    }

    private static List<String> factKeys(String name) {
        return switch (name) {
            case HARNESSES_FIELD -> List.of(ID_FIELD, HARNESS_ID, NAME, VALUE, MODEL_ID, ROLE);
            case "models" -> List.of(ID_FIELD, MODEL_ID, NAME, VALUE, ROLE, HARNESS_ID);
            case STEP_ROLES -> List.of(ID_FIELD, ROLE, NAME, VALUE, MODEL_ID, HARNESS_ID);
            case STEP_PROVIDERS -> List.of(PROVIDER, ID_FIELD, NAME, VALUE);
            default -> List.of(ID_FIELD, NAME, VALUE, MODEL_ID, ROLE, HARNESS_ID);
        };
    }

    /**
     * A parsed free-parameter type of the link grammar ({@code 02-link-grammar.adoc} of the engine's
     * hypermedia format).
     *
     * @param scalar     the scalar type, of the parameter or of the elements of its list
     * @param list       whether the parameter is a list
     * @param enumValues the values of an {@code enum}, otherwise {@code null}
     * @param optional   whether the parameter may be left out
     * @param min        the lower bound of the range, {@code 0} without a range
     * @param max        the upper bound of the range, {@link Integer#MAX_VALUE} without a range
     */
    record ParamType(String scalar, boolean list, @Nullable List<String> enumValues, boolean optional,
    int min, int max) {

        private static final Pattern RANGED = Pattern.compile("(text|secret|int)(?:\\[(\\d+)\\.\\.(\\d+)])?");
        private static final Pattern ENUMERATED = Pattern.compile("enum\\[([\\w|-]+)]");
        private static final Pattern SCHEMA = Pattern.compile("schema\\[[a-z][a-z0-9-]*]");
        private static final String LIST_START = "list<";

        /** @return the type of a parameter of a link whose types are all known */
        static ParamType known(String raw) {
            return Objects.requireNonNull(parse(raw), "a link of an unknown type is refused");
        }

        /** @return whether the value is a secret */
        boolean secret() {
            return SECRET.equals(scalar);
        }

        /**
         * Parses a type as the grammar writes it.
         *
         * @param raw the type the runtime declares
         * @return the type, or {@code null} for a type this client does not know, {@code list<secret>}
         *         among them
         */
        static @Nullable ParamType parse(String raw) {
            var text = raw.strip();
            var optional = text.endsWith("?");
            if (optional) {
                text = text.substring(0, text.length() - 1);
            }
            var list = text.startsWith(LIST_START) && text.endsWith(">");
            if (list) {
                text = text.substring(LIST_START.length(), text.length() - 1);
            }
            var enumerated = ENUMERATED.matcher(text);
            if (enumerated.matches()) {
                // The pattern repeats no group: matching one recurses once per value of the runtime's text.
                var values = List.of(enumerated.group(1).split("\\|", -1));
                return values.contains("") ? null
                                    : new ParamType(ENUM, list, values, optional, 0, Integer.MAX_VALUE);
            }
            if (SCHEMA.matcher(text).matches()) {
                return new ParamType("schema", list, null, optional, 0, Integer.MAX_VALUE);
            }
            var ranged = RANGED.matcher(text);
            if (!ranged.matches() || (list && SECRET.equals(ranged.group(1)))) {
                return null;
            }
            var min = ranged.group(2) == null ? 0 : bound(ranged.group(2));
            var max = ranged.group(3) == null ? Integer.MAX_VALUE : bound(ranged.group(3));
            return min > max ? null : new ParamType(ranged.group(1), list, null, optional, min, max);
        }

        /** The grammar sets no limit to the digits of a bound: one beyond an {@code int} is its maximum. */
        private static int bound(String digits) {
            return new BigInteger(digits).min(BigInteger.valueOf(Integer.MAX_VALUE)).intValue();
        }

        /** Counts as the runtime does: a character outside the basic plane is one character. */
        boolean allowsLengthOf(String value) {
            var length = value.codePointCount(0, value.length());
            return length >= min && length <= max;
        }
    }

    private void render(Frame frame) {
        if (ONBOARD_COMPLETED.equals(frame.stateId())) {
            renderCompleted(frame);
            return;
        }
        // One weight for every title, whatever kind of state it names.
        out.println(style.paint(Style.Role.PLACE, stepLine(frame)));
        printContent(content(frame));
        out.flush();
    }

    private void printContent(List<String> lines) {
        for (var line : lines) {
            // The writer's own breaker: it keeps a command on one row, which a break at every blank would split.
            // Every row stands at the frame's two columns (07-transcripts-steps-4-7.adoc), so the blanks a
            // line begins with are not its indentation.
            for (var wrapped : PrintedLines.wrap(AsciiOutput.written(out, line).stripLeading(), contentWidth())) {
                out.println(style.paint(Style.Role.MUTED, "  " + wrapped));
            }
        }
    }

    private void renderCompleted(Frame frame) {
        out.println(style.paint(Style.Role.DONE, Glyphs.CHECK + " " + title(frame)));
        printContent(content(frame));
        out.flush();
    }

    /**
     * @return the cells of the content column: the dialogue's measure, and less where the terminal
     *         is narrower, so that the writer of printed lines never breaks a row a second time
     */
    private int contentWidth() {
        return Math.clamp(AsciiOutput.columns(out) - 2L, 1, CONTENT_WIDTH);
    }

    /**
     * @param text  the line to wrap
     * @param width the cells of the content column
     * @return the line broken at its spaces, never inside a word
     */
    public static List<String> wrap(String text, int width) {
        var lines = new ArrayList<String>();
        var current = new StringBuilder();
        for (var word : text.split(" ")) {
            if (!current.isEmpty() && TuiLayout.displayWidth(current + " " + word) > width) {
                lines.add(current.toString());
                current.setLength(0);
            }
            if (!current.isEmpty()) {
                current.append(' ');
            }
            current.append(word);
        }
        lines.add(current.toString());
        return lines;
    }

    /**
     * The frame's step line: {@code [n/8] Step · Title}, and the title alone where the state is not
     * one step of the run.
     *
     * @param frame the state
     * @return the rendered line
     */
    String stepLine(Frame frame) {
        var title = title(frame);
        var name = stepName(frame);
        var project = projectName(frame);
        if (frame.totalSteps() == 1) {
            if (project != null) {
                return laterLine(name.isEmpty() ? title : name, project, title);
            }
            return name.isEmpty() ? title : name + Glyphs.SEP + title;
        }
        if (frame.step() < 1 || frame.totalSteps() < 1) {
            return project != null && !name.isEmpty() ? laterLine(name, project, title) : title;
        }
        return numberedLine(frame, name, project, title);
    }

    private String laterLine(String name, String project, String title) {
        return format("onboard.state.later_project", Map.of(NAME, name, PROJECT_FIELD, project, TITLE_FIELD, title));
    }

    private String numberedLine(Frame frame, String name, @Nullable String project, String title) {
        var arguments = new LinkedHashMap<String, Object>();
        arguments.put(STEP_FIELD, frame.step());
        arguments.put(TOTAL_PARAM, frame.totalSteps());
        arguments.put(TITLE_FIELD, title);
        if (project != null) {
            arguments.put(PROJECT_FIELD, project);
        }
        if (!name.isEmpty()) {
            arguments.put(NAME, name);
        }
        var key = name.isEmpty() ? "onboard.state.step_line_unnamed" : "onboard.state.step_line";
        if (project != null) {
            key = name.isEmpty() ? "onboard.state.step_line_project_unnamed" : "onboard.state.step_line_project";
        }
        return format(key, arguments);
    }

    /**
     * @param frame the state
     * @return the project this dialogue names, or {@code null} at the machine level
     */
    private @Nullable String projectName(Frame frame) {
        if (source.projectId() != null) {
            return TerminalSanitizer.sanitizeLine(source.projectId());
        }
        if (!isProjectState(frame.stateId())) {
            return null;
        }
        for (var key : List.of("project_id", "project_path", PROJECT_FIELD, ID_FIELD, NAME)) {
            if (frame.facts().get(key) instanceof String text && !text.isBlank()) {
                return TerminalSanitizer.sanitizeLine(text);
            }
        }
        return null;
    }

    /**
     * The frame's content: the summary the runtime reports and every scalar fact whose field has a
     * catalogue label. A field without a label is left out, so no raw identifier reaches the screen.
     *
     * @param frame the state
     * @return the rendered content lines
     */
    List<String> content(Frame frame) {
        return switch (frame.stateId()) {
            case "onboard.mode" -> modeContent(frame);
            case ONBOARD_COMPLETED -> completedContent(frame);
            case HARNESS_NONE -> noHarnessContent(frame);
            case PROVIDERS_CREDENTIALS -> List.of(storedNote(frame));
            default -> factContent(frame);
        };
    }

    private List<String> noHarnessContent(Frame frame) {
        var lines = new ArrayList<String>();
        addSearched(lines, frame);
        if (frame.facts().get(KNOWN_FIELD) instanceof List<?> known) {
            lines.add(format("onboard.harness.none.install_one", Map.of()));
            addKnown(lines, known);
        }
        return lines;
    }

    /** Where the token will lie: the title names the provider, and the note names the store. */
    private String storedNote(Frame frame) {
        return frame.facts().get(STORE_FIELD) instanceof String text && !text.isBlank()
                            ? format("onboard.providers.credentials.stored_note",
                            Map.of(STORE_FIELD, TerminalSanitizer.sanitizeLine(text)))
                            : format("onboard.providers.credentials.stored_note_unnamed", Map.of());
    }

    private List<String> factContent(Frame frame) {
        var choices = marksOf(frame);
        if (SpeechDialogue.isChoice(frame)) {
            return SpeechDialogue.choiceContent(locale, frame, choices);
        }
        var several = SeveralConsents.of(this, frame);
        if (several != null) {
            return several.content();
        }
        var lines = new ArrayList<String>();
        if (!hasTitle(frame) && frame.summary() != null && !frame.summary().isBlank()) {
            lines.add(TerminalSanitizer.sanitizeLine(frame.summary()));
        }
        lines.addAll(SpeechDialogue.consentContent(locale, frame));
        lines.addAll(StoreMove.content(locale, frame));
        addFacts(lines, frame, choices);
        if (choices != null) {
            choices.choices().forEach(choice -> lines.addAll(choiceLines(frame, choice)));
        }
        if (LANGUAGE_CHOOSE.equals(frame.stateId())) {
            // The terminal records the machine's languages; a browser keeps one of its own.
            lines.add(MessageCatalogue.format(locale, "onboard.language.choose.web_note", Map.of()));
        }
        var speech = SpeechDialogue.overviewLine(locale, frame);
        if (speech != null) {
            lines.add(speech);
        }
        return lines;
    }

    /** What was looked for and where, in the client's words: the consent's facts, else the harnesses known. */
    private void addSearched(List<String> lines, Frame frame) {
        var names = frame.facts().get("looks_for") instanceof String text && !text.isBlank()
                            ? text : knownNames(frame);
        if (names.isBlank()) {
            return;
        }
        var clean = TerminalSanitizer.sanitizeLine(names);
        lines.add(frame.facts().get("in") instanceof String places && !places.isBlank()
                            ? format("onboard.harness.none.searched_in", Map.of(NAMES, clean, "places",
                            TerminalSanitizer.sanitizeLine(places)))
                            : format("onboard.harness.none.searched", Map.of(NAMES, clean)));
    }

    private String knownNames(Frame frame) {
        var names = new ArrayList<String>();
        if (frame.facts().get(KNOWN_FIELD) instanceof List<?> known) {
            for (var item : known) {
                var id = item instanceof Map<?, ?> map ? stringOf(map, HARNESS_ID) : null;
                if (id != null) {
                    var name = harnessName(null, id);
                    names.add(name == null ? id : name);
                }
            }
        }
        return String.join(", ", names);
    }

    private List<String> completedContent(Frame frame) {
        var lines = new ArrayList<String>();
        if (frame.facts().get(STEP_SUMMARIES) instanceof Map<?, ?> summaries) {
            for (var entry : summaries.entrySet()) {
                var step = String.valueOf(entry.getKey());
                var value = rendered(entry.getValue());
                if (value == null) {
                    continue;
                }
                lines.add(MessageCatalogue.format(locale, "onboard.completed.summary_line", Map.of(
                                    STEP_FIELD, stepLabel(step), SUMMARY,
                                    TerminalSanitizer.sanitizeLine(value))));
            }
        }
        lines.add("");
        lines.add(MessageCatalogue.format(locale, "onboard.completed.next", Map.of()));
        return lines;
    }

    private String stepLabel(String stepNumber) {
        try {
            var step = Integer.parseInt(stepNumber);
            var nameKey = OnboardingAspect.stepNameKeyOf(step);
            if (nameKey != null) {
                return MessageCatalogue.format(locale, nameKey, Map.of());
            }
        } catch (NumberFormatException _) {
            return stepNumber;
        }
        return stepNumber;
    }

    private List<String> modeContent(Frame frame) {
        var lines = new ArrayList<String>();
        if (suppressEntryIntro) {
            return lines;
        }
        lines.add(MessageCatalogue.format(locale, "onboard.entry.intro", Map.of(TOTAL_PARAM, frame.totalSteps())));
        addStepOverview(lines);
        return lines;
    }

    private String format(String key, Map<String, ?> arguments) {
        return MessageCatalogue.format(locale, key, arguments);
    }

    private void addFacts(List<String> lines, Frame frame, @Nullable MarkedChoices choices) {
        for (var entry : frame.facts().entrySet()) {
            var field = entry.getKey();
            if (VERIFICATION.equals(field)) {
                addVerification(lines, entry.getValue());
            } else if (!SpeechDialogue.saysFact(frame, field) && (choices == null || !choices.show(field))) {
                addFactEntry(lines, frame, field, entry.getValue());
            }
        }
    }

    private void addFactEntry(List<String> lines, Frame frame, String field, @Nullable Object value) {
        var label = factLabel(frame.stateId(), field);
        if (label == null) {
            return;
        }
        if (isScalar(value)) {
            addFact(lines, frame, label, field, value);
        } else if (value instanceof List<?> items) {
            addListFact(lines, frame, label, field, items);
        } else if (value instanceof Map<?, ?> map) {
            var text = renderNested(frame, map);
            if (text != null && !text.isBlank()) {
                lines.add(format("onboard.state.fact_line",
                                    Map.of(LABEL, label, VALUE, TerminalSanitizer.sanitizeLine(text))));
            }
        }
    }

    private void addListFact(List<String> lines, Frame frame, String label, String field, List<?> items) {
        switch (field) {
            case HARNESSES_FIELD -> addHarnesses(lines, label, items);
            case ROLES_FIELD -> addRoles(lines, frame, label, items);
            case STORES -> addStores(lines, frame, items);
            case "aspects" -> addAspects(lines, label, items);
            case "departures" -> addDepartures(lines, label, items);
            case "checks" -> addChecks(lines, label, items);
            default -> addList(lines, frame, label, field, items);
        }
    }

    private void addFact(List<String> lines, Frame frame, String label, String field, @Nullable Object raw) {
        var value = rendered(frame, field, raw);
        if (value != null) {
            lines.add(format("onboard.state.fact_line",
                                Map.of(LABEL, label, VALUE, TerminalSanitizer.sanitizeLine(value))));
        }
    }

    private @Nullable String rendered(Frame frame, String field, @Nullable Object raw) {
        if (raw instanceof String text && isHarnessField(field)) {
            var name = harnessName(frame, text);
            return name != null ? name : rendered(raw);
        }
        return rendered(raw);
    }

    private static boolean isHarnessField(String field) {
        return DEFAULT_FIELD.equals(field) || HARNESS_FIELD.equals(field) || HARNESS_ID.equals(field);
    }

    private @Nullable String harnessName(@Nullable Frame frame, String id) {
        var found = frame == null ? null : findHarnessName(frame, id);
        if (found != null) {
            return found;
        }
        var key = "onboard.harness.name." + id;
        return MessageCatalogue.hasKey(locale, key) ? format(key, Map.of()) : null;
    }

    private @Nullable String findHarnessName(Frame frame, String id) {
        for (var listKey : List.of(HARNESSES_FIELD, KNOWN_FIELD)) {
            if (frame.facts().get(listKey) instanceof List<?> items) {
                var found = findNameIn(items, id);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static @Nullable String findNameIn(List<?> items, String id) {
        for (var item : items) {
            if (item instanceof Map<?, ?> map && id.equals(stringOf(map, HARNESS_ID))) {
                var name = stringOf(map, NAME);
                if (name != null) {
                    return name;
                }
            }
        }
        return null;
    }

    private static @Nullable String stringOf(Map<?, ?> map, String field) {
        return map.get(field) instanceof String text && !text.isBlank() ? text : null;
    }

    private void addKnown(List<String> lines, List<?> items) {
        for (var item : items) {
            if (item instanceof Map<?, ?> map) {
                addKnownItem(lines, map);
            }
        }
    }

    private void addKnownItem(List<String> lines, Map<?, ?> map) {
        var id = stringOf(map, HARNESS_ID);
        var hint = stringOf(map, HINT);
        if (id != null && hint != null) {
            var name = harnessName(null, id);
            lines.add(format("onboard.state.known_line", Map.of(
                                NAME, TerminalSanitizer.sanitizeLine(name == null ? id : name),
                                HINT, TerminalSanitizer.sanitizeLine(hint))));
        }
    }

    private void addHarnesses(List<String> lines, String label, List<?> items) {
        lines.add(label);
        int index = 0;
        for (var item : items) {
            if (item instanceof Map<?, ?> map) {
                addHarness(lines, ++index, map);
            }
        }
    }

    private void addHarness(List<String> lines, int index, Map<?, ?> map) {
        var displayName = TerminalSanitizer.sanitizeLine(firstText(map, NAME, HARNESS_ID, HARNESS_FIELD));
        var cause = stringOf(map, CAUSE);
        if (cause != null || hasFailed(map)) {
            addMarked(lines, map, displayName, cause);
            return;
        }
        var parts = harnessParts(map);
        if (stringOf(map, DIGEST) != null) {
            parts.add(format("onboard.harness.confirm.digest_hint", Map.of(INDEX_FIELD, index)));
        }
        var prefix = itemHeader(HARNESSES_FIELD, firstTextOptional(map, factKeys(HARNESSES_FIELD).toArray(String[]::new)), index,
                            displayName);
        lines.add(parts.isEmpty() ? prefix : prefix + ITEM_GAP + String.join(ITEM_GAP, parts));
    }

    private void addMarked(List<String> lines, Map<?, ?> map, String name, @Nullable String cause) {
        lines.add(format("onboard.state.item_mark", Map.of(NAME, name,
                            CAUSE, TerminalSanitizer.sanitizeLine(cause == null ? "" : cause))));
        var fix = stringOf(map, FIX);
        if (fix != null) {
            lines.add(format("onboard.state.item_fix", Map.of(FIX, TerminalSanitizer.sanitizeLine(fix))));
        }
    }

    /** The wire says {@code fail} for a check and {@code failed} for a stage of a verification. */
    private static boolean hasFailed(Map<?, ?> check) {
        var result = stringOf(check, RESULT);
        return FAILED.equals(result) || "fail".equals(result);
    }

    /** The first and the last six figures of a digest: enough to compare; {@code ?n} prints all of them. */
    private static String shortDigest(String digest) {
        var clean = TerminalSanitizer.sanitizeLine(digest);
        return clean.length() <= 2 * DIGEST_END ? clean
                            : clean.substring(0, DIGEST_END) + Glyphs.ELLIPSIS + clean.substring(clean.length() - DIGEST_END);
    }

    private static String firstText(Map<?, ?> map, String... fields) {
        for (var field : fields) {
            var value = stringOf(map, field);
            if (value != null) {
                return value;
            }
        }
        return "";
    }

    private List<String> harnessParts(Map<?, ?> map) {
        var parts = new ArrayList<String>();
        var version = stringOf(map, VERSION);
        if (version != null) {
            parts.add(format("onboard.field.version", Map.of()) + " " + TerminalSanitizer.sanitizeLine(version));
        }
        var path = stringOf(map, PATH);
        if (path != null) {
            parts.add(format("onboard.field.path", Map.of()) + " " + TerminalSanitizer.sanitizeLine(path));
        }
        var digest = stringOf(map, DIGEST);
        if (digest != null) {
            parts.add(format("onboard.field.digest", Map.of()) + " " + shortDigest(digest));
        }
        addHarnessFlags(parts, map);
        addUsagePart(parts, map);
        return parts;
    }

    private void addUsagePart(List<String> parts, Map<?, ?> map) {
        if (map.get(TOKEN_USAGE) instanceof String usage && !usage.isBlank()) {
            var state = usageState(usage, map);
            parts.add(format("onboard.harness.choose.tokens", Map.of(STATE, state)));
        }
        if (map.get(MISSING_FIGURES) instanceof List<?> missing && !missing.isEmpty()
                            && !PARTIAL.equals(map.get(TOKEN_USAGE))) {
            parts.add(format("onboard.field.missing_figures", Map.of()) + " " + figureNames(missing));
        }
    }

    private String usageState(String usage, Map<?, ?> map) {
        var state = rendered(usage);
        if (state == null) {
            state = usage;
        }
        if (PARTIAL.equals(usage) && map.get(MISSING_FIGURES) instanceof List<?> missing && !missing.isEmpty()) {
            state = format("onboard.harness.choose.usage_partial_missing",
                                Map.of(FIGURES, figureNames(missing)));
        }
        return TerminalSanitizer.sanitizeLine(state);
    }

    private void addHarnessFlags(List<String> parts, Map<?, ?> map) {
        if (Boolean.FALSE.equals(map.get(FOUND))) {
            parts.add(Glyphs.CROSS + " " + format("onboard.harness.choose.not_found", Map.of()));
            return;
        }
        addCheckOrCross(parts, map, SUPPORTED, "onboard.harness.choose.version_unsupported_unnamed",
                            "onboard.harness.choose.supported");
        addCheckOrCross(parts, map, WORKER_ELIGIBLE, "onboard.harness.choose.no_workers",
                            "onboard.item.worker_eligible");
        if (Boolean.TRUE.equals(map.get(DEFAULT_FIELD)) && (marks == null || !marks.show(DEFAULT_FIELD))) {
            parts.add(Glyphs.STAR + " " + format("onboard.harness.choose.default_label", Map.of()));
        }
        if (Boolean.TRUE.equals(map.get(RECOMMENDED))) {
            parts.add(Glyphs.STAR + " " + format("onboard.item.recommended", Map.of()));
        }
        addCheckOnly(parts, map, AVAILABLE, "onboard.item.available");
        addCheckOnly(parts, map, READY, "onboard.item.ready");
    }

    private void addCheckOnly(List<String> parts, Map<?, ?> map, String field, String key) {
        if (Boolean.TRUE.equals(map.get(field))) {
            parts.add(Glyphs.CHECK + " " + format(key, Map.of()));
        }
    }

    private void addCheckOrCross(List<String> parts, Map<?, ?> map, String field, String falseKey,
                        String trueKey) {
        if (map.get(field) instanceof Boolean boxed) {
            var value = boxed.booleanValue();
            parts.add(value ? Glyphs.CHECK + " " + format(trueKey, Map.of())
                                : Glyphs.CROSS + " " + format(falseKey, Map.of()));
        }
    }

    private String figureNames(List<?> figures) {
        var names = new ArrayList<String>();
        for (var figure : figures) {
            var raw = String.valueOf(figure);
            var key = "onboard.figure." + raw;
            names.add(MessageCatalogue.hasKey(locale, key) ? format(key, Map.of())
                                : TerminalSanitizer.sanitizeLine(raw));
        }
        return String.join(", ", names);
    }

    private void addChecks(List<String> lines, String label, List<?> items) {
        lines.add(label);
        for (var item : items) {
            if (item instanceof Map<?, ?> map) {
                addCheck(lines, map);
            }
        }
    }

    private void addCheck(List<String> lines, Map<?, ?> map) {
        var name = stringOf(map, NAME);
        if (name == null) {
            var id = stringOf(map, HARNESS_FIELD);
            var mapped = id == null ? null : harnessName(null, id);
            name = mapped != null ? mapped : id;
        }
        var shown = TerminalSanitizer.sanitizeLine(name == null ? "" : name);
        if (hasFailed(map) || stringOf(map, CAUSE) != null) {
            addMarked(lines, map, shown, stringOf(map, CAUSE));
        } else {
            lines.add(Glyphs.CHECK + " " + shown);
        }
    }

    private void addStores(List<String> lines, Frame frame, List<?> items) {
        var index = 0;
        for (var item : items) {
            if (item instanceof Map<?, ?> store) {
                addStore(lines, frame, ++index, store);
            }
        }
        lines.add(format("onboard.store.choose.move_note", Map.of()));
    }

    /** One store with what speaks for it: the recommendation alone does not say why it is one. */
    private void addStore(List<String> lines, Frame frame, int index, Map<?, ?> store) {
        var parts = new ArrayList<String>();
        if (Boolean.FALSE.equals(store.get(AVAILABLE))) {
            parts.add(Glyphs.CROSS + " " + format(NOT_AVAILABLE, Map.of()));
        } else if (Boolean.TRUE.equals(store.get(RECOMMENDED))) {
            parts.add(Glyphs.STAR + " " + format("onboard.item.recommended", Map.of()));
        }
        var kind = stringOf(store, "kind");
        var words = kind == null ? null : rendered(kind);
        var name = firstTextOptional(store, NAME);
        if (name == null) {
            name = words != null ? words : String.valueOf(index);
        }
        var primary = frame.primary();
        if (primary != null && primary.id().equals(kind)) {
            // The store that Enter takes: a first run offers each one as a link of its own.
            parts.add(Glyphs.ARROW_LEFT);
        }
        lines.add(itemHeader(STORES, kind, index, TerminalSanitizer.sanitizeLine(name))
                            + (parts.isEmpty() ? "" : ITEM_GAP + String.join(ITEM_GAP, parts)));
        var why = "onboard.store.choose.why." + kind;
        if (MessageCatalogue.hasKey(locale, why)) {
            lines.add(format(why, Map.of()));
        }
    }

    /** The steps of the setup under their own numbers, each with what was recorded for it. */
    private void addAspects(List<String> lines, String label, List<?> items) {
        lines.add(label);
        var index = 0;
        for (var item : items) {
            if (item instanceof Map<?, ?> aspect) {
                index++;
                var step = JsonTree.integer(JsonTree.asObject(aspect), STEP_FIELD);
                var number = step != null ? step : index;
                var summary = stringOf(aspect, SUMMARY);
                lines.add(format(ITEM_HEADER_KEY, Map.of(INDEX_FIELD, number, NAME, listItemName(aspect, number)))
                                    + (summary == null ? "" : ITEM_GAP + TerminalSanitizer.sanitizeLine(summary)));
            }
        }
    }

    private void addRoles(List<String> lines, Frame frame, String label, List<?> items) {
        lines.add(label);
        var departures = 0;
        for (var item : items) {
            if (item instanceof Map<?, ?> map) {
                var number = map.get(DEPARTURE) instanceof Map<?, ?> ? ++departures : 0;
                addRole(lines, frame, map, number);
            }
        }
    }

    /** What a role runs on without its departure. */
    private static Map<?, ?> replacedBy(Map<?, ?> role) {
        return role.get(DEFAULT_FIELD) instanceof Map<?, ?> value ? value : role;
    }

    /** One role; a departure the steward proposes carries the number that rejects it. */
    private void addRole(List<String> lines, Frame frame, Map<?, ?> map, int number) {
        var role = stringOf(map, ROLE);
        if (role == null) {
            return;
        }
        var parts = new ArrayList<String>();
        parts.add(TerminalSanitizer.sanitizeLine(role));
        var clazz = stringOf(map, "class");
        if (clazz != null) {
            parts.add(classText(clazz));
        }
        if (number > 0 && RolesReview.decidedByVerb(map) instanceof String decided) {
            // The verb decided the role already: its departure is no proposal any more.
            var assigned = RolesReview.assignedByVerb(map);
            parts.add(assignment(frame, assigned != null ? assigned : replacedBy(map)));
            parts.add(format(decided, Map.of()));
            lines.add(format(ITEM_HEADER_KEY, Map.of(INDEX_FIELD, number, NAME, String.join(Glyphs.SEP, parts))));
            return;
        }
        if (map.get(DEPARTURE) instanceof Map<?, ?> proposed) {
            // As at the steward's proposal: what is proposed, and behind the arrow what it replaces.
            parts.add(assignment(frame, proposed) + " " + Glyphs.ARROW_LEFT + " " + assignment(frame, replacedBy(map)));
            lines.add(format(ITEM_HEADER_KEY, Map.of(INDEX_FIELD, number, NAME, String.join(Glyphs.SEP, parts))));
            addReason(lines, proposed);
            return;
        }
        parts.add(assignment(frame, map));
        var unmet = roleUnmet(map);
        var line = String.join(Glyphs.SEP, parts);
        if (unmet) {
            var why = map.get("advisory") instanceof Map<?, ?> advisory ? stringOf(advisory, "why") : null;
            line = Glyphs.WARN + " " + line + (why == null ? "" : "   " + TerminalSanitizer.sanitizeLine(why));
        }
        lines.add(format("onboard.state.item_line", Map.of(ITEM, line)));
    }

    /**
     * @param frame the state whose facts name the harnesses
     * @param value a map with {@code harness_id}, {@code model_id} and {@code effort}
     * @return the harness, the model and the effort in words
     */
    String assignment(Frame frame, Map<?, ?> value) {
        return assignment(frame, stringOf(value, HARNESS_ID), stringOf(value, MODEL_ID), stringOf(value, EFFORT));
    }

    private void addReason(List<String> lines, Map<?, ?> map) {
        var reason = stringOf(map, REASON);
        if (reason != null) {
            lines.add(format("onboard.roles.review.reason_line",
                                Map.of(REASON, TerminalSanitizer.sanitizeLine(reason))));
        }
    }

    private String classText(String clazz) {
        var key = "onboard.roles.class." + clazz;
        return MessageCatalogue.hasKey(locale, key) ? format(key, Map.of()) : TerminalSanitizer.sanitizeLine(clazz);
    }

    String effortText(String effort) {
        var key = "onboard.roles.effort." + effort;
        return TerminalSanitizer.sanitizeLine(MessageCatalogue.hasKey(locale, key) ? format(key, Map.of()) : effort);
    }

    private String assignment(Frame frame, @Nullable String harness, @Nullable String model,
                        @Nullable String effort) {
        var parts = new ArrayList<String>();
        if (harness == null || harness.isBlank()) {
            parts.add(format("onboard.roles.review.no_harness", Map.of()));
        } else {
            var name = harnessName(frame, harness);
            parts.add(TerminalSanitizer.sanitizeLine(name == null ? harness : name));
        }
        if (model != null && !model.isBlank()) {
            parts.add(TerminalSanitizer.sanitizeLine(model));
        }
        if (effort != null && !effort.isBlank()) {
            parts.add(effortText(effort));
        }
        return String.join(Glyphs.SEP, parts);
    }

    private void addDepartures(List<String> lines, String label, List<?> items) {
        lines.add(label);
        int index = 0;
        for (var item : items) {
            if (item instanceof Map<?, ?> map) {
                addDeparture(lines, ++index, map);
            }
        }
    }

    private void addDeparture(List<String> lines, int index, Map<?, ?> map) {
        var parts = new ArrayList<String>();
        addIfPresent(parts, stringOf(map, ROLE));
        var clazz = stringOf(map, "class");
        if (clazz != null) {
            parts.add(classText(clazz));
        }
        var from = stringOf(map, "from");
        var to = stringOf(map, "to");
        if (from != null && to != null) {
            parts.add(TerminalSanitizer.sanitizeLine(to) + " " + Glyphs.ARROW_LEFT + " "
                                + TerminalSanitizer.sanitizeLine(from));
        }
        lines.add(format(ITEM_HEADER_KEY, Map.of(INDEX_FIELD, index, NAME,
                            String.join(ITEM_GAP, parts))));
        addReason(lines, map);
    }

    private void addIfPresent(List<String> parts, @Nullable String text) {
        if (text != null) {
            parts.add(TerminalSanitizer.sanitizeLine(text));
        }
    }

    private void addVerification(List<String> lines, @Nullable Object raw) {
        if (raw instanceof Map<?, ?> verification) {
            addVerificationStages(lines, verification.get(STAGES));
            addVerificationFindings(lines, verification.get(FINDINGS));
            addVerificationUsage(lines, verification.get(USAGE));
        }
    }

    private void addVerificationStages(List<String> lines, @Nullable Object raw) {
        if (raw instanceof Map<?, ?> stages) {
            for (var entry : stages.entrySet()) {
                addVerificationStage(lines, String.valueOf(entry.getKey()), String.valueOf(entry.getValue()));
            }
        }
    }

    private void addVerificationStage(List<String> lines, String stage, String result) {
        var name = TerminalSanitizer.sanitizeLine(catalogueOr("onboard.harness.verify.stage." + stage, stage));
        var resultText = TerminalSanitizer.sanitizeLine(catalogueOr("onboard.harness.verify.result." + result, result));
        lines.add(format("onboard.state.check_line",
                            Map.of("mark", verificationMark(result), NAME, name, RESULT, resultText)));
    }

    private static String verificationMark(String result) {
        return switch (result) {
            case PASSED -> Glyphs.CHECK;
            case FAILED -> Glyphs.CROSS;
            case RUNNING -> Glyphs.SPINNER;
            default -> Glyphs.DOT;
        };
    }

    private void addVerificationFindings(List<String> lines, @Nullable Object raw) {
        if (raw instanceof List<?> findings) {
            for (var finding : findings) {
                if (finding instanceof Map<?, ?> map) {
                    addVerificationFinding(lines, map);
                }
            }
        }
    }

    private void addVerificationFinding(List<String> lines, Map<?, ?> map) {
        var findingText = stringOf(map, FINDING);
        if (findingText == null) {
            return;
        }
        var stage = stringOf(map, STAGE);
        var stageName = catalogueOr("onboard.harness.verify.stage." + stage, String.valueOf(stage));
        lines.add(format("onboard.state.check_finding",
                            Map.of(STAGE, TerminalSanitizer.sanitizeLine(stageName),
                                                FINDING, TerminalSanitizer.sanitizeLine(findingText))));
        var fix = stringOf(map, FIX);
        if (fix != null) {
            lines.add(format("onboard.state.item_fix", Map.of(FIX, TerminalSanitizer.sanitizeLine(fix))));
        }
    }

    private void addVerificationUsage(List<String> lines, @Nullable Object raw) {
        if (raw instanceof Map<?, ?> usage && usage.get(COVERAGE) instanceof String coverage
                            && usage.get(FIGURES) instanceof Map<?, ?> figures) {
            var missing = new ArrayList<String>();
            for (var entry : figures.entrySet()) {
                if (NOT_REPORTED.equals(String.valueOf(entry.getValue()))) {
                    missing.add(String.valueOf(entry.getKey()));
                }
            }
            if (!missing.isEmpty()) {
                var renderedCoverage = rendered(coverage);
                lines.add(format("onboard.state.usage_partial",
                                    Map.of(COVERAGE, renderedCoverage == null
                                                                            ? TerminalSanitizer.sanitizeLine(coverage) : renderedCoverage,
                                                        FIGURES, figureNames(missing))));
            }
        }
    }

    private String catalogueOr(String key, String fallback) {
        return MessageCatalogue.hasKey(locale, key) ? format(key, Map.of()) : fallback;
    }

    private @Nullable String renderNested(Frame frame, Map<?, ?> map) {
        if (map.containsKey(HARNESS_ID) || map.containsKey(MODEL_ID)) {
            return assignment(frame, stringOf(map, HARNESS_ID), stringOf(map, MODEL_ID),
                                stringOf(map, EFFORT));
        }
        return null;
    }

    /**
     * Renders a list a state reports, with named fields and marks instead of joined raw values.
     *
     * @param lines the content lines to complete
     * @param frame the state
     * @param label the list's own label
     * @param items the reported items
     */
    private void addList(List<String> lines, Frame frame, String label, String field, List<?> items) {
        lines.add(label);
        int index = 0;
        for (var item : items) {
            if (item instanceof Map<?, ?> map) {
                addListItem(lines, frame, field, ++index, map);
            }
        }
    }

    private void addListItem(List<String> lines, Frame frame, String field, int index, Map<?, ?> map) {
        var name = listItemName(map, index);
        var parts = new ArrayList<String>();
        var harness = stringOf(map, MODEL_ID) == null ? null : stringOf(map, HARNESS_ID);
        if (harness != null) {
            // A model goes by its id, and the harness that runs it by its name.
            var harnessName = harnessName(frame, harness);
            parts.add(TerminalSanitizer.sanitizeLine(harnessName == null ? harness : harnessName));
        }
        addHarnessFlags(parts, map);
        for (var entry : map.entrySet()) {
            var key = String.valueOf(entry.getKey());
            if (!isListNameField(key) && !((ASPECT.equals(key) || PROVIDER.equals(key))
                                && name.equals(itemValue(key, String.valueOf(entry.getValue()))))) {
                addListField(parts, frame, key, entry.getValue());
            }
        }
        lines.add(itemHeader(field, firstTextOptional(map, factKeys(field).toArray(String[]::new)), index, name)
                            + (parts.isEmpty() ? "" : ITEM_GAP + String.join(ITEM_GAP, parts)));
    }

    /** The head of a row: its number, and its mark where the rows are what the state asks for. */
    private String itemHeader(String field, @Nullable String id, int index, String name) {
        var chosen = marks == null ? null : marks.header(field, id, name);
        return chosen == null ? format(ITEM_HEADER_KEY, Map.of(INDEX_FIELD, index, NAME, name)) : chosen;
    }

    private String listItemName(Map<?, ?> map, int index) {
        var name = firstTextOptional(map, MODEL_ID, NAME, HARNESS_ID);
        if (name == null) {
            var store = stringOf(map, STORE_FIELD);
            if (store != null) {
                var renderedStore = rendered(store);
                name = renderedStore == null ? store : renderedStore;
            }
        }
        if (name == null) {
            name = firstTextOptional(map, ROLE, ASPECT, PROVIDER);
            if (name != null && (map.containsKey(ASPECT) || map.containsKey(PROVIDER))) {
                name = itemValue(map.containsKey(ASPECT) ? ASPECT : PROVIDER, name);
            }
        }
        return name == null ? String.valueOf(index) : TerminalSanitizer.sanitizeLine(name);
    }

    private static @Nullable String firstTextOptional(Map<?, ?> map, String... fields) {
        for (var field : fields) {
            var value = stringOf(map, field);
            if (value != null) {
                return value;
            }
        }
        return null;
    }

    private static boolean isListNameField(String key) {
        return NAME.equals(key) || HARNESS_ID.equals(key) || MODEL_ID.equals(key) || STORE_FIELD.equals(key) || ROLE.equals(key);
    }

    private void addListFlag(List<String> parts, String key, @Nullable String label, boolean flag) {
        if (flag && !fixedFlagField(key) && label != null) {
            parts.add(Glyphs.CHECK + " " + label);
        } else if (!flag && negativeStatusField(key)) {
            parts.add(Glyphs.CROSS + " " + format(negativeKey(key), Map.of()));
        }
    }

    /** Adds a field of a list's row under its label; a field the catalogue has no label for is left out. */
    private void addListField(List<String> parts, Frame frame, String key, @Nullable Object raw) {
        var label = labelOf(frame, key);
        if (raw instanceof Boolean flag) {
            addListFlag(parts, key, label, flag);
        } else if (label != null && raw != null && !(raw instanceof Map<?, ?>) && !(raw instanceof List<?>)) {
            var value = rendered(frame, key, raw);
            if (value != null && !value.isBlank()) {
                var named = ASPECT.equals(key) || REASON.equals(key) || PROVIDER.equals(key);
                parts.add(label + " " + TerminalSanitizer.sanitizeLine(named ? itemValue(key, value) : value));
            }
        }
    }

    private static boolean fixedFlagField(String key) {
        return FLAG_FIELDS.contains(key);
    }

    private static boolean negativeStatusField(String key) {
        return TOKEN_STORED.equals(key) || READY.equals(key) || AVAILABLE.equals(key);
    }

    private static String negativeKey(String key) {
        return switch (key) {
            case TOKEN_STORED -> "onboard.providers.select.token_missing";
            case READY -> "onboard.providers.verify.not_ready";
            default -> NOT_AVAILABLE;
        };
    }

    private @Nullable String labelOf(Frame frame, String key) {
        var stateKey = prefix(frame.stateId()) + normalise(frame.stateId()) + "." + key;
        // A text with a parameter is a sentence of the state's screen, not the label of a field.
        if (MessageCatalogue.hasKey(locale, stateKey) && MessageCatalogue.get(locale, stateKey).indexOf('{') < 0) {
            return format(stateKey, Map.of());
        }
        var item = itemLabel(key);
        if (item != null) {
            return item;
        }
        var field = factLabel(frame.stateId(), key);
        return field == null ? null : TerminalSanitizer.sanitizeLine(field);
    }

    private @Nullable String itemLabel(String field) {
        var key = "onboard.item." + field;
        if (MessageCatalogue.hasKey(locale, key)) {
            return MessageCatalogue.format(locale, key, Map.of());
        }
        return null;
    }

    /**
     * @param field the item's field
     * @param value the rendered value
     * @return the value as its own catalogue name where the field names an aspect or a reason
     */
    private String itemValue(String field, String value) {
        String prefix = null;
        if (ASPECT.equals(field)) {
            prefix = "onboard.auto.aspect.";
        } else if (REASON.equals(field)) {
            prefix = "onboard.auto.reason.";
        } else if (PROVIDER.equals(field)) {
            prefix = "onboard.provider.";
        }
        if (prefix == null) {
            return value;
        }
        var key = prefix + value;
        if (MessageCatalogue.hasKey(locale, key)) {
            return MessageCatalogue.format(locale, key, Map.of());
        }
        return isRawToken(value) ? MessageCatalogue.format(locale, UNKNOWN, Map.of()) : value;
    }

    private void addStepOverview(List<String> lines) {
        // One row for every step of the count, also for the one whose aspect is not served yet.
        for (int step = 1; step <= OnboardingAspect.FIRST_RUN_STEPS; step++) {
            var nameKey = Objects.requireNonNull(OnboardingAspect.stepNameKeyOf(step), "step name");
            var suffix = nameKey.substring(STEP_KEY_PREFIX.length());
            lines.add(MessageCatalogue.format(locale, "onboard.state.step_entry", Map.of(
                                "number", step,
                                "name", MessageCatalogue.format(locale, nameKey, Map.of()),
                                "what", MessageCatalogue.format(locale,
                                                    "onboard.entry.step." + suffix, Map.of()))));
        }
    }

    /**
     * @param value a reported value
     * @return the value as the screen may show it, or {@code null} where the value is a wire token
     *         the catalogue does not name; such a value is left out rather than printed raw
     */
    static @Nullable String rendered(String locale, @Nullable Object value) {
        if (value instanceof Boolean flag) {
            return MessageCatalogue.format(locale, "onboard.state.boolean." + flag, Map.of());
        }
        var text = String.valueOf(value);
        var own = "onboard.value." + text;
        if (MessageCatalogue.hasKey(locale, own)) {
            return MessageCatalogue.format(locale, own, Map.of());
        }
        if (!isRawToken(text)) {
            return text;
        }
        var unit = "unit." + text;
        if (MessageCatalogue.hasKey(locale, unit)) {
            return Display.title(locale, null, text);
        }
        return null;
    }

    private @Nullable String rendered(@Nullable Object value) {
        return rendered(locale, value);
    }

    /**
     * @param value a reported value
     * @return whether the value is a raw wire token (a dotted enum such as {@code landing.pull-request})
     *         that only the catalogue may render; such a value is left out rather than printed raw
     */
    private static boolean isRawToken(String value) {
        var dot = value.indexOf('.');
        if (dot <= 0 || dot == value.length() - 1) {
            return false;
        }
        return isTokenPart(value.substring(0, dot))
                            && isTokenTail(value.substring(dot + 1));
    }

    private static boolean isTokenTail(String tail) {
        var start = 0;
        for (var i = 0; i < tail.length(); i++) {
            var c = tail.charAt(i);
            if (c == '.') {
                if (!isTokenPart(tail.substring(start, i))) {
                    return false;
                }
                start = i + 1;
            }
        }
        return isTokenPart(tail.substring(start));
    }

    private static boolean isTokenPart(String part) {
        if (part.isEmpty() || part.charAt(0) < 'a' || part.charAt(0) > 'z') {
            return false;
        }
        for (var i = 1; i < part.length(); i++) {
            var c = part.charAt(i);
            if (!((c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '_' || c == '-')) {
                return false;
            }
        }
        return true;
    }

    private static boolean isScalar(@Nullable Object value) {
        return value instanceof String || value instanceof Number || value instanceof Boolean;
    }

    /**
     * @param frame the state
     * @return the catalogue title of the state
     */
    public String title(Frame frame) {
        var recorded = recordedText(frame);
        if (recorded != null) {
            return TerminalSanitizer.sanitizeLine(recorded);
        }
        if (source.laterRun()) {
            for (var key : laterTitleKeysOf(frame)) {
                if (MessageCatalogue.hasKey(locale, key)) {
                    var rendered = MessageCatalogue.format(locale, key, frame.facts());
                    if (rendered.indexOf('{') < 0) {
                        return TerminalSanitizer.sanitizeLine(rendered);
                    }
                }
            }
        }
        return titleOf(locale, frame);
    }

    /**
     * The keys of a state's title in a later run of its aspect, the first the catalogue carries wins:
     * {@code title_later_proposed} where the roles carry a departure the steward proposed, then
     * {@code title_later}.
     *
     * @param frame the state
     * @return the keys to look for, in order
     */
    private static List<String> laterTitleKeysOf(Frame frame) {
        var base = prefix(frame.stateId()) + normalise(frame.stateId()) + ".title_later";
        var proposed = frame.facts().get(STEP_ROLES) instanceof List<?> roles && roles.stream()
                            .anyMatch(role -> role instanceof Map<?, ?> row && row.containsKey(DEPARTURE));
        return proposed ? List.of(base + "_proposed", base) : List.of(base);
    }

    /**
     * @param locale the interface locale
     * @param frame  the state
     * @return the state's catalogue title, with the state's own facts as its parameters; the
     *         summary where the catalogue text needs a value the state does not report, and the
     *         labelled fallback where the state has no text at all
     */
    public static String titleOf(String locale, Frame frame) {
        if (PROJECT_COMPLETED.equals(frame.stateId())) {
            var project = projectNameOf(frame.facts());
            if (project != null) {
                // The last frame says which project is ready, not just that one is.
                return TerminalSanitizer.sanitizeLine(MessageCatalogue.format(locale,
                                    "project.ready.title", Map.of(PROJECT_FIELD, project)));
            }
        }
        var key = titleKey(frame.stateId());
        if (MessageCatalogue.hasKey(locale, key)) {
            var rendered = MessageCatalogue.format(locale, key, titleFacts(frame.facts()));
            if (rendered.indexOf('{') < 0) {
                return TerminalSanitizer.sanitizeLine(rendered);
            }
        }
        if (frame.summary() != null && !frame.summary().isBlank() && frame.summary().indexOf('{') < 0) {
            return TerminalSanitizer.sanitizeLine(frame.summary());
        }
        var plain = key + "_plain";
        if (MessageCatalogue.hasKey(locale, plain)) {
            var rendered = MessageCatalogue.format(locale, plain, Map.of());
            if (rendered.indexOf('{') < 0) {
                return TerminalSanitizer.sanitizeLine(rendered);
            }
        }
        return MessageCatalogue.format(locale, "onboard.state.untitled", Map.of());
    }

    /**
     * The facts with what a title asks for besides them: the count, taken from the list the state shows where
     * it reports none, and the project.
     */
    private static Map<String, Object> titleFacts(Map<String, Object> facts) {
        var complete = new LinkedHashMap<>(facts);
        if (facts.get(HARNESSES_FIELD) instanceof List<?> harnesses) {
            complete.putIfAbsent(COUNT, harnesses.size());
        }
        var project = projectNameOf(facts);
        if (project != null) {
            complete.putIfAbsent(PROJECT_FIELD, project);
        }
        return complete;
    }

    private static String titleKey(String stateId) {
        var own = SpeechDialogue.titleKey(stateId);
        if (own != null) {
            return own;
        }
        return PROJECT_TITLE_BY_STATE.getOrDefault(stateId, prefix(stateId) + normalise(stateId) + ".title");
    }

    /** The states of a project's run: its onboarding and the setup it calls. */
    private static boolean isProjectState(String stateId) {
        return stateId.startsWith(PROJECT_PREFIX) || stateId.startsWith(SETUP_PREFIX);
    }

    /**
     * @param frame the state
     * @return whether the catalogue names a title for the state
     */
    private boolean hasTitle(Frame frame) {
        return hasTitleOf(locale, frame);
    }

    /**
     * @param locale the interface locale
     * @param frame  the state
     * @return whether the catalogue names a title for the state
     */
    public static boolean hasTitleOf(String locale, Frame frame) {
        var key = titleKey(frame.stateId());
        return MessageCatalogue.hasKey(locale, key) || MessageCatalogue.hasKey(locale, key + "_plain");
    }

    /**
     * @param facts the state's facts
     * @return the project the state names, or {@code null} when it names none
     */
    private static @Nullable String projectNameOf(Map<String, Object> facts) {
        for (var key : List.of(NAME, "project_id", PROJECT_FIELD, ID_FIELD)) {
            var value = facts.get(key);
            if (value instanceof String text && !text.isBlank()) {
                return text;
            }
        }
        return null;
    }

    private @Nullable String factLabel(String stateId, String field) {
        var prefix = prefix(stateId);
        var shortId = normalise(stateId);
        var own = prefix + shortId + "." + field;
        // A text with a parameter is a sentence of the state's screen, not the label of its fact.
        if (MessageCatalogue.hasKey(locale, own) && MessageCatalogue.get(locale, own).indexOf('{') < 0) {
            return MessageCatalogue.format(locale, own, Map.of());
        }
        var shared = ONBOARD_FIELD + field;
        if (MessageCatalogue.hasKey(locale, shared)) {
            return MessageCatalogue.format(locale, shared, Map.of());
        }
        var consent = "common.consent.field." + field;
        return MessageCatalogue.hasKey(locale, consent)
                            ? MessageCatalogue.format(locale, consent, Map.of())
                            : null;
    }

    /**
     * @param stateId the state
     * @param linkId  the link
     * @return the link's label from the catalogue
     */
    String label(Frame frame, String linkId) {
        if (linkId.startsWith("change:")) {
            var aspect = linkId.substring("change:".length());
            var aspectKey = "onboard.auto.aspect." + aspect;
            var aspectName = MessageCatalogue.hasKey(locale, aspectKey)
                                ? MessageCatalogue.format(locale, aspectKey, Map.of()) : TerminalSanitizer.sanitizeLine(aspect);
            return MessageCatalogue.format(locale, "onboard.auto.result.change_label",
                                Map.of(ASPECT, aspectName));
        }
        if (PROVIDERS_CREDENTIALS.equals(frame.stateId()) && linkId.startsWith("set:")) {
            return format("onboard.providers.credentials.action", Map.of());
        }
        var own = prefix(frame.stateId()) + normalise(frame.stateId()) + ".option." + linkId;
        if (MessageCatalogue.hasKey(locale, own)) {
            var named = MessageCatalogue.format(locale, own, frame.facts());
            if (named.indexOf('{') < 0) {
                return TerminalSanitizer.sanitizeLine(named);
            }
        }
        var shared = "onboard.link." + linkId;
        if (MessageCatalogue.hasKey(locale, shared)) {
            return MessageCatalogue.format(locale, shared, Map.of());
        }
        var mode = "onboard.mode." + linkId;
        if (MessageCatalogue.hasKey(locale, mode)) {
            return MessageCatalogue.format(locale, mode, Map.of());
        }
        var consent = "common.consent." + linkId;
        if (MessageCatalogue.hasKey(locale, consent)) {
            return MessageCatalogue.format(locale, consent, Map.of());
        }
        return MessageCatalogue.format(locale, "onboard.link.default", Map.of());
    }

    /**
     * @param frame the state
     * @return the name of the step the state belongs to, or the empty string where the run's aspect
     *         list does not carry the state's aspect
     */
    String stepName(Frame frame) {
        var stateId = frame.stateId();
        if (isProjectState(stateId)) {
            var step = projectStepOf(stateId);
            return step.isEmpty() ? "" : format("project.step." + step, Map.of());
        }
        var suffix = machineStepOf(stateId);
        return suffix == null ? "" : format(STEP_KEY_PREFIX + suffix, Map.of());
    }

    private static String prefix(String stateId) {
        return stateId.startsWith(PROJECT_PREFIX) ? PROJECT_PREFIX : ONBOARD_PREFIX;
    }

    /**
     * @param stateId the state
     * @return the state id as the catalogue spells it: the leading {@code onboard.} or
     *         {@code project.} dropped
     */
    static String normalise(String stateId) {
        if (stateId.startsWith(ONBOARD_PREFIX)) {
            return stateId.substring(ONBOARD_PREFIX.length());
        }
        if (stateId.startsWith(PROJECT_PREFIX)) {
            return stateId.substring(PROJECT_PREFIX.length());
        }
        return stateId;
    }

    /**
     * @param stateId the machine onboarding state
     * @return the catalogue suffix of its step name, or {@code null} where the run's aspect list does
     *         not carry the state's aspect and the state is not the run's own last one
     */
    @Nullable
    String machineStepOf(String stateId) {
        for (var aspect : aspects) {
            if (stateId.startsWith(aspect.wireValue() + ".")) {
                return aspect.stepNameKey().substring(STEP_KEY_PREFIX.length());
            }
        }
        return ONBOARD_COMPLETED.equals(stateId) ? DONE : null;
    }

    /**
     * @param stateId the project onboarding state
     * @return the catalogue suffix of its step name; empty for a state this client does not know
     */
    public static String projectStepOf(String stateId) {
        var id = stateId.startsWith(PROJECT_PREFIX) ? stateId.substring(PROJECT_PREFIX.length()) : stateId;
        return PROJECT_STEP_BY_STATE.getOrDefault(id, "");
    }

    private static Map<String, String> projectSteps() {
        var steps = new LinkedHashMap<String, String>();
        steps.put("completed", DONE);
        steps.put("consent", CHECKOUT_STEP);
        steps.put("detect", CHECKOUT_STEP);
        steps.put("run-consent", CHECKOUT_STEP);
        steps.put("probe", CHECKOUT_STEP);
        steps.put(CHECKOUT_STEP, CHECKOUT_STEP);
        steps.put("enrol", STEP_ENROLMENT);
        steps.put(STEP_ENROLMENT, STEP_ENROLMENT);
        steps.put(OPERATOR, STEP_OWN);
        steps.put(STEP_OWN, STEP_OWN);
        steps.put("models", STEP_OWN);
        steps.put(STEP_KIT, STEP_KIT);
        steps.put("kit-intake", STEP_KIT);
        steps.put("identity", "identity");
        steps.put("team", "team");
        steps.put(STEP_ARCHITECTURE, STEP_ARCHITECTURE);
        steps.put(STEP_LANDING, STEP_LANDING);
        steps.put(STEP_ROLES, STEP_ROLES);
        steps.put(STEP_DESCRIPTIONS, STEP_DESCRIPTIONS);
        steps.put(STEP_COMMIT, STEP_COMMIT);
        for (var state : List.of("project-settings", "route-setup-run", "seed-build-map")) {
            steps.put(SETUP_PREFIX + state, "team");
        }
        for (var state : List.of("detect-domains", "discover-modules")) {
            steps.put(SETUP_PREFIX + state, STEP_ARCHITECTURE);
        }
        for (var state : List.of("select-providers", "configure-finalize", "probe-merge-queue")) {
            steps.put(SETUP_PREFIX + state, STEP_LANDING);
        }
        for (var state : List.of("probe-qualification", "qualify-consent", "qualify-roles")) {
            steps.put(SETUP_PREFIX + state, STEP_ROLES);
        }
        for (var state : List.of("probe-enrichment", "enrich-consent", "enrich-architecture")) {
            steps.put(SETUP_PREFIX + state, STEP_DESCRIPTIONS);
        }
        for (var state : List.of("commit-changes", "land-changes")) {
            steps.put(SETUP_PREFIX + state, STEP_COMMIT);
        }
        return Collections.unmodifiableMap(steps);
    }

    /**
     * Reads one state of a runtime representation: the flat body the runtime reports, the operator
     * envelope it carries, or the project onboarding resource.
     *
     * @param body        the JSON body
     * @param totalSteps  the run's number of steps
     * @param project     whether the body is a project's onboarding resource
     * @return the state
     * @throws IOException if the body carries no state id
     */
    public static Frame fromJson(String body, int totalSteps, boolean project) throws IOException {
        var map = JsonTree.asObject(JsonTree.parse(body));
        if (map == null) {
            throw new IOException("the runtime reported no state");
        }
        var envelope = JsonTree.asObject(map.get(OPERATOR));
        var source = envelope != null ? envelope : map;
        var stateId = stateIdOf(source, map);
        var reportedTotal = JsonTree.positiveInteger(source, TOTAL_STEPS_FIELD);
        if (reportedTotal == null) {
            reportedTotal = JsonTree.positiveInteger(map, TOTAL_STEPS_FIELD);
        }
        int effectiveTotal = reportedTotal != null ? reportedTotal : totalSteps;
        var facts = new LinkedHashMap<String, Object>(factsOf(source));
        if (!facts.containsKey(STEP_SUMMARIES)
                            && map.get(STEP_SUMMARIES) instanceof Map<?, ?> summaries) {
            facts.put(STEP_SUMMARIES, summaries);
        }
        var revision = source.get(OperatorStateResource.FIELD_REVISION);
        if (revision != null && SpeechDialogue.inWalk(stateId)) {
            facts.put(OperatorStateResource.FIELD_REVISION, revision);
        }
        return new Frame(stateId, kindOf(source), stepOf(source, map, stateId, effectiveTotal, project),
                            effectiveTotal, summaryOf(source), facts, operatorLinks(source));
    }

    /** The links an operator may take: none of a job's outcomes, which the runtime reports and nobody chooses. */
    private static List<Link> operatorLinks(Map<String, Object> source) {
        var links = linksOf(source);
        return JOB_KIND.equals(kindOf(source))
                            ? links.stream().filter(link -> !JOB_OUTCOMES.contains(link.id())).toList() : links;
    }

    private static @Nullable String kindOf(Map<String, Object> source) {
        var stateBlock = JsonTree.asObject(source.get(STATE));
        return stateBlock != null ? JsonTree.string(stateBlock, "kind") : null;
    }

    private static int stepOf(Map<String, Object> source, Map<String, Object> map, String stateId,
                        int totalSteps, boolean project) {
        var completed = JsonTree.integer(map, COMPLETED_STEPS_FIELD);
        int step = completed != null ? Math.min(stepAfter(completed, project), totalSteps) : 0;
        var reportedStep = JsonTree.integer(source, STEP_FIELD);
        if (reportedStep == null) {
            reportedStep = JsonTree.integer(map, STEP_FIELD);
        }
        if (reportedStep != null) {
            step = reportedStep;
        }
        if (project) {
            return Math.max(step, 1);
        }
        if ("onboard.mode".equals(stateId) || stateId.startsWith("auto.")) {
            return 0;
        }
        return reportedStep != null || completed == null || ONBOARD_COMPLETED.equals(stateId) ? step
                            : ownStep(stateId, step, totalSteps);
    }

    /**
     * The steps done so far say where the run stands, not where the state does: a state of a step is counted
     * by that step, and a state that belongs to none by nothing.
     */
    private static int ownStep(String stateId, int derived, int totalSteps) {
        for (var aspect : OnboardingAspect.values()) {
            if (stateId.startsWith(aspect.wireValue() + ".")) {
                return totalSteps == OnboardingAspect.FIRST_RUN_STEPS ? aspect.step() : derived;
            }
        }
        return 0;
    }

    /**
     * @param completed the number of the last step that is done
     * @param project   whether the run is a project's onboarding
     * @return the step the run stands on: the next one, and for the machine's setup the next one
     *         that has an aspect, because a step nobody is asked is not where the run stands
     */
    private static int stepAfter(int completed, boolean project) {
        return project ? completed + 1 : OnboardingAspect.stepAfter(completed);
    }

    private static @Nullable String summaryOf(Map<String, Object> source) {
        var summary = JsonTree.string(source, SUMMARY);
        if (summary == null) {
            var factsBlock = JsonTree.asObject(source.get(FACTS));
            summary = factsBlock != null ? JsonTree.string(factsBlock, SUMMARY) : null;
        }
        return summary;
    }

    private static String stateIdOf(Map<String, Object> source, Map<String, Object> map)
                        throws IOException {
        var stateBlock = JsonTree.asObject(source.get(STATE));
        var stateId = stateBlock != null ? JsonTree.string(stateBlock, "state_id") : null;
        if (stateId == null) {
            stateId = JsonTree.string(source, STATE);
        }
        if (stateId == null) {
            stateId = JsonTree.string(map, STATE);
        }
        if (stateId == null) {
            throw new IOException("the runtime reported no state id");
        }
        return stateId;
    }

    private static Map<String, Object> factsOf(Map<String, Object> source) {
        var facts = new LinkedHashMap<String, Object>();
        var block = JsonTree.asObject(source.get(FACTS));
        var from = block != null ? block : source;
        for (var entry : from.entrySet()) {
            if (!isStructural(entry.getKey())) {
                facts.put(entry.getKey(), entry.getValue());
            }
        }
        return facts;
    }

    private static boolean isStructural(String key) {
        return switch (key) {
            case STATE, "scope", LINKS, FACTS, SUMMARY, "runtime", OPERATOR,
                COMPLETED_STEPS_FIELD, "steps", STEP_FIELD, TOTAL_STEPS_FIELD, "auto",
                STEP_SUMMARIES, USAGE, "link" -> true;
            default -> false;
        };
    }

    /**
     * @param source the runtime representation
     * @return the links in the runtime's order, each marked for Enter only where the runtime marks it
     */
    private static List<Link> linksOf(Map<String, Object> source) {
        if (source.get(LINKS) instanceof List<?> reported) {
            return reportedLinks(reported);
        }
        return flatLinks(JsonTree.object(source, LINKS));
    }

    private static List<Link> reportedLinks(List<?> reported) {
        var links = new ArrayList<Link>();
        for (var item : reported) {
            var map = JsonTree.asObject(item);
            if (map != null) {
                var id = JsonTree.string(map, ID_FIELD);
                if (id != null) {
                    links.add(new Link(id, JsonTree.string(map, "rel"),
                                        Boolean.TRUE.equals(JsonTree.bool(map, "preselected")),
                                        paramsOf(JsonTree.asObject(map.get(PARAMS)))));
                }
            }
        }
        return links;
    }

    private static Map<String, String> paramsOf(@Nullable Map<String, Object> params) {
        var parsed = new LinkedHashMap<String, String>();
        if (params == null) {
            return parsed;
        }
        for (var entry : params.entrySet()) {
            // A value that is no text names no type of the grammar: it is kept, so that the link is
            // refused instead of being sent without the parameter.
            parsed.put(entry.getKey(), String.valueOf(entry.getValue()));
        }
        return parsed;
    }

    private static List<Link> flatLinks(@Nullable Map<String, Object> flat) {
        var links = new ArrayList<Link>();
        if (flat == null) {
            return links;
        }
        for (var entry : flat.entrySet()) {
            var map = JsonTree.asObject(entry.getValue());
            var rel = map != null ? JsonTree.string(map, "rel") : null;
            var preselected = map != null && Boolean.TRUE.equals(JsonTree.bool(map, "preselected"));
            var params = map != null ? paramsOf(JsonTree.asObject(map.get(PARAMS))) : Map.<String, String>of();
            links.add(new Link(entry.getKey(), rel, preselected, params));
        }
        return links;
    }
}
