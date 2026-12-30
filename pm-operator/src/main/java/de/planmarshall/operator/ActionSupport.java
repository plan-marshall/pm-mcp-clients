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
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Callable;
import org.jline.terminal.Terminal;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.control.PausePoint;
import de.planmarshall.api.identity.IdentityMark;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.operator.dialogue.ChoicePrompt;
import de.planmarshall.operator.overview.OverviewFormatting;
import de.planmarshall.operator.tui.Style;

import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;

/**
 * Shared action execution and formatting support for the plan and epic verbs.
 */
final class ActionSupport {

    private ActionSupport() {
    }

    /** The options every end takes: its subject, its reason, and whether it may ask. */
    static class TerminationOptions {
        @Parameters(index = "0", descriptionKey = "operator.act.parameter.id",
                            description = "Id of the plan or the epic, as `plans` shows it")
        String id = "";

        @Option(names = "--reason", descriptionKey = "operator.act.option.reason",
                            description = "Reason for the end; asked when it is missing")
        @Nullable
        String reason;

        @Option(names = "--no-input", descriptionKey = HelpTexts.NO_INPUT_KEY,
                            description = HelpTexts.NO_INPUT)
        boolean noInput;
    }

    /** What becomes of the open pull request of a plan that ends. */
    static class PullRequestOptions {
        @Option(names = "--close-pr", descriptionKey = "operator.act.option.close_pr",
                            description = "Close the plan's open pull request; asked when neither this nor --keep-pr is given")
        boolean closePr;

        @Option(names = "--keep-pr", descriptionKey = "operator.act.option.keep_pr",
                            description = "Leave the plan's open pull request open")
        boolean keepPr;
    }

    static class CommonAddOptions {
        @Option(names = "--project", descriptionKey = "operator.add.option.project",
                            description = "Id of the project the work belongs to, as `projects` shows it")
        @Nullable
        String project;

        @Option(names = "--title", descriptionKey = "operator.add.option.title",
                            description = "Title the plan or the epic gets")
        @Nullable
        String title;

        @Option(names = "--id", descriptionKey = "operator.add.option.id",
                            description = "Id the plan or the epic gets, instead of the proposed one")
        @Nullable
        String id;

        @Option(names = "--description", descriptionKey = "operator.add.option.description",
                            description = "Description of what the plan or the epic is to do")
        @Nullable
        String description;
    }

    static void populateCommonAdd(Map<String, Object> payload, CommonAddOptions opts) {
        if (opts.project != null && !".".equals(opts.project)) {
            payload.put("project", opts.project);
        }
        if (opts.title != null) payload.put("title", opts.title);
        if (opts.id != null) payload.put("id", opts.id);
        if (opts.description != null) payload.put("description", opts.description);
    }

    static final String CANCEL = "cancel";

    /** Exit code of two flags that contradict each other. */
    static final int EXIT_USAGE = 2;

    /**
     * Two flags of one verb that contradict each other when given together.
     *
     * @param first  the first flag, as the operator types it
     * @param second the second flag, as the operator types it
     */
    record FlagPair(String first, String second) {

        /** What happens to the open pull request of an ended plan. */
        static final FlagPair PULL_REQUEST = new FlagPair("--close-pr", "--keep-pr");

        /** What happens to the running plans of a cancelled epic. */
        static final FlagPair PLANS = new FlagPair("--with-plans", "--without-plans");

        /** The answer to starting one plan over a full epic scope. */
        static final FlagPair OVER_SCOPE = new FlagPair("--over-scope", "--no-over-scope");

        /** Two of the three points at which a plan pauses. */
        static final FlagPair NOW_OR_TASK = new FlagPair("--now", "--after-task");
        static final FlagPair NOW_OR_PHASE = new FlagPair("--now", "--after-phase");
        static final FlagPair TASK_OR_PHASE = new FlagPair("--after-task", "--after-phase");
    }

