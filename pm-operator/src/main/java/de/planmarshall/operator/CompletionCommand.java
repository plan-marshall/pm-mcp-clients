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
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Callable;

import de.planmarshall.api.message.MessageCatalogue;

import picocli.AutoComplete;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Parameters;
import picocli.CommandLine.Spec;

/**
 * {@code pm-operator completion bash|zsh}: prints the static completion script from picocli's own
 * command model with {@link AutoComplete}; nothing is installed and no ids are read from the
 * runtime.
 */
@Command(name = "completion", description = "Prints the bash or zsh completion script.")
public final class CompletionCommand implements Callable<Integer> {

    private final OperatorContext context;

    @Spec
    CommandSpec spec = CommandSpec.create();

    @Parameters(index = "0", paramLabel = "<shell>", descriptionKey = "operator.completion.usage.shell")
    String shell = "";

    CompletionCommand(OperatorContext context) {
        this.context = Objects.requireNonNull(context, "context");
    }

    @Override
    public Integer call() throws IOException {
        var out = spec.commandLine().getOut();
        var err = spec.commandLine().getErr();
        var locale = context.clientEnvironment().locale();
        var normalized = shell == null ? "" : shell.trim().toLowerCase(Locale.ROOT);
        if (!"bash".equals(normalized) && !"zsh".equals(normalized)) {
            // A shell without a script is a wrong value on the line: the usage exit code, 2.
            throw new CommandLine.ParameterException(spec.commandLine(), MessageCatalogue.format(locale,
                                "operator.completion.usage.unsupported",
                                Map.of("shell", TerminalSanitizer.sanitizeLine(shell == null ? "" : shell))));
        }
        var root = PmOperator.rootCommandLine(context, out, err);
        var bashScript = AutoComplete.bash("pm-operator", root);
        // A script is printed as it is: a line broken at the terminal's width is another script.
        var script = AsciiOutput.verbatim(out);
        if ("zsh".equals(normalized)) {
            script.print(MessageCatalogue.format(locale, "operator.completion.zsh.preamble", Map.of()));
        }
        script.print(bashScript);
        script.flush();
        return 0;
    }
}
