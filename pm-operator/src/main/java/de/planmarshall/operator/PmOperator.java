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

import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.concurrent.Callable;
import org.jline.reader.UserInterruptException;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.PmVersion;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.operator.tui.TerminalCapability;

import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

/**
 * The operator command line {@code pm-operator}: the verbs a human runs at a terminal.
 * <p>
 * The subcommands are the verbs of the design's command tree (01-commands.adoc#command-tree) and
 * nothing else: without a verb the console opens, and what to do first follows from the state of
 * the machine, so there is no verb {@code start} and no verb {@code onboard}. The console commands
 * {@code plans}, {@code plan <plan_id>}, {@code questions} and {@code answer} also run as direct
 * verbs, and {@code completion} prints the shell completion script from the same model.
 */
@Command(name = "pm-operator", mixinStandardHelpOptions = true, versionProvider = PmOperator.Version.class,
                    subcommands = {
                                        StatusCommand.class,
                                        PlansCommand.class,
                                        WebCommand.class,
                                        RuntimeCommand.class,
                                        DrainCommand.class,
                                        ConfigCommand.class,
                                        CredentialsCommand.class,
                                        ProjectCommand.class,
                                        ProjectsCommand.class,
                                        ClientCommand.class,
                                        PlanCommand.class,
                                        EpicCommand.class,
                                        RecipeCommand.class,
                                        LessonSourceCommand.class,
                                        QuestionsCommand.class,
                                        AnswerCommand.class,
                                        ReportsCommand.class,
                                        SystemCommand.class,
                                        CleanupCommand.class,
                                        SweepCommand.class,
                                        EnrolHarnessCommand.class,
                                        RolesCommand.class,
                                        AcceptEditCommand.class,
                                        NeedsCommand.class,
                                        FindCommand.class,
                                        CatalogueCommand.class,
                                        CompletionCommand.class
                    })
@OperatorVerb
public final class PmOperator implements Callable<Integer> {

    private static final String JSON_OPTION = "--json";
    private static final String NO_INPUT_OPTION = "--no-input";
    private static final String OPTION = "option";
    private static final String VERB = "verb";

    /** Exit code of a failed verb. */
    static final int EXIT_FAILURE = 1;

    static final String PROGRAM_NAME = "pm-operator";
    private static final String OPERATOR_NAME_SPACE = PROGRAM_NAME + " ";

    private final @Nullable OperatorContext context;

    @CommandLine.Spec
    CommandLine.Model.CommandSpec spec = CommandLine.Model.CommandSpec.create();

    /** Launches the full-screen overview instead of the console. */
    @Option(names = {"--tui"}, descriptionKey = "pm-operator.option.tui")
    boolean tui;

    /** Supplies the release version to {@code --version}. */
    static final class Version implements CommandLine.IVersionProvider {
        @Override
        public String[] getVersion() {
            return new String[]{OPERATOR_NAME_SPACE + PmVersion.current()};
        }
    }

    /** Default constructor for CLI reflection / tooling. */
    public PmOperator() {
        this(null);
    }

    /**
     * @param context the operator context
     */
    public PmOperator(@Nullable OperatorContext context) {
        this.context = context;
    }

    @Override
    public Integer call() throws Exception {
        if (context == null) {
            return 0;
        }
        if (tui) {
            // --tui is the overview at once, as `plans`: where the view cannot open, the same line
            // says why and the same tree follows (01-commands.adoc, the console).
            return PmOperator.execute(context, spec.commandLine().getOut(), spec.commandLine().getErr(), "plans");
        }
        if (!context.isInteractiveTerminal()) {
            // Without a terminal nothing can be typed: the console says so instead of ending as if
            // it had done something (01-commands.adoc#exit-codes, the operator checks).
            var err = spec.commandLine().getErr();
            err.println(OperatorStyle.paintByLeadingGlyph(OperatorStyle.refused(MessageCatalogue.format(
                                context.locale(), "operator.console.needs_terminal", Map.of())), OperatorStyle.of(context)));
            err.flush();
            return OperatorGate.EXIT_OPERATOR_CHECKS;
        }
        var entryFlow = new EntryFlow(context);
        return new PmConsole(context, entryFlow).run();
    }

