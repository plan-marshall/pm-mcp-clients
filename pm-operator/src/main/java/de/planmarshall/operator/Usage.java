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
import java.util.Map;
import java.util.Objects;
import lombok.experimental.UtilityClass;

import de.planmarshall.api.message.MessageCatalogue;

import picocli.CommandLine;
import picocli.CommandLine.Model.CommandSpec;

/**
 * The one way a command line is refused when it is read: a value outside a closed set, a count, two
 * options that exclude each other, a missing argument. Each is a usage error, thrown here with the
 * catalogue's sentence, worded by {@link UsageErrors} and ended with exit code 2 before anything is
 * asked of the runtime ({@code 01-commands.adoc}, Exit Codes).
 */
@UtilityClass
class Usage {

    /**
     * Marks a usage error as a line a verb refuses itself, in the catalogue's words: it travels as the cause
     * of picocli's exception, so that the refusal needs no exception type below picocli's own.
     */
    static final class Raised extends Exception {

        @Serial
        private static final long serialVersionUID = 1L;

        private final boolean document;

        Raised(String text, boolean document) {
            super(text);
            this.document = document;
        }
    }

    /**
     * @param error a usage error
     * @return whether a verb raised it itself through {@link #refuse}, so that its text is the sentence to print
     */
    static boolean isRefusal(Throwable error) {
        return error.getCause() instanceof Raised;
    }

    /**
     * @param error a usage error
     * @return whether a verb raised it for a line that asked for a document, so that its refusal is the
     *         error document
     */
    static boolean isDocument(Throwable error) {
        return error.getCause() instanceof Raised raised && raised.document;
    }

    private static CommandLine.ParameterException refusal(CommandLine commandLine, String text, boolean document) {
        return new CommandLine.ParameterException(commandLine, text, new Raised(text, document));
    }

    /**
     * @param spec   the refusing verb
     * @param locale the interface locale
     * @param key    the catalogue key of the sentence that says what the line may not hold
     * @param params the sentence's values
     * @return the usage error to throw before the verb checks the operator or asks the runtime
     */
    static CommandLine.ParameterException refuse(CommandSpec spec, String locale, String key, Map<String, ?> params) {
        return refusal(spec.commandLine(), MessageCatalogue.format(locale, key, params), false);
    }

    /**
     * @param spec   the refusing verb
     * @param locale the interface locale
     * @param key    the catalogue key of the sentence that says what {@code --json} does not go with
     * @param params the sentence's values
     * @return the usage error of a line that asks for a document: its refusal is the error document
     *         ({@code 01-commands.adoc#machine-readable}), with the exit code of a wrong line
     */
    static CommandLine.ParameterException refuseDocument(CommandSpec spec, String locale, String key,
                        Map<String, ?> params) {
        return refusal(spec.commandLine(), MessageCatalogue.format(locale, key, params), true);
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
        err.println(OperatorStyle.paintByLeadingGlyph(
                            Objects.requireNonNull(UsageErrors.text(refusal(commandLine, sentence, false), context)),
                            OperatorStyle.of(context)));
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
}
