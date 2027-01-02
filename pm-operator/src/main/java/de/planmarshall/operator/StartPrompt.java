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
import java.util.Map;
import java.util.Objects;
import org.jline.reader.EndOfFileException;
import org.jline.reader.LineReader;
import org.jline.reader.UserInterruptException;
import org.jline.terminal.Terminal;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.operator.dialogue.ChoicePrompt;
import de.planmarshall.operator.dialogue.LineReaders;
import de.planmarshall.operator.dialogue.PromptKeys;
import de.planmarshall.operator.dialogue.PromptWrap;
import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.Style;

/**
 * The input and output surface of the starting dialogue: every line the operator reads comes from
 * the message catalogue, and the one terminal of the context supplies the answers.
 * <p>
 * With {@code --no-input} nothing is read: a question that has no answer among the arguments stops
 * the run with {@link MissingInputException}, which names the state and what it needs.
 */
public final class StartPrompt {

    private static final String STATE = "state";

    /** The suffix after every question, as the terminal client draws it. */
    public static final String SUFFIX = "   " + Glyphs.CHEVRON + " ";

    /** The exit code of a run the operator interrupted with {@code Ctrl+C}. */
    public static final int EXIT_INTERRUPTED = 130;

    /** The operator left a choice before its done state ({@code q}): exit code 3. */
    public static final int EXIT_NOT_FINISHED = 3;
    private static final String HELP = "?";
    private static final String EMPTY = "";

    private final OperatorContext context;
    private final Style style;
    private final PrintWriter out;
    private final PrintWriter err;
    private final String locale;
    private final boolean noInput;
    private @Nullable LineReader reader;
    private boolean quietLeave;

    /**
     * A prompt with one stream: a console or a view shows its refusals where it shows everything
     * else.
     *
     * @param context the operator context
     * @param out     the output of the verb
     * @param locale  the interface locale
     * @param noInput whether the verb may ask nothing
     */
    public StartPrompt(OperatorContext context, PrintWriter out, String locale, boolean noInput) {
        this(context, out, out, locale, noInput);
    }

    /**
     * A prompt of a verb run as one shell command: the refusals that end it go to its standard error
     * ({@code 03-dialogues.adoc#refusals}), everything else to its standard output.
     *
     * @param context the operator context
     * @param out     the output of the verb
     * @param err     the error output of the verb, which carries the refusals that end it
     * @param locale  the interface locale
     * @param noInput whether the verb may ask nothing
     */
    public StartPrompt(OperatorContext context, PrintWriter out, PrintWriter err, String locale,
                        boolean noInput) {
        this.context = Objects.requireNonNull(context, "context");
        this.style = OperatorStyle.of(context);
        // A writer that is not yet the printed one wraps at the context's width (the lent terminal,
        // else the measured one, else COLUMNS): a shell exports no COLUMNS.
        this.out = AsciiOutput.of(Objects.requireNonNull(out, "out"), context.environment(),
                            context::printedColumns);
        this.err = AsciiOutput.of(Objects.requireNonNull(err, "err"), context.environment(),
                            context::printedColumns);
        this.locale = Objects.requireNonNull(locale, "locale");
        this.noInput = noInput;
    }

    /**
     * @return the colour roles and weights the terminal allows
     */
    public Style style() {
        return style;
    }

    /**
     * @return the interface locale
     */
    public String locale() {
        return locale;
    }

    /**
     * @return the writer of the dialogue
     */
    public PrintWriter out() {
        return out;
    }

    /**
     * @return the writer of the refusals that end the dialogue; the same as {@link #out()} where the
     *         prompt has one stream
     */
    public PrintWriter err() {
        return err;
    }

    /**
     * @return {@code true} if the verb may ask
     */
    public boolean asks() {
        return !noInput;
    }

    /**
     * Prints a catalogue line.
     *
     * @param key  the message key
     * @param args the arguments
     */
    void line(String key, Map<String, ?> args) {
        out.println(OperatorStyle.paintByLeadingGlyph(fitted(MessageCatalogue.format(locale, key, args)), style));
        out.flush();
    }

    /**
     * Prints a catalogue line in a design role.
     *
     * @param role the role
     * @param key  the message key
     * @param args the arguments
     */
    void line(Style.Role role, String key, Map<String, ?> args) {
        out.println(style.paint(role, fitted(MessageCatalogue.format(locale, key, args))));
        out.flush();
    }

