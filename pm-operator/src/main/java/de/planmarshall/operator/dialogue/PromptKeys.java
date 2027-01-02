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

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.IntFunction;
import java.util.function.Predicate;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.operator.StartPrompt;
import de.planmarshall.operator.tui.Glyphs;

/**
 * The keys one prompt offers ({@code doc/design/terminal-client/03-dialogues.adoc#frame}): the prompt
 * line, the list a refused input is answered with and the match of an input are all made from the
 * same offers, so none of them names a key the others do not know.
 *
 * <p>The order is fixed: what Enter takes, the numbers and the letter keys as they were added, the
 * key that leaves, and {@code ?}. The last two are part of every prompt.
 */
public final class PromptKeys {

    /** What {@link #match(String)} answers for Enter. */
    public static final String BY_ENTER = "";

    private static final String HELP = "?";
    private static final String ENTER_NAME = "Enter";
    private static final String ENTER_MARK = " [Enter]";

    private record Offer(String key, @Nullable String part) {
    }

    private final String locale;
    private final List<Offer> offers = new ArrayList<>();
    private @Nullable String primary;
    private @Nullable String marked;
    private @Nullable String lead;
    private @Nullable String refusal;
    private String leavePart;
    private boolean leavingOnEnter;
    private int numbers;
    private Predicate<String> form = line -> false;
    private @Nullable IntFunction<String> itemExplainer;

    private PromptKeys(String locale) {
        this.locale = Objects.requireNonNull(locale, "locale");
        this.leavePart = part(ChoicePrompt.leaveKey(locale), text("operator.dialogue.leave"));
    }

    /**
     * The prompt as JLine's reader takes it. The reader reads {@code %} in a prompt as the start of a
     * pattern of its own ({@code %{...%}} is text without a width, and an unknown one is dropped), so a
     * file name or a value with a percent sign reaches the screen as it was written only when it is
     * escaped. It belongs where a prompt is handed to a reader, and nowhere before.
     *
     * @param prompt the prompt as it is to stand on the screen
     * @return the prompt to hand to {@code LineReader#readLine}
     */
    public static String drawn(String prompt) {
        return prompt.replace("%", "%%");
    }

    /**
     * @param locale the interface locale
     * @return the keys of a prompt that so far offers its leave key and {@code ?}
     */
    public static PromptKeys of(String locale) {
        return new PromptKeys(locale);
    }

    /**
     * @param action what Enter takes, as the question {@code {action}? [Enter]} names it
     * @return these keys
     */
    public PromptKeys enter(String action) {
        this.primary = MessageCatalogue.format(locale, "operator.prompt.primary", Map.of("action", action));
        return this;
    }

    /**
     * @param question the whole question Enter answers with yes, its question mark included
     * @return these keys
     */
    public PromptKeys asking(String question) {
        this.primary = question + ENTER_MARK;
        return this;
    }

    /**
     * Says what an input the prompt does not take is answered with, where the list of the keys does not
     * say what is asked.
     *
     * @param line the line
     * @return these keys
     */
    public PromptKeys refusing(String line) {
        this.refusal = line;
        return this;
    }

    /**
     * @return the line an input that is not taken is answered with, or {@code null} for the list of keys
     */
    public @Nullable String refusal() {
        return refusal;
    }

    /**
     * Names what the keys decide about, at the start of the prompt line.
     *
     * @param lead the words before the first key
     * @return these keys
     */
    public PromptKeys lead(String lead) {
        this.lead = lead;
        return this;
    }

    /**
     * Offers a key that Enter takes too: its label carries the mark of the preselected answer.
     *
     * @param key   the key to type
     * @param label what it does
     * @return these keys
     */
    public PromptKeys preselected(String key, String label) {
        this.marked = key;
        return key(key, label + " " + Glyphs.ARROW_LEFT);
    }

    /**
     * Offers a key that {@code Enter} takes too, although it is not the first one named: it carries the
     * {@code [Enter]} ({@code doc/design/terminal-client/03-dialogues.adoc}).
     *
     * @param key   the key to type
     * @param label what it does
     * @return these keys
     */
    public PromptKeys onEnter(String key, String label) {
        this.marked = key;
        return key(key, label + ENTER_MARK);
    }

    /**
     * Offers the numbers of a list printed above the prompt.
     *
     * @param count the number of rows
     * @return these keys
     */
    public PromptKeys numbers(int count) {
        this.numbers = count;
        if (count > 0) {
            var range = rangeOf(count);
            offers.add(new Offer(range, range));
        }
        return this;
    }

    /**
     * Offers the numbers of a list printed above the prompt, with what a number does.
     *
     * @param count the number of rows
     * @param label what a number does
     * @return these keys
     */
    public PromptKeys numbers(int count, String label) {
        this.numbers = count;
        if (count > 0) {
            var range = rangeOf(count);
            offers.add(new Offer(range, part(range, label)));
        }
        return this;
    }

