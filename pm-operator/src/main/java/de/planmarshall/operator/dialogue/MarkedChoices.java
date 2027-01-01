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
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.speech.SpeechMethod;
import de.planmarshall.operator.tui.Glyphs;

/**
 * The choices of a state as they stand above its prompt
 * ({@code doc/design/terminal-client/03-dialogues.adoc#keys}): every value the state offers has a number,
 * counted across the whole state, and carries the mark of what Enter records. A number marks another value
 * or toggles one of a list, so the prompt never records what was not shown before.
 */
final class MarkedChoices {

    /** The parameter that names the chosen harnesses. */
    static final String HARNESSES = "harnesses";
    /** The parameter that names the default of them. */
    static final String DEFAULT = "default";
    private static final String CURRENT = "current";
    private static final String STORES = "stores";
    private static final String GAP = "   ";
    private static final Pattern NUMBERS = Pattern.compile("(\\d{1,3})(?:-(\\d{1,3}))?");

    /**
     * One parameter with its values.
     *
     * @param param    the parameter the answer names
     * @param field    the fact whose rows or value the choice stands in place of
     * @param label    what is chosen
     * @param list     whether several values may be marked
     * @param optional whether the answer may leave the parameter out
     * @param first    the number of the first value
     * @param options  the values as they are sent
     * @param words    the values as they are shown
     * @param proposed the values that were marked when the state was asked
     * @param marked   the values that are marked now
     */
    record Choice(String param, String field, String label, boolean list, boolean optional, int first,
    List<String> options, List<String> words, Set<String> proposed, Set<String> marked) {

        private boolean has(int number) {
            return number >= first && number < first + options.size();
        }

        private void take(int number) {
            var option = options.get(number - first);
            if (!list) {
                marked.clear();
                marked.add(option);
            } else if (!marked.remove(option)) {
                marked.add(option);
            }
        }

        private String shown(int index, String words) {
            var option = options.get(index);
            var taken = marked.contains(option);
            var changed = taken != proposed.contains(option);
            var box = taken ? "[x] " : "[ ] ";
            var mark = "";
            if (changed && (list || taken)) {
                mark = " " + Glyphs.EDITABLE;
            } else if (!list && taken) {
                mark = " " + Glyphs.ARROW_LEFT;
            }
            return (first + index) + ") " + (list ? box : "") + words + mark;
        }

        /** @return every value with its number and its mark, in the order of the numbers */
        List<String> shown() {
            var shown = new ArrayList<String>();
            for (var index = 0; index < options.size(); index++) {
                shown.add(shown(index, words.get(index)));
            }
            return shown;
        }

        private List<String> taken() {
            return options.stream().filter(marked::contains).toList();
        }
    }

    private final StateDialogue.Frame frame;
    private final List<Choice> choices = new ArrayList<>();
    private final Set<String> open = new LinkedHashSet<>();

    private MarkedChoices(StateDialogue.Frame frame) {
        this.frame = frame;
    }

    /**
     * @param dialogue the dialogue that shows the state
     * @param frame    a state
     * @return the choices the state's primary link asks for, or {@code null} where it asks for none whose
     *         values the client knows; the methods of the speech role are always asked for
     */
    static @Nullable MarkedChoices of(StateDialogue dialogue, StateDialogue.Frame frame) {
        var primary = frame.primary();
        if (primary == null || primary.params().isEmpty() && !SpeechDialogue.isChoice(frame) || RolesReview.of(dialogue, frame) != null
                            || primary.params().values().stream().anyMatch(type -> StateDialogue.ParamType.parse(type) == null)) {
            return null;
        }
        var marks = new MarkedChoices(frame);
        if (SpeechDialogue.isChoice(frame)) {
            marks.addMethods(dialogue);
        } else {
            primary.params().forEach((name, type) -> marks.add(dialogue, name,
                                StateDialogue.ParamType.known(type)));
        }
        return marks.choices.isEmpty() ? null : marks;
    }

    private void addMethods(StateDialogue dialogue) {
        var methods = List.of(SpeechMethod.values()).stream().map(SpeechMethod::wireValue).toList();
        var names = SpeechDialogue.methodNames(dialogue.locale());
        var allowed = new ArrayList<String>();
        for (var name : SpeechDialogue.allowedNames(dialogue.locale(), frame)) {
            allowed.add(methods.get(names.indexOf(name)));
        }
        add(SpeechDialogue.PARAM_METHODS, SpeechDialogue.PARAM_METHODS, "", true, false, new Offer(methods, names, allowed));
    }

