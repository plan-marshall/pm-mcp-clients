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
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.jline.terminal.Terminal;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.config.AspectOwnedKeys;
import de.planmarshall.api.config.ConfigValueResource;
import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.operator.dialogue.AspectRunSource;
import de.planmarshall.operator.dialogue.ChoicePrompt;
import de.planmarshall.operator.dialogue.LineReaders;
import de.planmarshall.operator.dialogue.RecordedChoices;
import de.planmarshall.operator.dialogue.StateDialogue;
import de.planmarshall.operator.dialogue.StoreMove;
import de.planmarshall.operator.tui.Glyphs;

import picocli.CommandLine.Model.CommandSpec;

/**
 * One aspect of the machine's onboarding as a later run: the verb {@code config <aspect>} walks the
 * aspect's own sub-workflow from the machine settings ({@code onboard_run: reconfigure}), answers the
 * choice states its arguments answer, and asks the rest
 * ({@code 01-commands.adoc#direct-verbs}). An argument no state of the run asks for is reported as
 * unused, never silently dropped.
 */
final class ConfigAspectRun {

    /** The exit code of a run stopped by {@code --no-input} at a state that needs the operator. */
    static final int EXIT_MISSING_INPUT = StartDialogue.EXIT_MISSING_INPUT;

    private static final String VALUE_FLAG = "--";
    private static final String ASPECT = "aspect";
    private static final String STATE = "state";
    private static final String CONSENT = "consent";
    private static final String CONSENT_MARKER = "consent:";
    /** The store step names its fact {@code current}; the operator types {@code --store}. */
    private static final String STORE_FACT = "current";
    private static final String STORE_OPTION = "store";
    private static final String CREDENTIALS = "credentials";
    /** The machine settings' link that checks the providers of one credential: a check, not an aspect run again. */
    static final String CHECK_PROVIDERS = "verify_providers";
    /** The options that answer no fact of a state: the level, the consents, how the run asks, and the help. */
    private static final Set<String> NO_FACT_OPTIONS = Set.of("--project", "--plan", "--no-input", "--consent",
                        "--no-icons", "--no-advice", "--help");

    /**
     * The answers a verb carries before the run asks.
     *
     * @param facts    the facts the verb answers a state with, by field name
     * @param consents the consent kinds the verb carries
     * @param noIcons  whether the icons consent is answered with no
     * @param noAdvice whether the model advice consent is answered with no
     * @param yes      whether a displayed change is confirmed
     * @param noInput  whether the run stops at a state it may not be asked about
     * @param options  the options the verb takes as they are typed, by the fact each one answers; empty
     *                 for a verb that named none
     */
    record Answers(Map<String, String> facts, List<String> consents, boolean noIcons, boolean noAdvice,
    boolean yes, boolean noInput, Map<String, String> options) {

        Answers {
            // In the order they were given, so that what is refused is named in that order.
            facts = Collections.unmodifiableMap(new LinkedHashMap<>(Objects.requireNonNull(facts, "facts")));
            consents = List.copyOf(Objects.requireNonNull(consents, "consents"));
            Objects.requireNonNull(options, "options");
        }

        Answers(Map<String, String> facts, List<String> consents, boolean noIcons, boolean noAdvice, boolean yes,
                            boolean noInput) {
            this(facts, consents, noIcons, noAdvice, yes, noInput, Map.of());
        }

        /**
         * Names the options of the verb, so a run that stops at a state of the aspect can say which of
         * them answer it ({@code 03-dialogues.adoc#no-input}). They are read from what the verb
         * registers, never written a second time.
         *
         * @param verb the verb's command
         * @return these answers with the verb's options
         */
        Answers offering(CommandSpec verb) {
            var offered = new LinkedHashMap<String, String>();
            for (var option : verb.options()) {
                var name = option.longestName();
                if (!option.hidden() && !NO_FACT_OPTIONS.contains(name)) {
                    offered.put(factOf(name), name);
                }
            }
            if (verb.findOption(AspectRunSource.CONSENT_OPTION) != null) {
                offered.put(AspectRunSource.CONSENT_OPTION, AspectRunSource.CONSENT_OPTION);
            }
            // The verb itself, for a state none of its options answers: it asks when it may.
            offered.put(AspectRunSource.VERB_COMMAND, commandOf(verb));
            return new Answers(facts, consents, noIcons, noAdvice, yes, noInput, offered);
        }

        /**
         * @param verb the verb's command
         * @return the verb as it is typed again: its name with the arguments it cannot run without,
         *         as the line gave them ({@code credentials migrate os})
         */
        private static String commandOf(CommandSpec verb) {
            var command = new StringBuilder(verb.qualifiedName());
            for (var parameter : verb.positionalParameters()) {
                if (parameter.required()) {
                    parameter.originalStringValues()
                                        .forEach(typed -> command.append(' ').append(TerminalSanitizer.sanitizeLine(typed)));
                }
            }
            return command.toString();
        }

        /**
         * @param option an option of a verb as it is typed
         * @return the fact of a state it answers, the reverse of the option a fact is named by
         */
        private static String factOf(String option) {
            var name = option.substring(VALUE_FLAG.length());
            return STORE_OPTION.equals(name) ? STORE_FACT : name.replace('-', '_');
        }

        /**
         * @param facts the facts the verb answers a state with
         * @return the answers of a verb that carries only facts
         */
        static Answers of(Map<String, String> facts) {
            return of(facts, false);
        }

        /**
         * @param facts   the facts the verb answers a state with
         * @param noInput whether the run stops at a state it may not be asked about
         * @return the answers of a verb that carries only facts and may be told never to ask
         */
        static Answers of(Map<String, String> facts, boolean noInput) {
            return new Answers(facts, List.of(), false, false, false, noInput);
        }
    }

