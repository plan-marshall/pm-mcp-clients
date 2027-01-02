/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator.dialogue;

import java.io.BufferedReader;
import java.io.IOError;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.IntFunction;
import org.jline.reader.EndOfFileException;
import org.jline.reader.LineReader;
import org.jline.reader.UserInterruptException;
import org.jline.terminal.Attributes;
import org.jline.terminal.Terminal;
import org.jline.utils.NonBlockingReader;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.operator.AsciiOutput;
import de.planmarshall.operator.OperatorRefusedException;
import de.planmarshall.operator.OutputSafety;
import de.planmarshall.operator.SecretReader;
import de.planmarshall.operator.StartPrompt;
import de.planmarshall.operator.TypedAhead;
import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.Style;
import de.planmarshall.operator.tui.TuiLayout;

/**
 * Strict choice prompt for terminal dialogues ({@code CLI-UC-P-02}).
 *
 * <p>Enforces strict selection rules:
 * <ul>
 *   <li>Options can be chosen by key, 1-based number, or range (in multi-choice mode)</li>
 *   <li>Enter takes the preselection only where declared; otherwise it re-asks and never falls through</li>
 *   <li>{@code ?} is offered by every prompt: it prints the dialogue explanation, or the keys where none
 *       was declared; {@code ?n} prints the explanation of item n</li>
 *   <li>{@code q} (or German {@code v}) leaves with {@code "Left <state>. Nothing was sent."}</li>
 *   <li>A declared keep key ({@code k}, German {@code b}) keeps the current state: it leaves like
 *       {@code q} and prints nothing, because the act was offered as a button and not abandoned</li>
 *   <li>Unknown input re-asks with offered keys; never falls through to a default</li>
 *   <li>Consent and irreversible acts have no Enter default (re-prompts with {@code "Type y or n."})</li>
 *   <li>Options with consequences render in an aligned two-column layout with {@code ←} on preselection</li>
 *   <li>A keyed prompt ({@link #keyed()}) draws its choices as one bar of {@code key) label} parts,
 *       matched by key alone; the edit action bar of {@code 19-actions.adoc} and the cleanup
 *       decision of {@code 26-cleanup.adoc} are its shape</li>
 * </ul>
 */
public final class ChoicePrompt {

    /** The operator kept the current state: the dialogue left without sending and without a line. */
    public static final class KeepException extends RuntimeException {
        private static final long serialVersionUID = 1L;

        public KeepException() {
            super();
        }
    }

    /** The line that asks for the explanation. */
    private static final String EXPLAIN = "?";
    private static final String PRESELECT_ARROW = " " + Glyphs.ARROW_LEFT;
    private static final String NO_DEFAULT_KEY = "operator.dialogue.enter_no_default";
    private static final String KEY = "key";
    private static final String LABEL = "label";
    private static final int INTERRUPT_KEY = 3;
    private static final int END_KEY = 4;
    private static final int ESCAPE_KEY = 0x1b;
    private static final String NEED_CONSENT = "consent";
    private static final String NEED_ANSWER = "answer";
    private static final String KEYED_GAP = "   ";
    private static final int MAX_ROW = 80;
    private static final int MIN_CONSEQUENCE_COLUMN = 20;
    static final long CANCEL_POLL_TIMEOUT_MILLIS = 10L;

    /**
     * One option in a choice prompt.
     *
     * @param key         the option key or identifier
     * @param label       the human-readable option label
     * @param consequence what happens if this option is chosen (optional)
     * @param explanation the detailed explanation for {@code ?n} (optional)
     * @param preselected whether this option is taken on Enter
     */
    public record Choice(
    String key,
    String label,
    @Nullable String consequence,
    @Nullable String explanation,
    boolean preselected
    ) {
        public Choice {
            Objects.requireNonNull(key, KEY);
            Objects.requireNonNull(label, LABEL);
        }

        public static Choice of(String key, String label) {
            return new Choice(key, label, null, null, false);
        }
    }

    @FunctionalInterface
    interface LineInput {
        @Nullable
        String readLine(String prompt) throws IOException;
    }

    /**
     * One choice of a state dialogue, as the state's prompt renders it.
     *
     * @param id          the link id the runtime reports
     * @param label       the label the catalogue gives the link
     * @param key         the letter key the catalogue gives the link's relation, or {@code null}
     * @param preselected whether Enter takes this link
     */
    public record StateChoice(String id, String label, @Nullable String key, boolean preselected) {
        public StateChoice {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(label, LABEL);
        }
    }

    private final LineInput input;
    private final PrintWriter out;
    private final String locale;
    private final String stateId;
    private final @Nullable BufferedReader buffered;
    private final List<Choice> choices = new ArrayList<>();
    private @Nullable String option;
    private Style style = Style.forProcess();
    private @Nullable StartPrompt startPrompt;
    private @Nullable LineReader reader;

    private @Nullable String title;
    private Style.Role titleRole = Style.Role.PLACE;
    private @Nullable String explanation;
    private @Nullable IntFunction<@Nullable String> itemExplainer;
    private @Nullable String epicTold;
    private boolean noInput;
    private @Nullable String leaveLabel;
    private @Nullable String leaveMessageKey;
    private @Nullable String keepLabel;
    private boolean keyed;
    private boolean quietLeave;
    /** Whether a secret was asked just before: a refused line may be that secret and is never repeated. */
    private boolean afterSecret;
    private @Nullable String leaveKeyLabel;
    private @Nullable String consentPromptLabel;
    private final AtomicBoolean interruptRequested = new AtomicBoolean();

    /**
     * Creates a choice prompt over a JLine {@link LineReader}.
     *
     * @param reader  the line reader
     * @param out     the output writer
     * @param locale  the interface locale
     * @param stateId the state identifier for exit messages
     */
    public ChoicePrompt(LineReader reader, PrintWriter out, String locale, String stateId) {
        Objects.requireNonNull(reader, "reader");
        this.input = promptText -> reader.readLine(PromptKeys.drawn(promptText));
        this.buffered = null;
        this.out = Objects.requireNonNull(out, "out");
        this.locale = Objects.requireNonNull(locale, "locale");
        this.stateId = Objects.requireNonNull(stateId, "stateId");
        this.reader = reader;
    }

