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
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.Callable;
import org.jline.reader.EndOfFileException;
import org.jline.reader.LineReader;
import org.jline.reader.UserInterruptException;
import org.jline.terminal.Attributes;
import org.jline.terminal.Terminal;
import org.jline.utils.NonBlockingReader;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.MachineApiPaths;
import de.planmarshall.api.display.Display;
import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.http.HttpResponse;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.overview.FindKind;
import de.planmarshall.api.overview.FindMatch;
import de.planmarshall.api.overview.FindPage;
import de.planmarshall.api.overview.WorkLocation;
import de.planmarshall.operator.dialogue.ChoicePrompt;
import de.planmarshall.operator.dialogue.LineReaders;
import de.planmarshall.operator.dialogue.PromptKeys;
import de.planmarshall.operator.overview.OverviewFormatting;
import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.Style;
import de.planmarshall.operator.tui.TuiLayout;

import picocli.CommandLine.Command;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;
import picocli.CommandLine.Spec;

/**
 * {@code pm-operator find <text>}: goes to work by name (UC-PLN-8, CLI-UX-S-04).
 *
 * <p>The runtime answers {@code GET /api/v1/find?q=} with the matches of running and ended work,
 * grouped by kind in the order it serves them. The client searches nothing itself: it sends the
 * text it was given and shows what comes back — each match with its title, where it belongs
 * ({@code project › epic › plan}), and the command that opens it, ended work marked.
 *
 * <p>The verb is a read: it opens no act, so it runs without the operator checks. In a terminal the
 * matches are a choice, and selecting one opens it where it belongs — the plan view, the epic view,
 * the decision, the report, or the project. {@code --print} prints and exits.
 */
@Command(name = "find", description = "Goes to work by name: part of an id or a title, or a pull request number.")
@OperatorVerb
public final class FindCommand implements Callable<Integer> {

    /** The verb that opens a plan match. */
    static final String OPEN_PLAN = "plan";

    /** The verb that opens an epic match. */
    static final String OPEN_EPIC = "epic";

    /** The verb that opens a decision match. */
    static final String OPEN_DECISION = "answer";

    /** The verb whose sub-verb opens a report match. */
    static final String OPEN_REPORT = "reports";

    /** The sub-verb of {@link #OPEN_REPORT} that opens one report. */
    static final String OPEN_REPORT_VERB = "open";

    /** The verb that opens a project match. */
    static final String OPEN_PROJECT = "project";

    /** The word after which the parser reads every further word as an argument, never as a subcommand or an option. */
    private static final String END_OF_OPTIONS = "--";

    /** The key that leaves the console's find field with nothing sent. */
    private static final int ESCAPE = 27;

    /** {@code Ctrl+C} leaves the console's find field as {@code Esc} does. */
    private static final int INTERRUPT = 3;

    private static final int CARRIAGE_RETURN = '\r';

    private static final int LINE_FEED = '\n';

    private static final int BACKSPACE = 8;

    private static final int DELETE = 127;

    /** How long a character after an {@code ESC} is still taken as part of its sequence. */
    private static final long PEEK_MILLIS = 20;

    private static final String SEPARATOR = Glyphs.SEP;

    private static final String PATH_SEPARATOR = " " + Glyphs.CHEVRON + " ";

    /** The cells of the number and of the kind in front of a match's title. */
    private static final int NUMBER_COLUMNS = 3;
    private static final int KIND_COLUMNS = 12;

    /** The key prefix for the shared kind words in the catalogue. */
    private static final String KIND_KEY_PREFIX = "common.kind.";

    private final OperatorContext context;

    @Spec
    CommandSpec spec = CommandSpec.create();

    @Parameters(arity = "0..*",
                        paramLabel = "<text>", description = "Part of an id or a title, or a pull request number.")
    List<String> text = new ArrayList<>();

    @Option(names = "--print", description = "Prints the matches into the scrollback instead of choosing one.")
    boolean print;