    private void add(StateDialogue dialogue, String name, StateDialogue.ParamType type) {
        var options = type.secret() || StateDialogue.isSecret(name) ? List.<String>of() : options(name, type);
        if (options.isEmpty()) {
            open.add(name);
            return;
        }
        var field = field(name);
        add(name, field, dialogue.choiceLabel(frame, field), type.list(), type.optional(), new Offer(options,
                            options.stream().map(option -> dialogue.optionText(frame, name, option)).toList(),
                            type.list() ? markedOfList(name, options) : markedOfOne(name, options)));
    }

    /** The values of a parameter as they are sent and as they are shown, and those that are marked first. */
    private record Offer(List<String> options, List<String> words, List<String> marked) {
    }

    private void add(String param, String field, String label, boolean list, boolean optional, Offer offer) {
        choices.add(new Choice(param, field, label, list, optional, count() + 1, offer.options(), offer.words(),
                            Set.copyOf(offer.marked()), new LinkedHashSet<>(offer.marked())));
    }

    /** The fact the values of a parameter stand in: its own, the one a first run names otherwise, the stores. */
    private String field(String name) {
        if (CURRENT.equals(name) && frame.facts().get(STORES) instanceof List<?>) {
            return STORES;
        }
        return StateDialogue.defaultFactKeys(name).stream()
                            .filter(key -> !CURRENT.equals(key) && !"recommendation".equals(key) && frame.facts().containsKey(key))
                            .findFirst().orElse(name);
    }

    private List<String> options(String name, StateDialogue.ParamType type) {
        var values = type.enumValues();
        if (values != null) {
            return CURRENT.equals(name) && frame.facts().get(STORES) instanceof List<?> stores
                                ? values.stream().filter(value -> isAvailable(stores, value)).toList() : values;
        }
        if (type.list()) {
            return StateDialogue.factList(frame, name);
        }
        if (DEFAULT.equals(name)) {
            return StateDialogue.factList(frame, HARNESSES);
        }
        return OfferedValues.of(frame, name);
    }

    private static boolean isAvailable(List<?> stores, String kind) {
        return stores.stream().noneMatch(store -> store instanceof Map<?, ?> map && kind.equals(map.get("kind"))
                            && Boolean.FALSE.equals(map.get("available")));
    }

    private List<String> markedOfList(String name, List<String> options) {
        if (frame.facts().get(name) instanceof List<?> items) {
            var enrolled = items.stream().filter(item -> item instanceof Map<?, ?> map && map.get("enrolled") instanceof Boolean)
                                .map(item -> (Map<?, ?>) item).toList();
            if (!enrolled.isEmpty()) {
                return enrolled.stream().filter(item -> Boolean.TRUE.equals(item.get("enrolled")))
                                    .map(item -> String.valueOf(item.get("harness_id"))).filter(options::contains).toList();
            }
        }
        if ("providers".equals(name) && frame.facts().get("use") instanceof String used) {
            var names = List.of(used.split("[\\s,]+"));
            return options.stream().filter(names::contains).toList();
        }
        return StateDialogue.defaultSelection(frame, name, options);
    }

    private List<String> markedOfOne(String name, List<String> options) {
        var marked = StateDialogue.defaultOption(frame, name, options);
        if (marked == null && DEFAULT.equals(name) && frame.facts().get(HARNESSES) instanceof List<?> items) {
            marked = items.stream().filter(item -> item instanceof Map<?, ?> map && Boolean.TRUE.equals(map.get(DEFAULT)))
                                .map(item -> String.valueOf(((Map<?, ?>) item).get("harness_id")))
                                .filter(options::contains).findFirst().orElse(null);
        }
        return marked == null ? List.of() : List.of(marked);
    }

    /** @return whether these are the choices of the state, as it was asked */
    boolean belongTo(StateDialogue.Frame state) {
        return frame.equals(state);
    }

    /** @return the choices in the order of their numbers */
    List<Choice> choices() {
        return List.copyOf(choices);
    }

    /** @return how many values have a number */
    int count() {
        return choices.stream().mapToInt(choice -> choice.options().size()).sum();
    }

    /**
     * @param field a fact of the state
     * @return whether a choice shows the fact, so that it is not said a second time
     */
    boolean show(String field) {
        return choices.stream().anyMatch(choice -> choice.field().equals(field) || choice.param().equals(field));
    }

