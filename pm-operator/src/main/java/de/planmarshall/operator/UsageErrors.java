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

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.message.MessageCatalogue;

import picocli.CommandLine;
import picocli.CommandLine.Model.ArgSpec;
import picocli.CommandLine.Model.OptionSpec;

/**
 * Words the usage errors the parser finds in the catalogue's one form, in the interface language:
 * a {@code ✗} sentence that names what was typed, and after {@code →} the command that shows the
 * right form ({@code doc/design/terminal-client/03-dialogues.adoc#refusals}). Every one of them is a
 * wrong line and exits {@code 2} ({@code 01-commands.adoc#exit-codes}).
 * <p>
 * A verb that refuses its own line throws {@link Usage#refuse}; this class is the one place that
 * words a usage error, the parser's and the verb's.
 */
final class UsageErrors {

    private static final String PROGRAM = "pm-operator";
    private static final String AREA = "operator.cli.";
    private static final String VERB = "verb";
    private static final String HINT = "hint";
    private static final String OPTION = "option";
    /** How the parser's own sentence for an option without its value begins. */
    /** How the parser's own sentence for a required option that is absent begins. */
    private static final String MISSING_OPTION = "Missing required option";
    private static final List<Class<?>> WHOLE_NUMBERS = List.of(int.class, Integer.class, long.class, Long.class);
    /** How the parser's own sentence for a value of the wrong type begins. */
    private static final String INVALID_VALUE = "Invalid value for";

    /**
     * How the parser words a value its own converters refuse. A converter of a verb words its refusal
     * itself (the least depth, the form of a time), and that sentence is kept.
     */
    private static final Pattern PARSER_WORDED = Pattern.compile(
                        "' is not an? |cannot convert '|expected one of \\[");

    private UsageErrors() {
    }

    /**
     * @param error   the parser's error
     * @param context the operator context
     * @return the catalogue's sentence for the error, or {@code null} for an error with a sentence of
     *         its own: an unmatched word that is no sub-verb, and every error a verb words itself
     */
    static @Nullable String text(CommandLine.ParameterException error, OperatorContext context) {
        var command = error.getCommandLine();
        if (Usage.isRefusal(error)) {
            // A verb refused its own line: its sentence, with its commands as they are typed here, and where
            // the form stands.
            return format(context, "refused", command, Map.of("text",
                                CommandWords.here(context, TerminalSanitizer.sanitizeLine(error.getMessage()))));
        }
        if (error instanceof CommandLine.UnmatchedArgumentException unmatched) {
            return unknownSubcommand(command, unmatched, context);
        }
        if (error instanceof CommandLine.OverwrittenOptionException twice) {
            return format(context, "option_twice", command, Map.of(OPTION, label(twice.getOverwritten())));
        }
        if (error instanceof CommandLine.MissingParameterException missing) {
            return missing(command, missing, context);
        }
        var argument = error.getArgSpec();
        var value = error.getValue();
        var message = error.getMessage();
        if (argument != null && value != null && message != null && message.startsWith(INVALID_VALUE)) {
            var expected = expected(argument, message, context, command);
            return expected == null ? null : format(context, "invalid_value", command,
                                Map.of("value", TerminalSanitizer.sanitizeLine(value).strip(), OPTION, label(argument),
                                                    "expected", expected));
        }
        if (error.getClass() != CommandLine.ParameterException.class) {
            // A kind of parser error this class has no sentence of its own for: never the parser's English.
            return format(context, "usage", command, Map.of());
        }
        return null;
    }

    /**
     * @return what the value must be: one of a closed set, a whole number, or what the help lists;
     *         {@code null} for a value a verb's own converter refused in its own words
     */
    private static @Nullable String expected(ArgSpec argument, String message, OperatorContext context,
                        CommandLine command) {
        var candidates = argument.completionCandidates();
        if (candidates != null) {
            var values = new ArrayList<String>();
            candidates.forEach(values::add);
            return MessageCatalogue.format(context.locale(), AREA + "one_of",
                                Map.of("values", String.join(", ", values)));
        }
        if (!PARSER_WORDED.matcher(message).find()) {
            return null;
        }
        if (WHOLE_NUMBERS.contains(argument.type())) {
            return MessageCatalogue.format(context.locale(), AREA + "whole_number", Map.of());
        }
        return format(context, "see_help", command, Map.of());
    }

    /**
     * A verb that has sub-verbs and an id of its own reads a mistyped sub-verb as the id, and the
     * parser then reports the word behind it. Which of the two words is the id the line does not
     * say ({@code plan timeline P-7}, {@code plan P-7 timeline}), so the sentence names both as they
     * were typed and calls neither alone a command: a right id is never the word to correct.
     */
    private static @Nullable String unknownSubcommand(CommandLine command,
                        CommandLine.UnmatchedArgumentException unmatched, OperatorContext context) {
        var spec = command.getCommandSpec();
        if (command.getParent() == null || spec.subcommands().isEmpty() || spec.positionalParameters().isEmpty()
                            || unmatched.getUnmatched().isEmpty() || unmatched.getUnmatched().get(0).startsWith("-")) {
            return null;
        }
        var typed = spec.positionalParameters().get(0).originalStringValues();
        // A sub-verb's name in the id's place was typed behind `--`: it is the id, and the word too many is the parser's.
        if (typed.isEmpty() || spec.subcommands().containsKey(typed.get(0))) {
            return null;
        }
        var words = new ArrayList<String>();
        words.add(typed.get(0));
        words.addAll(unmatched.getUnmatched());
        return format(context, "unknown_subcommand", command,
                            Map.of("words", TerminalSanitizer.sanitizeLine(String.join(" ", words)).strip()));
    }

    private static String missing(CommandLine command, CommandLine.MissingParameterException missing,
                        OperatorContext context) {
        var message = missing.getMessage();
        var arguments = missing.getMissing();
        if (message != null && message.startsWith(MISSING_OPTION) && !arguments.isEmpty()) {
            return format(context, "missing_option", command, Map.of(OPTION, label(arguments.get(0))));
        }
        if (!arguments.isEmpty() && arguments.get(0) instanceof OptionSpec option) {
            // The option is on the line and its value is not: the next word is an option, or the
            // line ends. The parser words the two cases differently; both are a missing value.
            return format(context, "missing_value", command, Map.of(OPTION, label(option)));
        }
        return format(context, "missing_parameter", command, Map.of("label", labels(arguments)));
    }

    private static String labels(List<ArgSpec> arguments) {
        return String.join(", ", arguments.stream().map(UsageErrors::label).toList());
    }

    private static String label(ArgSpec argument) {
        return argument instanceof OptionSpec option ? option.longestName() : argument.paramLabel();
    }

    private static String format(OperatorContext context, String key, CommandLine command, Map<String, String> more) {
        var root = command.getParent() == null;
        var verb = root ? PROGRAM : PmOperator.commandPath(command);
        var shell = root ? PROGRAM : PROGRAM + " " + verb;
        var params = new LinkedHashMap<String, Object>(more);
        params.put(VERB, verb);
        params.put(HINT, context.isConsoleActive() && !root ? verb : shell);
        return MessageCatalogue.format(context.locale(), AREA + key, params);
    }
}