    /**
     * Rejects two flags given together that contradict each other, such as {@code --close-pr} with
     * {@code --keep-pr}: a usage error in the context's locale, thrown before the operator is checked
     * and before any request is sent, which the one handler ends with {@link #EXIT_USAGE}.
     *
     * @param context the operator context, whose locale renders the text
     * @param spec    the picocli command specification
     * @param first   whether the first flag was given
     * @param second  whether the second flag was given
     * @param pair    the names of the two flags, as the operator types them
     * @throws picocli.CommandLine.ParameterException when both flags were given
     */
    static void refuseBoth(OperatorContext context, CommandSpec spec, boolean first, boolean second,
                        FlagPair pair) {
        if (first && second) {
            throw Usage.refuse(spec, context.clientEnvironment().locale(), "operator.actions.flags.exclusive",
                                Map.of("first", pair.first(), "second", pair.second()));
        }
    }

    /**
     * Builds the pause choice of both entry points: the console's {@code pause} act and the direct
     * {@code plan pause} verb show the same three points, the same consequences, and the same
     * explanation, so the two can never drift apart.
     *
     * @param prompt the dialogue's prompt
     * @param planId the plan
     * @param epicId the plan's epic, or {@code null}
     * @return the configured pause choice
     */
    static ChoicePrompt pausePrompt(StartPrompt prompt, String planId, @Nullable String epicId) {
        var locale = prompt.locale();
        var pause = new ChoicePrompt(prompt, "control.pause").leaveLabel(
                            MessageCatalogue.format(locale, "operator.dialogue.label.pause", Map.of()))
                            .option("--now|--after-task|--after-phase");
        pause.title(MessageCatalogue.format(locale, "operator.actions.pause.where", Map.of("plan", planId)));
        pause.explanation(MessageCatalogue.format(locale, "operator.actions.pause.explain", Map.of()));
        for (var point : PausePoint.values()) {
            var key = point.value();
            pause.addChoice(key,
                                MessageCatalogue.format(locale, "operator.actions.pause." + key, Map.of()),
                                MessageCatalogue.format(locale, "operator.actions.pause.consequence." + key,
                                                    Map.of()),
                                MessageCatalogue.format(locale, "operator.actions.pause.explain." + key, Map.of()),
                                point == PausePoint.AFTER_TASK);
        }
        if (epicId != null) {
            pause.epicTold(MessageCatalogue.format(locale, "operator.actions.end.told", Map.of("epic", epicId)));
        }
        return pause;
    }

    /**
     * Asks the reason of an end until one is given: {@code ?} says where the reason goes and asks again,
     * an empty line is answered with one line, and {@code q}/{@code v} leaves with nothing sent.
     *
     * @param prompt     the dialogue's prompt
     * @param state      the state id named when {@code --no-input} stops the run
     * @param leaveLabel the human label of the dialogue
     * @param kind       {@code plan} or {@code epic}: what the reason is kept with
     * @param entryId    the entry named when {@code --no-input} stops the run
     * @return the trimmed reason
     * @throws StartPrompt.StartLeftException when the operator left the dialogue
     */
    static String askEndReason(StartPrompt prompt, String state, String leaveLabel, String kind,
                        @Nullable String entryId) {
        var question = prompt.fieldLine(MessageCatalogue.format(prompt.locale(), "operator.actions.end.reason", Map.of()));
        while (true) {
            var reason = prompt.askRaw(question, state, "--reason <text>", entryId);
            if (ChoicePrompt.isLeave(prompt.locale(), reason)) {
                if (prompt.leavesQuietly()) {
                    throw new StartPrompt.StartLeftException();
                }
                prompt.raw(MessageCatalogue.format(prompt.locale(), "operator.dialogue.left",
                                    Map.of("state", leaveLabel)));
                throw new StartPrompt.StartLeftException(true);
            }
            if ("?".equals(reason)) {
                prompt.line("operator.actions.end.reason_explain", Map.of("kind", kind));
            } else if (reason.isBlank()) {
                prompt.line(Style.Role.ATTENTION, "operator.actions.end.reason_required", Map.of());
            } else {
                return reason;
            }
        }
    }

