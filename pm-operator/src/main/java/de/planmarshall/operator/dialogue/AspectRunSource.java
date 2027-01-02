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
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.runtime.RuntimeClient;
import de.planmarshall.operator.OperatorGate;
import de.planmarshall.operator.OperatorRefusedException;
import de.planmarshall.operator.OperatorUrlUtil;
import de.planmarshall.operator.StartPrompt;
import de.planmarshall.operator.TerminalSanitizer;

/**
 * One aspect of the machine's onboarding as a later run ({@code onboard_run: reconfigure}) as a
 * {@link StateDialogue.Source}: the verb {@code config <aspect>} starts it from the machine settings
 * (the operator wait {@code settings.choose}, reached from {@code onboard.completed}) and walks it
 * until the aspect returns there, which ends the run.
 *
 * <p>The source answers a state before the dialogue asks: a consent state whose kind the verb was
 * given, a confirmation the verb carries {@code --yes} for, and a state whose own facts the
 * arguments name. An answer the verb carries and no state of the run asks for is reported as unused,
 * never silently dropped ({@code 01-commands.adoc#direct-verbs}). Leaving another aspect's later
 * run to reach the settings takes its implicit {@code step_out} with the client's fixed reason
 * ({@code onboard.step_out.reason}).
 */
public final class AspectRunSource implements StateDialogue.Source {

    /** The path of the current onboarding state, as {@link OnboardingSource} reads it. */
    public static final String STATE_PATH = OnboardingSource.STATE_PATH;

    /** The machine settings' operator wait, from which a later run is called and where it ends. */
    public static final String SETTINGS_STATE = "settings.choose";

    private static final String SETTINGS_LINK = "settings";
    /** The implicit link of a later run's operator wait that returns to the settings. */
    private static final String STEP_OUT_LINK = "step_out";
    /** The catalogue key of the fixed reason a step out carries, because the link requires one. */
    private static final String STEP_OUT_REASON_KEY = "onboard.step_out.reason";
    private static final String SPEECH_STATES = "roles.speech";
    /** The links that leave a state of the speech role without an answer to record. */
    private static final Set<String> WITHOUT_RECORD = Set.of("back", "no", STEP_OUT_LINK, SETTINGS_LINK);
    /** The links that give a consent for the next time too. */
    private static final Set<String> REMEMBERING = Set.of("yes_remember", "remember");
    private static final String RECONFIGURE_PREFIX = "reconfigure:";
    private static final String KIND = "kind";
    private static final String FETCH_ICONS = "fetch_icons";
    private static final String MODEL_ADVICE = "model_advice";
    private static final String NO = "no";
    /** The link of a state that asks for the models and the advice: yes to the first, no to the second. */
    private static final String NO_ADVICE = "no_advice";
    private static final String FIELD_DEPARTURES = "departures";
    private static final String YES = "yes";
    private static final String CONFIRM_MARKER = "confirm";
    private static final String OPTION_PREFIX = "--";
    /** The relation of the link that sends a state's values. */
    private static final String SUBMIT_REL = "submit";
    private static final String YES_FLAG = "yes";
    private static final String FIELD_USE = "use";
    private static final String FIELD_WITHOUT = "without";
    private static final String FIELD_PROVIDERS = "providers";
    private static final String YES_OPTION = "--yes";
    /** The option that gives a consent, and the key under which a verb that takes it says so. */
    public static final String CONSENT_OPTION = "--consent";
    /**
     * The key under which a verb names its own command line: where no option of the verb answers a
     * state, the verb itself does, run without {@code --no-input}. No fact of a state has this name.
     */
    public static final String VERB_COMMAND = "--";
    private static final int MAX_STEPS = 32;
    private static final String WORKING = "working";
    private static final String DONE = "done";
    /** The result of a provider check, also of one a later run of the providers asked for. */
    private static final String VERIFIED_STATE = "providers.verified";

