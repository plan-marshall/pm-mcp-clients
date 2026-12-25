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

import static org.junit.jupiter.api.Assertions.assertEquals;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** The catalogue names of a plan's settings and their values. */
@EnableGeneratorController
@DisplayName("SettingNames")
class SettingNamesTest {

    @ParameterizedTest(name = "{0} {1}")
    @CsvSource({
                        "en, landing.pull-request, Pull request",
                        "en, landing.main, Main branch",
                        "en, landing.files, Files in the checkout",
                        "de, landing.files, Dateien im Checkout"})
    @DisplayName("a value the catalogue knows is shown by its name, never by its wire id")
    void knownValue(String locale, String wire, String name) {
        assertEquals(name, SettingNames.value(locale, wire.substring(0, wire.indexOf('.')), wire));
    }

    @Test
    @DisplayName("an aspect carries its subject, and an unknown aspect or value stays as it came, without escapes")
    void subjectAndFallback() {
        var name = Generators.letterStrings(4, 10).next();
        assertEquals("Role " + name, SettingNames.aspect("en", "role." + name));
        assertEquals("zz" + name, SettingNames.aspect("en", "zz\u001B[31m" + name));
        assertEquals("zz" + name, SettingNames.value("en", "landing", "zz\u001B[31m" + name));
    }

    @ParameterizedTest(name = "{0}: {1}")
    @CsvSource({"base, unknown", "base, landing.main", "role.implement, unknown"})
    @DisplayName("a value the operator types stays as it is, also where the catalogue has a text of that name")
    void typedValueStays(String aspect, String typed) {
        assertEquals(typed, SettingNames.value("de", aspect, typed));
    }
}