    /**
     * Ends a plan as one shell command: {@code plan cancel} and {@code plan abandon} take the dialogue of
     * the menu, their options answering what they stand for ({@code 19-actions.adoc#plan}).
     *
     * @param context     the operator context
     * @param spec        the picocli command specification
     * @param options     the subject, the reason and whether the verb may ask
     * @param pullRequest what becomes of the plan's open pull request
     * @param action      {@code cancel} or {@code abandon}
     * @return the exit code
     * @throws IOException on network or runtime error
     */
    static int endPlan(OperatorContext context, CommandSpec spec, TerminationOptions options,
                        PullRequestOptions pullRequest, String action) throws IOException {
        refuseBoth(context, spec, pullRequest.closePr, pullRequest.keepPr, FlagPair.PULL_REQUEST);
        context.gate().verify();
        return WorkActionDialogue.verb(context, prompt(context, spec, options.noInput), "plan", options.id, action,
                            WorkActionDialogue.Answers.ending(options.reason,
                                                WorkActionDialogue.Answers.ofFlags(pullRequest.closePr, pullRequest.keepPr), null));
    }

    /**
     * @param context the operator context
     * @param spec    the picocli command specification
     * @param noInput whether the verb may ask nothing
     * @return the prompt of a verb run as one shell command, whose refusals go to its error stream
     */
    static StartPrompt prompt(OperatorContext context, CommandSpec spec, boolean noInput) {
        return new StartPrompt(context, spec.commandLine().getOut(), spec.commandLine().getErr(),
                            context.clientEnvironment().locale(), noInput);
    }

    /**
     * Executes plan or epic chat communication.
     *
     * @param context the operator context
     * @param spec    the picocli command specification
     * @param kind    "plan" or "epic"
     * @param id      the work item ID
     * @param noInput whether the verb may ask nothing
     * @return exit code
     * @throws IOException on network or runtime error
     */
    static int chat(OperatorContext context, CommandSpec spec, String kind, String id,
                        boolean noInput) throws IOException {
        if (noInput) {
            // A chat is a dialogue: without input it stops before anything is read.
            context.gate().verify();
            return WorkChatDialogue.run(context, spec.commandLine().getOut(), kind, id, false, true);
        }
        return WorkActionDialogue.verb(context, prompt(context, spec, false), kind, id, "chat",
                            WorkActionDialogue.Answers.NONE);
    }

    /**
     * Opens the target an {@code o} named in the chat, where its view is
     * ({@code 28-chat.adoc#status-lines}): a decision its answer dialogue, a hold its dialogue, the
     * plan view for a queued revision, and an act the view of the subject that owns it.
     *
     * @param context the operator context
     * @param out     the chat's output, which the target's dialogue writes on
     * @param terminal the terminal the chat read on, which the target's dialogue draws and reads on too: a
     *                 second one of the process is no terminal an operator can type at
     * @param target  the target, as the chat named it
     * @throws IOException on transport failure
     */
    static void open(OperatorContext context, PrintWriter out, Terminal terminal, WorkChatDialogue.OpenTarget target)
                        throws IOException {
        context.useTerminal(terminal);
        try {
            openOn(context, out, target);
        } finally {
            context.clearTerminal(terminal);
        }
    }

    private static void openOn(OperatorContext context, PrintWriter out, WorkChatDialogue.OpenTarget target)
                        throws IOException {
        switch (target.kind()) {
            case "hold" -> OperatorActions.runHold(context, out, "plan", target.id(), target.subId());
            case "epic-hold" -> OperatorActions.runHold(context, out, "epic", target.id(), target.subId());
            case "decision" -> runInProcess(context, out, new AnswerCommand(context), target.id());
            case "plan" -> runInProcess(context, out, new PlanCommand(context), target.id());
            case "epic" -> runInProcess(context, out, new EpicCommand(context), target.id());
            case "project" -> runInProcess(context, out, new ProjectsCommand(context, target.id()));
            default -> {
                // A kind the chat does not open leaves nothing to do.
            }
        }
    }