    private final OperatorContext context;
    private final PrintWriter out;
    private final PrintWriter err;
    private final String locale;
    private final @Nullable String project;
    private final Answers answers;

    private ConfigAspectRun(OperatorContext context, PrintWriter out, PrintWriter err, @Nullable String project,
                        Answers answers) {
        this.context = Objects.requireNonNull(context, "context");
        this.out = Objects.requireNonNull(out, "out");
        this.err = Objects.requireNonNull(err, "err");
        this.locale = context.clientEnvironment().locale();
        this.project = project;
        this.answers = Objects.requireNonNull(answers, "answers");
    }

    /**
     * The outcome of one later run: its exit code, the facts of the last state it reported, the id of
     * that last state, and whether the operator left the dialogue before it ended.
     *
     * @param exitCode    the verb's exit code
     * @param facts       the facts of the last state before the run returned to the settings
     * @param lastStateId the state id of the last state
     * @param left        whether the operator left the dialogue instead of finishing it
     */
    record Outcome(int exitCode, Map<String, Object> facts, String lastStateId, boolean left) {

        Outcome {
            facts = Map.copyOf(Objects.requireNonNull(facts, "facts"));
            Objects.requireNonNull(lastStateId, "lastStateId");
        }

        Outcome(int exitCode, Map<String, Object> facts) {
            this(exitCode, facts, "", false);
        }
    }

    /**
     * Runs one aspect of the machine's onboarding again.
     *
     * @param context the operator context
     * @param out     the verb's output
     * @param err     the verb's error output
     * @param aspect  the aspect's name as the verb spells it
     * @param answers the answers the verb carries
     * @return the exit code
     * @throws IOException on transport failure
     */
    static int run(OperatorContext context, PrintWriter out, PrintWriter err, String aspect, Answers answers)
                        throws IOException {
        return run(context, out, err, aspect, null, answers);
    }

    /**
     * Runs one aspect of the machine's onboarding again, scoped to a project where its verb named one.
     *
     * @param context the operator context
     * @param out     the verb's output
     * @param err     the verb's error output
     * @param aspect  the aspect's name as the verb spells it
     * @param project the project scope, or {@code null} for the machine level
     * @param answers the answers the verb carries
     * @return the exit code
     * @throws IOException on transport failure
     */
    static int run(OperatorContext context, PrintWriter out, PrintWriter err, String aspect,
                        @Nullable String project, Answers answers) throws IOException {
        return runFor(context, out, err, aspect, project, answers).exitCode();
    }