    FindCommand(OperatorContext context) {
        this.context = Objects.requireNonNull(context, "context");
    }

    @Override
    public Integer call() throws IOException {
        var out = spec.commandLine().getOut();
        var locale = context.clientEnvironment().locale();
        var query = String.join(" ", text).strip();
        if (query.isEmpty()) {
            // The runtime refuses an empty text and the client never sends one; the operator gave a
            // caller error, not a finished read (01-commands.adoc#exit-codes).
            var err = spec.commandLine().getErr();
            err.println(MessageCatalogue.format(locale, "overview.find.no_text", Map.of()));
            err.flush();
            return 2;
        }
        return executeFind(context.runtime(true)::send, out, locale, query);
    }

    /**
     * Reads the matches of the text and shows them, then offers the choice a terminal takes.
     *
     * @param sender the runtime the request goes to
     * @param out    the writer the matches are printed to
     * @param locale the interface locale
     * @param query  the text to look for, never empty
     * @return the exit code
     * @throws IOException when the runtime or the terminal fails
     */
    Integer executeFind(RuntimeSender sender, PrintWriter out, String locale, String query) throws IOException {
        var response = sender.send(HttpRequest.get(findPath(query)));
        if (response.status() != 200) {
            throw new OperatorRefusedException("find " + query, response);
        }
        var page = FindPage.fromJson(response.bodyText());
        var chooses = chooses();
        printMatches(out, page, locale, chooses, query);
        out.flush();
        if (!chooses || page.matches().isEmpty()) {
            return 0;
        }
        return choose(page, locale, out);
    }

    /**
     * @param query the text to look for
     * @return the request path of the search, with the text as its query value
     */
    static String findPath(String query) {
        return MachineApiPaths.FIND + "?" + MachineApiPaths.QUERY_PARAM + "="
                            + OperatorUrlUtil.encodeQueryValue(query);
    }

    /**
     * @return {@code true} when the operator picks a match here: a terminal, and no {@code --print}
     */
    private boolean chooses() {
        return !print && context.isInteractiveTerminal();
    }

    private void printMatches(PrintWriter out, FindPage page, String locale, boolean numbered, String typed) {
        // The text the operator typed, never the runtime's echo: an echo can be absent or another
        // text, and the operator must see what was searched for.
        var style = OperatorStyle.of(context);
        var query = TerminalSanitizer.sanitizeLine(typed);
        if (page.matches().isEmpty()) {
            out.println(style.paint(Style.Role.MUTED,
                                MessageCatalogue.format(locale, "overview.find.empty", Map.of("text", query))));
            return;
        }
        out.println(style.paint(Style.Role.PLACE, MessageCatalogue.format(locale, "overview.find.title", Map.of())));
        out.println(style.paint(Style.Role.MUTED, MessageCatalogue.format(locale, "operator.find.header",
                            Map.of("text", query, "count", page.matches().size()))));
        var index = 0;
        for (var match : page.matches()) {
            index++;
            printMatch(out, match, locale, numbered ? String.valueOf(index) : "", style);
        }
    }

    private void printMatch(PrintWriter out, FindMatch match, String locale, String number, Style style) {
        var kind = kindOf(match.kind(), locale);
        var title = titleOfMatch(match, locale);
        var titleLine = titleLine(out, String.valueOf(number), kind, title);
        var kindRole = match.kind() == FindKind.DECISION ? Style.Role.ATTENTION : null;
        titleLine = OperatorStyle.highlight(titleLine, kind, kindRole, style, 0);
        titleLine = OperatorStyle.highlight(titleLine, title, Style.Role.PLACE, style, titleLine.lastIndexOf(title));
        out.println(titleLine);

        out.println(titleLine(out, "", "", paintDetails(match, locale, style)));
    }

    /** A row of the list: the number and the kind fill their columns as they are written. */
    private static String titleLine(PrintWriter out, String number, String kind, String text) {
        return "  " + AsciiOutput.pad(out, number, NUMBER_COLUMNS) + " " + AsciiOutput.pad(out, kind, KIND_COLUMNS) + " "
                            + text;
    }

