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
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.operator.dialogue.ChoicePrompt;
import de.planmarshall.operator.dialogue.PromptKeys;
import de.planmarshall.operator.dialogue.StateDialogue;
import de.planmarshall.operator.tui.Style;

import picocli.CommandLine;

/**
 * Where {@code project setup <id> [<step>]} opens a project's setup: at the step that is named, or, for a
 * project that is set up, at what the operator chooses to change ({@code 17-projects.adoc#commands}).
 *
 * <p>The contract has no link of a step's name: a project that is set up offers {@code reconcile},
 * {@code aspect:<name>} and {@code rename}, so a step is mapped to the link that opens it. A step the setup
 * does not stand at and does not offer is said, and nothing is sent.
 */
@RequiredArgsConstructor
final class ProjectSetupChange {

    private static final String COMPLETED = "project.completed";
    private static final String RENAME = "rename";
    private static final String ASPECT = "aspect:";
    private static final String NAME = "name";
    private static final String PROJECT = "project";
    private static final String STEP = "step";
    private static final String IDENTITY = "identity";
    private static final String ARCHITECTURE_STEP = "architecture";
    private static final String OPERATOR_VALUES = ASPECT + "operator_values";
    private static final String FINALIZE = ASPECT + "finalize";
    private static final String QUALIFICATION = ASPECT + "qualification";
    private static final String ARCHITECTURE = ASPECT + ARCHITECTURE_STEP;
    private static final String TEAM_SETTINGS = ASPECT + "team_settings";

    /** The steps the verb takes, in the order of the setup, and the link each is opened by. */
    private static final Map<String, String> LINK_BY_STEP = linkByStep();

    /** The steps a link may open at: the architecture's run asks for the descriptions too. */
    private static final Map<String, Set<String>> STEPS_BY_LINK = LINK_BY_STEP.entrySet().stream().collect(
                        Collectors.groupingBy(Map.Entry::getValue, Collectors.mapping(Map.Entry::getKey, Collectors.toSet())));

    private final StateDialogue.Source source;
    private final PrintWriter out;
    private final String locale;
    private final Style style;
    private final String projectId;
    /** Whether the id is the one of an entry: a run whose project is not enrolled yet. */
    private final boolean entry;
    /** Writes a command as it is typed where the person is: in the shell or in the console. */
    private final UnaryOperator<String> here;

    /**
     * Where the verb goes on.
     *
     * @param frame    the state the dialogue starts at; {@code null} where the verb ends here
     * @param exitCode the exit code the verb ends with; {@code null} where the dialogue goes on
     */
    record Opened(StateDialogue.@Nullable Frame frame, @Nullable Integer exitCode) {
    }

    /**
     * @param step     the step the operator named, if any
     * @param prompts  gives the prompt of a state
     * @param dialogue the dialogue of the setup, which names its states
     * @return the state the setup opens at, or the exit code where it does not open
     * @throws IOException on transport failure
     */
    Opened open(@Nullable String step, Function<String, ChoicePrompt> prompts, StateDialogue dialogue)
                        throws IOException {
        if (step != null && !step.isBlank()) {
            return openStep(step.strip(), prompts, dialogue);
        }
        var frame = source.fetch();
        if (!COMPLETED.equals(frame.stateId()) || frame.links().isEmpty()) {
            return new Opened(frame, null);
        }
        var link = askChange(frame, prompts);
        var next = send(link, prompts);
        return isRenamed(link, next) ? new Opened(null, CommandLine.ExitCode.OK) : new Opened(next, null);
    }

    /** A new name is said once, by its own line: the state the project returns to has nothing to add. */
    private static boolean isRenamed(String link, StateDialogue.Frame next) {
        return RENAME.equals(link) && COMPLETED.equals(next.stateId());
    }

    private Opened openStep(String step, Function<String, ChoicePrompt> prompts, StateDialogue dialogue)
                        throws IOException {
        var link = Objects.requireNonNull(LINK_BY_STEP.get(step.toLowerCase(Locale.ROOT)), "the verb checks its line");
        var frame = source.fetch();
        if (opensAt(link, frame) && !COMPLETED.equals(frame.stateId())) {
            return new Opened(frame, null);
        }
        if (frame.links().stream().noneMatch(offered -> offered.id().equals(link))) {
            return elsewhere("project.setup.stands_at", step, frame, dialogue);
        }
        var next = send(link, prompts);
        if (isRenamed(link, next)) {
            return new Opened(null, CommandLine.ExitCode.OK);
        }
        return opensAt(link, next) ? new Opened(next, null)
                            : elsewhere("project.setup.opened_other", step, next, dialogue);
    }