    /**
     * Runs one aspect of the machine's onboarding again and keeps what its last state reported, so a
     * verb can print the outcome of the check the run performed ({@code credentials rotate}).
     *
     * @param context the operator context
     * @param out     the verb's output
     * @param err     the verb's error output
     * @param aspect  the aspect's name as the verb spells it
     * @param answers the answers the verb carries
     * @return the outcome
     * @throws IOException on transport failure
     */
    static Outcome runFor(OperatorContext context, PrintWriter out, PrintWriter err, String aspect,
                        Answers answers) throws IOException {
        return runFor(context, out, err, aspect, null, answers, null);
    }

    /**
     * Runs one aspect of the machine's onboarding again, scoped to a project where its verb named one.
     *
     * @param context the operator context
     * @param out     the verb's output
     * @param err     the verb's error output
     * @param aspect  the aspect's name as the verb spells it
     * @param project the project scope, or {@code null} for the machine level
     * @param answers the answers the verb carries
     * @return the outcome
     * @throws IOException on transport failure
     */
    static Outcome runFor(OperatorContext context, PrintWriter out, PrintWriter err, String aspect,
                        @Nullable String project, Answers answers) throws IOException {
        return runFor(context, out, err, aspect, project, answers, null);
    }

    /**
     * Runs one aspect of the machine's onboarding again over a terminal the caller already holds, so
     * a verb that read a secret on its own terminal does not open a second one for the check.
     *
     * @param context  the operator context
     * @param out      the verb's output
     * @param err      the verb's error output
     * @param aspect   the aspect's name as the verb spells it
     * @param answers  the answers the verb carries
     * @param terminal the caller's terminal, or {@code null} to open one
     * @return the outcome
     * @throws IOException on transport failure
     */
    static Outcome runFor(OperatorContext context, PrintWriter out, PrintWriter err, String aspect,
                        Answers answers, @Nullable Terminal terminal) throws IOException {
        return runFor(context, out, err, aspect, null, answers, terminal);
    }

    static Outcome runFor(OperatorContext context, PrintWriter out, PrintWriter err, String aspect,
                        @Nullable String project, Answers answers, @Nullable Terminal terminal) throws IOException {
        return new ConfigAspectRun(context, out, err, project, answers).execute(aspect, terminal);
    }

    /** @return the verb's options, its own command line written for the place the person is in */
    private Map<String, String> optionsHere() {
        var options = new LinkedHashMap<>(answers.options());
        options.computeIfPresent(AspectRunSource.VERB_COMMAND, (_, command) -> CommandWords.here(context, command));
        return options;
    }

    private Outcome execute(String aspect, @Nullable Terminal terminal) throws IOException {
        var source = new AspectRunSource(context.runtime(true), context.gate(),
                            new AspectRunSource.Scope(CHECK_PROVIDERS.equals(aspect) ? aspect
                                                                    : AspectRunSource.reconfigureLink(aspect), locale, project,
                                                optionsHere()),
                            answers.facts(), answers.consents(),
                            new AspectRunSource.Flags(answers.noIcons(), answers.noAdvice(), answers.yes(),
                                                answers.noInput()));
        if (terminal != null) {
            return runWith(source, aspect, terminal);
        }
        try (var lease = context.openTerminal()) {
            return runWith(source, aspect, lease.terminal());
        }
    }

