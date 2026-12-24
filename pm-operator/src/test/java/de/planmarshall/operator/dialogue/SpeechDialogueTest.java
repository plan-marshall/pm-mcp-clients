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

import static org.junit.jupiter.api.Assertions.assertEquals;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@EnableGeneratorController
@DisplayName("the speech role's parts of the dialogue")
class SpeechDialogueTest {

    private static StateDialogue.Frame frame(String stateId, Map<String, Object> facts) {
        return new StateDialogue.Frame(stateId, "operator_wait", 4, 7, null, facts, List.of());
    }

    @Test
    @DisplayName("offers a speech provider only where the state names one to choose")
    void offersAProviderOnlyWhereOneIsNamed() {
        var id = Generators.letterStrings(4, 10).next();
        var without = frame(SpeechDialogue.STATE_CHOOSE, Map.of());
        var with = frame(SpeechDialogue.STATE_CHOOSE, Map.of("providers", List.of(Map.of("id", id))));

        assertEquals(List.of("The browser's recognition", "A local model on this machine"),
                            SpeechDialogue.offeredNames("en", without));
        assertEquals(List.of("The browser's recognition", "A local model on this machine", "A speech provider"),
                            SpeechDialogue.offeredNames("en", with));
    }

    @Test
    @DisplayName("gives two providers of one name a label each, so a choice names one provider")
    void labelsProvidersOfOneNameApart() {
        var shared = Generators.letterStrings(4, 10).next();
        var other = shared + Generators.letterStrings(1, 4).next();
        var first = Generators.letterStrings(4, 10).next();
        var second = first + Generators.letterStrings(1, 4).next();
        var providers = List.of(new SpeechDialogue.Provider(first, shared),
                            new SpeechDialogue.Provider(second, shared), new SpeechDialogue.Provider(shared, other));

        var labels = SpeechDialogue.providerLabels(providers);

        assertEquals(List.of(shared + " (" + first + ")", shared + " (" + second + ")", other), labels);
    }

    @Test
    @DisplayName("keeps the labels apart when a name reads like another provider's label")
    void keepsLabelsApartFromAName() {
        var name = Generators.letterStrings(4, 10).next();
        var first = Generators.letterStrings(4, 10).next();
        var second = first + Generators.letterStrings(1, 4).next();
        var third = second + Generators.letterStrings(1, 4).next();
        var likeALabel = name + " (" + second + ")";

        var labels = SpeechDialogue.providerLabels(List.of(new SpeechDialogue.Provider(first, name),
                            new SpeechDialogue.Provider(second, name), new SpeechDialogue.Provider(third, likeALabel)));

        assertEquals(List.of(name + " (" + first + ")", name + " (" + second + ")",
                            likeALabel + " (" + third + ")"), labels);
    }

    @Test
    @DisplayName("names the kind of the consent in an answer to the walk, and nothing in any other answer")
    void namesTheConsentInAnAnswerOfTheWalk() {
        var kind = Generators.letterStrings(4, 16).next();
        var facts = Map.<String, Object>of("kind", kind);

        assertEquals(Map.of("kind", kind), SpeechDialogue.consentBody(frame(SpeechDialogue.STATE_CONSENT, facts)));
        assertEquals(Map.of(), SpeechDialogue.consentBody(frame("harness.consent", facts)));
        assertEquals(Map.of(), SpeechDialogue.consentBody(frame(SpeechDialogue.STATE_CONSENT, Map.of())));
    }
}
