/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.mock.runtime;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * The rule that proposes the two letters of an identity mark, as the core runtime derives them.
 * <p>
 * The id is split into words, and the leading words it shares with another active id are dropped.
 * One word gives its first letter and the next consonant, two or more give the initials of the first
 * two. A pair in use moves on to the next consonant, then the next letter, then the first letter with a
 * digit.
 */
final class IdentityLettersRule {

    private static final Pattern NO_WORD = Pattern.compile("[^A-Za-z0-9]+");
    private static final String VOWELS = "AEIOU";
    private static final String SECONDS = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private static final String NO_LETTER = "XX";

    private IdentityLettersRule() {
    }

    /**
     * @param id             the id, or an epic's title, to derive the letters of
     * @param otherActiveIds the ids, or titles, of the other active ones
     * @param taken          the pairs in use
     * @return the first pair of the rule that is not in use
     */
    static String propose(String id, Collection<String> otherActiveIds, Set<String> taken) {
        return candidates(id, otherActiveIds).stream()
                .filter(pair -> !taken.contains(pair))
                .findFirst()
                .orElse(NO_LETTER);
    }

    /**
     * @param id             the id, or an epic's title, the pairs are for
     * @param otherActiveIds the ids, or titles, of the other active ones
     * @param taken          the pairs in use
     * @param limit          how many pairs at most
     * @return the first free pairs, in the rule's order
     */
    static List<String> freePairs(String id, Collection<String> otherActiveIds, Set<String> taken, int limit) {
        return candidates(id, otherActiveIds).stream()
                .filter(pair -> !taken.contains(pair))
                .limit(limit)
                .toList();
    }

    private static Set<String> candidates(String id, Collection<String> otherActiveIds) {
        var candidates = new LinkedHashSet<String>();
        var own = words(id);
        var effective = withoutSharedLead(own, otherActiveIds);
        var source = (effective.isEmpty() ? own : effective).stream()
                .filter(word -> firstLetter(word, 0) >= 0)
                .toList();
        if (source.isEmpty()) {
            candidates.add(NO_LETTER);
        } else if (source.size() == 1) {
            addOneWord(candidates, source.getFirst());
        } else {
            addWords(candidates, source);
        }
        for (var first = 'A'; first <= 'Z'; first++) {
            for (var second : SECONDS.toCharArray()) {
                candidates.add(pair(first, second));
            }
        }
        return candidates;
    }

    private static List<String> words(String id) {
        return Arrays.stream(NO_WORD.split(id))
                .filter(word -> !word.isEmpty())
                .map(word -> word.toUpperCase(Locale.ROOT))
                .toList();
    }

    private static List<String> withoutSharedLead(List<String> own, Collection<String> otherActiveIds) {
        var drop = 0;
        for (var other : otherActiveIds) {
            var theirs = words(other);
            var common = 0;
            while (common < own.size() && common < theirs.size() && own.get(common).equals(theirs.get(common))) {
                common++;
            }
            drop = Math.max(drop, common);
        }
        return own.subList(drop, own.size());
    }

    private static void addOneWord(Set<String> candidates, String word) {
        var at = firstLetter(word, 0);
        var first = word.charAt(at);
        var next = firstConsonant(word, at + 1);
        if (next < 0) {
            next = firstLetter(word, at + 1);
        }
        var second = next < 0 ? at : next;
        candidates.add(pair(first, word.charAt(second)));
        // The letters after a taken pair are those behind the second letter chosen, as core's rule
        // reads them: `core` with CR taken moves on to CE, never back to the O it passed.
        addFromStream(candidates, first, word.substring(second + 1));
    }

    private static void addWords(Set<String> candidates, List<String> words) {
        var first = words.getFirst().charAt(firstLetter(words.getFirst(), 0));
        var second = words.get(1);
        var at = firstLetter(second, 0);
        candidates.add(pair(first, second.charAt(at)));
        var stream = new ArrayList<String>();
        stream.add(second.substring(at + 1));
        stream.addAll(words.subList(2, words.size()));
        addFromStream(candidates, first, String.join("", stream));
    }

    private static void addFromStream(Set<String> candidates, char first, String stream) {
        for (var next : stream.toCharArray()) {
            if (isLetter(next) && VOWELS.indexOf(next) < 0) {
                candidates.add(pair(first, next));
            }
        }
        for (var next : stream.toCharArray()) {
            if (isLetter(next)) {
                candidates.add(pair(first, next));
            }
        }
        for (var digit = '2'; digit <= '9'; digit++) {
            candidates.add(pair(first, digit));
        }
    }

    private static int firstLetter(String word, int from) {
        for (var index = from; index < word.length(); index++) {
            if (isLetter(word.charAt(index))) {
                return index;
            }
        }
        return -1;
    }

    private static int firstConsonant(String word, int from) {
        for (var index = from; index < word.length(); index++) {
            if (isLetter(word.charAt(index)) && VOWELS.indexOf(word.charAt(index)) < 0) {
                return index;
            }
        }
        return -1;
    }

    private static boolean isLetter(char value) {
        return value >= 'A' && value <= 'Z';
    }

    private static String pair(char first, char second) {
        return String.valueOf(new char[]{first, second});
    }
}
