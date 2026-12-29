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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.util.List;
import java.util.Locale;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@EnableGeneratorController
@DisplayName("QrCodeRenderer")
class QrCodeRendererTest {

    @Test
    @DisplayName("rejects null text")
    void rejectsNullText() {
        assertThrows(NullPointerException.class, () -> QrCodeRenderer.render(null, null));
    }

    @Test
    @DisplayName("renders QR code with Unicode half-block characters")
    void rendersUnicodeHalfBlocks() {
        var output = QrCodeRenderer.render("http://127.0.0.1:7420/pair#code=KXQB-MRTN", null);

        assertNotNull(output);
        assertFalse(output.isBlank());
        assertAll(
                            () -> assertTrue(output.contains("▄") || output.contains("█") || output.contains("▀"),
                                                "Output should contain Unicode block characters"),
                            () -> assertTrue(output.lines().count() > 10,
                                                "QR code should span multiple terminal lines")
        );
    }

    @Test
    @DisplayName("renders QR code with side lines")
    void rendersWithSideLines() {
        var sideLines = List.of(
                            "http://127.0.0.1:7420/pair#code=TBZC-HQPL",
                            "Code TBZC-HQPL, valid until 14:35"
        );
        var output = QrCodeRenderer.render("http://127.0.0.1:7420/pair#code=TBZC-HQPL", sideLines);

        assertAll(
                            () -> assertTrue(output.contains("http://127.0.0.1:7420/pair#code=TBZC-HQPL")),
                            () -> assertTrue(output.contains("Code TBZC-HQPL, valid until 14:35"))
        );
    }

    @Test
    @DisplayName("in ASCII the side lines stand below the code at its left edge, within 80 columns")
    void asciiSideLinesStandBelowTheCode() {
        var code = Generators.letterStrings(8, 8).next().toUpperCase(Locale.ROOT);
        var url = "http://127.0.0.1:7420/pair#code=" + code;
        var validity = "Code " + code + ", valid until 14:35";

        var lines = QrCodeRenderer.render(url, List.of(url, validity), true).lines().toList();

        assertAll(
                            () -> assertEquals("      " + url, lines.get(lines.size() - 2)),
                            () -> assertEquals("      " + validity, lines.getLast()),
                            () -> assertTrue(lines.stream().allMatch(line -> line.length() <= 80),
                                                "a line is wider than the terminal: " + lines)
        );
    }

    @Test
    @DisplayName("a half-block code has a quiet zone of four modules on every side")
    void halfBlockCodeHasAQuietZoneOfFour() {
        var url = pairingUrl();

        var drawing = QrCodeRenderer.draw(url, false);

        var rows = drawing.rows();
        assertAll(
                            // A URL of 40 characters is a code of 29 modules: 37 with the zone, two to a row.
                            () -> assertEquals(37, drawing.columns()),
                            () -> assertEquals(19, rows.size()),
                            () -> assertTrue(rows.stream().allMatch(row -> row.length() == 37), rows.toString()),
                            () -> assertTrue(rows.get(0).isBlank() && rows.get(1).isBlank(), "four light module rows above"),
                            () -> assertTrue(rows.get(2).startsWith("    ") && rows.get(2).charAt(4) != ' ',
                                                "four light modules left of the corner square: " + rows.get(2)),
                            () -> assertTrue(rows.get(2).endsWith("    ") && rows.get(2).charAt(32) != ' ',
                                                "four light modules right of the corner square: " + rows.get(2)),
                            () -> assertTrue(rows.get(17).isBlank() && rows.get(18).isBlank(), "four light module rows below")
        );
    }

    @Test
    @DisplayName("an ASCII code has the same quiet zone, two characters to a module")
    void asciiCodeHasAQuietZoneOfFour() {
        var url = pairingUrl();

        var drawing = QrCodeRenderer.draw(url, true);

        var rows = drawing.rows();
        assertAll(
                            () -> assertEquals(74, drawing.columns()),
                            () -> assertEquals(37, rows.size()),
                            () -> assertTrue(rows.subList(0, 4).stream().allMatch(String::isBlank), rows.toString()),
                            () -> assertTrue(rows.get(4).startsWith("        ##"), rows.get(4)),
                            () -> assertTrue(rows.subList(33, 37).stream().allMatch(String::isBlank), rows.toString()),
                            () -> assertTrue(rows.stream().allMatch(row -> row.chars().allMatch(c -> c == ' ' || c == '#')),
                                                rows.toString())
        );
    }

    private static String pairingUrl() {
        return "http://127.0.0.1:7420/pair#code=" + Generators.letterStrings(8, 8).next().toUpperCase(Locale.ROOT);
    }
}