    /**
     * Prints a line that is already rendered from the catalogue.
     *
     * @param text the line
     */
    void raw(String text) {
        out.println(OperatorStyle.paintByLeadingGlyph(fitted(text), style));
        out.flush();
    }

    /**
     * Prints an already rendered line in a design role.
     *
     * @param role the role
     * @param text the line
     */
    void raw(Style.Role role, String text) {
        out.println(style.paint(role, fitted(text)));
        out.flush();
    }

    /**
     * Opens the terminal of a dialogue that prints a page before its first question, so that the page
     * is broken at the terminal's width as every later one is. A run that may ask nothing opens none.
     */
    void fitPages() {
        if (asks()) {
            reader();
        }
    }

    /**
     * A line broken between its words at the width of the terminal it is read on. Without an open
     * terminal, as in a script or a pipe, a line stays one line.
     */
    String fitted(String text) {
        var open = reader;
        var columns = open != null ? open.getTerminal().getColumns() : 0;
        return columns > 0 ? PromptWrap.betweenWords(ascii(text), columns) : text;
    }

    /**
     * Says what a run that may ask nothing still needs: the option that answers the question
     * ({@code 03-dialogues.adoc#no-input}), or, where no option does, that the dialogue has to ask.
     *
     * @param missing what stopped the run
     * @param label   the human label of the dialogue
     * @return the exit code
     */
    int needsChoice(MissingInputException missing, String label) {
        if (missing.need().startsWith("--") || missing.need().startsWith("<") || missing.need().contains("|")) {
            line(Style.Role.ATTENTION, "operator.common.needs_choice", Map.of("option", missing.need()));
        } else {
            line(Style.Role.ATTENTION, "operator.actions.stopped", Map.of(STATE, label));
        }
        return EXIT_NOT_FINISHED;
    }

    /**
     * @param role the role
     * @param text the text to paint
     * @return the painted text
     */
    String paint(Style.Role role, String text) {
        return style.paint(role, text);
    }

    /**
     * Prints a catalogue line of a refusal that ends the dialogue, on the error writer.
     *
     * @param key  the message key
     * @param args the arguments
     */
    void refusalLine(String key, Map<String, ?> args) {
        refusalRaw(MessageCatalogue.format(locale, key, args));
    }

    /**
     * Prints an already rendered line of a refusal that ends the dialogue, on the error writer: the
     * {@code ✗} line with its mark, in the danger role; a {@code →} line below it carries its fix and
     * no colour ({@code 03-dialogues.adoc#refusals}).
     *
     * @param text the line
     */
    void refusalRaw(String text) {
        var fix = text.stripLeading().startsWith(Glyphs.ARROW_RIGHT);
        err.println(fix ? text : style.paint(Style.Role.DANGER, OperatorStyle.refused(text)));
        err.flush();
    }

    /**
     * Prints a line above the prompt being written, through the reader the dialogue asks with, so a
     * line that arrives while the operator types does not overwrite it.
     *
     * @param text the line
     */
    void above(String text) {
        reader().printAbove(AsciiOutput.text(context, text));
    }

    /**
     * @param text a line to render
     * @return the text converted for ASCII terminals when {@link OperatorContext} is non-UTF-8
     */
    public String ascii(String text) {
        return AsciiOutput.text(context, text);
    }

    /**
     * Prints an empty line.
     */
    void blank() {
        out.println();
        out.flush();
    }

    /**
     * Asks the operator a question of the catalogue.
     *
     * @param key       the message key of the question
     * @param args      the arguments of the question
     * @param state     the state id, named when {@code --no-input} stops the run
     * @param need      what the state needs, named when {@code --no-input} stops the run
     * @param entryId   the entry, named when {@code --no-input} stops the run
     * @return the trimmed answer, possibly empty
     * @throws MissingInputException with {@code --no-input}
     */
    String ask(String key, Map<String, ?> args, String state, String need, @Nullable String entryId) {
        requireAsk(state, need, entryId);
        var lineReader = reader();
        var question = MessageCatalogue.format(locale, key, args);
        return read(lineReader, asked(question), null);
    }