    private Outcome runWith(AspectRunSource source, String aspect, Terminal terminal) throws IOException {
        try {
            var reader = LineReaders.on(terminal);
            var style = OperatorStyle.of(context);
            var dialogue = new StateDialogue(source, out, locale,
                                (loc, stateId) -> new ChoicePrompt(reader, out, loc, stateId).style(style)).style(style);
            dialogue.run();
        } catch (StartPrompt.MissingInputException missing) {
            var stopped = new StateDialogue.Frame(missing.state(), "operator_wait", 1, 1, null,
                                source.lastFacts(), List.of());
            var refusal = source.refusal();
            if (refusal != null) {
                err.println(OperatorStyle.refused(refusal));
                err.flush();
            }
            out.println(MessageCatalogue.format(locale, "operator.config.aspect_stopped", Map.of()));
            var title = StateDialogue.hasTitleOf(locale, stopped) ? StateDialogue.titleOf(locale, stopped)
                                : missing.state();
            out.println(MessageCatalogue.format(locale, "operator.config.aspect_stopped_state",
                                Map.of(STATE, title)));
            out.println(MessageCatalogue.format(locale, "operator.config.needs_choice",
                                Map.of("option", missing.need())));
            out.flush();
            return outcome(source, EXIT_MISSING_INPUT);
        } catch (StartPrompt.StartLeftException left) {
            reportUnused(source);
            out.flush();
            return outcome(source, left.exitCode(), true);
        } catch (OperatorRefusedException e) {
            RefusalRenderer.render(err, context, e);
            err.flush();
            return outcome(source, PmOperator.EXIT_FAILURE);
        } catch (IOException _) {
            err.println(OperatorStyle.refused(MessageCatalogue.format(locale, "operator.config.aspect_failed",
                                Map.of(ASPECT, CHECK_PROVIDERS.equals(aspect) ? CREDENTIALS : aspect))));
            err.flush();
            return outcome(source, PmOperator.EXIT_FAILURE);
        }
        reportUnused(source);
        if (!CHECK_PROVIDERS.equals(aspect)) {
            reportResult(source, aspect);
        }
        out.flush();
        return outcome(source, 0);
    }

    /** Says what the run did, or that it was left without a change; the credentials name their move, every other aspect its values. */
    private void reportResult(AspectRunSource source, String aspect) {
        if (source.leftUnchanged()) {
            out.println(OperatorStyle.done(MessageCatalogue.format(locale, "operator.settings.no_setting", Map.of()),
                                OperatorStyle.of(context)));
            return;
        }
        var moved = CREDENTIALS.equals(aspect) ? StoreMove.result(locale, source.lastStateId(), source.storeRun()) : null;
        if (moved == null) {
            reportChanges(source, aspect);
            if (ProviderChecks.STATE.equals(source.lastStateId())) {
                ProviderChecks.lines(locale, source.lastFacts(), context.clock())
                                    .forEach(line -> out.println(OperatorStyle.done(line, OperatorStyle.of(context))));
                moved = Glyphs.CHECK + " " + ProviderChecks.summary(locale, source.lastFacts());
            } else {
                moved = MessageCatalogue.format(locale, "operator.config.aspect_done." + aspect, Map.of());
            }
        }
        out.println(OperatorStyle.done(moved, OperatorStyle.of(context)));
    }

    /**
     * Prints the effective values of the aspect, each column as wide as its longest cell
     * ({@code 08-transcripts-later.adoc}): key, value, level, and the argument that set the value.
     */
    private void printValues(AspectRunSource source, String aspect, List<ConfigValueResource> values) {
        var rows = new ArrayList<List<String>>();
        for (var value : values) {
            if (!AspectOwnedKeys.owningAspect(value.key()).map(aspect::equals).orElse(false)) {
                continue;
            }
            var label = "operator.config.label." + value.key();
            var row = new ArrayList<>(List.of(MessageCatalogue.hasKey(locale, label)
                                                    ? MessageCatalogue.format(locale, label, Map.of()) : TerminalSanitizer.sanitizeLine(value.key()),
                                ConfigCommand.renderedValue(locale, value),
                                ConfigCommand.levelText(locale, value.origin())));
            var field = fieldOf(value.key());
            if (field != null && answers.facts().containsKey(field) && source.usedField(field)
                                && matchesArgument(value.value(), answers.facts().get(field))) {
                row.add(MessageCatalogue.format(locale, "operator.config.aspect_value_changed",
                                    Map.of("argument", VALUE_FLAG + field + " " + answers.facts().get(field))));
            }
            rows.add(row);
        }
        for (var row : PrintedColumns.padded(out, rows)) {
            var line = MessageCatalogue.format(locale, "operator.config.aspect_value", Map.of(
                                "key", row.get(0), "value", row.get(1), "origin", row.get(2)));
            out.println(OperatorStyle.done(row.size() > 3 ? line + "   " + row.get(3) : line, OperatorStyle.of(context)));
        }
    }