    /**
     * Offers the numbers that stand before the values of the state, with the words that say what they do.
     *
     * @param count the number of values
     * @param words what the numbers do, the numbers included
     * @return these keys
     */
    public PromptKeys values(int count, String words) {
        this.numbers = count;
        offers.add(new Offer(rangeOf(count), words));
        return this;
    }

    /**
     * @param count a number of rows
     * @return their numbers, as a prompt names them
     */
    static String rangeOf(int count) {
        return count == 1 ? "1" : "1-" + count;
    }

    /**
     * Takes, beside the keys, a line of another form that a label of the prompt names, such as a value
     * typed where the runtime offers no choices.
     *
     * @param form whether a line has the form
     * @return these keys
     */
    public PromptKeys accepting(Predicate<String> form) {
        this.form = form;
        return this;
    }

    /**
     * Explains one numbered item on {@code ?<n>}.
     *
     * @param explainer gives the explanation of a 1-based item number
     * @return these keys
     */
    public PromptKeys explainingItems(IntFunction<String> explainer) {
        this.itemExplainer = explainer;
        return this;
    }

    /**
     * @param input what was typed
     * @return the explanation of the item {@code ?<n>} names, or {@code null}
     */
    public @Nullable String explainItem(String input) {
        if (itemExplainer == null || input.length() < 2 || input.charAt(0) != '?') {
            return null;
        }
        try {
            var number = Integer.parseInt(input.substring(1).trim());
            return number >= 1 ? itemExplainer.apply(number) : null;
        } catch (NumberFormatException _) {
            return null;
        }
    }

    /**
     * @param input what was typed, trimmed
     * @return whether it is a line of the form the prompt takes beside its keys
     */
    public boolean accepts(String input) {
        return !input.isEmpty() && form.test(input);
    }

    /**
     * @param key   the key to type
     * @param label what it does
     * @return these keys
     */
    public PromptKeys key(String key, String label) {
        offers.add(new Offer(key, part(key, label)));
        return this;
    }

    /**
     * Offers a key whose label the caller prints itself, above the prompt line.
     *
     * @param key the key to type
     * @return these keys
     */
    public PromptKeys shownAbove(String key) {
        offers.add(new Offer(key, null));
        return this;
    }

    /**
     * @param label what the leave key is called here, where it is not plain {@code leave}
     * @return these keys
     */
    public PromptKeys leave(String label) {
        this.leavePart = part(ChoicePrompt.leaveKey(locale), label);
        return this;
    }

    /**
     * Lets Enter leave too, where nothing is open any more; the leave key carries the mark.
     *
     * @return these keys
     */
    public PromptKeys leavingOnEnter() {
        this.leavingOnEnter = true;
        return this;
    }

    /**
     * @param input what was typed, trimmed
     * @return whether it leaves
     */
    public boolean leaves(String input) {
        return leavingOnEnter && input.isEmpty() || ChoicePrompt.isLeave(locale, input);
    }

    /**
     * @return whether Enter does something here
     */
    private boolean takesEnter() {
        return primary != null || marked != null || leavingOnEnter;
    }

    /**
     * @param width the width of the terminal in cells
     * @return the prompt line with its mark, wrapped between its keys
     */
    public String line(int width) {
        return PromptWrap.betweenKeys(String.join(PromptWrap.SEPARATOR, parts()) + StartPrompt.SUFFIX, width);
    }

    /**
     * @return the parts of the prompt line without its mark
     */
    List<String> parts() {
        var parts = new ArrayList<String>();
        if (lead != null) {
            parts.add(lead);
        }
        if (primary != null) {
            parts.add(primary);
        }
        offers.stream().map(Offer::part).filter(Objects::nonNull).forEach(parts::add);
        parts.add(leavingOnEnter ? leavePart + ENTER_MARK : leavePart);
        parts.add(HELP);
        return parts;
    }

    /**
     * @return every key that is answered here, as a refused input is told them
     */
    public String offered() {
        var keys = new ArrayList<String>();
        if (takesEnter()) {
            keys.add(ENTER_NAME);
        }
        offers.stream().map(Offer::key).forEach(keys::add);
        keys.add(ChoicePrompt.leaveKey(locale));
        keys.add(HELP);
        return String.join(", ", keys);
    }

    /**
     * @param input what was typed, trimmed
     * @return the key it means: {@link #BY_ENTER}, the number or the letter key as it was offered, or
     *         {@code null} where the prompt does not offer it
     */
    public @Nullable String match(String input) {
        if (input.isEmpty()) {
            return primary != null ? BY_ENTER : marked;
        }
        for (var number = 1; number <= numbers; number++) {
            if (input.equals(String.valueOf(number))) {
                return input;
            }
        }
        return offers.stream().map(Offer::key)
                            .filter(key -> key.equalsIgnoreCase(input) && !key.startsWith("1-"))
                            .findFirst().orElse(null);
    }

    private String text(String key) {
        return MessageCatalogue.format(locale, key, Map.of());
    }

    private static String part(String key, String label) {
        return key + ") " + label;
    }
}
