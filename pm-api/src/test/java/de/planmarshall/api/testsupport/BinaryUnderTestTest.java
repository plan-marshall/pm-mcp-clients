/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.testsupport;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.opentest4j.AssertionFailedError;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;

@DisplayName("BinaryUnderTest")
@EnableGeneratorController
class BinaryUnderTestTest {

    @AfterEach
    void clearProperties() {
        System.clearProperty("pm.it.native.required");
        System.clearProperty("pm.it.jvm");
    }

    private static String missingBinaryName() {
        return "missing-" + Generators.letterStrings(6, 12).next();
    }

    @Test
    @DisplayName("a missing binary under pm.it.native.required fails")
    void missingBinaryUnderRequiredFails() {
        System.setProperty("pm.it.native.required", "true");
        var name = missingBinaryName();

        var thrown = assertThrows(AssertionFailedError.class,
                () -> BinaryUnderTest.locate(name, BinaryUnderTestTest.class));

        assertTrue(thrown.getMessage().contains("is missing"), thrown.getMessage());
    }

    @Test
    @DisplayName("pm.it.jvm together with pm.it.native.required is refused")
    void jvmAndRequiredRefused() {
        System.setProperty("pm.it.native.required", "true");
        System.setProperty("pm.it.jvm", "true");

        var thrown = assertThrows(AssertionFailedError.class,
                () -> BinaryUnderTest.locate(missingBinaryName(), BinaryUnderTestTest.class));

        assertTrue(thrown.getMessage().contains("cannot be combined"), thrown.getMessage());
    }

    @Test
    @DisplayName("without the properties a missing binary falls back to the JVM")
    void fallsBackToJvmWithoutProperties() {
        var binary = BinaryUnderTest.locate(missingBinaryName(), BinaryUnderTestTest.class);

        assertFalse(binary.nativeImage(), "the fallback is the JVM command");
        assertTrue(binary.command().size() > 1, "the JVM command has its arguments");
    }
}