    /**
     * Runs the command line.
     *
     * @param args the arguments
     */
    public static void main(String[] args) {
        var out = new PrintWriter(new OutputStreamWriter(new FileOutputStream(FileDescriptor.out),
                            StandardCharsets.UTF_8), false);
        var err = new PrintWriter(new OutputStreamWriter(new FileOutputStream(FileDescriptor.err),
                            StandardCharsets.UTF_8), true);
        System.exit(execute(OperatorContext.system(), out, err, args));
    }

    /**
     * @param context the process context
     * @param out     standard output
     * @param err     standard error
     * @param args    the arguments
     * @return the exit code
     */
    public static int execute(OperatorContext context, PrintWriter out, PrintWriter err, String... args) {
        var environment = context.clientEnvironment().buildEnvironment();
        // A machine-readable document is never glyph-substituted: its escapes carry meaning. Its
        // error stream is exempt as well, because in the console both streams are one writer. A
        // usage or version help is human text even beside --json, so it stays converted
        // (Open Defect 24 D-2): its umlauts must reach a non-UTF-8 terminal as the ASCII table.
        // One reading of the line answers both questions, as the parser matched them.
        var parsed = parsedLine(context, args);
        var machineReadable = matchedJson(parsed, args);
        var humanHelp = requestedHelp(helpOf(parsed), args);
        var stdout = printed(context, out, environment, machineReadable && !humanHelp);
        var stderr = printed(context, err, environment, machineReadable && !humanHelp);
        var selected = List.of(args);
        // Help is the parser's answer: it needs neither the operator nor the project the line leaves open.
        if (!humanHelp) {
            var refused = refuseBeforeSelection(context, stderr, args);
            if (refused != null) {
                return refused;
            }
            var selection = ProjectSelector.rewrite(context, stdout, stderr, args);
            if (!selection.proceed()) {
                return selection.exitCode();
            }
            selected = selection.args();
        }
        var commandLine = rootCommandLine(context, stdout, stderr);
        commandLine.setParameterExceptionHandler((ex, _) ->
                            handleParameterException(ex, context));
        commandLine.setExecutionExceptionHandler((exception, command, _) ->
                            handleExecutionException(exception, command, context, stderr, machineReadable));
        commandLine.setExecutionStrategy(parseResult ->
                            executeSelected(parseResult, context, stderr, machineReadable));
        var code = commandLine.execute(selected.toArray(String[]::new));
        stdout.flush();
        stderr.flush();
        return code;
    }

    /**
     * @param exitCode the exit code of a command
     * @return whether the command was refused, by the runtime or by the operator checks
     */
    public static boolean isRefusal(int exitCode) {
        return exitCode == EXIT_FAILURE || exitCode == OperatorGate.EXIT_OPERATOR_CHECKS;
    }

    /**
     * @return the one writer of printed lines over {@code out}, wrapping at the terminal's width; the
     *         writer beneath when the run is machine-readable
     */
    private static PrintWriter printed(OperatorContext context, PrintWriter out, Map<String, String> environment,
                        boolean machineReadable) {
        return machineReadable ? AsciiOutput.unwrap(out) : AsciiOutput.of(out, environment, context::printedColumns);
    }

    /**
     * Refuses what the parser and then the verb itself ({@link ChecksItsLine}) refuse in a line whose
     * project or plan is still open; the value the selector supplies is no gap
     * ({@link ProjectSelector#asAnswered}).
     *
     * @return the usage exit code, with the error printed, or {@code null} for a line the parser takes
     */
    private static @Nullable Integer refuseWrongLine(OperatorContext context, PrintWriter err, String[] args) {
        try {
            var parsed = rootCommandLine(context, err, err).parseArgs(ProjectSelector.asAnswered(args));
            if (parsed.asCommandLineList().getLast().getCommandSpec().userObject() instanceof ChecksItsLine verb) {
                verb.refuseTheLine();
            }
            return null;
        } catch (CommandLine.ParameterException refusal) {
            return handleParameterException(refusal, context);
        }
    }

