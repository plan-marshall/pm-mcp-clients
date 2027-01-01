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

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.util.Map;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * What a later run of the credentials says at its end, along the paths of the State Catalogue
 * ({@code 19-onboarding-credentials-providers.adoc}): the check of the chosen store stands between the
 * choice and everything that follows it.
 */
@EnableGeneratorController
@DisplayName("the result of a later run of the credentials")
class StoreMoveTest {

    private static final String OS = "os";
    private static final String FILE = "file";

    private final Map<String, Object> move = Map.of("from", OS, "to", FILE, "count", Generators.integers(1, 9).next());

    private static StoreMove.Run chosen(String store) {
        return StoreMove.Run.NONE.at("store.choose").answered("store.choose", Map.of("current", OS),
                            Map.of("link", "set", "current", store)).at("store.check");
    }

    private StoreMove.Run confirmed(String link) {
        return chosen(FILE).at("store.confirm-move").answered("store.confirm-move", move, Map.of("link", link));
    }

    @Test
    @DisplayName("a confirmed move names both stores")
    void moved() {
        assertEquals("Tokens moved from the operating system's store to files on this machine",
                            StoreMove.result("en", "store.record", confirmed("move").at("store.move").at("store.record")));
    }

    @Test
    @DisplayName("the store that is recorded already moved nothing")
    void unchanged() {
        assertEquals("The tokens are already kept in the operating system's store; nothing was moved.",
                            StoreMove.result("en", "store.record", chosen(OS).at("store.record")));
    }

    @Test
    @DisplayName("a move taken back, and the choice left after it, changed nothing and says no more")
    void takenBack() {
        var left = confirmed("back").at("store.choose").answered("store.choose", Map.of("current", OS),
                            Map.of("link", "step_out"));

        assertEquals("No setting changed.", StoreMove.result("en", "store.choose", left));
    }

    @Test
    @DisplayName("a run left at the confirmation changed nothing")
    void leftAtTheConfirmation() {
        assertEquals("No setting changed.", StoreMove.result("en", "store.confirm-move", confirmed("step_out")));
    }

    @Test
    @DisplayName("a move that failed is not said to have been made")
    void failed() {
        assertNull(StoreMove.result("en", "store.unavailable",
                            confirmed("move").at("store.move").at("store.unavailable")));
    }

    @Test
    @DisplayName("a store that is recorded without a move confirmed here is not said to have held the tokens before")
    void recordedWithoutAConfirmation() {
        var firstStore = StoreMove.Run.NONE.answered("store.choose", Map.of(), Map.of("link", OS));

        assertAll(
                            () -> assertNull(StoreMove.result("en", "store.record", chosen(FILE).at("store.confirm-move")),
                                                "the other client confirmed the move"),
                            () -> assertNull(StoreMove.result("en", "store.record", StoreMove.Run.NONE.at("store.confirm-move")),
                                                "the other client confirmed an interrupted move"),
                            () -> assertNull(StoreMove.result("en", "store.record", firstStore), "the first store of the machine"),
                            () -> assertNull(StoreMove.result("en", "store.choose", StoreMove.Run.NONE.answered("store.choose",
                                                Map.of(), Map.of("link", "set"))), "a choice the state names no store for"));
    }

    @Test
    @DisplayName("an interrupted move that is confirmed here names both stores")
    void interruptedMove() {
        var run = StoreMove.Run.NONE.at("store.confirm-move").answered("store.confirm-move", move, Map.of("link", "move"));

        assertEquals("Tokens moved from the operating system's store to files on this machine",
                            StoreMove.result("en", "store.record", run));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("answersThatNameTheOsStore")
    @DisplayName("the chosen store is read from the value, from the link, or from the proposal that was kept")
    void chosenStoreIsNamed(Map<String, Object> body) {
        var run = StoreMove.Run.NONE.answered("store.choose", Map.of("current", OS), body);

        assertEquals("The tokens are already kept in the operating system's store; nothing was moved.",
                            StoreMove.result("en", "store.record", run));
    }

    static Stream<Map<String, Object>> answersThatNameTheOsStore() {
        return Stream.of(Map.of("link", "set"), Map.of("link", "choose", "store", OS), Map.of("link", OS));
    }

    @Test
    @DisplayName("a run that ended outside the store says nothing of it")
    void elsewhere() {
        assertNull(StoreMove.result("en", "providers.select", confirmed("move")));
    }
}