    private static String paintDetails(FindMatch match, String locale, Style style) {
        var raw = details(match, locale);
        var outcome = match.outcome();
        if (outcome != null && !outcome.isBlank()) {
            var cleanOutcome = TerminalSanitizer.sanitizeLine(outcome);
            var role = OperatorStyle.stateRole(cleanOutcome);
            if (role != null) {
                var shown = TerminalSanitizer.sanitizeLine(
                                    MessageCatalogue.format(locale, "overview.ended.outcome",
                                                        Map.of("outcome", cleanOutcome)));
                var paintedOutcome = style.paint(role, shown);
                int idx = raw.indexOf(shown, locationOf(match, locale).length());
                if (idx >= 0) {
                    var before = raw.substring(0, idx);
                    var after = raw.substring(idx + shown.length());
                    return style.paint(Style.Role.MUTED, before) + paintedOutcome
                                        + style.paint(Style.Role.MUTED, after);
                }
            }
        }
        return style.paint(Style.Role.MUTED, raw);
    }

    /**
     * Renders the word of a match's kind from the catalogue the two clients share
     * ({@code common.kind.*}), so a German row says {@code Entscheidung} as the web app does.
     *
     * @param kind   the kind of the match
     * @param locale the interface locale
     * @return the word, or the wire value where the catalogue carries none
     */
    static String kindOf(FindKind kind, String locale) {
        return kindOf(kind.value(), locale);
    }

    static String kindOf(String wire, String locale) {
        var key = KIND_KEY_PREFIX + wire;
        var text = MessageCatalogue.format(locale, key, Map.of());
        return key.equals(text) ? wire : text;
    }

    /**
     * Renders a match's title as the display layer says: a blank or control-only title falls to the
     * catalogue's word for the unit, and to {@code unit.unknown} where the catalogue knows none, so
     * a row never carries an empty cell or a bare id.
     *
     * @param match  the match
     * @param locale the interface locale
     * @return the rendered, sanitized title
     */
    static String titleOfMatch(FindMatch match, String locale) {
        var safe = TerminalSanitizer.sanitizeLine(match.title());
        return TerminalSanitizer.sanitizeLine(Display.title(locale, safe, match.id()));
    }

    /**
     * Renders what stands beside a match's title: where it belongs, whether it ended, and the
     * command that opens it.
     *
     * @param match  the match
     * @param locale the interface locale
     * @return the rendered details
     */
    static String details(FindMatch match, String locale) {
        var details = new StringBuilder(locationOf(match, locale));
        appendWithSeparator(details, endedOf(match, locale));
        appendWithSeparator(details, MessageCatalogue.format(locale, "operator.find.open",
                            Map.of("command", TerminalSanitizer.sanitizeLine(openCommand(match)))));
        return details.toString();
    }

    private static void appendWithSeparator(StringBuilder details, String part) {
        if (part.isBlank()) {
            return;
        }
        if (!details.isEmpty()) {
            details.append(SEPARATOR);
        }
        details.append(part);
    }

    /**
     * Renders where a match belongs, as the path of the titles it sits under: a plan under its
     * project and epic, an epic under its project, a decision or a report under all three, a
     * project under nothing.
     *
     * @param match  the match
     * @param locale the interface locale
     * @return the rendered path, empty for a project
     */
    static String locationOf(FindMatch match, String locale) {
        var parts = switch (match.kind()) {
            case PLAN -> new WorkLocation[]{match.project(), match.epic()};
            case EPIC -> new WorkLocation[]{match.project()};
            case PROJECT -> new WorkLocation[0];
            case DECISION, REPORT -> new WorkLocation[]{match.project(), match.epic(), match.plan()};
        };
        var rendered = new ArrayList<String>();
        for (var part : parts) {
            if (part == null) {
                continue;
            }
            var title = titleOf(part, locale);
            if (!title.isBlank()) {
                rendered.add(title);
            }
        }
        return String.join(PATH_SEPARATOR, rendered);
    }