    /**
     * Refuses a line for what it shows itself, before the operator is checked and before anything is asked
     * or sent: what {@link #refuseWrongLine} refuses, a {@code --json} a verb
     * only hands down, and two levels of a setting. The console calls it
     * before it checks the operator for an act.
     *
     * @param context the operator context
     * @param err     the output of the refusal
     * @param parsed  the line as {@link #readLine} read it
     * @param args    the line as typed
     * @return the usage exit code, with the error printed, or {@code null} for a line that shows no error
     */
    static @Nullable Integer refuseUsage(OperatorContext context, PrintWriter err,
                        CommandLine.ParseResult parsed, String[] args) {
        var wrongLine = refuseWrongLine(context, err, args);
        if (wrongLine != null) {
            return wrongLine;
        }
        var handedDown = refuseJsonHandedDown(parsed, context, err, matchedJson(parsed, args));
        return handedDown != null ? handedDown : ConfigCommand.refuseTwoLevels(context, err, parsed, args);
    }

    /**
     * The verb of an act checks the operator itself, but the selector in front of it already asks the
     * runtime, and may start it, or refuses the line for want of a terminal: a caller whose act is
     * refused reaches neither (PM-SEC-3). A line the parser refuses and one that names two levels are
     * refused here as well: no project and no plan is asked for that the verb would refuse.
     *
     * @return the exit code of the refusal, which is printed, or {@code null} when the selector may run
     */
    static @Nullable Integer refuseBeforeSelection(OperatorContext context, PrintWriter err, String[] args) {
        if (!ProjectSelector.takesOver(args)) {
            return null;
        }
        // The line is read first: a wrong one is a usage error whatever the machine is in.
        var parsed = readLine(context, List.of(args));
        var refused = refuseUsage(context, err, parsed, args);
        if (refused != null || !OperatorActs.isAct(parsed)) {
            return refused;
        }
        try {
            context.gate().verify();
            return null;
        } catch (OperatorSecurityException refusal) {
            return renderOperatorChecks(refusal, commandPath(parsed.asCommandLineList().getLast()), context, err,
                                machineReadable(context, args));
        }
    }

    /**
     * @param context the process context
     * @param args    the command line as typed
     * @return whether the run prints a machine-readable document, in every spelling picocli
     *         accepts for a boolean option ({@code --json}, {@code --json=true},
     *         {@code --json=FALSE})
     */
    static boolean machineReadable(OperatorContext context, String... args) {
        return matchedJson(parsedLine(context, args), args);
    }

    /**
     * @param parsed what the parser matched, or {@code null} when it refused the line
     * @param args   the command line as typed
     * @return whether the run prints a machine-readable document: the {@code --json} the parser
     *         matched on any level, so the value of another option is never read as the flag; a
     *         line the parser refuses is read by the token scan, as its help request is
     */
    private static boolean matchedJson(CommandLine.@Nullable ParseResult parsed, String... args) {
        if (parsed == null) {
            return machineReadable(args);
        }
        var machineReadable = false;
        for (var level = parsed; level != null; level = level.subcommand()) {
            if (level.hasMatchedOption(JSON_OPTION)) {
                Object value = level.matchedOptionValue(JSON_OPTION, (Object) Boolean.FALSE);
                machineReadable = Boolean.TRUE.equals(value);
            }
        }
        return machineReadable;
    }

    /**
     * @param context the process context
     * @param args    the command line as typed
     * @return whether the line carries {@code --no-input} switched on, as the parser matched it on any
     *         level; a line the parser refuses is read by its tokens. {@code --no-input=false} is not
     *         given, and takes nothing back from a level before it ({@code 03-dialogues.adoc#no-input}),
     *         as {@link #handDownNoInput} takes it
     */
    static boolean noInput(OperatorContext context, String... args) {
        var parsed = parsedLine(context, ProjectSelector.asAnswered(args));
        if (parsed == null) {
            return spelledTrue(NO_INPUT_OPTION, args);
        }
        var noInput = false;
        for (var level = parsed; level != null; level = level.subcommand()) {
            if (level.hasMatchedOption(NO_INPUT_OPTION)) {
                Object value = level.matchedOptionValue(NO_INPUT_OPTION, (Object) Boolean.FALSE);
                noInput |= Boolean.TRUE.equals(value);
            }
        }
        return noInput;
    }

