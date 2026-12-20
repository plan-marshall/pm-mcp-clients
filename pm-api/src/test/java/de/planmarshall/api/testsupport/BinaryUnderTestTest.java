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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.opentest4j.AssertionFailedError;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;

@DisplayName("BinaryUnderTest")
@EnableGeneratorController
class BinaryUnderTestTest {

    private String previousRequired;
    private String previousJvm;

    @BeforeEach
    void rememberProperties() {
        previousRequired = System.getProperty("pm.it.native.required");
        previousJvm = System.getProperty("pm.it.jvm");
    }

    @AfterEach
    void restoreProperties() {
        restore("pm.it.native.required", previousRequired);
        restore("pm.it.jvm", previousJvm);
    }

    private static void restore(String name, String value) {
        if (value == null) {
            System.clearProperty(name);
        } else {
            System.setProperty(name, value);
        }
    }

    private static void properties(String required, String jvm) {
        restore("pm.it.native.required", required);
        restore("pm.it.jvm", jvm);
    }

    private static String missingBinaryName() {
        return "missing-" + Generators.letterStrings(6, 12).next();
    }

    @Test
    @DisplayName("a missing binary under pm.it.native.required fails")
    void missingBinaryUnderRequiredFails() {
        properties("true", null);
        var name = missingBinaryName();

        var thrown = assertThrows(AssertionFailedError.class,
                () -> BinaryUnderTest.locate(name, BinaryUnderTestTest.class));

        assertTrue(thrown.getMessage().contains("is missing"), thrown.getMessage());
    }

    @Test
    @DisplayName("pm.it.jvm together with pm.it.native.required is refused")
    void jvmAndRequiredRefused() {
        properties("true", "true");
        var name = missingBinaryName();

        var thrown = assertThrows(AssertionFailedError.class,
                () -> BinaryUnderTest.locate(name, BinaryUnderTestTest.class));

        assertTrue(thrown.getMessage().contains("cannot be combined"), thrown.getMessage());
    }

    @Test
    @DisplayName("without the properties a missing binary falls back to the JVM")
    void fallsBackToJvmWithoutProperties() {
        properties(null, null);
        var name = missingBinaryName();
        var binary = BinaryUnderTest.locate(name, BinaryUnderTestTest.class);

        assertFalse(binary.nativeImage(), "the fallback is the JVM command");
        assertTrue(binary.command().size() > 1, "the JVM command has its arguments");
    }
}
