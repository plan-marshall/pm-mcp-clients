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

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.time.LocalTime;
import java.util.List;

import de.planmarshall.api.overview.NeedsOperatorItem;
import de.planmarshall.api.overview.NeedsOperatorKind;
import de.planmarshall.api.overview.WorkLocation;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@EnableGeneratorController
@DisplayName("NeedsListSession")
class NeedsListSessionTest {

    private static NeedsOperatorItem decision(String id) {
        return new NeedsOperatorItem(NeedsOperatorKind.DECISION, "/api/v1/decisions/" + id, null, null,
                            new WorkLocation("fix-relay", "Fix relay"), null, "plan");
    }

    @Test
    @DisplayName("starts empty and exposes no entry before a list was printed")
    void emptyStart() {
        var session = new NeedsListSession();

        assertAll(
                            () -> assertNull(session.snapshot()),
                            () -> assertTrue(session.isStale(List.of())),
                            () -> assertEquals(0, session.changedCount(List.of()))
        );
    }

    @Test
    @DisplayName("numbers the printed list from 1 and keeps it until a new one replaces it")
    void recordsAndReplaces() {
        var session = new NeedsListSession();
        var first = decision("Q-001");
        var second = decision("Q-002");
        session.record(List.of(first, second), LocalTime.of(14, 3), 1, false);

        var snapshot = session.snapshot();
        assertAll(
                            () -> assertNotNull(snapshot),
                            () -> assertEquals(1, snapshot.entry(1).number()),
                            () -> assertEquals("Q-002", NeedsListSession.idOf(snapshot.entry(2).item())),
                            () -> assertNull(snapshot.entry(3)),
                            () -> assertEquals(LocalTime.of(14, 3), snapshot.printedAt()),
                            () -> assertFalse(session.isStale(List.of(first, second)))
        );

        session.record(List.of(second), LocalTime.of(14, 4), 1, false);
        assertEquals("Q-002", NeedsListSession.idOf(session.snapshot().entry(1).item()));
        assertTrue(session.isStale(List.of(first, second)));
    }

    @Test
    @DisplayName("counts the items that changed between the printed list and the live list")
    void countsChanges() {
        var session = new NeedsListSession();
        var first = decision("Q-001");
        var second = decision("Q-002");
        session.record(List.of(first, second), LocalTime.of(14, 3), 1, false);

        assertAll(
                            () -> assertEquals(1, session.changedCount(List.of(first, second, decision("Q-003")))),
                            () -> assertEquals(1, session.changedCount(List.of(first))),
                            () -> assertEquals(4, session.changedCount(List.of(decision("Q-003"), decision("Q-004"))))
        );
    }
}