    private final RuntimeClient runtime;
    private final OperatorGate gate;
    private final String linkId;
    private final String locale;
    private final String scopePath;
    private final String stepScopePath;
    private final @Nullable String project;
    private final Map<String, String> facts;
    private final Map<String, String> options;
    private final Set<String> consents;
    private final Flags flags;
    private final Set<String> usedAnswers = new LinkedHashSet<>();
    /** What the verb gave and a state could not use, because it asked the operator instead. */
    private final Set<String> setAside = new LinkedHashSet<>();
    private @Nullable String refusal;
    private Map<String, Object> ownAnswer = Map.of();
    private Map<String, Object> ownFacts = Map.of();
    /** The state the dialogue asks about now, so that what is chosen there is known with its state. */
    private StateDialogue.@Nullable Frame served;
    private boolean started;
    private boolean returned;
    private Map<String, Object> lastFacts = Map.of();
    private String lastStateId = "";
    private StoreMove.Run storeRun = StoreMove.Run.NONE;
    /** Whether the last answer left the run by its way out. */
    private boolean steppedOut;
    /** Whether the run answered a state of the speech role, which is recorded by itself before the run ends. */
    private boolean speechAnswered;
    /** Whether the run sent a token, which is stored whatever becomes of the run. */
    private boolean tokenStored;
    /** Whether the run gave a consent that is remembered, which holds whatever becomes of the run. */
    private boolean consentRemembered;
    /** Whether the overview of the roles was begun with what the verb gave, and was not recorded yet. */
    private boolean rolesBegun;
    /**
     * The run's own state: the first state after the aspect's link that asks for no consent and whose
     * preselected link sends its values. The engine has no state of a later run's own, so the state's
     * id does not say it: the run stands in the states of the aspect's family, and the one that
     * proposes the recorded values is the first that takes them.
     */
    private @Nullable String ownStateId;
    /**
     * Whether the verb's options answered the run's own state: they do it once. Where a later state offers
     * the way back to it ({@code store.unavailable}, {@code harness.blocked}), the operator chose to choose
     * again, and the same answer sent again would take the choice away.
     */
    private boolean ownStateAnswered;

    /**
     * The boolean answers a verb carries.
     *
     * @param noIcons  whether the icons consent is answered with no
     * @param noAdvice whether the model advice consent is answered with no
     * @param confirm  whether a displayed change is confirmed
     * @param noInput  whether the run stops at a state it may not be asked about
     */
    public record Flags(boolean noIcons, boolean noAdvice, boolean confirm, boolean noInput) {
    }

    /**
     * The verb's identity and level scope.
     *
     * @param linkId  the id of the machine settings' link that calls the aspect again
     * @param locale  the interface locale a refusal is written in
     * @param project the project scope, or {@code null} for the machine level
     * @param options the options the verb takes as they are typed, by the fact each one answers, in
     *                the verb's order; {@code yes} is the fact of its confirmation. Two entries are no facts:
     *                {@link #CONSENT_OPTION} where the verb takes it, and {@link #VERB_COMMAND} with the
     *                verb's own command line
     */
    public record Scope(String linkId, String locale, @Nullable String project, Map<String, String> options) {

        public Scope {
            options = Collections.unmodifiableMap(new LinkedHashMap<>(Objects.requireNonNull(options, "options")));
        }

        /**
         * The scope of a verb that names none of its options.
         *
         * @param linkId  the id of the machine settings' link that calls the aspect again
         * @param locale  the interface locale a refusal is written in
         * @param project the project scope, or {@code null} for the machine level
         */
        public Scope(String linkId, String locale, @Nullable String project) {
            this(linkId, locale, project, Map.of());
        }
    }

    /**
     * @param runtime  the runtime client
     * @param gate     the operator gate every answer is sent through
     * @param scope    the verb's identity and level scope
     * @param facts    the facts the verb answers a state with, by field name
     * @param consents the consent kinds the verb carries
     * @param flags    the boolean answers the verb carries
     */
    public AspectRunSource(RuntimeClient runtime, OperatorGate gate, Scope scope, Map<String, String> facts,
                        List<String> consents, Flags flags) {
        this.runtime = Objects.requireNonNull(runtime, "runtime");
        this.gate = Objects.requireNonNull(gate, "gate");
        Objects.requireNonNull(scope, "scope");
        this.linkId = Objects.requireNonNull(scope.linkId(), "linkId");
        this.locale = Objects.requireNonNull(scope.locale(), "locale");
        this.project = scope.project();
        this.scopePath = OperatorUrlUtil.appendScope(STATE_PATH, project, null);
        this.stepScopePath = OperatorUrlUtil.appendScope(OnboardingSource.STEP_PATH, project, null);
        this.facts = new LinkedHashMap<>(Objects.requireNonNull(facts, "facts"));
        this.options = scope.options();
        this.consents = Set.copyOf(Objects.requireNonNull(consents, "consents"));
        this.flags = Objects.requireNonNull(flags, "flags");
    }

