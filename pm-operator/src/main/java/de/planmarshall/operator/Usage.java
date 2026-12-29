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

import java.io.PrintWriter;
import java.io.Serial;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import de.planmarshall.api.message.MessageCatalogue;

import lombok.experimental.UtilityClass;
import picocli.CommandLine;
import picocli.CommandLine.Model.ArgSpec;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Model.OptionSpec;
import picocli.CommandLine.Model.PositionalParamSpec;

/**
 * The one way a command line is refused when it is read: a value outside a closed set, a count, two
 * options that exclude each other, a missing argument. Each is a usage error, worded from the
 * catalogue in the interface language and ended with exit code 2 before anything is asked of the
 * runtime ({@code 01-commands.adoc}, Exit Codes).
 */
@UtilityClass
class Usage {

    private static final String PROGRAM_NAME = "pm-operator";
    private static final String HINT = "hint";
    private static final String VERB = "verb";
    private static final String OPTION = "option";
    /** How picocli starts the sentence of a required option that is absent; it has no type of its own. */
    private static final String MISSING_OPTION = "Missing required option";

    /** A line a verb refuses itself, in the catalogue's words. */
    static final class Refusal extends CommandLine.ParameterException {

        @Serial
        private static final long serialVersionUID = 1L;

        Refusal(CommandLine commandLine, String text) {
            super(commandLine, text);
        }
    }

    /**
     * @param spec   the refusing verb
     * @param locale the interface locale
     * @param key    the catalogue key of the sentence that says what the line may not hold
     * @param params the sentence's values
     * @return the usage error to throw before the verb checks the operator or asks the runtime
     */
    static Refusal refuse(CommandSpec spec, String locale, String key, Map<String, ?> params) {
        return new Refusal(spec.commandLine(), MessageCatalogue.format(locale, key, params));
    }

    /**
     * Prints the usage error of a line that is refused outside picocli's own run.
     *
     * @param err         where the refusal goes
     * @param context     the operator context
     * @param commandLine the refusing verb
     * @param sentence    what the line may not hold, in the interface language
     * @return the usage exit code
     */
    static int print(PrintWriter err, OperatorContext context, CommandLine commandLine, String sentence) {
        err.println(text(new Refusal(commandLine, sentence), context));
        err.flush();
        return CommandLine.ExitCode.USAGE;
    }

    /**
     * Prints a group verb's usage where its sub-verb is missing: on stderr, as a usage error.
     *
     * @param spec the group verb
     * @return the usage exit code
     */
    static int missingSubcommand(CommandSpec spec) {
        var err = spec.commandLine().getErr();
        spec.commandLine().usage(err);
        err.flush();
        return CommandLine.ExitCode.USAGE;
    }

    /**
     * @param ex      a usage error of picocli or of a verb, but not an unmatched argument
     * @param context the operator context
     * @return its one line in the interface language
     */
    static String text(CommandLine.ParameterException ex, OperatorContext context) {
        var locale = context.locale();
        var verb = commandPath(ex.getCommandLine());
        var named = verb.isEmpty() ? PROGRAM_NAME : verb;
        var hint = verb.isEmpty() || context.isConsoleActive() ? named : PROGRAM_NAME + " " + verb;
        if (ex instanceof Refusal) {
            return MessageCatalogue.format(locale, "operator.cli.refused",
                                Map.of("text", TerminalSanitizer.sanitizeLine(ex.getMessage()), HINT, hint));
        }
        if (ex instanceof CommandLine.OverwrittenOptionException twice) {
            return MessageCatalogue.format(locale, "operator.cli.option_twice",
                                Map.of(OPTION, label(twice.getOverwritten()), HINT, hint));
        }
        if (ex instanceof CommandLine.MissingParameterException missing && !missing.getMissing().isEmpty()) {
            return missingText(missing, locale, named, hint);
        }
        var value = ex.getValue();
        var argSpec = ex.getArgSpec();
        if (argSpec != null && value != null) {
            return MessageCatalogue.format(locale, "operator.cli.invalid_value",
                                Map.of("value", TerminalSanitizer.sanitizeLine(value).strip(), OPTION, label(argSpec),
                                                    "expected", expected(ex, argSpec, locale, hint)));
        }
        if (argSpec == null && ex.getClass() == CommandLine.ParameterException.class && ex.getMessage() != null) {
            // A verb's own usage error names no argument and already speaks the catalogue's words.
            return TerminalSanitizer.sanitizeLine(ex.getMessage());
        }
        return MessageCatalogue.format(locale, "operator.cli.usage", Map.of(VERB, named, HINT, hint));
    }

    private static String missingText(CommandLine.MissingParameterException missing, String locale, String verb,
                        String hint) {
        var first = missing.getMissing().getFirst();
        if (first instanceof PositionalParamSpec) {
            var labels = new ArrayList<String>();
            missing.getMissing().forEach(spec -> labels.add(label(spec)));
            return MessageCatalogue.format(locale, "operator.cli.missing_parameter",
                                Map.of(VERB, verb, "parameter", String.join(" ", labels), HINT, hint));
        }
        var message = missing.getMessage();
        if (message != null && message.startsWith(MISSING_OPTION)) {
            return MessageCatalogue.format(locale, "operator.cli.missing_option",
                                Map.of(VERB, verb, OPTION, label(first), HINT, hint));
        }
        return MessageCatalogue.format(locale, "operator.cli.missing_value", Map.of(OPTION, label(first), HINT, hint));
    }

    /**
     * @return what the value must be: the closed set, a whole number, the sentence of the verb's own
     *         converter, or where the help says it
     */
    private static String expected(CommandLine.ParameterException ex, ArgSpec argSpec, String locale, String hint) {
        var candidates = argSpec.completionCandidates();
        if (candidates != null) {
            var values = new ArrayList<String>();
            candidates.forEach(values::add);
            return MessageCatalogue.format(locale, "operator.cli.one_of", Map.of("values", String.join(", ", values)));
        }
        if (argSpec.converters().length > 0 && ex.getCause() instanceof CommandLine.TypeConversionException own
                            && own.getMessage() != null) {
            return TerminalSanitizer.sanitizeLine(own.getMessage());
        }
        if (WHOLE_NUMBERS.contains(argSpec.type())) {
            return MessageCatalogue.format(locale, "operator.cli.whole_number", Map.of());
        }
        return MessageCatalogue.format(locale, "operator.cli.see_help", Map.of(HINT, hint));
    }

    private static final List<Class<?>> WHOLE_NUMBERS = List.of(int.class, Integer.class, long.class, Long.class);

    /** @return the name the operator types: the longest name of an option, the label of a parameter */
    private static String label(ArgSpec argSpec) {
        return argSpec instanceof OptionSpec option ? option.longestName() : argSpec.paramLabel();
    }

    private static String commandPath(CommandLine command) {
        var parts = new ArrayDeque<String>();
        for (var current = command; current != null && current.getParent() != null;
             current = current.getParent()) {
            parts.addFirst(current.getCommandName());
        }
        return String.join(" ", parts);
    }
}