    private static String titleOf(WorkLocation location, String locale) {
        var title = location.title();
        if (title != null && !title.isBlank()) {
            return TerminalSanitizer.sanitizeLine(title);
        }
        // A location without a title renders through Display where the catalogue knows the unit, and
        // as nothing otherwise: the id alone never reaches the screen.
        var unitKey = "unit." + location.id();
        return MessageCatalogue.hasKey(locale, unitKey) ? Display.title(locale, null, location.id()) : "";
    }

    /**
     * @param match  the match
     * @param locale the interface locale
     * @return the word {@code ended} with the outcome, or an empty string for running work
     */
    static String endedOf(FindMatch match, String locale) {
        if (!match.ended()) {
            return "";
        }
        var ended = MessageCatalogue.format(locale, "overview.find.ended", Map.of());
        var outcome = match.outcome();
        if (outcome == null || outcome.isBlank()) {
            return ended;
        }
        return ended + SEPARATOR + MessageCatalogue.format(locale, "overview.ended.outcome",
                            Map.of("outcome", TerminalSanitizer.sanitizeLine(outcome)));
    }

    /**
     * @param match the match
     * @return the command that opens the match where it belongs
     */
    static String openCommand(FindMatch match) {
        return OverviewFormatting.commandLine(openWords(match));
    }

    private static List<String> openWords(FindMatch match) {
        var id = match.id();
        return switch (match.kind()) {
            case PLAN -> opening(OPEN_PLAN, PlanCommand.class, id);
            case EPIC -> opening(OPEN_EPIC, EpicCommand.class, id);
            case DECISION -> List.of(OPEN_DECISION, decisionAddress(match));
            case REPORT -> List.of(OPEN_REPORT, OPEN_REPORT_VERB, id);
            case PROJECT -> opening(OPEN_PROJECT, ProjectCommand.class, id);
        };
    }

    /**
     * The words that open an item by its id. Ids are free: one that equals a subcommand of its verb, or
     * begins with a dash, stands after {@code --}, so that the parser reads it as the id and never as
     * the subcommand or an option ({@code 01-commands.adoc}, {@code find}).
     */
    private static List<String> opening(String verb, Class<?> command, String id) {
        return id.startsWith("-") || subcommandNames(command).contains(id)
                            ? List.of(verb, END_OF_OPTIONS, id) : List.of(verb, id);
    }

    /** The names and aliases of a verb's subcommands, read from the declaration the parser reads. */
    private static Set<String> subcommandNames(Class<?> command) {
        var names = new HashSet<String>();
        var declared = command.getAnnotation(Command.class);
        for (var subcommand : declared == null ? new Class<?>[0] : declared.subcommands()) {
            var sub = subcommand.getAnnotation(Command.class);
            if (sub != null) {
                names.add(sub.name());
                names.addAll(List.of(sub.aliases()));
            }
        }
        return names;
    }

    /**
     * A decision's id is unique within its scope only. The plan or the epic that asked it is the scope; a
     * match that names neither does not say whether its project's setup or an entry asked, so its id stands
     * alone and {@code answer} names the candidates where several have it.
     */
    private static String decisionAddress(FindMatch match) {
        var scope = match.plan() != null ? match.plan() : match.epic();
        return scope == null ? match.id() : scope.id() + "/" + match.id();
    }