    /**
     * @param aspect the aspect's name as the verb spells it
     * @return the id of the machine settings' link that calls it again
     */
    public static String reconfigureLink(String aspect) {
        return RECONFIGURE_PREFIX + aspect;
    }

    /**
     * @return the arguments no state of the run asked for, in the order they were given
     */
    public List<String> unusedAnswers() {
        var unused = new ArrayList<String>();
        for (var field : facts.keySet()) {
            if (!usedAnswers.contains(field)) {
                unused.add(field);
            }
        }
        for (var kind : consents) {
            if (!usedAnswers.contains(kind)) {
                unused.add("consent:" + kind);
            }
        }
        if (flags.confirm() && !usedAnswers.contains(YES_FLAG)) {
            unused.add(YES_FLAG);
        }
        if (flags.noIcons() && !usedAnswers.contains(FETCH_ICONS)) {
            unused.add("no-icons");
        }
        if (flags.noAdvice() && !usedAnswers.contains(MODEL_ADVICE)) {
            unused.add("no-advice");
        }
        return List.copyOf(unused);
    }

    /**
     * @param field the fact's name
     * @return whether a state of the run asked for that fact
     */
    public boolean usedField(String field) {
        return usedAnswers.contains(field);
    }

    /**
     * @param answer a fact or a flag of {@link #unusedAnswers()}
     * @return whether a state asks for it and asked the operator instead
     */
    public boolean wasSetAside(String answer) {
        return setAside.contains(answer);
    }

    /**
     * @return whether the aspect returned to the machine settings, which ends the run
     */
    public boolean returnedToSettings() {
        return returned;
    }

    /**
     * @return the facts of the last state the run reported before it returned to the settings, so a
     *         caller can read what the check it ran reported (the plans a credential change released)
     */
    public Map<String, Object> lastFacts() {
        return lastFacts;
    }

    /**
     * @return the state id of the last state the run reported before it returned to the settings
     */
    public String lastStateId() {
        return lastStateId;
    }

    /**
     * @return the key of the line that says what a run that was left by its way out changed nevertheless, or
     *         {@code null} where it was not left, or a speech role answered on the way was recorded
     */
    public @Nullable String leftWith() {
        if (!steppedOut || speechAnswered) {
            return null;
        }
        if (tokenStored) {
            return consentRemembered ? "operator.settings.no_other_setting.both" : "operator.settings.no_other_setting.token";
        }
        return consentRemembered ? "operator.settings.no_other_setting.consent" : "operator.settings.no_setting";
    }

    /**
     * @return what the run answered so far about the store of the tokens and their move
     */
    public StoreMove.Run storeRun() {
        return storeRun;
    }

    /**
     * @return what was sent for the run's own state; empty where it was not answered
     */
    public Map<String, Object> ownAnswer() {
        return ownAnswer;
    }

    /**
     * @return the facts of the run's own state as it stood when it was answered
     */
    public Map<String, Object> ownFacts() {
        return ownFacts;
    }

    @Override
    public boolean laterRun() {
        return started;
    }

    @Override
    public @Nullable String projectId() {
        return project;
    }

    @Override
    public StateDialogue.Frame fetch() throws IOException {
        var frame = read();
        if (!started) {
            frame = enter(frame);
        }
        return advance(frame);
    }

    @Override
    public StateDialogue.Frame choose(String chosenLinkId) throws IOException {
        return choose(chosenLinkId, Map.of());
    }

