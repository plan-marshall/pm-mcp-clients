/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator.projects;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The null contract of an open project entry: a kind the runtime does not name is normalised to
 * {@code plan} at construction, so the renderer never sees an absent kind.
 */
@DisplayName("ProjectOpenEntryNullKindTest")
@EnableGeneratorController
class ProjectOpenEntryNullKindTest {

    @Test
    @DisplayName("should normalise an absent kind to plan")
    void shouldNormaliseAbsentKind() {
        var entryId = Generators.nonEmptyStrings().next();
        var entry = new ProjectOpenEntry(entryId, null, 0);
        assertAll(
                            () -> assertEquals("plan", entry.kind(), "an absent kind is a plan"),
                            () -> assertEquals(entryId, entry.entryId()));
    }

    @Test
    @DisplayName("should normalise a blank kind to plan")
    void shouldNormaliseBlankKind() {
        var entry = new ProjectOpenEntry("project-1", "  ", 2);
        assertAll(
                            () -> assertEquals("plan", entry.kind()),
                            () -> assertEquals(2, entry.sourceCount()));
    }

    @Test
    @DisplayName("should keep a named kind")
    void shouldKeepNamedKind() {
        var entry = new ProjectOpenEntry("project-1", "epic", 1);
        assertEquals("epic", entry.kind());
    }
}