    /**
     * Offers the matches as a choice and opens the one selected.
     *
     * @param page   the page of matches
     * @param locale the interface locale
     * @param out    the writer the prompt is drawn to
     * @return the exit code of the opened view, {@code 0} when the operator leaves
     * @throws IOException when the terminal fails
     */
    private int choose(FindPage page, String locale, PrintWriter out) throws IOException {
        var matches = page.matches();
        var style = OperatorStyle.of(context);
        var keys = PromptKeys.of(locale).numbers(matches.size(),
                            MessageCatalogue.format(locale, "operator.find.pick", Map.of()));
        try (var lease = context.openTerminal()) {
            var reader = LineReaders.on(lease.terminal());
            while (true) {
                var line = readChoice(reader, AsciiOutput.text(context, keys.line(lease.terminal().getColumns())));
                if (line == null || ChoicePrompt.isLeave(locale, line)) {
                    return left(new StartPrompt.StartLeftException(), out, locale);
                }
                var selected = keys.match(line);
                if (selected != null) {
                    return open(matches.get(Integer.parseInt(selected) - 1), out, lease.terminal());
                }
                out.println(style.paint(Style.Role.ATTENTION, notChosen(keys, locale, line)));
                out.flush();
            }
        } catch (UserInterruptException _) {
            return left(new StartPrompt.InterruptException(), out, locale);
        }
    }

    private static int left(StartPrompt.StartLeftException left, PrintWriter out, String locale) {
        return left.leave(out, locale, MessageCatalogue.format(locale, "operator.dialogue.label.find", Map.of()));
    }

    /** What a line that opens nothing is answered with: the explanation, or the keys the choice takes. */
    private static String notChosen(PromptKeys keys, String locale, String line) {
        if ("?".equals(line)) {
            return MessageCatalogue.format(locale, "operator.find.explain", Map.of());
        }
        if (line.isEmpty()) {
            return MessageCatalogue.format(locale, "operator.dialogue.enter_no_default", Map.of());
        }
        return MessageCatalogue.format(locale, "operator.dialogue.not_offered",
                            Map.of("input", TerminalSanitizer.sanitizeLine(line), "offered", keys.offered()));
    }

    private static @Nullable String readChoice(LineReader reader, String prompt) {
        try {
            return reader.readLine(PromptKeys.drawn(prompt)).strip();
        } catch (EndOfFileException _) {
            return null;
        }
    }

    /**
     * Opens one match where it belongs, through the verb of its kind, on the terminal the choice
     * holds: the nested view reads the terminal the operator is already at, never a second one
     * ({@code 01-commands.adoc}, the full-screen hand-off).
     *
     * @param match    the match to open
     * @param out      the writer the view draws on
     * @param terminal the terminal the lease holds
     * @return the exit code of the view
     */
    private int open(FindMatch match, PrintWriter out, Terminal terminal) {
        context.useTerminal(terminal);
        try {
            return PmOperator.execute(context, out, out, openWords(match).toArray(String[]::new));
        } finally {
            try {
                context.clearTerminal(terminal);
            } catch (IllegalStateException _) {
                // The scope was already cleared.
            }
        }
    }

    /**
     * Reads one line for the console's {@code /} field. {@code Esc} and {@code Ctrl+C} leave it with
     * nothing sent, and {@code Enter} takes the text: the operator typed a name, not a command line,
     * so the field is read key by key rather than by the line editor.
     *
     * @param reader the console's line reader, whose terminal draws the field
     * @param prompt the drawn prompt
     * @return the typed text, or {@code null} when the operator left the field
     */
    static @Nullable String readField(LineReader reader, String prompt) {
        return readField(reader, System.getenv(), prompt);
    }

    static @Nullable String readField(LineReader reader, Map<String, String> environment, String prompt) {
        var terminal = reader.getTerminal();
        var previous = terminal.enterRawMode();
        // The field leaves on Ctrl+C, and a terminal that keeps ISIG turns it into a signal that
        // kills the console instead of reaching this reader: the interrupt is read as text here.
        // The current attributes are the raw ones, so the flag changes what the raw mode left.
        var raw = terminal.getAttributes();
        raw.setLocalFlag(Attributes.LocalFlag.ISIG, false);
        terminal.setAttributes(raw);
        try {
            terminal.writer().print(AsciiOutput.text(environment, prompt));
            terminal.writer().flush();
            return readKeyedText(terminal, environment);
        } finally {
            terminal.setAttributes(previous);
            terminal.flush();
        }
    }