    /**
     * @param field the fact a list of the state is read from
     * @param id    the id of one of its rows
     * @param name  the name of the row
     * @return the head of the row with its number and its mark, its name alone where it cannot be chosen, or
     *         {@code null} where no choice is made among these rows
     */
    @Nullable
    String header(String field, @Nullable String id, String name) {
        for (var choice : choices) {
            if (choice.field().equals(field)) {
                var index = choice.options().indexOf(id);
                return index < 0 ? name : choice.shown(index, name);
            }
        }
        return null;
    }

    /** @return what the numbers do, as the prompt names it */
    String does() {
        if (choices.stream().allMatch(Choice::list)) {
            return "operator.dialogue.numbers.toggle";
        }
        return choices.stream().noneMatch(Choice::list) ? "operator.dialogue.numbers.other"
                            : "operator.dialogue.numbers.change";
    }

    /** @return whether Enter can record what is marked: every value that is needed is there */
    boolean complete() {
        return choices.stream().allMatch(choice -> choice.list()
                            ? !HARNESSES.equals(choice.param()) || !choice.marked().isEmpty()
                            : choice.optional() || !choice.marked().isEmpty());
    }

    /** @return whether a number is the whole answer: one value of one choice, and nothing else is asked */
    boolean answeredByOneNumber() {
        return choices.size() == 1 && open.isEmpty() && !choices.getFirst().list();
    }

    /** @return the parameters of the link whose values have no number and are asked for after the choice */
    Set<String> open() {
        return Set.copyOf(open);
    }

    /**
     * @param line what was typed
     * @return whether it holds numbers of these choices only
     */
    boolean takes(String line) {
        return !numbersOf(line).isEmpty();
    }

    /**
     * Marks what the numbers name.
     *
     * @param line the numbers, as {@link #takes(String)} accepts them
     * @return the choices that changed, in the order of their numbers
     */
    List<Choice> take(String line) {
        var changed = new LinkedHashSet<String>();
        for (var number : numbersOf(line)) {
            for (var choice : choices) {
                if (choice.has(number)) {
                    choice.take(number);
                    changed.add(choice.param());
                }
            }
        }
        followTheDefault(changed);
        return choices.stream().filter(choice -> changed.contains(choice.param())).toList();
    }

    /** The default is one of the chosen harnesses: naming another one chooses it, and leaving it out moves the mark. */
    private void followTheDefault(Set<String> changed) {
        var harnesses = named(HARNESSES);
        var standard = named(DEFAULT);
        if (harnesses == null || standard == null || harnesses.marked().containsAll(standard.marked())
                            && !standard.marked().isEmpty()) {
            return;
        }
        if (changed.contains(DEFAULT)) {
            harnesses.marked().addAll(standard.marked());
            changed.add(HARNESSES);
        } else {
            standard.marked().clear();
            harnesses.taken().stream().findFirst().ifPresent(standard.marked()::add);
            changed.add(DEFAULT);
        }
    }

    private @Nullable Choice named(String param) {
        return choices.stream().filter(choice -> choice.param().equals(param)).findFirst().orElse(null);
    }

    private List<Integer> numbersOf(String line) {
        var numbers = new ArrayList<Integer>();
        for (var token : line.strip().split("[\\s,]+")) {
            var matcher = NUMBERS.matcher(token);
            if (!matcher.matches()) {
                return List.of();
            }
            var from = Integer.parseInt(matcher.group(1));
            var to = matcher.group(2) == null ? from : Integer.parseInt(matcher.group(2));
            if (from < 1 || to < from || to > count()) {
                return List.of();
            }
            for (var number = from; number <= to; number++) {
                numbers.add(number);
            }
        }
        return numbers;
    }

    /** @return what is marked, as the link takes it; an optional value without a mark is left out */
    Map<String, Object> values() {
        var values = new LinkedHashMap<String, Object>();
        for (var choice : choices) {
            var taken = choice.taken();
            if (taken.isEmpty() && choice.optional() && choice.proposed().isEmpty()) {
                continue;
            }
            if (choice.list()) {
                values.put(choice.param(), taken);
            } else if (!taken.isEmpty()) {
                values.put(choice.param(), taken.getFirst());
            }
        }
        return values;
    }

    /**
     * @param choice a choice without rows of its own in the state
     * @param width  the width of the content
     * @return its lines: one under the other for a list, else beside each other behind the label
     */
    static List<String> lines(Choice choice, int width) {
        if (!choice.list()) {
            return PromptWrap.betweenKeys(choice.label() + GAP + String.join(GAP, choice.shown()), width).lines().toList();
        }
        var lines = new ArrayList<String>();
        lines.add(choice.label());
        lines.addAll(choice.shown());
        return lines;
    }
}