    /**
     * Reads the line with the program's own command line, so every verb has its {@code --help} and
     * an option's value is never read as an option.
     *
     * @return what the parser matched, or {@code null} when it refused the line
     */
    private static CommandLine.@Nullable ParseResult parsedLine(OperatorContext context, String[] args) {
        try {
            return parsingCommandLine(context).parseArgs(args);
        } catch (CommandLine.ParameterException _) {
            return null;
        }
    }

    /**
     * @param parsed what the parser matched, or {@code null} when it refused the line
     * @return whether any level of the line asks for its usage or the version, or {@code null} for a
     *         refused line
     */
    private static @Nullable Boolean helpOf(CommandLine.@Nullable ParseResult parsed) {
        if (parsed == null) {
            return null;
        }
        for (var level = parsed; level != null; level = level.subcommand()) {
            if (level.isUsageHelpRequested() || level.isVersionHelpRequested()) {
                return true;
            }
        }
        return false;
    }

    /**
     * The token scan of a line the parser refused.
     *
     * @param args the command line as typed
     * @return whether a token spells {@code --json} as true; the last spelling wins
     */
    static boolean machineReadable(String... args) {
        return spelledTrue(JSON_OPTION, args);
    }

    /**
     * The token scan of a line the parser refused, the same for every flag it is asked for.
     *
     * @param option the flag
     * @param args   the command line as typed
     * @return whether a token before a lone {@code --} spells the flag as true; the last spelling wins
     */
    private static boolean spelledTrue(String option, String... args) {
        var withValue = option + "=";
        var spelled = false;
        for (var arg : args) {
            if ("--".equals(arg)) {
                // Everything after a lone -- is data, never an option.
                break;
            }
            if (option.equals(arg)) {
                spelled = true;
            } else if (arg.startsWith(withValue)) {
                spelled = Boolean.parseBoolean(arg.substring(withValue.length()));
            }
        }
        return spelled;
    }

    /**
     * @param context the process context
     * @param args    the command line as typed
     * @return whether the run asks for the human usage or version help, whose text is never a
     *         machine-readable document, even when the run also carries {@code --json}
     */
    static boolean helpOrVersionRequested(OperatorContext context, String... args) {
        return requestedHelp(helpOf(parsedLine(context, args)), args);
    }

    /**
     * @param parsed what the parse answered, or {@code null} when it refused the line
     * @param args   the command line as typed
     * @return the help request: the parse's own answer, or the token scan of a refused line
     */
    private static boolean requestedHelp(@Nullable Boolean parsed, String... args) {
        return parsed != null ? parsed : namesAHelpToken(args);
    }

    /**
     * @param args the command line as typed
     * @return whether one token is a help or version option, in every spelling picocli accepts
     */
    private static boolean namesAHelpToken(String... args) {
        for (var arg : args) {
            if ("--".equals(arg)) {
                // Everything after a lone -- is data, never an option.
                break;
            }
            if ("-h".equals(arg) || "--help".equals(arg) || "-V".equals(arg) || "--version".equals(arg)) {
                return true;
            }
        }
        return false;
    }

    /**
     * @param context the operator context
     * @param out     where the usage and the program's own output go
     * @param err     where a refusal goes
     * @return the program's command line: every registered verb, each with the operator's texts
     */
    static CommandLine rootCommandLine(OperatorContext context, PrintWriter out, PrintWriter err) {
        var commandLine = parsingCommandLine(context);
        commandLine.setOut(out);
        commandLine.setErr(err);
        applyResourceBundle(commandLine, MessageCatalogue.resourceBundle(context.locale()));
        applyTerminalCapability(commandLine, context);
        return commandLine;
    }

    /**
     * The one construction of the program's verbs and options: every registered verb with its
     * {@code --help}. It prints nothing, so it carries neither texts nor colours; a line read with it
     * is read as the program reads it.
     *
     * @param context the operator context
     * @return the command line to parse with
     */
    private static CommandLine parsingCommandLine(OperatorContext context) {
        var commandLine = new CommandLine(new PmOperator(context), new Factory(context));
        addSubcommandHelpOptions(commandLine);
        return commandLine;
    }