    /**
     * Creates a choice prompt over a {@link BufferedReader} (for headless / stream testing).
     *
     * @param in      the buffered reader
     * @param out     the output writer
     * @param locale  the interface locale
     * @param stateId the state identifier
     */
    public ChoicePrompt(BufferedReader in, PrintWriter out, String locale, String stateId) {
        Objects.requireNonNull(in, "in");
        this.buffered = in;
        this.input = prompt -> {
            out.print(prompt);
            out.flush();
            return in.readLine();
        };
        this.out = Objects.requireNonNull(out, "out");
        this.locale = Objects.requireNonNull(locale, "locale");
        this.stateId = Objects.requireNonNull(stateId, "stateId");
    }

    /**
     * Creates a choice prompt over an existing {@link StartPrompt}. The line reader is opened on the
     * first question, never in the constructor: a {@code --no-input} run has to stop with the missing
     * input before it ever touches a terminal.
     *
     * @param prompt  the start prompt
     * @param stateId the state identifier
     */
    public ChoicePrompt(StartPrompt prompt, String stateId) {
        this.input = promptText -> prompt.reader().readLine(PromptKeys.drawn(promptText));
        this.buffered = null;
        this.out = prompt.out();
        this.locale = prompt.locale();
        this.stateId = stateId;
        this.noInput = !prompt.asks();
        this.style = prompt.style();
        this.startPrompt = prompt;
        this.quietLeave = prompt.leavesQuietly();
    }

    /**
     * Names the options of the verb that answer this prompt, which a run without prompts is told
     * ({@code 03-dialogues.adoc#no-input}).
     *
     * @param option the options as the operator types them, such as {@code --close-pr|--keep-pr}
     * @return this prompt
     */
    public ChoicePrompt option(String option) {
        this.option = Objects.requireNonNull(option, "option");
        return this;
    }

    /**
     * Opens the line reader (and answers JLine's terminal probe) before the prompt draws itself, so
     * the operator never types into a terminal the reader has not taken over yet.
     */
    private void prepare() {
        if (startPrompt != null) {
            startPrompt.reader();
        }
    }

    public ChoicePrompt title(String title) {
        this.title = title;
        return this;
    }

    /**
     * @param titleRole the colour role of the prompt's title, defaulting to {@link Style.Role#PLACE}
     * @return this prompt
     */
    public ChoicePrompt titleRole(Style.Role titleRole) {
        this.titleRole = Objects.requireNonNull(titleRole, "titleRole");
        return this;
    }

    /**
     * @param style the colour roles and weights the terminal allows, so the question is drawn in
     *              the design's place weight and switched off where the terminal does not allow it
     * @return this prompt
     */
    public ChoicePrompt style(Style style) {
        this.style = Objects.requireNonNull(style, "style");
        return this;
    }

    /**
     * Declares the dialogue explanation behind {@code ?}. Without one {@code ?} names the keys.
     *
     * @param explanation the explanation
     * @return this prompt
     */
    public ChoicePrompt explanation(String explanation) {
        this.explanation = explanation;
        return this;
    }

    /**
     * Explains one item of the list a state prints on {@code ?<n>}.
     *
     * @param explainer gives the explanation of a 1-based item number, or {@code null} where there is none
     * @return this prompt
     */
    public ChoicePrompt explainingItems(IntFunction<@Nullable String> explainer) {
        this.itemExplainer = Objects.requireNonNull(explainer, "explainer");
        return this;
    }

    public ChoicePrompt epicTold(String epicTold) {
        this.epicTold = epicTold;
        return this;
    }

    /**
     * Never repeats a refused line: a secret stands beside this question, and the line may be that secret.
     *
     * @return this prompt
     */
    public ChoicePrompt besideASecret() {
        afterSecret = true;
        return this;
    }

    /**
     * Names the dialogue in the leave message; without it the state identifier is named. A caller
     * that shows the operator a screen passes a human label, never a state identifier.
     *
     * @param leaveLabel the human label of the dialogue
     * @return this prompt
     */
    public ChoicePrompt leaveLabel(String leaveLabel) {
        this.leaveLabel = Objects.requireNonNull(leaveLabel, "leaveLabel");
        return this;
    }

    /**
     * Leaves without a line: the dialogue around this prompt says what was left, and what was sent before.
     *
     * @return this prompt
     */
    public ChoicePrompt leavingQuietly() {
        this.quietLeave = true;
        return this;
    }

    /**
     * @param key the catalogue key of the leave message, defaulting to {@code operator.dialogue.left}
     * @return this prompt
     */
    public ChoicePrompt leaveMessageKey(String key) {
        this.leaveMessageKey = Objects.requireNonNull(key, KEY);
        return this;
    }

    /**
     * Declares the key that keeps the current state, beside the numbered choices and {@code q}.
     *
     * <p>It renders as its own line below the choices and leaves the dialogue without sending
     * anything, like {@code q}; it prints nothing, because the act was offered as a button the
     * operator declined and not as a dialogue they abandoned. The key comes from the catalogue
     * ({@code operator.key.keep}: {@code k} English, {@code b} German).
     *
     * @param label the rendered label, its key included
     * @return this prompt
     */
    public ChoicePrompt keepKey(String label) {
        this.keepLabel = Objects.requireNonNull(label, "keepLabel");
        return this;
    }

    /**
     * Draws the choices as one bar of {@code key) label} parts instead of the numbered list, and
     * answers them by key alone: the shape a decision takes where its keys are the interface
     * ({@code d) delete…   r) ask me again   …   q) leave} of {@code 26-cleanup.adoc}).
     *
     * <p>The bar wraps at the dialogue width; the chosen answer is not echoed, because the bar
     * already names it.
     *
     * @return this prompt
     */
    public ChoicePrompt keyed() {
        this.keyed = true;
        return this;
    }

    /**
     * Names the key that leaves ({@code q}, German {@code v}) where it is not plain {@code leave}.
     *
     * @param label the rendered label, without its key
     * @return this prompt
     */
    public ChoicePrompt leaveKeyLabel(String label) {
        this.leaveKeyLabel = Objects.requireNonNull(label, "leaveKeyLabel");
        return this;
    }

    /**
     * Overrides the consent prompt text (such as {@code Delete? y) yes   n) no, back}).
     *
     * @param label the rendered prompt text before the leave key, {@code ?} and the prompt suffix
     * @return this prompt
     */
    public ChoicePrompt consentPromptLabel(String label) {
        this.consentPromptLabel = Objects.requireNonNull(label, LABEL);
        return this;
    }

