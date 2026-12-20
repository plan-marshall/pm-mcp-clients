/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;

@DisplayName("config check wire codec")
@EnableGeneratorController
class ConfigCheckCodecTest {

    @ParameterizedTest
    @EnumSource(ConfigFindingClass.class)
    @DisplayName("round-trips a finding of every class")
    void roundTripsEveryClass(ConfigFindingClass classification) throws Exception {
        var file = Generators.letterStrings(3, 8).next() + ".yaml";
        var pointer = "/" + Generators.letterStrings(2, 6).next();
        var reason = Generators.letterStrings(4, 12).next();
        var finding = new ConfigCheckFinding(file, pointer, 7, reason, classification);

        var decoded = ConfigCheckFinding.fromJson(finding.toJson());

        assertEquals(finding, decoded);
    }

    @Test
    @DisplayName("round-trips the result with the refusing classes reported")
    void resultRoundTrip() throws Exception {
        var file = Generators.letterStrings(3, 8).next() + ".yaml";
        var result = new ConfigCheckResult(List.of(
                new ConfigCheckFinding(file, "/" + Generators.letterStrings(2, 6).next(), null,
                        Generators.letterStrings(4, 12).next(), ConfigFindingClass.REFUSE_LIFECYCLE),
                new ConfigCheckFinding(file, null, Generators.integers(1, 40).next(),
                        Generators.letterStrings(4, 12).next(), ConfigFindingClass.REFUSE_USE),
                new ConfigCheckFinding(file, "/" + Generators.letterStrings(2, 6).next(),
                        Generators.integers(1, 40).next(), Generators.letterStrings(4, 12).next(),
                        ConfigFindingClass.DEGRADE)));

        var decoded = ConfigCheckResult.fromJson(result.toJson());

        assertEquals(result, decoded);
        assertEquals(2, decoded.findings().stream().filter(f -> f.classification().refusing()).count());
        assertFalse(decoded.findings().getLast().classification().refusing());
        assertEquals("{\"root\":\"/a\"}", new ConfigCheckRequest("/a").toJson());
    }

    @Test
    @DisplayName("refuses malformed findings, results and requests")
    void refusesMalformedInputs() {
        var missingFile = Map.<String, Object>of("reason", "x", "class", "degrade");
        var missingReason = Map.<String, Object>of("file", "a.yaml", "class", "degrade");
        var unknownClass = Map.<String, Object>of("file", "a.yaml", "reason", "x", "class", "other");
        var invalidLine = Map.<String, Object>of("file", "a.yaml", "reason", "x", "class", "degrade",
                "line", 0);

        assertThrows(IllegalArgumentException.class, () -> new ConfigCheckFinding("", null, null, "x",
                ConfigFindingClass.DEGRADE));
        assertThrows(IllegalArgumentException.class,
                () -> new ConfigCheckFinding("a", null, 0, "x", ConfigFindingClass.DEGRADE));
        assertThrows(IllegalArgumentException.class, () -> new ConfigCheckRequest(" "));
        assertThrows(IOException.class, () -> ConfigCheckFinding.fromMap(missingFile));
        assertThrows(IOException.class, () -> ConfigCheckFinding.fromMap(missingReason));
        assertThrows(IOException.class, () -> ConfigCheckFinding.fromMap(unknownClass));
        assertThrows(IOException.class, () -> ConfigCheckFinding.fromMap(invalidLine));
        assertThrows(IOException.class, () -> ConfigCheckFinding.fromJson("[]"));
        assertThrows(IOException.class, () -> ConfigCheckResult.fromJson("[]"));
        assertThrows(IOException.class, () -> ConfigCheckResult.fromJson("{}"));
        assertThrows(IOException.class, () -> ConfigCheckResult.fromJson("{\"findings\":[1]}"));
        assertNull(ConfigFindingClass.fromWireOrNull("unknown"));
    }
}