    /**
     * Reads a command line past what the parser refuses in it, so that the verb it names is known
     * before its options are complete: a {@code --project} without a value is answered by the selector.
     *
     * @param context the operator context
     * @param args    the verb and its arguments
     * @return what the parser matched
     */
    static CommandLine.ParseResult readLine(OperatorContext context, List<String> args) {
        var silent = new PrintWriter(Writer.nullWriter());
        var commandLine = rootCommandLine(context, silent, silent);
        collectErrors(commandLine);
        return commandLine.parseArgs(args.toArray(String[]::new));
    }

    private static void collectErrors(CommandLine commandLine) {
        commandLine.getCommandSpec().parser().collectErrors(true);
        commandLine.getSubcommands().values().forEach(PmOperator::collectErrors);
    }

    private static void addSubcommandHelpOptions(CommandLine commandLine) {
        for (var subcommand : commandLine.getSubcommands().values()) {
            subcommand.addMixin("helpOption", new SubcommandHelp());
            addSubcommandHelpOptions(subcommand);
        }
    }

    /** The explicit help option a verb accepts, localized through the catalogue's standard key. */
    static final class SubcommandHelp {
        @Option(names = "--help", usageHelp = true, descriptionKey = "mixinStandardHelpOptions.help")
        boolean help;
    }

    /**
     * Wraps one command with the context, the resource bundle and the exception handling the
     * operator's own command line uses, so a command run in-process refuses the way a verb does.
     *
     * @param context the operator context
     * @param command the command to run
     * @param out     standard output
     * @param err     standard error
     * @return the configured command line
     */
    public static CommandLine commandLine(OperatorContext context, Callable<Integer> command,
                        PrintWriter out, PrintWriter err) {
        var commandLine = new CommandLine(command, new Factory(context));
        commandLine.setOut(out);
        commandLine.setErr(err);
        applyResourceBundle(commandLine, MessageCatalogue.resourceBundle(context.locale()));
        applyTerminalCapability(commandLine, context);
        commandLine.setParameterExceptionHandler((ex, _) ->
                            handleParameterException(ex, context));
        commandLine.setExecutionExceptionHandler((exception, executed, _) ->
                            handleExecutionException(exception, executed, context, err, false));
        return commandLine;
    }

    /**
     * The help and the usage are drawn by one explicit scheme that follows the one shared
     * terminal-capability decision, never by picocli's own reading of the process: under the dumb or
     * pipe rule they render with no SGR sequence at all; elsewhere the names of commands and options
     * are bold and every text run stays in the default foreground, so that {@code NO_COLOR} has
     * nothing to drop and keeps the bold ({@code 03-dialogues.adoc}, The Terminal Itself).
     *
     * @param commandLine the command line
     * @param context     the operator context
     */
    private static void applyTerminalCapability(CommandLine commandLine, OperatorContext context) {
        var capability = TerminalCapability.forEnvironment(context.isInteractiveTerminal(),
                            context.environment());
        applyColorScheme(commandLine, capability.attributesEnabled()
                            ? new CommandLine.Help.ColorScheme.Builder(CommandLine.Help.Ansi.ON)
                            .commands(CommandLine.Help.Ansi.Style.bold)
                            .options(CommandLine.Help.Ansi.Style.bold)
                            .build()
                            : CommandLine.Help.defaultColorScheme(CommandLine.Help.Ansi.OFF));
    }

    private static void applyColorScheme(CommandLine commandLine, CommandLine.Help.ColorScheme scheme) {
        commandLine.setColorScheme(scheme);
        for (var subcommand : commandLine.getSubcommands().values()) {
            applyColorScheme(subcommand, scheme);
        }
    }

    /**
     * Runs the command the arguments selected, refusing first a {@code --json} that was given to a
     * verb which only hands it down to a subcommand: the subcommand's output is its own, and would be
     * human text beside a machine-readable flag.
     *
     * @param parseResult the parsed command line
     * @param context     the operator context
     * @param err         standard error
     * @param machineReadable whether the run prints a machine-readable document
     * @return the exit code
     */
    private static int executeSelected(CommandLine.ParseResult parseResult, OperatorContext context,
                        PrintWriter err, boolean machineReadable) {
        var handedDown = refuseJsonHandedDown(parseResult, context, err, machineReadable);
        if (handedDown != null) {
            return handedDown;
        }
        handDownNoInput(parseResult);
        return new CommandLine.RunLast().execute(parseResult);
    }

