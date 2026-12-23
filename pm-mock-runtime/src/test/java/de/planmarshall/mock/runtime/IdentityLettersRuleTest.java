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

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;


import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;

/**
 * The rule that proposes the letters of an identity mark, with the examples of the agreed scheme.
 */
@DisplayName("The identity letters rule")
@EnableGeneratorController
class IdentityLettersRuleTest {

    private static final List<String> EXAMPLES = List.of("pm-mcp-clients", "pm-mcp-core", "plan-marshall",
            "plan-marshall-documentation", "plan-marshall-mcp", "cui-parent");

    private static List<String> without(String id) {
        return EXAMPLES.stream().filter(other -> !other.equals(id)).toList();
    }

    @ParameterizedTest(name = "{0} is proposed {1}")
    @CsvSource({
            "pm-mcp-clients, CL",
            "pm-mcp-core, CR",
            "plan-marshall, PM",
            "plan-marshall-documentation, DC",
            "plan-marshall-mcp, MC",
            "cui-parent, CP"
    })
    @DisplayName("the letters of the scheme's examples, each derived against the other five")
    void schemeExamples(String id, String letters) {
        var proposed = IdentityLettersRule.propose(id, without(id), Set.of());

        assertEquals(letters, proposed);
    }

    /**
     * @param pairs the pairs in use
     * @return them as the set the rule is given: input of the rule, so it comes from a generator
     */
    private static Set<String> taken(String... pairs) {
        return Generators.fixedValues(List.of(Set.of(pairs))).next();
    }

    static Stream<Arguments> takenChain() {
        // The pairs taken are the input of the rule; the letters it then proposes stay literal.
        return Stream.of(
                Arguments.of(taken("CL"), "CN"),
                Arguments.of(taken("CL", "CN", "CT", "CS"), "CI"),
                Arguments.of(taken("CL", "CN", "CT", "CS", "CI", "CE"), "C2"));
    }

    @ParameterizedTest(name = "with {0} taken: {1}")
    @MethodSource("takenChain")
    @DisplayName("a taken pair moves on to the next consonant, then the next letter, then a digit")
    void takenPairsAreSkipped(Set<String> taken, String letters) {
        var name = Generators.fixedValues("clients").next();

        var proposed = IdentityLettersRule.propose(name, List.of(), taken);

        assertEquals(letters, proposed);
    }

    static Stream<Arguments> takenChainOfCore() {
        // The pairs taken are the input of the rule; the letters it then proposes stay literal.
        return Stream.of(
                Arguments.of(taken("CR"), "CE"),
                Arguments.of(taken("CR", "CE"), "C2"));
    }

    @ParameterizedTest(name = "core with {0} taken: {1}")
    @MethodSource("takenChainOfCore")
    @DisplayName("the letters after a taken pair start behind the second letter chosen, as core's rule does")
    void fallbackStartsBehindTheSecondLetter(Set<String> taken, String letters) {
        // The one name whose second letter is chosen behind its first consonant: the case of the rule.
        var name = Generators.fixedValues("core").next();

        var proposed = IdentityLettersRule.propose(name, List.of(), taken);

        assertEquals(letters, proposed);
    }

    @Test
    @DisplayName("a second project of one stream gets the next letter of its own word")
    void secondProjectOfAStream() {
        var others = List.of("pm-mcp-clients", "pm-mcp-core");

        var proposed = IdentityLettersRule.propose("pm-mcp-cli", others, Set.of("CL"));

        assertEquals("CI", proposed);
    }

    @Test
    @DisplayName("an id without any letter or digit still gets a pair")
    void idWithoutWords() {
        var id = Generators.fixedValues("-", "---", "._.").next();

        var proposed = IdentityLettersRule.propose(id, List.of(), Set.of());

        assertEquals("XX", proposed);
    }

    private static String word() {
        return Generators.letterStrings(3, 9).next();
    }

    @RepeatedTest(25)
    @DisplayName("a generated id gets letters of the grammar that start with its first word")
    void generatedIds() {
        var first = word();
        var id = Stream.of(first, word()).limit(Generators.integers(1, 2).next()).collect(Collectors.joining("-"));

        var proposed = IdentityLettersRule.propose(id, List.of(), Set.of());
        var second = IdentityLettersRule.propose(id, List.of(), Set.of(proposed));
        var free = IdentityLettersRule.freePairs(id, List.of(), Set.of(proposed), 3);

        assertAll(
                () -> assertTrue(proposed.matches("[A-Z][A-Z0-9]"), id + " " + proposed),
                () -> assertEquals(first.substring(0, 1).toUpperCase(Locale.ROOT), proposed.substring(0, 1), id),
                () -> assertNotEquals(proposed, second, id),
                () -> assertEquals(3, free.size(), id),
                () -> assertEquals(second, free.getFirst(), id),
                () -> assertFalse(free.contains(proposed), id));
    }
}
