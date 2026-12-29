/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.process;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import de.planmarshall.api.message.MessageCatalogue;

/**
 * The thirteen reasons a part is not in a plan: each is read from its wire value and has its words in
 * both languages.
 */
@DisplayName("PruneReasonTest")
@EnableGeneratorController
class PruneReasonTest {

    @Test
    @DisplayName("is the closed list of the thirteen reasons of a plan instance")
    void isTheClosedList() {
        assertEquals(List.of("other_lane", "land_lane", "adopt", "plan_default", "posture", "provider_unconfigured", "local_only", "merge_by_operator", "returned", "handed_back", "empty_harvest", "no_code_delta", "no_production_delta"),
                Arrays.stream(PruneReason.values()).map(PruneReason::value).toList());
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', textBlock = """
            other_lane | the planning lane this plan did not take | die Lane, die dieser Plan nicht nahm
            land_lane | landing finished work | das Landen fertiger Arbeit
            adopt | taking over an existing pull request | die Übernahme eines vorhandenen Pull Requests
            plan_default | a way of working this plan did not choose | eine Arbeitsweise, die dieser Plan nicht wählte
            posture | only in plans with more checks and documents | nur in Plänen mit mehr Prüfungen und Dokumenten
            provider_unconfigured | no code analysis is connected | keine Code-Analyse ist verbunden
            local_only | this project has no remote repository | dieses Projekt hat kein entferntes Repository
            merge_by_operator | you merge this plan yourself | du mergst diesen Plan selbst
            returned | the plan was given back | der Plan wurde zurückgegeben
            handed_back | the plan was handed back to you | der Plan wurde an dich übergeben
            empty_harvest | nothing was found to change | es wurde nichts zu ändern gefunden
            no_code_delta | the plan changed no code | der Plan änderte keinen Code
            no_production_delta | the plan changed no production code | der Plan änderte keinen Produktivcode
            """)
    @DisplayName("reads the reason and has its words in English and German")
    void readsTheReasonWithItsWords(String wire, String english, String german) {
        var reason = PruneReason.fromValue(wire);

        assertNotNull(reason, wire);
        assertEquals(wire, reason.value());
        assertEquals("plan.prune." + wire, reason.messageKey());
        assertEquals(english, MessageCatalogue.get("en", reason.messageKey()));
        assertEquals(german, MessageCatalogue.get("de", reason.messageKey()));
    }

    @ParameterizedTest
    @ValueSource(strings = {"lane_choice", "unneeded_step", "not_in_plan"})
    @DisplayName("no longer knows the three reasons the thirteen replace, nor their words")
    void dropsTheReplacedReasons(String wire) {
        assertNull(PruneReason.fromValue(wire));
        assertFalse(MessageCatalogue.hasKey("en", "plan.prune." + wire));
        assertFalse(MessageCatalogue.hasKey("de", "plan.prune." + wire));
    }

    @Test
    @DisplayName("answers no reason for a value outside the list, never another reason")
    void answersNoReasonForAnUnknownValue() {
        assertNull(PruneReason.fromValue(Generators.letterStrings(22, 30).next()));
    }
}