    @Override
    public StateDialogue.Frame choose(String chosenLinkId, Map<String, Object> values)
                        throws IOException {
        var asked = served;
        var frame = send(chosenLinkId, values);
        var primary = asked == null ? null : asked.primary();
        if (primary != null && isOwnState(asked) && primary.id().equals(chosenLinkId)) {
            ownAnswer = Map.copyOf(values);
            ownFacts = asked.facts();
            rolesBegun = false;
        }
        return advance(frame);
    }

    private StateDialogue.Frame advance(StateDialogue.Frame frame) throws IOException {
        var steps = 0;
        var current = frame;
        while (steps++ < MAX_STEPS) {
            if (returnedToSettings(current)) {
                returned = true;
                return asFinal(current);
            }
            lastFacts = current.facts();
            lastStateId = current.stateId();
            storeRun = storeRun.at(lastStateId);
            noteOwnState(current);
            if (current.isFinal() || (WORKING.equals(current.kind()) && current.links().isEmpty())) {
                // A working state asks nothing: the dialogue waits for what follows it, without input too.
                return current;
            }
            var given = facts.size();
            var answer = answerFor(current);
            if (answer == null) {
                if (flags.noInput()) {
                    throw new StartPrompt.MissingInputException(current.stateId(), noInputNeed(current), null);
                }
                served = asked(current, facts.size() < given);
                return served;
            }
            current = send(answer, current);
        }
        throw settingsNotReached();
    }

    /** The run went from state to state and came to no end: that is an error and no result. */
    private OperatorRefusedException settingsNotReached() {
        return new OperatorRefusedException(
                            MessageCatalogue.format(locale, "operator.config.settings_not_reached", Map.of()));
    }

    /**
     * @param current the state the operator answers
     * @param refused whether an answer of the verb was refused at it
     * @return the state as it is shown: with the other values of the verb, with the roles it assigns, and
     *         without the departures of the roles it puts back
     */
    private StateDialogue.Frame asked(StateDialogue.Frame current, boolean refused) {
        if (!isOwnState(current)) {
            return refused ? withGivenValues(current) : current;
        }
        // Asked (again): what was answered here before holds no longer.
        ownAnswer = Map.of();
        ownFacts = Map.of();
        if (flags.confirm()) {
            setAside.add(YES_FLAG);
        }
        if (refused) {
            return withGivenValues(current);
        }
        if (!ownStateAnswered && leavesRolesOpen(current)) {
            // From here on the operator decides: the verb's answers are a part of the overview, or set aside.
            ownStateAnswered = true;
            facts.keySet().stream().filter(current.facts()::containsKey).forEach(field ->
                                (OfferedValues.carriesRoles(current, facts, field) ? usedAnswers : setAside).add(field));
            rolesBegun = true;
        }
        // Shown again, as behind a walk to the speech role, the overview holds what the verb gave until it is recorded.
        return rolesBegun ? RolesReview.begun(current, role -> OfferedValues.decides(facts, role),
                            OfferedValues.assignments(current, facts)) : current;
    }

    /**
     * @param current the state the run stopped at
     * @return the option that answers the state's choice: the consent of a consent state, the
     *         confirmation of a confirm state, the verb's own options of a later run's state, or the
     *         verb itself where none of its options does
     */
    private String noInputNeed(StateDialogue.Frame current) {
        var kind = current.facts().get(KIND);
        if (kind instanceof String consentKind) {
            return consentNeed(asksForAdviceToo(current) && consents.contains(consentKind) ? MODEL_ADVICE : consentKind);
        }
        var tokenVerb = StateDialogue.tokenVerb(current);
        if (tokenVerb != null) {
            return tokenVerb;
        }
        var primary = current.primary();
        if (primary == null) {
            return ChoicePrompt.neededAnswer(locale);
        }
        if (leavesRolesOpen(current)) {
            return options.getOrDefault(OfferedValues.SET, ChoicePrompt.neededAnswer(locale));
        }
        if (flags.confirm()) {
            // Given, and no answer to this state: naming --yes once more could not be followed.
            return verbItself();
        }
        if (YES.equals(primary.id()) || current.stateId().contains(CONFIRM_MARKER)) {
            return YES_OPTION;
        }
        if (isOwnState(current)) {
            return answeringOptions(current);
        }
        return verbItself();
    }

