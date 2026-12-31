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
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Callable;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.start.EntryKind;

import picocli.CommandLine.Command;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;
import picocli.CommandLine.Spec;

/**
 * {@code pm-operator recipe}: run project recipes.
 */
@Command(name = "recipe", description = "Runs a recipe of the project.",
                    subcommands = {
                                        RecipeCommand.RunCommand.class
                    })
@OperatorVerb
public final class RecipeCommand implements Callable<Integer> {

    @Spec
    CommandSpec spec = CommandSpec.create();

    RecipeCommand(OperatorContext context) {
        Objects.requireNonNull(context, "context");
    }

    @Override
    public Integer call() {
        // A group verb without its sub-verb is a usage error: the usage on stderr, exit code 2.
        return Usage.missingSubcommand(spec);
    }

    @Command(name = "run", description = "Runs a recipe of the project.")
    @OperatorVerb
    static final class RunCommand implements Callable<Integer>, ChecksItsLine {
        @Spec
        CommandSpec spec = CommandSpec.create();
        private final OperatorContext context;

        @Parameters(index = "0", arity = "0..1", description = "Key of the recipe; without it the recipes of the project are listed")
        @Nullable
        String recipeKey;

        @Option(names = "--project", descriptionKey = HelpTexts.PROJECT_OPTION_KEY,
                            description = HelpTexts.PROJECT_OPTION)
        @Nullable
        String project;

        @Option(names = "--param", description = "Recipe parameter key=value")
        Map<String, String> params = new LinkedHashMap<>();

        @Option(names = "--title", description = "Recipe plan title")
        @Nullable
        String title;

        @Option(names = "--source", description = "A document the recipe reads, as --document: a file or a directory; may be given several times")
        List<String> sources = new ArrayList<>();

        @Option(names = "--description", description = "The request the recipe starts from")
        @Nullable
        String description;

        @Option(names = "--document", description = "A document the recipe starts from, by its path; may be given several times")
        List<String> documents = new ArrayList<>();

        @Option(names = "--by-others", description = "The documents are written by others")
        boolean byOthers;

        @Option(names = "--issue", descriptionKey = "operator.add.option.issue",
                            description = HelpTexts.ADD_ISSUE)
        List<String> issues = new ArrayList<>();

        @Option(names = "--copy", descriptionKey = "operator.add.option.copy",
                            description = HelpTexts.ADD_COPY)
        boolean copy;

        @Option(names = "--move", descriptionKey = "operator.add.option.move",
                            description = HelpTexts.ADD_MOVE)
        boolean move;

        @Option(names = "--no-input", description = HelpTexts.NO_INPUT)
        boolean noInput;

        @Option(names = "--entry", descriptionKey = "operator.add.option.entry",
                            description = HelpTexts.ADD_ENTRY)
        @Nullable
        String entryId;

        RunCommand(OperatorContext context) {
            this.context = context;
        }

        @Override
        public void refuseTheLine() {
            StartDialogue.refuseContradiction(context, spec, copy && move, byOthers, documents, sources);
        }

        @Override
        public Integer call() throws IOException {
            refuseTheLine();
            context.gate().verify();
            var answers = new StartAnswers()
                                .withProject(project)
                                .withDescription(description)
                                .withRecipe(recipeKey);
            answers.recipeCommand = true;
            answers.title = title;
            answers.parameters.putAll(params);
            answers.documents.addAll(documents);
            answers.documents.addAll(sources);
            answers.byOthers = byOthers;
            answers.issues.addAll(issues);
            answers.copy = copy;
            answers.move = move;
            answers.noInput = noInput;
            answers.entryId = entryId;
            return StartDialogue.run(context, spec.commandLine().getOut(), spec.commandLine().getErr(),
                                EntryKind.PLAN, answers);
        }
    }
}
