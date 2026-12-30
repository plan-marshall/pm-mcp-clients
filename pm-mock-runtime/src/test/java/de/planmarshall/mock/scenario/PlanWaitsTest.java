/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.mock.scenario;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Instant;
import java.util.List;
import java.util.Map;


import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import de.planmarshall.api.overview.PlanWaitChangedEvent;

@EnableGeneratorController
@DisplayName("What changed in what the plans wait for")
class PlanWaitsTest {

    private final String planId = "p-" + Generators.letterStrings(4, 9).next().toLowerCase();
    private final Instant enteredAt = Instant.ofEpochSecond(Generators.longs(1_700_000_000L, 1_900_000_000L).next());

    private Map<String, PlanWaitChangedEvent> state(@Nullable Map<String, Object> wait, boolean unmeasured) {
        return Map.of(planId, new PlanWaitChangedEvent(planId, enteredAt, wait, unmeasured));
    }

    private Map<String, Object> recorded() {
        return Map.of("group", "external", "reason", "ci", "since", enteredAt.toString());
    }

    @Test
    @DisplayName("a plan without a wait that begins to wait unrecorded is announced, and so is its way back")
    void unmeasuredAloneIsAChange() {
        var works = state(null, false);
        var waits = state(null, true);

        assertAll(
                () -> assertEquals(List.of(waits.get(planId)), PlanWaits.changed(works, waits)),
                () -> assertEquals(List.of(works.get(planId)), PlanWaits.changed(waits, works)));
    }

    @Test
    @DisplayName("a plan that stays as it was is not announced, with a wait, unrecorded or neither")
    void nothingChanged() {
        assertAll(
                () -> assertEquals(List.of(), PlanWaits.changed(state(null, false), state(null, false))),
                () -> assertEquals(List.of(), PlanWaits.changed(state(null, true), state(null, true))),
                () -> assertEquals(List.of(), PlanWaits.changed(state(recorded(), false), state(recorded(), false))));
    }

    @Test
    @DisplayName("a recorded wait that gives way to an unrecorded one is announced, and so is its return")
    void fromAWaitToUnrecorded() {
        var recorded = state(recorded(), false);
        var unrecorded = state(null, true);

        assertAll(
                () -> assertEquals(List.of(unrecorded.get(planId)), PlanWaits.changed(recorded, unrecorded)),
                () -> assertEquals(List.of(recorded.get(planId)), PlanWaits.changed(unrecorded, recorded)));
    }

    @Test
    @DisplayName("a plan only one of the states lists is not announced")
    void aPlanOfOneStateOnly() {
        assertEquals(List.of(), PlanWaits.changed(Map.of(), state(null, true)));
    }
}