    /**
     * Asks a prompt by its keys until one of them is typed ({@code 03-dialogues.adoc#keys}): {@code ?}
     * explains, an input that is not offered is answered with the keys that are, and nothing is sent for
     * either; the leave key leaves.
     *
     * @param keys        the keys the prompt draws and takes
     * @param state       the state id
     * @param need        what the state needs
     * @param entryId     the entry
     * @param explanation what {@code ?} prints, or {@code null} where the keys say it all
     * @return the key as {@link PromptKeys#match(String)} answers it, or the line where the prompt takes
     *         another form beside its keys
     * @throws StartLeftException when the operator left
     */
    String askKeys(PromptKeys keys, String state, String need, @Nullable String entryId,
                        @Nullable String explanation) {
        requireAsk(state, need, entryId);
        var lineReader = reader();
        while (true) {
            var answer = read(lineReader, ascii(PromptWrap.weighted(keys.line(lineReader.getTerminal().getColumns()), style)), null);
            var matched = keys.match(answer);
            if (matched != null) {
                return matched;
            }
            if (keys.leaves(answer)) {
                throw new StartLeftException();
            }
            var itemHelp = keys.explainItem(answer);
            if (HELP.equals(answer)) {
                raw(Style.Role.MUTED, explanation != null ? explanation
                                    : MessageCatalogue.format(locale, "operator.dialogue.no_explanation", Map.of()));
            } else if (itemHelp != null) {
                // Each line for itself: a script and its digest stand on lines of their own, and no line can
                // bring a line end or a control character into another.
                itemHelp.lines().map(TerminalSanitizer::sanitizeLine).forEach(line -> raw(Style.Role.MUTED, line));
            } else if (keys.accepts(answer)) {
                return answer;
            } else if (keys.refusal() instanceof String refusal) {
                raw(Style.Role.ATTENTION, refusal);
            } else if (answer.isEmpty()) {
                line(Style.Role.ATTENTION, "operator.dialogue.enter_no_default", Map.of());
            } else {
                line(Style.Role.ATTENTION, "operator.dialogue.not_offered",
                                    Map.of("input", OutputSafety.stripControlSequences(answer), "offered", keys.offered()));
            }
        }
    }

    /** Leaves the line about leaving to the caller, which has sent an act and says what stays. */
    void leaveQuietly() {
        quietLeave = true;
    }

    /** @return whether the prompts of this run leave the line about leaving to the caller */
    public boolean leavesQuietly() {
        return quietLeave;
    }

    /**
     * Asks as {@link #askKeys} does, for a verb that asks one question and has no dialogue of its own: where
     * the question is left, it says so here, and the verb ends with the exit code of the exception.
     *
     * @param keys        the keys the prompt draws and takes
     * @param label       the key of the catalogue that names what was asked
     * @param explanation what {@code ?} prints
     * @return the key, or the line of the other form the prompt takes
     * @throws StartLeftException when the operator left; its line is printed
     */
    String askOnce(PromptKeys keys, String label, String explanation) {
        return askOnce(keys, label, explanation, false);
    }

    /**
     * Asks as {@link #askOnce(PromptKeys, String, String)} does, in a run that may have carried something
     * out before this question: the line of leaving then says only that it was left.
     *
     * @param keys        the prompt and the keys it offers
     * @param label       the key of the catalogue that names what was asked
     * @param explanation what {@code ?} prints
     * @param done        whether the run carried something out before this question
     * @return the key, or the line of the other form the prompt takes
     * @throws StartLeftException when the operator left; its line is printed
     */
    String askOnce(PromptKeys keys, String label, String explanation, boolean done) {
        var named = MessageCatalogue.format(locale, label, Map.of());
        try {
            return askKeys(keys, named, named, null, explanation);
        } catch (InterruptException interrupt) {
            if (done) {
                interrupt.leaveWith(out, MessageCatalogue.format(locale, "operator.dialogue.left_done", Map.of(STATE, named)));
                throw new InterruptException(true);
            }
            throw InterruptException.announcedAt(out, locale, label);
        } catch (StartLeftException left) {
            if (done) {
                left.leaveWith(out, MessageCatalogue.format(locale, "operator.dialogue.left_done", Map.of(STATE, named)));
            } else {
                left.leave(out, locale, named);
            }
            throw new StartLeftException(true);
        }
    }