    /**
     * Refuses a word that is no step of the setup.
     *
     * @param spec   the verb
     * @param locale the interface locale
     * @param step   the step as it was typed
     * @throws CommandLine.ParameterException the usage error that names the steps
     */
    static void refuseUnknown(CommandLine.Model.CommandSpec spec, String locale, String step) {
        if (!LINK_BY_STEP.containsKey(step.toLowerCase(Locale.ROOT))) {
            throw Usage.refuse(spec, locale, "project.setup.unknown_step", Map.of(STEP, OutputSafety.stripControlSequences(step),
                                "steps", String.join(", ", LINK_BY_STEP.keySet())));
        }
    }

    private static boolean opensAt(String link, StateDialogue.Frame frame) {
        return STEPS_BY_LINK.getOrDefault(link, Set.of()).contains(StateDialogue.projectStepOf(frame.stateId()));
    }

    private Opened elsewhere(String key, String step, StateDialogue.Frame frame, StateDialogue dialogue) {
        out.println(text(key, Map.of(PROJECT, OutputSafety.stripControlSequences(projectId), "title",
                            dialogue.title(frame), STEP, OutputSafety.stripControlSequences(step))));
        if (!COMPLETED.equals(frame.stateId())) {
            out.println("  " + here.apply(text(entry ? "project.setup.continue_entry" : "project.setup.continue_here",
                                Map.of(PROJECT, OutputSafety.stripControlSequences(projectId)))));
        }
        out.flush();
        return new Opened(null, StartPrompt.EXIT_NOT_FINISHED);
    }

    private String askChange(StateDialogue.Frame frame, Function<String, ChoicePrompt> prompts) {
        var links = frame.links().stream().map(StateDialogue.Link::id)
                            .filter(id -> MessageCatalogue.hasKey(locale, changeKey(id))).toList();
        var project = OutputSafety.stripControlSequences(projectId);
        out.println(style.paint(Style.Role.PLACE, text("project.setup.change.title", Map.of(PROJECT, project))));
        for (var i = 0; i < links.size(); i++) {
            out.println("  " + (i + 1) + ") " + text(changeKey(links.get(i)), Map.of()));
        }
        out.flush();
        var prompt = prompts.apply(frame.stateId()).explanation(text("project.setup.change.explain", Map.of()))
                            .leaveLabel(text("project.setup.change.leave", Map.of(PROJECT, project)))
                            .leaveMessageKey("operator.dialogue.left");
        var typed = prompt.askKeys(PromptKeys.of(locale).numbers(links.size()), STEP);
        return links.get(Integer.parseInt(typed) - 1);
    }

    private StateDialogue.Frame send(String link, Function<String, ChoicePrompt> prompts) throws IOException {
        if (!RENAME.equals(link)) {
            return source.choose(link);
        }
        var prompt = prompts.apply(COMPLETED).leaveLabel(text(changeKey(RENAME), Map.of()))
                            .leaveMessageKey("operator.dialogue.left");
        var keys = PromptKeys.of(locale).lead(text("project.setup.change.name", Map.of()));
        var name = prompt.readField(keys).strip();
        while (name.isEmpty()) {
            out.println("  " + text("web.form.required", Map.of()));
            out.flush();
            name = prompt.readField(keys).strip();
        }
        var next = source.choose(link, Map.of(NAME, name));
        if (isRenamed(link, next)) {
            out.println(OperatorStyle.done(text("project.setup.renamed", Map.of("id",
                                OutputSafety.stripControlSequences(projectId), NAME, OutputSafety.stripControlSequences(name))), style));
            out.flush();
        }
        return next;
    }

    private static String changeKey(String link) {
        return "project.setup.change." + (link.startsWith(ASPECT) ? link.substring(ASPECT.length()) : link);
    }

    private String text(String key, Map<String, ?> arguments) {
        return MessageCatalogue.format(locale, key, arguments);
    }

    private static Map<String, String> linkByStep() {
        var links = new LinkedHashMap<String, String>();
        links.put(IDENTITY, RENAME);
        links.put("own", OPERATOR_VALUES);
        links.put("kit", OPERATOR_VALUES);
        links.put("team", TEAM_SETTINGS);
        links.put(ARCHITECTURE_STEP, ARCHITECTURE);
        links.put("landing", FINALIZE);
        links.put("roles", QUALIFICATION);
        links.put("descriptions", ARCHITECTURE);
        return links;
    }
}