    public ChoicePrompt addChoice(Choice choice) {
        choices.add(Objects.requireNonNull(choice, "choice"));
        return this;
    }

    public ChoicePrompt addChoice(String key, String label) {
        return addChoice(Choice.of(key, label));
    }

    public ChoicePrompt addChoice(String key, String label, @Nullable String consequence,
                        @Nullable String explanation, boolean preselected) {
        return addChoice(new Choice(key, label, consequence, explanation, preselected));
    }

    /**
     * Runs the choice prompt and returns the selected choice.
     *
     * @return the selected choice
     * @throws StartPrompt.StartLeftException    if the operator entered {@code q}/{@code v}
     * @throws StartPrompt.MissingInputException if {@code --no-input} is active
     */
    public Choice ask() {
        if (noInput) {
            throw new StartPrompt.MissingInputException(stateId, neededChoice(), null);
        }
        prepare();
        while (true) {
            renderFrame();
            var line = nextLine(keyed ? StartPrompt.SUFFIX : choiceKeys().line(barWidth()));
            if (isKeep(line)) {
                throw new KeepException();
            }
            if (isQuit(line)) {
                throw left();
            }
            if (!explained(line)) {
                var chosen = choiceFor(line);
                if (chosen != null) {
                    return echoed(chosen);
                }
            }
        }
    }

    /**
     * Asks a prompt whose keys the caller built, until one of them is typed: {@code ?} explains, an
     * input that is not offered is answered with the keys that are, and the leave key leaves with the
     * line of every dialogue.
     *
     * @param keys the keys of the prompt
     * @param need what the state needs, named when {@code --no-input} stops the run
     * @return the key as {@link PromptKeys#match(String)} answers it
     */
    public String askKeys(PromptKeys keys, String need) {
        if (noInput) {
            throw new StartPrompt.MissingInputException(stateId, need, null);
        }
        prepare();
        while (true) {
            printTitle();
            var line = nextLine(keys.line(barWidth()));
            if (isQuit(line) && keys.match(line) == null) {
                throw left();
            }
            if (explainedState(line) || explainedItem(line)) {
                continue;
            }
            var matched = keys.match(line);
            if (matched != null) {
                return matched;
            }
            if (keys.accepts(line)) {
                return line;
            }
            if (line.isEmpty()) {
                printLine(NO_DEFAULT_KEY, Map.of());
            } else {
                printNotOffered(line, keys.offered());
            }
        }
    }

    private PromptKeys choiceKeys() {
        var keys = PromptKeys.of(locale);
        if (leaveKeyLabel != null) {
            keys.leave(leaveKeyLabel);
        }
        var preselected = preselectedChoice();
        if (preselected != null && !keyed) {
            keys.enter(preselected.label());
        }
        if (keyed) {
            choices.forEach(choice -> keys.key(choice.key(), choice.label()));
        } else {
            keys.numbers(choices.size());
        }
        if (keepLabel != null) {
            keys.shownAbove(keepKey());
        }
        return keys;
    }

    private @Nullable Choice choiceFor(String line) {
        if (line.isEmpty()) {
            var preselected = preselectedChoice();
            if (preselected == null) {
                printLine(NO_DEFAULT_KEY, Map.of());
            }
            return preselected;
        }
        var matched = match(line);
        if (matched == null) {
            printNotOffered(line, choiceKeys().offered());
        }
        return matched;
    }

    /**
     * Runs a consent prompt ({@code y/n}, German {@code j/n}).
     *
     * @return {@code true} when consent was granted
     */
    public boolean askConsent() {
        requireInput();
        prepare();
        while (true) {
            printTitle();
            var line = nextLine(renderConsentPrompt(false));
            if (isQuit(line)) {
                throw left();
            }
            if (!explained(line)) {
                var answer = consentAnswer(line);
                if (answer != null) {
                    return answer;
                }
                rejectConsent(line);
            }
        }
    }

    /** The answer to a consent that may also be remembered. */
    public enum ConsentChoice {
        /** Consent for this run only. */
        YES,
        /** Consent and remember it for the machine. */
        REMEMBER,
        /** No consent. */
        NO
    }

    /**
     * Runs a rememberable consent prompt ({@code y}/{@code r}/{@code n}, German {@code j}/{@code r}/{@code n}).
     *
     * @return the consent answer
     */
    public ConsentChoice askRememberableConsent() {
        requireInput();
        prepare();
        while (true) {
            printTitle();
            var line = nextLine(renderConsentPrompt(true));
            if (isQuit(line)) {
                throw left();
            }
            if (explained(line)) {
                continue;
            }
            var answer = rememberableConsentAnswer(line);
            if (answer != null) {
                return answer;
            }
            rejectRememberable(line);
        }
    }

    private void requireInput() {
        if (noInput) {
            throw new StartPrompt.MissingInputException(stateId, need(locale, NEED_CONSENT), null);
        }
    }

    /**
     * @param locale the interface locale
     * @return what a state needs under {@code --no-input} where neither an option nor a label names it
     */
    static String neededAnswer(String locale) {
        return need(locale, NEED_ANSWER);
    }

    private static String need(String locale, String what) {
        return MessageCatalogue.format(locale, "operator.dialogue.need." + what, Map.of());
    }

    private void rejectRememberable(String line) {
        if (line.isEmpty()) {
            printLine("operator.dialogue.consent.type_ynr", Map.of());
            return;
        }
        printNotOffered(line, consentPromptKeys(true).offered());
    }

    private PromptKeys consentPromptKeys(boolean rememberable) {
        var keys = PromptKeys.of(locale).shownAbove(yesKey());
        if (rememberable) {
            keys.shownAbove(rememberKey());
        }
        return keys.shownAbove(noKey());
    }

    private String yesKey() {
        return catalogueKey("operator.key.yes", "y");
    }

    private String rememberKey() {
        return catalogueKey("operator.key.yes_remember", "r");
    }

    private String noKey() {
        return catalogueKey("operator.key.no", "n");
    }

    private @Nullable ConsentChoice rememberableConsentAnswer(String line) {
        return rememberKey().equalsIgnoreCase(line) ? ConsentChoice.REMEMBER : plainAnswer(line);
    }

    private @Nullable ConsentChoice plainAnswer(String line) {
        if (yesKey().equalsIgnoreCase(line)) {
            return ConsentChoice.YES;
        }
        return noKey().equalsIgnoreCase(line) ? ConsentChoice.NO : null;
    }