    /**
     * Asks as {@link #askOnce} does, at a list the run came back to after one of its entries was done:
     * leaving it then owes nothing, so the line says only that it was left.
     *
     * @param keys        the prompt and the keys it offers
     * @param label       the key of the catalogue that names what was asked
     * @param explanation what {@code ?} prints
     * @return the key, or {@code null} when the operator left the list; the line is printed
     */
    @Nullable
    String askAgain(PromptKeys keys, String label, String explanation) {
        try {
            return askOnce(keys, label, explanation, true);
        } catch (InterruptException interrupt) {
            throw interrupt;
        } catch (StartLeftException _) {
            return null;
        }
    }

    /**
     * Asks a question whose text is already rendered.
     *
     * @param question the question
     * @param state    the state id
     * @param need     what the state needs
     * @param entryId  the entry
     * @return the trimmed answer
     */
    String askRaw(String question, String state, String need, @Nullable String entryId) {
        requireAsk(state, need, entryId);
        var lineReader = reader();
        return read(lineReader, asked(question), null);
    }

    /**
     * Asks with a prompt that already carries its own terminator, such as the chat's {@code you ›}.
     *
     * @param rendered the rendered prompt
     * @param state    the state id
     * @param need     what the state needs
     * @param entryId  the entry
     * @return the trimmed answer
     */
    String askInline(String rendered, String state, String need, @Nullable String entryId) {
        return askInline(rendered, state, need, entryId, null);
    }

    /**
     * Prints {@code rendered} and reads one trimmed line, optionally prefilling the editor
     * buffer with a line held from an earlier prompt.
     *
     * @param rendered the prompt text
     * @param state    the state id
     * @param need     what the state needs
     * @param entryId  the entry
     * @param prefill  optional initial line buffer, or {@code null}
     * @return the trimmed line
     */
    String askInline(String rendered, String state, String need, @Nullable String entryId,
                        @Nullable String prefill) {
        requireAsk(state, need, entryId);
        var lineReader = reader();
        return read(lineReader, ascii(rendered), prefill);
    }

    /**
     * Asks with a prompt that already carries its own terminator, such as the chat's {@code you ›},
     * and returns the line as the operator typed it: the chat compares its first line untrimmed, so
     * that a reserved word typed with a leading space stays a message.
     *
     * @param rendered the rendered prompt
     * @param state    the state id
     * @param need     what the state needs
     * @param entryId  the entry
     * @param prefill  optional initial line buffer, or {@code null}
     * @return the line, untrimmed
     */
    String askInlineRaw(String rendered, String state, String need, @Nullable String entryId,
                        @Nullable String prefill) {
        requireAsk(state, need, entryId);
        var lineReader = reader();
        return readRaw(lineReader, ascii(rendered), prefill);
    }

    /**
     * Asks for the operator's own words in one line: the prompt names the leave key and {@code ?} beside
     * its label, the leave key leaves and {@code ?} explains and asks again.
     *
     * @param label       what is asked
     * @param state       the state id
     * @param need        what the state needs
     * @param entryId     the entry
     * @param explanation what {@code ?} prints, or {@code null} where the label says it all
     * @return the trimmed answer, empty where Enter was typed alone
     * @throws StartLeftException when the operator left
     */
    String askField(String label, String state, String need, @Nullable String entryId,
                        @Nullable String explanation) {
        return askField(label, state, need, entryId, explanation, null);
    }

    /**
     * Asks for the operator's own words in one line, at a field where an empty line is an answer of its
     * own: the prompt then says what {@code Enter} does, as every prompt that takes it.
     *
     * @param label       what is asked
     * @param state       the state id
     * @param need        what the state needs
     * @param entryId     the entry
     * @param explanation what {@code ?} prints, or {@code null} where the label says it all
     * @param enter       what {@code Enter} alone does, or {@code null} where it does nothing
     * @return the trimmed answer, empty where Enter was typed alone
     * @throws StartLeftException when the operator left
     */
    String askField(String label, String state, String need, @Nullable String entryId,
                        @Nullable String explanation, @Nullable String enter) {
        while (true) {
            requireAsk(state, need, entryId);
            var lineReader = reader();
            var line = fieldLine(enter == null ? label : label + PromptWrap.SEPARATOR + enter + "? [Enter]");
            // Wrapped between its keys at the width of the terminal that reads it, never inside one.
            // The mark stands behind the last row; a terminal that names no width leaves none here either.
            var answer = read(lineReader, asked(PromptWrap.betweenKeys(line,
                                lineReader.getTerminal().getColumns() - SUFFIX.length())), null);
            if (ChoicePrompt.isLeave(locale, answer)) {
                throw new StartLeftException();
            }
            if (!HELP.equals(answer)) {
                return answer;
            }
            raw(Style.Role.MUTED, explanation != null ? explanation
                                : MessageCatalogue.format(locale, "operator.dialogue.field_explain", Map.of()));
        }
    }