    /** A state no option of the verb answers is answered by the verb run without {@code --no-input}. */
    private String verbItself() {
        return options.getOrDefault(VERB_COMMAND, ChoicePrompt.neededAnswer(locale));
    }

    /**
     * A consent is given by {@code --consent <kind>} where the verb takes that option. A verb that
     * does not take it names itself: run without {@code --no-input} it asks for the consent. A scope
     * that names nothing of its verb keeps the option, as the design names it.
     *
     * @param consentKind the kind of the consent state the run stopped at
     * @return what gives the consent, in words the verb takes
     */
    private String consentNeed(String consentKind) {
        var command = options.get(VERB_COMMAND);
        if (command == null || options.containsKey(CONSENT_OPTION)) {
            return CONSENT_OPTION + " " + consentKind;
        }
        return command;
    }

    /**
     * A later run's own state is answered by an option of the verb whose fact the state reports, and
     * by the confirmation of the displayed change where the verb has one: only options the verb
     * takes are named, so the line can be followed.
     *
     * @param current the later run's state the run stopped at
     * @return the verb's options that answer it, as alternatives
     */
    private String answeringOptions(StateDialogue.Frame current) {
        var named = new LinkedHashSet<String>();
        for (var field : current.facts().keySet()) {
            var option = options.get(field);
            if (option != null) {
                named.add(option);
            }
        }
        var confirmation = options.get(YES_FLAG);
        if (confirmation != null) {
            // Last, also where the state reports a fact of that name: the options of the choice come first.
            named.remove(confirmation);
            named.add(confirmation);
        }
        return named.isEmpty() ? ChoicePrompt.neededAnswer(locale) : String.join("|", named);
    }

    /**
     * Keeps the first state of the run that takes the aspect's values as the run's own.
     *
     * @param frame a state the run stands in
     */
    private void noteOwnState(StateDialogue.Frame frame) {
        var primary = frame.primary();
        if (ownStateId == null && started && primary != null && SUBMIT_REL.equals(primary.rel())
                            && !(frame.facts().get(KIND) instanceof String)) {
            ownStateId = frame.stateId();
        }
    }

    /**
     * @param frame a state the run stands in
     * @return whether it is the run's own state, whose preselected link is the displayed change
     */
    private boolean isOwnState(StateDialogue.Frame frame) {
        return frame.stateId().equals(ownStateId);
    }

    private boolean returnedToSettings(StateDialogue.Frame frame) {
        return started && SETTINGS_STATE.equals(frame.stateId());
    }

    /**
     * @param frame the machine settings' state the run returned to
     * @return the same frame as the run's last, so the dialogue stops there instead of asking
     */
    private static StateDialogue.Frame asFinal(StateDialogue.Frame frame) {
        return new StateDialogue.Frame(frame.stateId(), "completed", frame.step(), frame.totalSteps(),
                            frame.summary(), frame.facts(), frame.links());
    }

    /**
     * Walks from the state the runtime rests in to the aspect's later run: the machine settings are
     * the state {@code settings.choose}, reached from {@code onboard.completed} by its own link.
     *
     * @param frame the state the runtime reported
     * @return the first frame of the aspect's later run
     * @throws IOException on transport failure
     */
    private StateDialogue.Frame enter(StateDialogue.Frame frame) throws IOException {
        var current = frame;
        for (int steps = 0; steps < MAX_STEPS; steps++) {
            if (current.links().stream().anyMatch(link -> link.id().equals(linkId))) {
                started = true;
                if (linkId.startsWith(RECONFIGURE_PREFIX)) {
                    return send(linkId, current);
                }
                // A link that runs one check takes what the verb names itself: no later state asks for it.
                usedAnswers.addAll(facts.keySet());
                return send(linkId, current, Map.copyOf(facts));
            }
            var leadsToSettings = current.links().stream()
                                .anyMatch(link -> SETTINGS_LINK.equals(link.id()) || STEP_OUT_LINK.equals(link.id()));
            if (!leadsToSettings) {
                throw new OperatorRefusedException(
                                    MessageCatalogue.format(locale, "operator.config.settings_unreachable",
                                                        Map.of("link", SETTINGS_LINK)));
            }
            var way = current.links().stream().anyMatch(link -> SETTINGS_LINK.equals(link.id()))
                                ? SETTINGS_LINK : STEP_OUT_LINK;
            current = send(way);
        }
        throw settingsNotReached();
    }