    private void rejectConsent(String line) {
        if (line.isEmpty()) {
            printLine("operator.dialogue.consent.type_yn", Map.of());
        } else {
            printNotOffered(line, consentPromptKeys(false).offered());
        }
    }

    /**
     * Runs a multi-selection prompt with toggles and ranges.
     *
     * @return the list of chosen choices
     */
    public List<Choice> askMulti() {
        if (noInput) {
            throw new StartPrompt.MissingInputException(stateId, need(locale, "selection"), null);
        }
        prepare();
        var selected = new LinkedHashSet<Integer>();
        addPreselected(selected);
        while (true) {
            renderMultiFrame(selected);
            var line = nextLine(multiKeys().line(barWidth()));
            if (isKeep(line)) {
                throw new KeepException();
            }
            if (isQuit(line)) {
                throw left();
            }
            if (line.isEmpty()) {
                return selected.stream().map(choices::get).toList();
            }
            if (explained(line)) {
                continue;
            }
            if (!toggleTokens(selected, line)) {
                printNotOffered(line, multiKeys().offered());
            }
        }
    }

    private PromptKeys multiKeys() {
        var keys = PromptKeys.of(locale)
                            .enter(MessageCatalogue.format(locale, "operator.dialogue.take_selection", Map.of()))
                            .numbers(choices.size());
        if (keepLabel != null) {
            keys.shownAbove(keepKey());
        }
        return keys;
    }

    private String neededChoice() {
        if (option != null) {
            return option;
        }
        return choices.stream().filter(Choice::preselected).findFirst()
                            .map(Choice::label).orElseGet(() -> neededAnswer(locale));
    }

    private @Nullable Boolean consentAnswer(String line) {
        var answer = plainAnswer(line);
        return answer == null ? null : answer == ConsentChoice.YES;
    }

    private @Nullable Choice preselectedChoice() {
        return choices.stream().filter(Choice::preselected).findFirst().orElse(null);
    }

    private @Nullable Choice match(String line) {
        if (!keyed) {
            var number = numberOf(line);
            if (number != null) {
                return choices.get(number - 1);
            }
        }
        for (var choice : choices) {
            if (choice.key().equalsIgnoreCase(line)) {
                return choice;
            }
        }
        return null;
    }

    private @Nullable Integer numberOf(String line) {
        try {
            var num = Integer.parseInt(line);
            return num >= 1 && num <= choices.size() ? num : null;
        } catch (NumberFormatException _) {
            return null;
        }
    }

    private Choice echoed(Choice choice) {
        if (!keyed) {
            out.println(MessageCatalogue.format(locale, "operator.dialogue.answer", Map.of("answer", choice.label())));
            out.flush();
        }
        return choice;
    }

    private void addPreselected(Set<Integer> selected) {
        for (var i = 0; i < choices.size(); i++) {
            if (choices.get(i).preselected()) {
                selected.add(i);
            }
        }
    }

    private boolean toggleTokens(Set<Integer> selected, String line) {
        var valid = false;
        for (var part : line.split("[\\s,]+")) {
            valid = toggleToken(selected, part) || valid;
        }
        return valid;
    }

    private boolean toggleToken(Set<Integer> selected, String part) {
        if (part.contains("-")) {
            return toggleRange(selected, part);
        }
        var number = integerOf(part);
        if (number != null) {
            return toggleNumber(selected, number);
        }
        return toggleKey(selected, part);
    }

    private boolean toggleRange(Set<Integer> selected, String part) {
        var range = part.split("-");
        if (range.length != 2) {
            return false;
        }
        var start = integerOf(range[0].trim());
        var end = integerOf(range[1].trim());
        if (start == null || end == null) {
            return false;
        }
        var last = Math.min(end, choices.size());
        var valid = false;
        for (var k = Math.max(start, 1); k <= last; k++) {
            toggle(selected, k - 1);
            valid = true;
        }
        return valid;
    }

    private boolean toggleNumber(Set<Integer> selected, int number) {
        if (number < 1 || number > choices.size()) {
            return false;
        }
        toggle(selected, number - 1);
        return true;
    }

    private boolean toggleKey(Set<Integer> selected, String part) {
        for (var i = 0; i < choices.size(); i++) {
            if (choices.get(i).key().equalsIgnoreCase(part)) {
                toggle(selected, i);
                return true;
            }
        }
        return false;
    }