    private static @Nullable Integer refuseJsonHandedDown(CommandLine.ParseResult parseResult, OperatorContext context,
                        PrintWriter err, boolean machineReadable) {
        var handingDown = machineReadable ? jsonHandedToSubcommand(parseResult) : null;
        if (handingDown == null) {
            return null;
        }
        RefusalRenderer.renderJson(err, context.locale(),
                            new OperatorRefusedException(MessageCatalogue.format(context.locale(),
                                                "operator.json.subcommand_conflict", Map.of(VERB, handingDown))));
        return CommandLine.ExitCode.USAGE;
    }

    /**
     * {@code --no-input} given before a sub-verb holds for the sub-verb: only the last command of the
     * line runs and it reads its own option, so the option is set there where the sub-verb takes it.
     * A run told never to ask asks nothing, wherever on the line it was told
     * ({@code 03-dialogues.adoc#no-input}). Only an option that is on is handed down:
     * {@code --no-input=false} before the sub-verb tells it nothing.
     *
     * @param parseResult the parsed command line
     */
    private static void handDownNoInput(CommandLine.ParseResult parseResult) {
        var given = false;
        for (var current = parseResult; current != null; current = current.subcommand()) {
            var own = current.commandSpec().findOption(NO_INPUT_OPTION);
            if (given && own != null && own.type() == boolean.class) {
                own.setValue(true);
            }
            given |= current.hasMatchedOption(NO_INPUT_OPTION) && own != null && !Boolean.FALSE.equals(own.getValue());
        }
    }

    /**
     * @param parseResult the parsed command line
     * @return the verb whose {@code --json} a selected subcommand would ignore, or {@code null}
     */
    private static @Nullable String jsonHandedToSubcommand(CommandLine.ParseResult parseResult) {
        for (var current = parseResult; current != null; current = current.subcommand()) {
            if (current.hasMatchedOption(JSON_OPTION) && current.subcommand() != null) {
                return current.commandSpec().name();
            }
        }
        return null;
    }

    private static int handleParameterException(CommandLine.ParameterException ex, OperatorContext context) {
        printUsageError(ex, context);
        return CommandLine.ExitCode.USAGE;
    }

    private static void printUsageError(CommandLine.ParameterException ex, OperatorContext context) {
        var writer = ex.getCommandLine().getErr();
        if (Usage.isDocument(ex)) {
            // The line asked for a document and a verb refused what stands beside --json: the
            // refusal is the error document, and the exit code stays the one of a wrong line.
            RefusalRenderer.renderJson(writer, context.locale(),
                                new OperatorRefusedException(TerminalSanitizer.sanitizeLine(ex.getMessage())));
            return;
        }
        var usage = UsageErrors.text(ex, context);
        var text = usage != null ? usage : unmatchedOrOwnText(ex, context);
        // A usage error is human text, and a run that printed no document is not a machine-readable
        // run: it gets the ASCII table even when its argv says --json. A refusal or a verb's own
        // error stays on the machine-readable stream untouched.
        var painted = OperatorStyle.paintByLeadingGlyph(text, OperatorStyle.of(context));
        writer.println(AsciiOutput.text(context.clientEnvironment().buildEnvironment(), painted));
        writer.flush();
    }

    private static String unmatchedOrOwnText(CommandLine.ParameterException ex, OperatorContext context) {
        return ex instanceof CommandLine.UnmatchedArgumentException uae && !uae.getUnmatched().isEmpty()
                            ? formatUnmatchedMessage(ex.getCommandLine(),
                            TerminalSanitizer.sanitizeLine(uae.getUnmatched().get(0)).strip(),
                            context.locale(), context)
                            : TerminalSanitizer.sanitizeLine(ex.getMessage());
    }