    private @Nullable String answerFor(StateDialogue.Frame frame) {
        if (frame.facts().get(KIND) instanceof String consentKind) {
            return answerForKind(frame, consentKind);
        }
        var primary = frame.primary();
        if (primary == null) {
            return null;
        }
        if (DONE.equals(primary.id())
                            && (!linkId.startsWith(RECONFIGURE_PREFIX) || VERIFIED_STATE.equals(frame.stateId()))) {
            // The result of a check waits for nothing but its reader, and the verb prints it.
            return primary.id();
        }
        var ownState = isOwnState(frame);
        if (ownState && ownStateAnswered) {
            return null;
        }
        if (refuseAnswers(frame)) {
            // From here on the operator decides: what is left of the verb never answers the state by itself.
            ownStateAnswered |= ownState;
            return null;
        }
        if (leavesRolesOpen(frame)) {
            return null;
        }
        if (flags.confirm() && (ownState || frame.stateId().contains(CONFIRM_MARKER))) {
            usedAnswers.add(YES_FLAG);
            markAnsweredFacts(frame);
            ownStateAnswered |= ownState;
            return primary.id();
        }
        if (frame.stateId().contains(CONFIRM_MARKER)) {
            // A confirmation state is answered by --yes alone: a fact the verb carries (a --default
            // harness, say) is never a confirmation of the change it describes.
            return null;
        }
        if (!markAnsweredFacts(frame)) {
            return null;
        }
        ownStateAnswered |= ownState;
        return primary.id();
    }

    /**
     * Takes an answer the state does not offer out of the run: it is never sent. The state is shown with
     * the refusal and asks, and without input the run stops there.
     *
     * @param frame the state the answers belong to
     * @return whether an answer was refused
     */
    private boolean refuseAnswers(StateDialogue.Frame frame) {
        var refusals = new ArrayList<String>();
        for (var refused = OfferedValues.firstRefused(frame, facts); refused != null;
             refused = OfferedValues.firstRefused(frame, facts)) {
            facts.remove(refused.field());
            refusals.add(refusalOf(refused));
        }
        if (refusals.isEmpty()) {
            return false;
        }
        refusal = String.join(" ", refusals);
        return true;
    }

    private String refusalOf(OfferedValues.Refused refused) {
        return MessageCatalogue.format(locale, refused.allowed().isEmpty() ? "operator.config.value_not_possible"
                                                : "operator.config.value_not_offered",
                            Map.of("option", options.getOrDefault(refused.field(),
                                                                    OPTION_PREFIX + refused.field().replace('_', '-')),
                                                "value", TerminalSanitizer.sanitizeLine(refused.value()),
                                                "allowed", refused.allowed().stream().map(TerminalSanitizer::sanitizeLine)
                                                                    .collect(Collectors.joining(", "))));
    }

    /**
     * Proposes the values of the verb that the state takes, where another one was refused: they stand as
     * what Enter records, and the operator sees them before it does.
     *
     * @param frame the state one of the verb's answers was refused at
     * @return the same state with the other values as its proposal
     */
    private StateDialogue.Frame withGivenValues(StateDialogue.Frame frame) {
        var proposed = new LinkedHashMap<>(frame.facts());
        facts.forEach((field, value) -> OfferedValues.of(frame, field).stream()
                            .filter(offered -> offered.equals(value) || offered.endsWith("." + value)).findFirst()
                            .ifPresent(offered -> {
                                proposed.put(field, offered);
                                usedAnswers.add(field);
                            }));
        facts.keySet().stream().filter(field -> frame.facts().containsKey(field) && !usedAnswers.contains(field))
                            .forEach(setAside::add);
        return new StateDialogue.Frame(frame.stateId(), frame.kind(), frame.step(), frame.totalSteps(),
                            frame.summary(), proposed, frame.links());
    }