    private static @Nullable Integer integerOf(String text) {
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException _) {
            return null;
        }
    }

    private static void toggle(Set<Integer> set, int index) {
        if (!set.add(index)) {
            set.remove(index);
        }
    }

    private void renderFrame() {
        printTitle();
        if (keyed) {
            printKeyedBar();
        } else {
            var labelWidth = labelWidth();
            for (var i = 0; i < choices.size(); i++) {
                printChoice(i, labelWidth);
            }
        }
        printKeep();
        printEpicTold();
        out.flush();
    }

    /**
     * Draws the keyed bar: every choice as {@code key) label}, the declared leave key last, wrapped
     * at the dialogue width so a narrow terminal never breaks a part.
     */
    private void printKeyedBar() {
        var parts = choiceKeys().parts().stream().map(this::rendered).toList();
        var width = barWidth();
        var line = new StringBuilder();
        for (var part : parts) {
            if (!line.isEmpty() && cells(line + KEYED_GAP + part) > width) {
                out.println(line);
                line.setLength(0);
            }
            if (cells(part) > width) {
                if (!line.isEmpty()) {
                    out.println(line);
                    line.setLength(0);
                }
                out.println(chunk(part, width));
                continue;
            }
            if (!line.isEmpty()) {
                line.append(KEYED_GAP);
            }
            line.append(part);
        }
        if (!line.isEmpty()) {
            out.println(line);
        }
    }

    /**
     * Breaks a part wider than the terminal at its last space inside the width, or mid-word when
     * even that does not fit, so a label is never cut by the terminal's own autowrap.
     *
     * @param part  the rendered part
     * @param width the cells it must fit
     * @return the lines it becomes
     */
    static String chunk(String part, int width) {
        var lines = new ArrayList<String>();
        var rest = part;
        while (TuiLayout.displayWidth(rest) > width) {
            var fitting = fitting(rest, width);
            var cut = rest.lastIndexOf(' ', fitting);
            if (cut <= 0) {
                cut = fitting;
            }
            lines.add(rest.substring(0, cut));
            rest = rest.substring(cut).stripLeading();
        }
        lines.add(rest);
        return String.join("\n", lines);
    }

    /** @return the end of the longest beginning that takes at most this many cells, one character at least */
    private static int fitting(String text, int width) {
        var end = text.offsetByCodePoints(0, 1);
        while (end < text.length() && TuiLayout.displayWidth(text.substring(0, text.offsetByCodePoints(end, 1))) <= width) {
            end = text.offsetByCodePoints(end, 1);
        }
        return end;
    }

    private int cells(String text) {
        return AsciiOutput.cells(out, text);
    }

    /**
     * @return the width the keyed bar packs into: the attached terminal's own, at most the
     *         dialogue width, and the dialogue width where no terminal is known (a stream test)
     */
    private int barWidth() {
        Terminal terminal = reader != null ? reader.getTerminal() : null;
        if (terminal == null && startPrompt != null) {
            terminal = startPrompt.reader().getTerminal();
        }
        var columns = terminal != null ? terminal.getColumns() : 0;
        if (columns > 0) {
            return Math.min(MAX_ROW, columns);
        }
        return MAX_ROW;
    }

    private void printKeep() {
        if (keepLabel != null) {
            out.println("  " + keepLabel);
        }
    }

    private int labelWidth() {
        if (choices.stream().noneMatch(choice -> choice.consequence() != null)) {
            return 0;
        }
        var width = 0;
        for (var i = 0; i < choices.size(); i++) {
            width = Math.max(width, cells(optionLine(i)));
        }
        return Math.max(width + 2, 30);
    }

    private void printChoice(int index, int labelWidth) {
        var choice = choices.get(index);
        if (labelWidth == 0 || choice.consequence() == null) {
            out.println(optionLine(index));
            return;
        }
        printTwoColumn(optionLine(index), Objects.requireNonNull(choice.consequence()), labelWidth);
    }

    private String optionLine(int index) {
        var choice = choices.get(index);
        return "  " + (index + 1) + ") " + choice.label() + (choice.preselected() ? PRESELECT_ARROW : "");
    }

    /**
     * Draws one option with its consequence in the second column and wraps the consequence into the
     * column rather than past {@link #MAX_ROW}, so a narrow terminal never breaks a word.
     *
     * @param left        the rendered option
     * @param consequence the consequence
     * @param labelWidth  the width of the first column
     */
    private void printTwoColumn(String left, String consequence, int labelWidth) {
        var renderedLeft = rendered(left);
        var lines = StateDialogue.wrap(rendered(consequence), Math.max(MAX_ROW - labelWidth, MIN_CONSEQUENCE_COLUMN));
        out.println(AsciiOutput.pad(out, renderedLeft, labelWidth) + lines.getFirst());
        for (var line : lines.subList(1, lines.size())) {
            out.println(" ".repeat(labelWidth) + line);
        }
    }

    /**
     * @param text the text about to be written
     * @return the text as the writer will render it, so the column widths count the ASCII fallbacks
     */
    private String rendered(String text) {
        return AsciiOutput.isConverting(out) ? Glyphs.ascii(text) : text;
    }

    private void renderMultiFrame(Set<Integer> selected) {
        printTitle();
        for (var i = 0; i < choices.size(); i++) {
            var mark = selected.contains(i) ? "[" + Glyphs.CHECK + "] " : "[ ] ";
            out.println("  " + (i + 1) + ") " + mark + choices.get(i).label());
        }
        printKeep();
        out.flush();
    }

    private void printEpicTold() {
        if (epicTold != null) {
            out.println("  " + MessageCatalogue.format(locale, "operator.actions.end.its_epic", Map.of())
                                + "   " + epicTold);
        }
    }

    private void printTitle() {
        if (title != null) {
            // The design gives the prompt's question the place weight by default, or the caller's role.
            for (var line : title.split("\n", -1)) {
                // A line that fits keeps its own spaces, an indented one its indent.
                var rows = cells(line) <= barWidth() ? List.of(line) : StateDialogue.wrap(line, barWidth());
                rows.forEach(row -> out.println(style.paint(titleRole, row)));
            }
            out.flush();
        }
    }

    private String renderConsentPrompt(boolean rememberable) {
        var key = rememberable ? "operator.dialogue.consent.prompt_ynr_choices"
                            : "operator.dialogue.consent.prompt_yn";
        var question = consentPromptLabel != null ? consentPromptLabel
                            : MessageCatalogue.format(locale, key, Map.of());
        var ways = String.join(PromptWrap.SEPARATOR, PromptKeys.of(locale).parts());
        return PromptWrap.betweenKeys(question + PromptWrap.SEPARATOR + ways + StartPrompt.SUFFIX, barWidth());
    }

    /**
     * Asks an onboarding or project state: the primary link as the question {@code
     * {action}? [Enter]}, the other links by their catalogue letter key or their number when they
     * carry none, and {@code ?} for the explanation of the state.
     *
     * @param stateChoices the links the state offers
     * @param keepLabel    the keep line the caller declares, or {@code null}
     * @return the id of the chosen link
     */
    public String askState(List<StateChoice> stateChoices, @Nullable String keepLabel) {
        if (noInput) {
            throw new StartPrompt.MissingInputException(stateId,
                                stateChoices.stream().filter(StateChoice::preselected)
                                                    .map(StateChoice::label).findFirst()
                                                    .orElseGet(() -> neededAnswer(locale)),
                                null);
        }
        prepare();
        var primary = stateChoices.stream().filter(StateChoice::preselected).findFirst()
                            .orElse(null);
        while (true) {
            var line = nextLine(stateKeys(primary, stateChoices, keepLabel).line(barWidth()));
            if (isKeep(line)) {
                throw new KeepException();
            }
            if (isQuit(line)) {
                throw left();
            }
            var chosen = chooseState(stateChoices, keepLabel, primary, line);
            if (chosen != null) {
                return chosen;
            }
        }
    }

    private @Nullable String chooseState(List<StateChoice> stateChoices, @Nullable String keepLabel,
                        @Nullable StateChoice primary, String line) {
        if (EXPLAIN.equals(line)) {
            printExplanation();
            return null;
        }
        if (explainedItem(line)) {
            return null;
        }
        if (line.isEmpty()) {
            if (primary != null) {
                return primary.id();
            }
            printLine(NO_DEFAULT_KEY, Map.of());
            return null;
        }
        var matched = stateChoiceFor(line, stateChoices);
        if (matched != null) {
            return matched.id();
        }
        printNotOffered(line, stateKeys(primary, stateChoices, keepLabel).offered());
        return null;
    }

    /**
     * Asks a consent state one by one: no Enter default, the keys {@code y}, {@code r} and
     * {@code n} (German {@code j}, {@code m}, {@code n}) and an Enter that re-prompts.
     *
     * @param stateChoices the consent links ({@code yes}, {@code yes_remember} where offered,
     *                     {@code no})
     * @return the id of the chosen consent link
     */
    public String askStateConsent(List<StateChoice> stateChoices) {
        return askStateConsent(stateChoices, null);
    }

    /**
     * Asks one consent of a state that asks several.
     *
     * @param stateChoices the answers of this consent
     * @param question     what is asked, at the start of the prompt line, or {@code null} where the state
     *                     asks one consent and its title says it
     * @return the id of the chosen answer
     */
    String askStateConsent(List<StateChoice> stateChoices, @Nullable String question) {
        requireInput();
        prepare();
        var keys = consentKeys(stateChoices);
        var offered = stateConsentKeys(stateChoices, keys);
        if (question != null) {
            offered.lead(question);
        }
        var rememberable = stateChoices.stream()
                            .anyMatch(c -> "yes_remember".equals(c.id()) || "remember".equals(c.id()));
        while (true) {
            printTitle();
            var line = nextLine(offered.line(barWidth()));
            if (isQuit(line)) {
                throw left();
            }
            var matched = line.isEmpty() || EXPLAIN.equals(line) ? null : consentChoiceFor(line, stateChoices, keys);
            if (matched != null) {
                return matched.id();
            }
            answerConsentLine(line, rememberable, offered);
        }
    }

    /** Answers a line that chooses nothing: the explanation, or which keys there are. */
    private void answerConsentLine(String line, boolean rememberable, PromptKeys offered) {
        if (EXPLAIN.equals(line)) {
            printExplanation();
        } else if (line.isEmpty()) {
            printLine(rememberable ? "operator.dialogue.consent.type_ynr"
                                : "operator.dialogue.consent.type_yn", Map.of());
        } else {
            printNotOffered(line, offered.offered());
        }
    }

    private PromptKeys stateConsentKeys(List<StateChoice> stateChoices, Map<String, String> keys) {
        var offered = PromptKeys.of(locale);
        stateChoices.forEach(choice -> offered.key(Objects.requireNonNull(keys.get(choice.id())), choice.label()));
        return offered;
    }

    /**
     * Reads one line behind a plain label, such as a value field of a state link.
     *
     * @param label the prompt label
     * @return the typed line
     */
    public String readPromptedLine(String label) {
        return readField(PromptKeys.of(locale).lead(label));
    }

    /**
     * Reads one line of a field whose prompt offers its values as keys: the leave key leaves and
     * {@code ?} explains and asks again; any other line is the caller's to judge.
     *
     * @param keys the label and the keys of the field
     * @return the typed line
     */
    public String readField(PromptKeys keys) {
        while (true) {
            var line = nextLine(keys.line(barWidth()));
            if (isQuit(line)) {
                throw left();
            }
            if (!EXPLAIN.equals(line)) {
                return line;
            }
            printLine("operator.dialogue.field_explain", Map.of());
        }
    }

    /**
     * Reads a secret without echoing it and without printing a mask or its length. The leave key leaves and
     * {@code ?} explains here as in every prompt; one character alone is no secret and is asked again.
     *
     * @param label the prompt label
     * @return the secret, or an empty text where nothing was typed
     */
    public String readSecretLine(String label) {
        while (true) {
            var secret = readUnechoed(label);
            if (isQuit(secret)) {
                throw left();
            }
            if (EXPLAIN.equals(secret)) {
                printLine("operator.dialogue.field_explain", Map.of());
            } else if (secret.codePointCount(0, secret.length()) == 1) {
                printLine("operator.dialogue.one_character", Map.of());
            } else {
                return secret;
            }
            out.flush();
        }
    }

    private String readUnechoed(String label) {
        if (noInput) {
            throw new StartPrompt.MissingInputException(stateId, label, null);
        }
        afterSecret = true;
        if (buffered != null) {
            out.print(label + ": " + Glyphs.CHEVRON + " ");
            out.flush();
            try {
                var line = buffered.readLine();
                if (line == null) {
                    throw left();
                }
                return line.trim();
            } catch (IOException e) {
                throw unreadable(e);
            }
        }
        var terminal = terminal();
        if (terminal == null) {
            // Without a terminal nothing can switch the echo off, so the secret is not asked for.
            throw new StartPrompt.MissingInputException(stateId, label, null);
        }
        try {
            var secret = SecretReader.readAt(label + ": " + Glyphs.CHEVRON + " ", terminal, out, locale);
            try {
                if (secret == null) {
                    throw left();
                }
                return new String(secret);
            } finally {
                SecretReader.dispose(secret);
            }
        } catch (UserInterruptException _) {
            throw interrupted();
        } catch (IOException e) {
            throw unreadable(e);
        }
    }

    /**
     * Watches the terminal's interrupt signal during a working-state wait, so Ctrl+C reaches the
     * dialogue as a cancellation. Where somebody sits at the terminal, its keys arrive without an Enter
     * and without an echo meanwhile; what a script typed ahead stays available to the next prompt.
     *
     * @param terminal   the watched terminal
     * @param previous   the handler to restore
     * @param attributes the attributes to restore, or {@code null} where the keys are not read
     */
    record InterruptWatch(Terminal terminal, Terminal.SignalHandler previous, @Nullable Attributes attributes) {
    }

    /** What a non-blocking poll of the input found during a working wait. */
    public enum CancelState {
        /** Nothing to report; the wait keeps polling. */
        NONE,
        /** The operator pressed Ctrl+C. */
        INTERRUPT,
        /** The operator typed the leave key. */
        LEFT,
        /** Standard input is closed (end of input). */
        INPUT_CLOSED
    }

    /**
     * @return whether the operator pressed Ctrl+C since the last check, without blocking
     */
    public boolean cancelRequested() {
        return cancelState() == CancelState.INTERRUPT;
    }

    /**
     * @return what a non-blocking poll of the input found: an interrupt, the leave key, a closed standard
     *         input, or nothing
     */
    public CancelState cancelState() {
        if (interruptRequested.get()) {
            return CancelState.INTERRUPT;
        }
        try {
            if (buffered != null) {
                return bufferedCancelState();
            }
            var terminal = terminal();
            // A poll that runs out leaves JLine a read that waits on and takes the first key of whatever
            // is typed next, which a secret read past JLine would lose. In line mode no key arrives
            // before its Enter anyway, Ctrl+C is a signal, and an end of the input waits for the next prompt.
            return terminal == null || SecretReader.staysInLineMode(terminal) ? CancelState.NONE
                                : terminalCancelState(terminal);
        } catch (IOException | IllegalStateException _) {
            return CancelState.NONE;
        }
    }

    private CancelState bufferedCancelState() throws IOException {
        if (!buffered.ready()) {
            return CancelState.NONE;
        }
        buffered.mark(1);
        var c = buffered.read();
        buffered.reset();
        if (c == 3) {
            return CancelState.INTERRUPT;
        }
        return c < 0 ? CancelState.INPUT_CLOSED : CancelState.NONE;
    }

    private CancelState terminalCancelState(Terminal terminal) throws IOException {
        var terminalReader = terminal.reader();
        var key = terminalReader.peek(CANCEL_POLL_TIMEOUT_MILLIS);
        if (key == NonBlockingReader.READ_EXPIRED) {
            return CancelState.NONE;
        }
        if (key == NonBlockingReader.EOF) {
            return CancelState.INPUT_CLOSED;
        }
        if (!readsKeys(terminal)) {
            return key == INTERRUPT_KEY && terminalReader.read() == INTERRUPT_KEY ? CancelState.INTERRUPT : CancelState.NONE;
        }
        // Nothing is asked now: a key that does not leave answers nothing and is dropped.
        var typed = terminalReader.read();
        if (typed == ESCAPE_KEY) {
            // The rest of a sequence, such as an arrow's, is no key of its own.
            TypedAhead.discard(terminal);
        }
        return switch (typed) {
            case INTERRUPT_KEY -> CancelState.INTERRUPT;
            case END_KEY -> CancelState.INPUT_CLOSED;
            default -> typed > 0 && isQuit(Character.toString(typed)) ? CancelState.LEFT : CancelState.NONE;
        };
    }

    /** Whether somebody sits at the terminal. The input of a dumb one is a script, whose lines answer the next prompts. */
    private static boolean readsKeys(Terminal terminal) {
        return !terminal.getType().startsWith(Terminal.TYPE_DUMB);
    }

    /**
     * @return the way out of a working wait as its line names it, or the empty string where no key is read meanwhile
     */
    String leaveWhileWorking() {
        var terminal = terminal();
        return terminal == null || !readsKeys(terminal) ? "" : PromptKeys.of(locale).parts().getFirst();
    }

    /**
     * @return whether the prompt runs under {@code --no-input}
     */
    public boolean noInput() {
        return startPrompt != null && startPrompt.noInput();
    }

    /**
     * Installs an interrupt handler for a working-state wait and restores it after the wait.
     *
     * @return the previous handler, or {@code null} when no terminal is attached
     */
    @Nullable
    InterruptWatch interruptAsKey() {
        var terminal = terminal();
        if (terminal == null) {
            return null;
        }
        interruptRequested.set(false);
        var previous = terminal.handle(Terminal.Signal.INT, signal -> interruptRequested.set(true));
        return new InterruptWatch(terminal, previous, readsKeys(terminal) ? terminal.enterRawMode() : null);
    }

    /**
     * Restores the interrupt handler taken by {@link #interruptAsKey()}.
     *
     * @param watch the handler watch returned by {@link #interruptAsKey()}, or {@code null}
     */
    void restoreTerminal(@Nullable InterruptWatch watch) {
        if (watch == null) {
            return;
        }
        var attributes = watch.attributes();
        if (attributes != null) {
            // What was typed while the server worked answers no question that was not shown yet (CC-042).
            TypedAhead.discard(watch.terminal());
            watch.terminal().setAttributes(attributes);
        }
        watch.terminal().handle(Terminal.Signal.INT, watch.previous());
        interruptRequested.set(false);
    }

    private @Nullable Terminal terminal() {
        if (reader != null) {
            return reader.getTerminal();
        }
        if (startPrompt != null && !startPrompt.noInput()) {
            return startPrompt.reader().getTerminal();
        }
        return null;
    }

    private PromptKeys stateKeys(@Nullable StateChoice primary, List<StateChoice> stateChoices,
                        @Nullable String keepLabel) {
        var keys = PromptKeys.of(locale);
        if (primary != null) {
            keys.enter(primary.label());
        }
        for (int i = 0; i < stateChoices.size(); i++) {
            var choice = stateChoices.get(i);
            if (!choice.equals(primary)) {
                keys.key(stateKey(choice, i), choice.label());
            }
        }
        if (keepLabel != null) {
            keys.key(keepKey(), keepLabel.substring(keepLabel.indexOf(')') + 1).strip());
        }
        return keys;
    }

    private static String stateKey(StateChoice choice, int index) {
        var own = choice.key();
        return own != null ? own : String.valueOf(index + 1);
    }

    /** A number answers only the choice that is drawn with it: neither what Enter takes nor a letter key. */
    private static @Nullable StateChoice stateChoiceFor(String line, List<StateChoice> stateChoices) {
        for (int i = 0; i < stateChoices.size(); i++) {
            var choice = stateChoices.get(i);
            var drawnNumber = choice.key() == null && !choice.preselected() && line.equals(String.valueOf(i + 1));
            if (drawnNumber || line.equalsIgnoreCase(choice.key())) {
                return choice;
            }
        }
        return null;
    }

    private Map<String, String> consentKeys(List<StateChoice> stateChoices) {
        var keys = new LinkedHashMap<String, String>();
        for (var choice : stateChoices) {
            var key = switch (choice.id()) {
                case "yes" -> catalogueKey("operator.key.yes", "y");
                case "yes_remember", "remember" -> catalogueKey("operator.key.yes_remember", "r");
                case "no" -> catalogueKey("operator.key.no", "n");
                default -> choice.key() != null ? choice.key() : choice.id();
            };
            keys.put(choice.id(), key);
        }
        return keys;
    }

    private String catalogueKey(String key, String fallback) {
        return MessageCatalogue.hasKey(locale, key)
                            ? MessageCatalogue.format(locale, key, Map.of())
                            : fallback;
    }

    private @Nullable StateChoice consentChoiceFor(String line, List<StateChoice> stateChoices,
                        Map<String, String> keys) {
        for (var choice : stateChoices) {
            // Only the keys the prompt draws: a word nobody offered never gives a consent.
            if (line.equalsIgnoreCase(keys.get(choice.id()))) {
                return choice;
            }
        }
        return null;
    }

    /** @return whether the line asked for the explanation of an item that has one, which is then printed */
    private boolean explainedItem(String line) {
        if (itemExplainer == null || line.length() < 2 || line.charAt(0) != '?') {
            return false;
        }
        var number = integerOf(line.substring(1).trim());
        var text = number == null || number < 1 ? null : itemExplainer.apply(number);
        if (text == null) {
            return false;
        }
        printParagraph(text);
        out.flush();
        return true;
    }

    private String nextLine(String prompt) {
        var line = readLine(prompt);
        if (line == null) {
            throw left();
        }
        return line.trim();
    }

    /**
     * @param text the prompt text
     * @return the text through the ASCII table when the start prompt's or process's locale is not
     *         UTF-8, so a prompt JLine writes itself carries no byte above {@code 0x7F}
     */
    private String ascii(String text) {
        if (AsciiOutput.isConverting(out)) {
            return Glyphs.ascii(text);
        }
        if (startPrompt != null) {
            return startPrompt.ascii(text);
        }
        return AsciiOutput.text(System.getenv(), text);
    }

    private @Nullable String readLine(String prompt) {
        try {
            return input.readLine(ascii(PromptWrap.weighted(prompt, style)));
        } catch (UserInterruptException _) {
            // Ctrl+C is not q: the exit-code table gives it 130. It says where it stopped, as q does.
            throw interrupted();
        } catch (EndOfFileException _) {
            throw left();
        } catch (IOException e) {
            throw unreadable(e);
        } catch (IOError e) {
            // The line reader wraps a failed read of the terminal: the same refusal as a failed read.
            throw unreadable(e.getCause() instanceof IOException cause ? cause : new IOException(e));
        }
    }

    private boolean isQuit(String line) {
        return isLeave(locale, line);
    }

    private boolean isKeep(String line) {
        return keepLabel != null && keepKey().equalsIgnoreCase(line);
    }

    private String keepKey() {
        var key = "operator.key.keep";
        if (MessageCatalogue.hasKey(locale, key)) {
            return MessageCatalogue.format(locale, key, Map.of());
        }
        return isGerman() ? "b" : "k";
    }

    /** The input failed: the text names the cause and is printed as it is. */
    private IllegalStateException unreadable(IOException cause) {
        return new IllegalStateException(MessageCatalogue.format(locale, "operator.dialogue.input_failed",
                            Map.of("reason", OutputSafety.stripControlSequences(
                                                OperatorRefusedException.screenText(cause, locale)))), cause);
    }

    /**
     * @param locale the interface locale
     * @return the leave key of the locale: {@code v} in German, {@code q} otherwise
     */
    public static String leaveKey(String locale) {
        return locale.toLowerCase(Locale.ROOT).startsWith("de") ? "v" : "q";
    }

    /**
     * @param locale the interface locale
     * @param line   the operator's line
     * @return whether the line leaves the dialogue: {@code q}, and {@code v} in German
     */
    public static boolean isLeave(String locale, String line) {
        if ("q".equalsIgnoreCase(line)) {
            return true;
        }
        return locale.toLowerCase(Locale.ROOT).startsWith("de") && "v".equalsIgnoreCase(line);
    }

    private boolean isGerman() {
        return locale.toLowerCase(Locale.ROOT).startsWith("de");
    }

    private StartPrompt.InterruptException interrupted() {
        printLeft();
        return new StartPrompt.InterruptException(!quietLeave);
    }

    private StartPrompt.StartLeftException left() {
        printLeft();
        return new StartPrompt.StartLeftException(!quietLeave);
    }

    private void printLeft() {
        if (quietLeave) {
            return;
        }
        out.println(MessageCatalogue.format(locale,
                            leaveMessageKey != null ? leaveMessageKey : "operator.dialogue.left",
                            Map.of("state", leaveLabel != null ? leaveLabel : stateId)));
        out.flush();
    }

    private boolean explainedState(String line) {
        if (!EXPLAIN.equals(line)) {
            return false;
        }
        printExplanation();
        return true;
    }

    private boolean explained(String line) {
        if (explainedState(line)) {
            return true;
        }
        if (line.startsWith(EXPLAIN) && line.length() > 1) {
            printItemExplanation(line.substring(1).trim());
            return true;
        }
        return false;
    }

    /** What explains the state; the keys stand in the prompt already and are never listed here. */
    private void printExplanation() {
        if (explanation != null) {
            printParagraph(explanation);
        } else {
            printLine("operator.dialogue.no_explanation", Map.of());
        }
        out.flush();
    }

    /** Prints an explanation indented and broken between its words, never by the terminal inside one. */
    private void printParagraph(String text) {
        for (var line : StateDialogue.wrap(text, barWidth() - 2)) {
            out.println("  " + line);
        }
    }

    private void printItemExplanation(String target) {
        var matched = item(target);
        var ofTheItem = matched == null ? null : matched.explanation();
        if (ofTheItem != null) {
            printParagraph(ofTheItem);
        } else {
            printLine("operator.dialogue.no_explanation", Map.of());
        }
        out.flush();
    }

    private @Nullable Choice item(String target) {
        var number = numberOf(target);
        if (number != null) {
            return choices.get(number - 1);
        }
        for (var choice : choices) {
            if (choice.key().equalsIgnoreCase(target)) {
                return choice;
            }
        }
        return null;
    }

    private void printLine(String key, Map<String, ?> args) {
        out.println(MessageCatalogue.format(locale, key, args));
        out.flush();
    }

    private void printNotOffered(String line, String offered) {
        out.println(notOffered(line, offered));
        out.flush();
    }

    /**
     * @param line    the input that is not offered
     * @param offered the keys that are
     * @return the refusal; behind a secret it does not repeat the input, which may be that secret
     */
    String notOffered(String line, String offered) {
        return afterSecret
                            ? MessageCatalogue.format(locale, "operator.dialogue.not_offered_unnamed", Map.of("offered", offered))
                            : MessageCatalogue.format(locale, "operator.dialogue.not_offered",
                            Map.of("input", line, "offered", offered));
    }
}
