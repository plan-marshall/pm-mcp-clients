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
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.message.MessageCatalogue;

/**
 * Holds what the event stream would print while a line dialogue of the console reads
 * ({@code doc/design/terminal-client/04-console.adoc}, <em>A Question During a Dialogue</em>).
 *
 * <p>A line printed above a dialogue's prompt lands in the line the operator is answering. The
 * console therefore offers every line of the event stream here first: while a dialogue is open the
 * line is kept, and when the dialogue ends the kept lines are printed in the order they arrived.
 * Two rules shorten what is printed then:
 * <ul>
 * <li>a notice about an item the dialogue itself answered is dropped, matched by the item's scope
 * and id, because the operator has just dealt with it; an answer from another console or from the
 * web app drops nothing, since only an answer this console sent is recorded here;</li>
 * <li>at most {@value #MAX_NOTICES} notices are printed, and one catalogue line names how many more
 * were held; the console's own lines (a paired device, a fresh code, the connection) are always
 * printed, because no badge and no list brings them back.</li>
 * </ul>
 *
 * <p>The event-stream thread offers lines and the console thread opens and ends the dialogue. One
 * lock guards the whole transition, the printing included, so a line that arrives while a dialogue
 * ends is either among the lines the end prints or is printed after them: never lost, never twice,
 * and never before a line that arrived earlier.
 */
final class ConsoleNoticeHold {

    /** How many held notices the end of a dialogue prints before it names the rest by their number. */
    static final int MAX_NOTICES = 5;

    private static final String MORE_KEY = "operator.console.held_more";

    /**
     * What a notice is about, so that a dialogue's own answer can be matched to it.
     *
     * @param scope the scope of the item as the runtime names it, such as {@code plan fix-relay}
     * @param id    the id of the item within that scope, such as {@code Q-007}
     */
    record Item(String scope, String id) {

        Item {
            scope = Objects.requireNonNull(scope, "scope").strip();
            id = Objects.requireNonNull(id, "id").strip();
        }
    }

    /**
     * One thing the event stream prints: its lines, and for a notice the item it is about.
     *
     * @param lines  the lines, printed together and in this order
     * @param notice whether this is a notice of what waits for the operator, which counts towards
     *               {@link #MAX_NOTICES}; the console's own lines do not
     * @param item   the item a notice is about, or {@code null} when it names none
     */
    record Held(List<String> lines, boolean notice, @Nullable Item item) {

        Held {
            lines = List.copyOf(lines);
        }

        /**
         * @param text the rendered notice
         * @param item the item the notice is about, or {@code null}
         * @return a notice of what waits for the operator
         */
        static Held notice(String text, @Nullable Item item) {
            return new Held(List.of(text), true, item);
        }

        /**
         * @param lines the lines the console prints about itself
         * @return lines that are always printed when the dialogue ends
         */
        static Held own(List<String> lines) {
            return new Held(lines, false, null);
        }
    }

    private final List<Held> held = new ArrayList<>();
    private final Set<Item> answered = new HashSet<>();
    private int depth;

    /** Opens a dialogue: from now on the event stream's lines are kept. Dialogues nest. */
    synchronized void enter() {
        depth++;
    }

    /** @return whether a dialogue is open */
    synchronized boolean isActive() {
        return depth > 0;
    }

    /**
     * Keeps what the event stream prints while a dialogue is open, and prints it at once otherwise.
     *
     * @param entry   what the event stream prints
     * @param printer prints one line above the prompt; called under the lock, so that no line
     *                overtakes the lines a dialogue's end is printing
     */
    synchronized void offer(Held entry, Consumer<String> printer) {
        Objects.requireNonNull(entry, "entry");
        Objects.requireNonNull(printer, "printer");
        if (depth > 0) {
            held.add(entry);
        } else {
            entry.lines().forEach(printer);
        }
    }

    /**
     * Records that the open dialogue itself sent an accepted answer for an item. Outside a dialogue
     * nothing is recorded: there is nothing held that the answer could concern.
     *
     * @param scope the scope of the answered item as the runtime names it
     * @param id    the id of the answered item
     */
    synchronized void answered(String scope, String id) {
        if (depth > 0) {
            answered.add(new Item(scope, id));
        }
    }

    /**
     * Ends a dialogue. The end of the outermost one prints what was held: every line of the console
     * itself, and the first {@value #MAX_NOTICES} notices that are not about an item this dialogue
     * answered, in the order they arrived, then one line that names how many more notices were held.
     *
     * @param locale  the interface locale of that line
     * @param printer prints one line; called under the lock
     */
    synchronized void leave(String locale, Consumer<String> printer) {
        Objects.requireNonNull(locale, "locale");
        Objects.requireNonNull(printer, "printer");
        if (depth == 0) {
            return;
        }
        depth--;
        if (depth > 0) {
            return;
        }
        int printed = 0;
        int more = 0;
        for (var entry : held) {
            if (entry.item() != null && answered.contains(entry.item())) {
                continue;
            }
            if (!entry.notice()) {
                entry.lines().forEach(printer);
            } else if (printed < MAX_NOTICES) {
                entry.lines().forEach(printer);
                printed++;
            } else {
                more++;
            }
        }
        held.clear();
        answered.clear();
        if (more > 0) {
            printer.accept(MessageCatalogue.format(locale, MORE_KEY, Map.of("count", more)));
        }
    }
}