    /**
     * Prints what the run changed: the facts of the last aspect state, labelled where the catalogue
     * names the field, and the aspect's effective values with their source.
     *
     * @param source the run's source
     * @param aspect the aspect's verb name
     */
    private void reportChanges(AspectRunSource source, String aspect) {
        List<ConfigValueResource> values = null;
        try {
            var configPath = OperatorUrlUtil.appendScope(ConfigCommand.CONFIG_PATH, project, null);
            var response = context.runtime(true).send(HttpRequest.get(configPath));
            if (response.status() == 200) {
                values = ConfigCommand.parseValues(response.bodyText());
            }
        } catch (IOException _) {
            // The values line is informational; a runtime that cannot read them changes no result.
        }
        for (var choice : RecordedChoices.of(locale, source.ownFacts(), source.ownAnswer())) {
            out.println(OperatorStyle.done("  " + Glyphs.CHECK + " " + choice.label() + "   " + choice.value(),
                                OperatorStyle.of(context)));
        }
        if (values != null && values.stream().anyMatch(value ->
                            AspectOwnedKeys.owningAspect(value.key()).map(aspect::equals).orElse(false))) {
            printValues(source, aspect, values);
            out.flush();
            // The recorded values are the whole answer: what the state proposed before is not said beside them.
            return;
        }
        for (var entry : source.lastFacts().entrySet()) {
            var labelKey = "onboard.field." + entry.getKey();
            // What was sent is what holds now; the state still says what it proposed.
            if (source.ownAnswer().getOrDefault(entry.getKey(), entry.getValue()) instanceof String text && !text.isBlank()
                                && MessageCatalogue.hasKey(locale, labelKey)) {
                out.println(OperatorStyle.done("  " + MessageCatalogue.format(locale, labelKey, Map.of()) + "   " + text, OperatorStyle.of(context)));
            }
        }
        out.flush();
    }

    private static @Nullable String fieldOf(String key) {
        var dot = key.lastIndexOf('.');
        return dot < 0 || dot == key.length() - 1 ? null : key.substring(dot + 1);
    }

    private static boolean matchesArgument(@Nullable Object value, String argument) {
        if (value instanceof String text) {
            return text.equals(argument) || text.endsWith("." + argument);
        }
        return value != null && String.valueOf(value).equals(argument);
    }

    private static Outcome outcome(AspectRunSource source, int exitCode) {
        return new Outcome(exitCode, source.lastFacts(), source.lastStateId(), false);
    }

    private static Outcome outcome(AspectRunSource source, int exitCode, boolean left) {
        return new Outcome(exitCode, source.lastFacts(), source.lastStateId(), left);
    }

    private void reportUnused(AspectRunSource source) {
        for (var unused : source.unusedAnswers()) {
            var argument = optionName(unused);
            out.println(MessageCatalogue.format(locale, source.wasSetAside(unused)
                                                    ? "operator.config.argument_set_aside" : "operator.config.argument_unused",
                                Map.of("argument", argument)));
        }
    }

    /**
     * @param unused an answer the run did not ask for: a fact field, {@code consent:<kind>}, or a
     *               flag name
     * @return the option the operator typed for it
     */
    private static String optionName(String unused) {
        if (unused.startsWith(CONSENT_MARKER)) {
            return VALUE_FLAG + CONSENT + " " + unused.substring(CONSENT_MARKER.length());
        }
        if (STORE_FACT.equals(unused)) {
            return VALUE_FLAG + STORE_OPTION;
        }
        return VALUE_FLAG + unused.replace('_', '-');
    }
}