    /**
     * @param label what is asked
     * @return the prompt of a line of the operator's own words, with the leave key and {@code ?}
     */
    String fieldLine(String label) {
        return String.join(PromptWrap.SEPARATOR, label, ChoicePrompt.leaveKey(locale) + ") "
                            + MessageCatalogue.format(locale, "operator.dialogue.leave", Map.of()), HELP);
    }

    /**
     * Asks for a reason, which an acceptance records, until one is given.
     *
     * @param state   the state id
     * @param need    what the state needs
     * @param entryId the entry
     * @return the reason
     */
    String askReason(String state, String need, @Nullable String entryId) {
        while (true) {
            var reason = askField(MessageCatalogue.format(locale, "start.source.reason", Map.of()), state, need,
                                entryId, null);
            if (!reason.isEmpty()) {
                return reason;
            }
            line(Style.Role.ATTENTION, "operator.actions.end.reason_required", Map.of());
        }
    }

    /**
     * @param state   the state id
     * @param need    what the state needs
     * @param entryId the entry
     * @throws MissingInputException always
     */
    static void missing(String state, String need, @Nullable String entryId) {
        throw new MissingInputException(state, need, entryId);
    }

    private void requireAsk(String state, String need, @Nullable String entryId) {
        if (noInput) {
            missing(state, need, entryId);
        }
    }

    private String asked(String question) {
        // What Enter does carries the weight, and a question without such an act is the act itself.
        var weighted = question.contains("[Enter]") || question.contains(PromptWrap.SEPARATOR)
                            ? PromptWrap.weighted(question, style) : style.paint(Style.Role.PLACE, question);
        return ascii((question.isEmpty() ? "" : weighted) + SUFFIX);
    }

    /**
     * Reads one line and trims it. The reader is handed in so the caller opens it — and answers
     * JLine's terminal probe — before it draws its question, never after the operator started typing.
     *
     * @param reader  the open line reader
     * @param prompt  the prompt the reader draws
     * @param prefill optional initial line buffer, or {@code null}
     * @return the trimmed answer
     */
    private String read(LineReader reader, String prompt, @Nullable String prefill) {
        return readRaw(reader, prompt, prefill).trim();
    }

    /**
     * Reads one line with the prompt drawn by the reader itself, so a redraw keeps it, and with an
     * optional buffer the editor shows before the first key.
     *
     * @param reader   the open line reader
     * @param prompt   the prompt the reader draws
     * @param prefill  optional initial line buffer, or {@code null}
     * @return the line, untrimmed
     */
    private String readRaw(LineReader reader, String prompt, @Nullable String prefill) {
        // A pasted text of several lines is one line to the editor: each of its lines stands behind the dialogue's mark.
        reader.setVariable(LineReader.SECONDARY_PROMPT_PATTERN, ascii(SUFFIX));
        try {
            var line = prefill != null && !prefill.isEmpty()
                                ? reader.readLine(PromptKeys.drawn(prompt), null, (Character) null, prefill)
                                : reader.readLine(PromptKeys.drawn(prompt));
            return Objects.requireNonNullElse(line, EMPTY);
        } catch (UserInterruptException _) {
            throw new InterruptException();
        } catch (EndOfFileException _) {
            throw new StartLeftException();
        }
    }

    /**
     * A prompt that reads through a reader a caller already opened, so one dialogue hands its terminal
     * to another without building a second reader over it (the decision's chat, which runs inside the
     * answer dialogue).
     *
     * @param context the operator context
     * @param out     the output of the verb
     * @param reader  the caller's line reader
     * @param locale  the interface locale
     * @return the prompt
     */
    static StartPrompt sharing(OperatorContext context, PrintWriter out, LineReader reader, String locale) {
        var prompt = new StartPrompt(context, out, out, locale, false);
        prompt.reader = Objects.requireNonNull(reader, "reader");
        return prompt;
    }

    /**
     * @param context  the operator context
     * @param out      the output of the verb
     * @param terminal the terminal the verb holds
     * @param locale   the interface locale
     * @return the prompt of a verb on that terminal
     */
    static StartPrompt on(OperatorContext context, PrintWriter out, Terminal terminal, String locale) {
        return sharing(context, out, LineReaders.on(terminal), locale);
    }