    private static String formatUnmatchedMessage(CommandLine cmd, String first, String locale,
                        OperatorContext context) {
        var console = context.isConsoleActive();
        var prefix = console ? "operator.cli.console." : "operator.cli.";
        if (cmd.getParent() == null) {
            if (!first.startsWith("-")) {
                return MessageCatalogue.format(locale, prefix + "unknown_verb", Map.of("verb", first));
            }
            return MessageCatalogue.format(locale, prefix + "unknown_option",
                                Map.of(OPTION, first, VERB, PROGRAM_NAME, "hint", PROGRAM_NAME));
        }
        var verb = commandPath(cmd);
        if (first.startsWith("-")) {
            return MessageCatalogue.format(locale, prefix + "unknown_option",
                                Map.of(OPTION, first, VERB, verb, "hint", PROGRAM_NAME + " " + verb));
        }
        return MessageCatalogue.format(locale, prefix + "unknown_argument",
                            Map.of("argument", first, "verb", verb, "hint", PROGRAM_NAME + " " + verb));
    }

    static String commandPath(CommandLine command) {
        var parts = new ArrayDeque<String>();
        for (var current = command; current != null && current.getParent() != null;
             current = current.getParent()) {
            parts.addFirst(current.getCommandName());
        }
        return String.join(" ", parts);
    }

    /**
     * @param refusal         the refusal of the operator checks
     * @param act             the name of the refused command
     * @param context         the process context
     * @param err             where the refusal goes
     * @param machineReadable whether the run prints one document
     * @return the exit code of the refusal
     */
    private static int renderOperatorChecks(OperatorSecurityException refusal, String act, OperatorContext context,
                        PrintWriter err, boolean machineReadable) {
        var message = TerminalSanitizer.sanitizeLine(refusal.getMessage());
        var refusalKey = refusal.refusalKey();
        if (machineReadable) {
            RefusalRenderer.renderJsonOperatorChecks(err, message);
        } else if (refusalKey != null) {
            var params = new LinkedHashMap<String, Object>(refusal.refusalParams());
            params.put("act", act);
            RefusalRenderer.renderParts(err, context.locale(), OperatorStyle.of(context, null), refusalKey, params);
        } else {
            err.println(OperatorStyle.refused(act + ": " + message));
            err.flush();
        }
        return refusal.exitCode();
    }

    private static int handleExecutionException(Exception exception, CommandLine command,
                        OperatorContext context, PrintWriter err, boolean machineReadable) {
        if (exception instanceof StartPrompt.StartLeftException left) {
            return left.exitCode();
        }
        if (exception instanceof UserInterruptException) {
            return StartPrompt.EXIT_INTERRUPTED;
        }
        if (exception instanceof StartPrompt.MissingInputException missing) {
            // A stop at a choice is no error: the line names what the run needs, as every dialogue
            // prints it, and the run is not finished (01-commands.adoc, Exit Codes).
            var out = command.getOut();
            out.println(MessageCatalogue.format(context.locale(), "operator.common.needs_choice",
                                Map.of(OPTION, TerminalSanitizer.sanitizeLine(missing.need()))));
            out.flush();
            return StartPrompt.EXIT_NOT_FINISHED;
        }
        if (exception instanceof OperatorSecurityException ose) {
            return renderOperatorChecks(ose, commandPath(command), context, err, machineReadable);
        }
        if (exception instanceof OperatorRefusedException ore) {
            if (machineReadable) {
                // A run whose argv asks for JSON answers every error as one document, so its error
                // stream carries no human sentence the caller would have to parse away.
                RefusalRenderer.renderJson(err, context.locale(), ore);
            } else {
                RefusalRenderer.render(err, context, ore);
            }
            err.flush();
            return ore.exitCode();
        }
        var message = TerminalSanitizer.sanitizeLine(exception.getMessage());
        if (machineReadable) {
            RefusalRenderer.renderJsonFault(err, message);
        } else {
            err.println(OperatorStyle.refused(command.getCommandName() + ": " + message));
            err.flush();
        }
        return EXIT_FAILURE;
    }

    private static void applyResourceBundle(CommandLine commandLine, ResourceBundle bundle) {
        commandLine.setResourceBundle(bundle);
        for (var sub : commandLine.getSubcommands().values()) {
            applyResourceBundle(sub, bundle);
        }
    }

    /** Creates the commands with the process context. */
    record Factory(OperatorContext context) implements CommandLine.IFactory {
        @Override
        public <K> K create(Class<K> type) throws Exception {
            try {
                var ctor = type.getDeclaredConstructor(OperatorContext.class);
                return ctor.newInstance(context);
            } catch (NoSuchMethodException _) {
                return CommandLine.defaultFactory().create(type);
            }
        }
    }
}