    /** @return whether a role has no model and no answer of the verb gives it one: nothing accepts it then */
    private boolean leavesRolesOpen(StateDialogue.Frame frame) {
        return !OfferedValues.assignedRoles(facts).containsAll(RolesReview.openRoles(frame,
                            role -> flags.confirm() && !OfferedValues.decides(facts, role)));
    }

    @Override
    public @Nullable String refusal() {
        return refusal;
    }

    /**
     * @param frame the state a link answers
     * @return whether the verb's facts answer any field the frame reports
     */
    private boolean markAnsweredFacts(StateDialogue.Frame frame) {
        var answered = false;
        for (var field : facts.keySet()) {
            if (frame.facts().containsKey(field)) {
                usedAnswers.add(field);
                answered = true;
            }
        }
        return answered;
    }

    private @Nullable String answerForKind(StateDialogue.Frame frame, String consentKind) {
        return asksForAdviceToo(frame) ? answerForBoth(consentKind) : answerForConsent(consentKind);
    }

    private static boolean asksForAdviceToo(StateDialogue.Frame frame) {
        return frame.links().stream().anyMatch(link -> NO_ADVICE.equals(link.id()));
    }

    /**
     * Two consents in one state are two answers: the one that was given never stands for the advice, which
     * costs tokens of a model.
     */
    private @Nullable String answerForBoth(String consentKind) {
        var advised = consents.contains(MODEL_ADVICE);
        if (!consents.contains(consentKind) || !advised && !flags.noAdvice()) {
            return null;
        }
        usedAnswers.add(consentKind);
        usedAnswers.add(MODEL_ADVICE);
        return flags.noAdvice() ? NO_ADVICE : YES;
    }

    private @Nullable String answerForConsent(String consentKind) {
        if (flags.noIcons() && FETCH_ICONS.equals(consentKind)) {
            usedAnswers.add(FETCH_ICONS);
            return NO;
        }
        if (flags.noAdvice() && MODEL_ADVICE.equals(consentKind)) {
            usedAnswers.add(MODEL_ADVICE);
            return NO;
        }
        if (consents.contains(consentKind)) {
            usedAnswers.add(consentKind);
            return YES;
        }
        return null;
    }

    private StateDialogue.Frame read() throws IOException {
        var response = runtime.send(HttpRequest.get(scopePath));
        if (response.status() != 200) {
            throw new OperatorRefusedException("the onboarding state", response);
        }
        return StateDialogue.fromJson(response.bodyText(), 1, false);
    }

    private StateDialogue.Frame send(String chosenLinkId) throws IOException {
        return send(chosenLinkId, null, Map.of());
    }

    private StateDialogue.Frame send(String chosenLinkId, Map<String, Object> values)
                        throws IOException {
        return send(chosenLinkId, null, values);
    }

    /**
     * @param chosenLinkId the chosen link
     * @param answered     the state the answer belongs to, or {@code null} where it answers the state
     *                     the runtime reports now
     * @return the state the runtime reports afterwards
     * @throws IOException on transport failure
     */
    private StateDialogue.Frame send(String chosenLinkId, StateDialogue.@Nullable Frame answered)
                        throws IOException {
        return send(chosenLinkId, answered, Map.of());
    }

    /**
     * The choice of the providers is answered in one body by both clients: the list of the providers
     * that results ({@code providers}), each entry a row with its provider and variant. The verb
     * names what to add ({@code use}) and what to leave out ({@code without}) of the providers the
     * state reports as used, so the two are replaced by the list they lead to.
     *
     * @param body     the body of the step, changed in place
     * @param answered the state the answer belongs to
     */
    private static void answerProvidersAsOneList(Map<String, Object> body, StateDialogue.Frame answered) {
        if (!answered.facts().containsKey(FIELD_USE)
                            || (!body.containsKey(FIELD_USE) && !body.containsKey(FIELD_WITHOUT))) {
            return;
        }
        var chosen = new LinkedHashSet<>(providerIds(answered.facts().get(FIELD_USE)));
        chosen.addAll(providerIds(body.remove(FIELD_USE)));
        chosen.removeAll(providerIds(body.remove(FIELD_WITHOUT)));
        var rows = new ArrayList<Map<String, Object>>();
        for (var id : chosen) {
            var row = new LinkedHashMap<String, Object>();
            row.put("provider", id);
            var variant = proposedVariantOf(answered.facts().get(FIELD_PROVIDERS), id);
            if (variant != null) {
                row.put("variant", variant);
            }
            rows.add(row);
        }
        body.put(FIELD_PROVIDERS, rows);
    }