    private static void runInProcess(OperatorContext context, PrintWriter out, Callable<Integer> command,
                        String... arguments) {
        // The target runs with the operator's own command line: the context through the factory, and
        // the same parameter/execution handlers and resource bundle as a verb.
        // The writer itself, never a plain one over it: the target measures its columns on the writer
        // of printed lines, which a wrapper would hide.
        var commandLine = PmOperator.commandLine(context, command, out, out);
        commandLine.execute(arguments);
    }

    /**
     * Maps the exit code of a dialogue the view opened onto the view's own: an interrupt inside it
     * is the view's other dialogues' leave-back ({@code q}), never the process's 130
     * ({@code 04-console.adoc#console-dialogue-handoff}).
     *
     * @param code the exit code of the dialogue the view opened
     * @return {@code 0} for an interrupt, the code itself otherwise
     */
    static int leaveBack(int code) {
        return code == StartPrompt.EXIT_INTERRUPTED ? 0 : code;
    }

    /**
     * One row of a list of running work.
     *
     * @param id    the id the commands take
     * @param facts what stands between the id and the title, in the operator's words: a plan's phase and state, an
     *              epic's plans
     * @param state the wire state that colours the row, or {@code null} for none
     * @param title the title with its identity mark, or empty
     */
    record WorkRow(String id, List<String> facts, @Nullable String state, String title) {
    }

    /**
     * Reads a list the runtime answers below one member, {@code {"plans":[…]}} or {@code {"epics":[…]}}.
     *
     * @param body   the answer
     * @param member the member that holds the list
     * @return its objects, empty when it names none
     * @throws IOException when the answer is no JSON
     */
    static List<Map<String, Object>> served(String body, String member) throws IOException {
        var root = JsonTree.asObject(JsonTree.parse(body));
        if (root == null || !(root.get(member) instanceof List<?> list)) {
            return List.of();
        }
        return list.stream().map(JsonTree::asObject).filter(Objects::nonNull).toList();
    }

    /** @return the title a list prints for one served object, with its mark, or empty when it has none */
    static String markedTitle(Map<String, Object> work) {
        var title = JsonTree.string(work, "title");
        return title == null ? "" : OverviewFormatting.marked(IdentityMark.fromValue(work.get(IdentityMark.MEMBER)),
                            OutputSafety.stripControlSequences(title));
    }

    /**
     * Renders a list of running work (plans, epics) with design roles, its columns as wide as what stands in them. An
     * empty list is the caller's to say, in its own catalogue text.
     *
     * @param out     the output writer
     * @param heading the list header, in the operator's locale
     * @param rows    the rows
     * @param style   the colour roles and weights the terminal allows
     */
    static void printWorkList(PrintWriter out, String heading, List<WorkRow> rows, Style style) {
        out.println(style.paint(Style.Role.PLACE, heading));
        // Every column is as wide as what stands in it as it is written: plain letters are wider.
        var ids = rows.stream().mapToInt(row -> AsciiOutput.cells(out, row.id())).max().orElse(0);
        for (var row : rows) {
            var line = new StringBuilder("  ").append(AsciiOutput.pad(out, row.id(), ids));
            for (int column = 0; column < row.facts().size(); column++) {
                var at = column;
                var width = rows.stream().mapToInt(other -> AsciiOutput.cells(out, other.facts().get(at))).max().orElse(0);
                line.append("  ").append(AsciiOutput.pad(out, row.facts().get(column), width));
            }
            line.append("  ").append(row.title());
            var last = row.facts().getLast();
            out.println(OperatorStyle.highlight(line.toString().stripTrailing(), last,
                                OperatorStyle.stateRole(row.state()), style, ids));
        }
    }
}