    /** @return whether the verb may ask nothing ({@code --no-input}) */
    public boolean noInput() {
        return noInput;
    }

    /**
     * The line reader the dialogue draws on. A console or a view lends its terminal, so the reader
     * is built on it; a direct verb has no scope, and the terminal it opens is the process's own for
     * the rest of the run — it is not closed here, because the only owner is the process, which
     * closes it when it exits. (PLAN-94 D5(b): recorded decision — a close would need an ownership
     * hook the dialogue does not have, and the process is short-lived by construction.)
     *
     * @return the reader over the terminal this dialogue draws on
     */
    public LineReader reader() {
        synchronized (this) {
            if (reader == null) {
                try {
                    reader = LineReaders.on(context.createTerminal());
                } catch (IOException e) {
                    throw new IllegalStateException(MessageCatalogue.format(locale, "operator.dialogue.no_terminal",
                                        Map.of("reason", OutputSafety.stripControlSequences(OperatorRefusedException.screenText(e, locale)))), e);
                }
            }
            return reader;
        }
    }

    /**
     * The run stopped because the operator left the dialogue ({@code q} or the end of the input). Every
     * dialogue ends such a run with {@link #leave(PrintWriter, String, String)}: one line and one exit
     * code ({@code doc/design/terminal-client/01-commands.adoc#exit-codes}).
     */
    public static class StartLeftException extends RuntimeException {
        private static final long serialVersionUID = 1L;

        private final boolean announced;

        public StartLeftException() {
            this(false);
        }

        /**
         * @param announced whether the prompt that was left already said where it stopped
         */
        public StartLeftException(boolean announced) {
            super();
            this.announced = announced;
        }

        /**
         * @return the exit code of a run that was left this way
         */
        public int exitCode() {
            return EXIT_NOT_FINISHED;
        }

        /**
         * Says where the dialogue stopped and that nothing was sent ({@code 03-dialogues.adoc#keys}),
         * unless the prompt that was left said it.
         *
         * @param out    the output of the dialogue
         * @param locale the interface locale
         * @param label  the human label of the dialogue
         * @return the exit code
         */
        int leave(PrintWriter out, String locale, String label) {
            return leaveWith(out, MessageCatalogue.format(locale, "operator.dialogue.left", Map.of(STATE, label)));
        }

        /**
         * @param out  the output of the dialogue
         * @param line the rendered line that says where the dialogue stopped
         * @return the exit code
         */
        int leaveWith(PrintWriter out, String line) {
            if (!announced) {
                out.println(line);
                out.flush();
            }
            return exitCode();
        }
    }

    /**
     * The operator interrupted the run with {@code Ctrl+C}, which the exit-code table of the terminal
     * client gives {@link #EXIT_INTERRUPTED}.
     */
    public static final class InterruptException extends StartLeftException {
        private static final long serialVersionUID = 1L;

        public InterruptException() {
            this(false);
        }

        /**
         * @param announced whether the prompt that was interrupted already said where it stopped
         */
        public InterruptException(boolean announced) {
            super(announced);
        }

        @Override
        public int exitCode() {
            return EXIT_INTERRUPTED;
        }

        /**
         * The interrupt of a verb that asks one question and has no dialogue of its own: it says where
         * it stopped here, and its callers only pass the exit code on.
         *
         * @param out    the output of the verb
         * @param locale the interface locale
         * @param label  the key of the catalogue that names what was asked
         * @return the interrupt to throw
         */
        static InterruptException announcedAt(PrintWriter out, String locale, String label) {
            var interrupt = new InterruptException();
            interrupt.leave(out, locale, MessageCatalogue.format(locale, label, Map.of()));
            return new InterruptException(true);
        }
    }

    /** The run stopped because {@code --no-input} met a state that needs the operator. */
    public static final class MissingInputException extends RuntimeException {

        private static final long serialVersionUID = 1L;
        private final String state;
        private final String need;
        private final @Nullable String entryId;

        public MissingInputException(String state, String need, @Nullable String entryId) {
            super(state + " needs " + need);
            this.state = state;
            this.need = need;
            this.entryId = entryId;
        }

        public String state() {
            return state;
        }

        public String need() {
            return need;
        }

        public @Nullable String entryId() {
            return entryId;
        }
    }
}
