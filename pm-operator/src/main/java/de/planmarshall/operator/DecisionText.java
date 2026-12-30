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

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import lombok.experimental.UtilityClass;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.decision.DecisionEnvelope;
import de.planmarshall.api.decision.DecisionOption;
import de.planmarshall.api.decision.DecisionPart;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.operator.tui.TuiLayout;

/**
 * The composed lines of the decision dialogue
 * ({@code doc/design/terminal-client/14-transcripts-decisions.adoc}): what a newer revision changed,
 * what a part depends on, the operator's words with the passages a reading rests on, and the options
 * with their support in one column. Every text is sanitized here or by the caller's writer; none of
 * these methods prints.
 */
@UtilityClass
class DecisionText {

    /** The dependency as the runtime words it: the part's number and the answer it depends on. */
    private static final Pattern DEPENDENCY = Pattern.compile("depends on part (\\d{1,9}): (\\S.*)");

    /** The cells an option's label takes at least, so that short labels share the design's column. */
    private static final int OPTION_CELLS = 34;

    /** What stands before a support that has a row of its own: it starts below the label. */
    private static final String BELOW_LABEL = "       ";

    /**
     * One option as the list shows it.
     *
     * @param label   the row up to its support: the key, the label and its marks
     * @param support what stands beside it, empty where nothing does
     * @param details what the option trades and, below it, what follows from it, each below both;
     *                empty where neither is said
     */
    record OptionRow(String label, String support, List<String> details) {

        OptionRow {
            details = List.copyOf(details);
        }
    }

    /**
     * Names what a newer revision of a decision changed, for the line that asks to answer again.
     *
     * @param locale the interface locale
     * @param before the decision as it was shown
     * @param after  the decision as it stands
     * @return the changes in words, or the catalogue's general word where none of them can be named
     */
    static String changes(String locale, DecisionEnvelope before, DecisionEnvelope after) {
        var changes = new ArrayList<String>();
        var old = labels(before);
        var current = labels(after);
        for (var label : current) {
            if (!old.contains(label)) {
                changes.add(labelled(locale, "operator.decision.change.option_added", label));
            }
        }
        for (var label : old) {
            if (!current.contains(label)) {
                changes.add(labelled(locale, "operator.decision.change.option_removed", label));
            }
        }
        if (!questions(before).equals(questions(after))) {
            changes.add(MessageCatalogue.format(locale, "operator.decision.change.question", Map.of()));
        }
        if (changes.isEmpty() && !recommendations(before).equals(recommendations(after))) {
            changes.add(MessageCatalogue.format(locale, "operator.decision.change.recommendation", Map.of()));
        }
        return changes.isEmpty()
                            ? MessageCatalogue.format(locale, "operator.decision.change.other", Map.of())
                            : String.join(", ", changes);
    }

    /**
     * @param locale the interface locale
     * @param wire   the dependency as the runtime words it
     * @return the catalogue's text of it, or the runtime's own text where its form is another one
     */
    static String dependency(String locale, String wire) {
        var clean = TerminalSanitizer.sanitizeLine(wire).strip();
        var matcher = DEPENDENCY.matcher(clean);
        return matcher.matches()
                            ? MessageCatalogue.format(locale, "decision.part.depends_on", Map.of(
                            "n", Integer.parseInt(matcher.group(1)), "answer", matcher.group(2)))
                            : clean;
    }

    /**
     * @param wire what the later part depends on as the runtime words it, or {@code null}
     * @param part the number of an earlier part
     * @return whether the later part rests on that one; a dependency of another form can rest on any
     */
    static boolean dependsOn(@Nullable String wire, int part) {
        if (wire == null || wire.isBlank()) {
            return false;
        }
        var matcher = DEPENDENCY.matcher(TerminalSanitizer.sanitizeLine(wire).strip());
        return !matcher.matches() || Integer.parseInt(matcher.group(1)) == part;
    }