    /**
     * @param offered the provider rows of the state, or {@code null}
     * @param id      the provider's id
     * @return the variant the row proposes or its only one, or {@code null} where it names none
     */
    private static @Nullable String proposedVariantOf(@Nullable Object offered, String id) {
        if (!(offered instanceof List<?> rows)) {
            return null;
        }
        for (var entry : rows) {
            if (entry instanceof Map<?, ?> row && id.equals(row.get("provider"))) {
                if (row.get("variant") instanceof String variant && !variant.isBlank()) {
                    return variant;
                }
                if (row.get("variants") instanceof List<?> variants && variants.size() == 1
                                    && variants.getFirst() instanceof String only && !only.isBlank()) {
                    return only;
                }
            }
        }
        return null;
    }

    /**
     * @param value a list of provider ids, or their names separated by commas
     * @return the ids it names, in their order
     */
    private static List<String> providerIds(@Nullable Object value) {
        var ids = new ArrayList<String>();
        if (value instanceof List<?> list) {
            for (var entry : list) {
                if (entry instanceof String id && !id.isBlank()) {
                    ids.add(id.strip());
                }
            }
        } else if (value instanceof String text) {
            for (var id : text.split(",")) {
                if (!id.isBlank()) {
                    ids.add(id.strip());
                }
            }
        }
        return ids;
    }

    private StateDialogue.Frame send(String chosenLinkId, StateDialogue.@Nullable Frame answered,
                        Map<String, Object> values) throws IOException {
        gate.verifyAct();
        var body = answerOf(answered, values);
        if (answered != null && isOwnState(answered)) {
            ownAnswer = Map.copyOf(body);
            ownFacts = answered.facts();
        }
        if (STEP_OUT_LINK.equals(chosenLinkId)) {
            // The implicit link requires a reason; the client sends its own fixed text.
            body.put("reason", MessageCatalogue.format(locale, STEP_OUT_REASON_KEY, Map.of()));
        }
        // A typed value named link never overwrites the link id the state is answering.
        body.put("link", chosenLinkId);
        var response = runtime.send(HttpRequest.json("POST", stepScopePath, JsonTree.write(body)));
        if (response.status() != 200) {
            throw new OperatorRefusedException("the onboarding step", response);
        }
        storeRun = storeRun.answered(lastStateId, lastFacts, body);
        steppedOut = STEP_OUT_LINK.equals(chosenLinkId);
        tokenStored |= body.get("token") instanceof String;
        consentRemembered |= REMEMBERING.contains(chosenLinkId);
        speechAnswered |= lastStateId.startsWith(SPEECH_STATES) && !WITHOUT_RECORD.contains(chosenLinkId);
        return StateDialogue.fromJson(response.bodyText(), 1, false);
    }

    /**
     * @param answered the state the answer belongs to, or {@code null} where it answers the state the runtime reports now
     * @param values   the values that were typed
     * @return the values that go with the link: those the verb was given and the state takes, and the typed ones
     */
    private Map<String, Object> answerOf(StateDialogue.@Nullable Frame answered, Map<String, Object> values) {
        var body = new LinkedHashMap<String, Object>();
        if (answered != null) {
            for (var entry : facts.entrySet()) {
                if (answered.facts().containsKey(entry.getKey())) {
                    body.put(entry.getKey(), entry.getValue());
                }
            }
        }
        body.putAll(values);
        if (answered != null) {
            answerProvidersAsOneList(body, answered);
            if (flags.confirm()) {
                // The displayed change is confirmed as it stands: every departure is decided, none left open.
                var decisions = RolesReview.decisions(answered, role -> OfferedValues.decides(facts, role));
                if (!decisions.isEmpty()) {
                    body.put(FIELD_DEPARTURES, decisions);
                }
            }
        }
        return body;
    }
}