    private static @Nullable String readKeyedText(Terminal terminal, Map<String, String> environment) {
        var chars = terminal.reader();
        var text = new StringBuilder();
        while (true) {
            var typed = readKey(chars);
            if (leavesField(typed)) {
                endField(terminal);
                return null;
            }
            if (acceptsText(typed)) {
                endField(terminal);
                return text.toString().strip();
            }
            if (erases(typed)) {
                eraseLast(terminal, environment, text);
            } else if (!Character.isISOControl(typed)) {
                text.append((char) typed);
                echo(terminal, environment, (char) typed);
            }
        }
    }

    /**
     * Reads one key. An {@code Esc} also drains what a longer sequence left behind: an arrow key or
     * an Alt combination sends more characters, and they would be read as typed text at the next
     * prompt.
     *
     * @param chars the terminal's characters
     * @return the key, or {@code -1} when the stream ended or failed
     */
    private static int readKey(NonBlockingReader chars) {
        int typed;
        try {
            typed = chars.read();
        } catch (IOException _) {
            return -1;
        }
        if (typed == ESCAPE) {
            discardPending(chars);
        }
        return typed;
    }

    private static boolean leavesField(int typed) {
        return typed < 0 || typed == ESCAPE || typed == INTERRUPT;
    }

    private static boolean acceptsText(int typed) {
        return typed == CARRIAGE_RETURN || typed == LINE_FEED;
    }

    private static boolean erases(int typed) {
        return typed == BACKSPACE || typed == DELETE;
    }

    private static void echo(Terminal terminal, Map<String, String> environment, char typed) {
        terminal.writer().print(AsciiOutput.text(environment, String.valueOf(typed)));
        terminal.writer().flush();
    }

    private static void eraseLast(Terminal terminal, Map<String, String> environment, StringBuilder text) {
        var chars = removeLastCodePoint(text, environment);
        if (chars == 0) {
            return;
        }
        terminal.writer().print("\b \b".repeat(chars));
        terminal.writer().flush();
    }

    /**
     * Removes the last code point of the field's text, never half of a supplementary character:
     * deleting one UTF-16 unit of a surrogate pair would leave a lone surrogate in the text the
     * search is sent.
     *
     * @param text the field's text
     * @return the number of terminal cells the character occupied (a supplementary character can
     *         be narrower than its two UTF-16 units), {@code 0} for an empty text
     */
    static int removeLastCodePoint(StringBuilder text) {
        return removeLastCodePoint(text, Map.of("LANG", "en_US.UTF-8"));
    }

    static int removeLastCodePoint(StringBuilder text, Map<String, String> environment) {
        if (text.isEmpty()) {
            return 0;
        }
        var codePoint = text.codePointBefore(text.length());
        var chars = Character.charCount(codePoint);
        text.delete(text.length() - chars, text.length());
        var emitted = AsciiOutput.text(environment, new String(Character.toChars(codePoint)));
        return TuiLayout.displayWidth(emitted);
    }

    private static void endField(Terminal terminal) {
        terminal.writer().println();
        terminal.writer().flush();
    }

    /**
     * Drops what a terminal sequence left behind after its {@code ESC}: an arrow key or an Alt
     * combination sends more characters, and they would be read as typed text at the next prompt.
     *
     * @param chars the terminal's characters
     */
    private static void discardPending(NonBlockingReader chars) {
        try {
            var pending = chars.peek(PEEK_MILLIS);
            while (pending >= 0) {
                pending = discardOne(chars);
            }
        } catch (IOException _) {
            // Nothing more to discard: the field leaves as it is.
        }
    }

    private static int discardOne(NonBlockingReader chars) throws IOException {
        var discarded = chars.read();
        return discarded < 0 ? -1 : chars.peek(PEEK_MILLIS);
    }

    /** The runtime the request goes to, so a case can hand one in. */
    @FunctionalInterface
    interface RuntimeSender {
        HttpResponse send(HttpRequest request) throws IOException;
    }
}