    /**
     * The operator's words behind their label, each row followed by the markers below the passages a
     * reading rests on; a row without a passage gets no marker row.
     *
     * @param label    the label of the first row
     * @param words    the words as the operator typed them
     * @param passages the passages the reading names; one that is not in the words marks nothing
     * @param columns  the terminal's width in cells
     * @return the rows
     */
    static List<String> markedWords(String label, String words, List<String> passages, int columns) {
        var text = TerminalSanitizer.sanitizeLine(words);
        var marked = new boolean[text.length()];
        for (var passage : passages) {
            var clean = TerminalSanitizer.sanitizeLine(passage);
            var at = clean.isBlank() ? -1 : text.indexOf(clean);
            for (int i = Math.max(at, 0); at >= 0 && i < at + clean.length(); i++) {
                marked[i] = true;
            }
        }
        var lead = "  " + label + " ";
        var indent = " ".repeat(TuiLayout.displayWidth(lead));
        var room = Math.max(1, columns - indent.length());
        var rows = new ArrayList<String>();
        var from = 0;
        while (from < text.length()) {
            var to = rowEnd(text, from, room);
            var row = text.substring(from, to).stripTrailing();
            rows.add((rows.isEmpty() ? lead : indent) + row);
            var marks = marks(row, from, marked);
            if (!marks.isBlank()) {
                rows.add(indent + marks);
            }
            from = to;
        }
        return rows;
    }

    /** The end of the row that starts at {@code from}: behind the last blank that fits, else where the room ends. */
    private static int rowEnd(String text, int from, int room) {
        var cells = 0;
        var blank = -1;
        var i = from;
        while (i < text.length()) {
            var next = i + Character.charCount(text.codePointAt(i));
            cells += TuiLayout.displayWidth(text.substring(i, next));
            if (cells > room && i > from) {
                return blank > from ? blank : i;
            }
            if (text.charAt(i) == ' ') {
                blank = next;
            }
            i = next;
        }
        return text.length();
    }

    private static String marks(String row, int offset, boolean[] marked) {
        var marks = new StringBuilder();
        var i = 0;
        while (i < row.length()) {
            var next = i + Character.charCount(row.codePointAt(i));
            marks.append((marked[offset + i] ? "^" : " ").repeat(TuiLayout.displayWidth(row.substring(i, next))));
            i = next;
        }
        return marks.toString().stripTrailing();
    }

    /**
     * Lays the options out: every support in one column behind the longest label or, where one row
     * would pass the terminal's width, every support on a row of its own below its label.
     *
     * @param options the options in the workflow's order
     * @param columns the terminal's width in cells
     * @return the rows
     */
    static List<String> optionRows(List<OptionRow> options, int columns) {
        var column = Math.max(OPTION_CELLS, options.stream()
                            .mapToInt(option -> TuiLayout.displayWidth(option.label())).max().orElse(0)) + 2;
        var beside = options.stream()
                            .allMatch(option -> option.support().isEmpty()
                                                || column + TuiLayout.displayWidth(option.support()) <= columns);
        var rows = new ArrayList<String>();
        for (var option : options) {
            if (option.support().isEmpty()) {
                rows.add(option.label());
            } else if (beside) {
                rows.add(option.label() + " ".repeat(column - TuiLayout.displayWidth(option.label())) + option.support());
            } else {
                rows.add(option.label());
                addWrapped(rows, option.support(), columns);
            }
            option.details().forEach(detail -> addWrapped(rows, detail, columns));
        }
        return rows;
    }

    /** Adds the text below a label, on as many rows as the terminal's width asks for. */
    private static void addWrapped(List<String> rows, String text, int columns) {
        var from = 0;
        while (from < text.length()) {
            var to = rowEnd(text, from, Math.max(1, columns - BELOW_LABEL.length()));
            rows.add(BELOW_LABEL + text.substring(from, to).stripTrailing());
            from = to;
        }
    }

    private static String labelled(String locale, String key, String label) {
        return MessageCatalogue.format(locale, key, Map.of("label", TerminalSanitizer.sanitizeLine(label)));
    }

    private static LinkedHashSet<String> labels(DecisionEnvelope envelope) {
        return envelope.parts().stream().flatMap(part -> part.options().stream()).map(DecisionOption::label)
                            .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private static List<String> questions(DecisionEnvelope envelope) {
        var texts = new ArrayList<String>();
        texts.add(description(envelope));
        envelope.parts().forEach(part -> texts.add(part.question()));
        return texts;
    }

    private static List<String> recommendations(DecisionEnvelope envelope) {
        return envelope.parts().stream().map(DecisionPart::recommendation)
                            .map(key -> Objects.requireNonNullElse(key, "")).toList();
    }

    /**
     * @param envelope the decision
     * @return the text below the header: the description, else the title
     */
    static String description(DecisionEnvelope envelope) {
        var description = envelope.description();
        return description == null ? envelope.title() : description;
    }
}
