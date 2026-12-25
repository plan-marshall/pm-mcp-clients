/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator.transcript;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.jline.utils.WCWidth;

import de.planmarshall.operator.tui.Glyphs;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;

/**
 * Checks the colour rule on the attribute lines of captures generated inside this test run
 * (PLAN-26): a role colour only on a one- or two-cell glyph, no faint text (faint only on the
 * rule {@code ─}), and a selection drawn as plain reverse video. Screens that a later plan still
 * rebuilds carry a line in {@code screen-captures/colour-rule-allowlist.txt}; every other screen
 * must comply. The operator's own capture files are never read.
 *
 * <p>Only the set {@code colour-rule} is checked. It holds one capture of each kind of screen; the
 * sets of the plans repeat those kinds in other states and languages, which use the same styles, and
 * running them all here would add minutes to every build of the integration tests. A new kind of
 * screen gets its line in {@code colour-rule.txt}.
 */
@DisplayName("pm-operator colour rule on generated screen captures")
@EnabledOnOs({OS.MAC, OS.LINUX})
class AttributeColourCheckIT {

    private static final String CAPTURE_SET = "colour-rule";
    private static final String ALLOWLIST = "screen-captures/colour-rule-allowlist.txt";
    private static final String ATTRS_SUFFIX = ".attrs.txt";
    private static final int RULE = 0x2500;

    private static final Set<Integer> GLYPHS = glyphs();
    private static final Set<String> FALLBACK_GLYPHS = fallbackGlyphs();

    /**
     * One screen allowed to fail until the plan named as its owner rebuilds it.
     *
     * @param screen        the capture file's screen name (the file name without its suffix)
     * @param ownerPlan     the plan that rebuilds the screen and removes the entry
     * @param justification why the screen is allowed to fail until then
     */
    record AllowEntry(String screen, String ownerPlan, String justification) {
    }

    @Test
    @DisplayName("every generated capture obeys the colour rule or is allowlisted")
    void generatedCapturesObeyColourRule() throws Exception {
        var output = Files.createTempDirectory(Path.of("target"), "colour-rule-");
        var captures = new ScreenCaptureIT();
        for (var capture : ScreenCaptureIT.readSet(CAPTURE_SET)) {
            captures.capture(capture, output);
        }
        for (var capture : ScreenCaptureIT.readSet(CAPTURE_SET)) {
            assertTrue(Files.exists(output.resolve(capture.name() + ATTRS_SUFFIX)),
                                "no attribute lines were written for " + capture.name());
        }

        var failures = failures(output, readAllowlist());

        assertTrue(failures.isEmpty(), "the colour rule failed on captures generated in this run:\n"
                            + String.join("\n", failures));
    }

    @Test
    @DisplayName("a planted capture with a role colour on a text cell fails the check, unless it is allowlisted")
    void plantedCaptureFailsTheCheck(@TempDir Path planted) throws Exception {
        Files.writeString(planted.resolve("clean.txt"), "  \u2713 done\n");
        Files.writeString(planted.resolve("clean" + ATTRS_SUFFIX), "row 1: 0-1 - 2-2 c2 3-6 -\n");
        assertEquals(List.of(), failures(planted, Map.of()));

        Files.writeString(planted.resolve("planted.txt"), "  \u2713 done\n");
        Files.writeString(planted.resolve("planted" + ATTRS_SUFFIX), "row 1: 0-3 - 4-7 c2\n");

        assertEquals(List.of("planted: row 1 cols 4-7 carry role colour c2 on text, not one glyph"),
                            failures(planted, Map.of()));
        assertEquals(List.of(), failures(planted,
                            Map.of("planted", new AllowEntry("planted", "PLAN-0", "a later plan rebuilds it"))));
    }

    private static List<Path> captures(Path output) throws IOException {
        try (Stream<Path> files = Files.list(output)) {
            return files.filter(path -> path.getFileName().toString().endsWith(ATTRS_SUFFIX)).sorted().toList();
        }
    }

    /**
     * @param output    the directory the captures were written to
     * @param allowlist the screens allowed to fail
     * @return one line per capture that breaks the colour rule and is not allowlisted
     */
    private static List<String> failures(Path output, Map<String, AllowEntry> allowlist) throws IOException {
        var failures = new ArrayList<String>();
        for (var attrs : captures(output)) {
            var name = attrs.getFileName().toString();
            var screen = name.substring(0, name.length() - ATTRS_SUFFIX.length());
            var text = output.resolve(screen + ".txt");
            assertTrue(Files.exists(text), "the screen text of " + screen + " was not written");
            var violations = violations(Files.readString(text, StandardCharsets.UTF_8),
                                Files.readString(attrs, StandardCharsets.UTF_8));
            if (!violations.isEmpty() && !allowlist.containsKey(screen)) {
                failures.add(screen + ": " + String.join("; ", violations));
            }
        }
        return failures;
    }

    @Test
    @DisplayName("the allowlist is empty: every screen has been rebuilt")
    void allowlistIsEmpty() throws Exception {
        assertEquals(Map.of(), readAllowlist());
    }

    @Test
    @DisplayName("the allowlist names one screen per line with an owner plan and a justification")
    void allowlistHasTheDocumentedFormat() throws Exception {
        var errors = allowlistErrors(readResourceLines(ALLOWLIST));
        assertTrue(errors.isEmpty(), "the colour allowlist is malformed:\n" + String.join("\n", errors));
    }

    @Test
    @DisplayName("a role colour on a text cell is a violation, on a single glyph it is not")
    void validatorSeparatesGlyphColourFromTextColour() {
        var textCell = violations("  ! waits for you", "row 1: 0-1 - 2-2 c3 3-4 c3 5-17 -\n");
        var glyphCell = violations("  \u2713 done", "row 1: 0-1 - 2-2 c2 3-6 -\n");
        var word = violations("  \u2713 done", "row 1: 0-1 - 2-6 c2\n");
        var boldHeader = violations("abc", "row 1: 0-2 b\n");

        assertFalse(textCell.isEmpty(), "a role colour on a text cell is a violation");
        assertTrue(glyphCell.isEmpty(), "a role colour on a one-cell glyph is allowed: " + glyphCell);
        assertFalse(word.isEmpty(), "a coloured run carrying text is a violation");
        assertTrue(boldHeader.isEmpty(), "an ordinary bold header is allowed: " + boldHeader);
    }

    @Test
    @DisplayName("faint is a violation on text, but allowed on the whole rule line")
    void validatorAllowsFaintOnlyOnTheRuleLine() {
        var faintText = violations("abc", "row 1: 0-2 d\n");
        var faintRule = violations("\u2500\u2500\u2500", "row 1: 0-2 d\n");
        var faintRuleWithReservedCell = violations("\u2500\u2500\u2500", "row 1: 0-3 d\n");

        assertFalse(faintText.isEmpty(), "faint on text is a violation");
        assertTrue(faintRule.isEmpty(), "faint on the rule is allowed: " + faintRule);
        assertTrue(faintRuleWithReservedCell.isEmpty(),
                            "faint on the rule and its reserved last cell is allowed: " + faintRuleWithReservedCell);
    }

    @Test
    @DisplayName("an ASCII fallback glyph may carry the role colour")
    void validatorAllowsAsciiFallbackGlyphColour() {
        var asciiGlyphCell = violations("  + done", "row 1: 0-1 - 2-2 c2 3-6 -\n");
        var twoCellAsciiFallback = violations("  || waits", "row 1: 0-1 - 2-3 c3 4-9 -\n");
        var twoCharAsciiFallback = violations("  <> decision", "row 1: 0-1 - 2-3 c2 4-12 -\n");

        assertTrue(asciiGlyphCell.isEmpty(), "a role colour on an ASCII fallback glyph is allowed: "
                            + asciiGlyphCell);
        assertTrue(twoCellAsciiFallback.isEmpty(),
                            "a two-cell ASCII fallback glyph may carry its role colour: " + twoCellAsciiFallback);
        assertTrue(twoCharAsciiFallback.isEmpty(),
                            "a two-character ASCII fallback glyph may carry its role colour: " + twoCharAsciiFallback);
    }

    @Test
    @DisplayName("a role colour, bold or faint on a selected cell is a violation")
    void validatorRejectsSelectionAttributes() {
        var reverseColour = violations("  \u2713 done", "row 1: 0-1 - 2-2 rc2 3-6 r\n");
        var selectedBold = violations("abc", "row 1: 0-2 rb\n");
        var selectedFaint = violations("abc", "row 1: 0-2 rd\n");

        assertFalse(reverseColour.isEmpty(), "a role colour on a selected cell is a violation");
        assertFalse(selectedBold.isEmpty(), "bold on a selected cell is a violation");
        assertFalse(selectedFaint.isEmpty(), "faint on a selected cell is a violation");
    }

    @Test
    @DisplayName("a background colour is always a violation")
    void validatorRejectsBackgroundColour() {
        var background = violations("abc", "row 1: 0-2 g4\n");
        var backgroundSelected = violations("abc", "row 1: 0-2 rg4\n");

        assertFalse(background.isEmpty(), "a background colour is a violation");
        assertFalse(backgroundSelected.isEmpty(), "a background colour on a selected cell is a violation");
    }

    /**
     * @param screenText the visible screen, one line per row
     * @param attrsText  the attribute lines of the same screen
     * @return one message per cell run that breaks the colour rule
     */
    static List<String> violations(String screenText, String attrsText) {
        var lines = screenText.split("\n", -1);
        var violations = new ArrayList<String>();
        var attrLines = attrsText.split("\n", -1);
        for (var attrLine : attrLines) {
            if (attrLine.isBlank()) {
                continue;
            }
            var trimmed = attrLine.strip();
            var parts = trimmed.split("\\s+");
            if (parts.length < 3 || !"row".equals(parts[0]) || !parts[1].endsWith(":")) {
                violations.add("unreadable attribute line: " + trimmed);
                continue;
            }
            int row;
            try {
                row = Integer.parseInt(parts[1].substring(0, parts[1].length() - 1));
            } catch (NumberFormatException _) {
                violations.add("unreadable row number: " + trimmed);
                continue;
            }
            var text = row - 1 < lines.length ? lines[row - 1] : "";
            for (int index = 2; index + 1 < parts.length; index += 2) {
                var range = parts[index].split("-", -1);
                if (range.length != 2) {
                    violations.add("unreadable run " + parts[index] + " on row " + row);
                    continue;
                }
                int start;
                int end;
                try {
                    start = Integer.parseInt(range[0]);
                    end = Integer.parseInt(range[1]);
                } catch (NumberFormatException _) {
                    violations.add("unreadable run " + parts[index] + " on row " + row);
                    continue;
                }
                checkRun(row, start, end, parts[index + 1], text, violations);
            }
        }
        return List.copyOf(violations);
    }

    private static void checkRun(int row, int start, int end, String style, String text,
                        List<String> violations) {
        boolean bold = false;
        boolean dim = false;
        boolean reverse = false;
        int colour = -1;
        int background = -1;
        int index = 0;
        while (index < style.length()) {
            char flag = style.charAt(index);
            if (flag == '-') {
                index++;
            } else if (flag == 'b') {
                bold = true;
                index++;
            } else if (flag == 'd') {
                dim = true;
                index++;
            } else if (flag == 'r') {
                reverse = true;
                index++;
            } else if (flag == 'c' || flag == 'g') {
                int digits = index + 1;
                while (digits < style.length() && Character.isDigit(style.charAt(digits))) {
                    digits++;
                }
                if (digits == index + 1) {
                    violations.add("row " + row + " has a " + (flag == 'c' ? "colour" : "background-colour")
                                        + " token without a number: " + style);
                    return;
                }
                int parsed = Integer.parseInt(style.substring(index + 1, digits));
                if (flag == 'c') {
                    colour = parsed;
                } else {
                    background = parsed;
                }
                index = digits;
            } else {
                violations.add("row " + row + " has an unreadable style token: " + style);
                return;
            }
        }
        var cells = columns(text, end + 1);
        var ruleLine = text.strip().matches("[-\\u2500]+");
        if (background >= 0) {
            violations.add("row " + row + " cols " + start + "-" + end
                                + " carry a background colour g" + background);
        }
        if (reverse && bold) {
            violations.add("row " + row + " cols " + start + "-" + end
                                + " carry bold on a selected cell");
        }
        if (reverse && dim) {
            violations.add("row " + row + " cols " + start + "-" + end
                                + " carry faint on a selected cell");
        } else if (dim) {
            for (int column = start; column <= end; column++) {
                if (cells[column] != RULE && !(ruleLine && (cells[column] == '-' || cells[column] == ' '))) {
                    violations.add("row " + row + " cols " + start + "-" + end
                                        + " are faint on text, faint is only the rule \u2500");
                    break;
                }
            }
        }
        if (colour >= 0) {
            if (reverse) {
                violations.add("row " + row + " cols " + start + "-" + end
                                    + " carry a role colour on a selected cell");
                return;
            }
            if (!isGlyph(cells, start, end)) {
                violations.add("row " + row + " cols " + start + "-" + end
                                    + " carry role colour c" + colour + " on text, not one glyph");
            }
        }
    }

    private static boolean isGlyph(int[] cells, int start, int end) {
        if (start >= cells.length) {
            return false;
        }
        var first = cells[start];
        boolean same = true;
        for (int column = start; column <= end && column < cells.length; column++) {
            same = same && cells[column] == first;
        }
        int width = first < 0 ? -1 : WCWidth.wcwidth(first);
        if (same && GLYPHS.contains(first) && (width == 1 || width == 2) && end - start + 1 == width) {
            return true;
        }
        var fallback = new StringBuilder();
        for (int column = start; column <= end && column < cells.length; column++) {
            if (cells[column] > 0) {
                fallback.appendCodePoint(cells[column]);
            }
        }
        return FALLBACK_GLYPHS.contains(fallback.toString());
    }

    /**
     * @param text    one screen line
     * @param columns the number of cells to cover
     * @return the code point drawn in each cell, a space beyond the line
     */
    private static int[] columns(String text, int columns) {
        var cells = new int[columns];
        Arrays.fill(cells, ' ');
        int column = 0;
        for (int index = 0; index < text.length(); ) {
            int codePoint = text.codePointAt(index);
            index += Character.charCount(codePoint);
            int width = Math.max(1, WCWidth.wcwidth(codePoint));
            for (int cell = 0; cell < width && column + cell < columns; cell++) {
                cells[column + cell] = codePoint;
            }
            column += width;
        }
        return cells;
    }

    private static Set<String> fallbackGlyphs() {
        var fallbacks = new HashSet<String>();
        fallbacks.add("!");
        for (var codePoint : Glyphs.utf8Table().codePoints().toArray()) {
            fallbacks.add(Glyphs.ascii(new String(Character.toChars(codePoint))));
        }
        return Set.copyOf(fallbacks);
    }

    private static Set<Integer> glyphs() {
        var glyphs = Glyphs.utf8Table().codePoints().boxed().collect(Collectors.toSet());
        glyphs.add((int) '!');
        for (var codePoint : Glyphs.utf8Table().codePoints().toArray()) {
            var fallback = Glyphs.ascii(new String(Character.toChars(codePoint)));
            if (fallback.length() == 1) {
                glyphs.add((int) fallback.charAt(0));
            }
        }
        return Set.copyOf(glyphs);
    }

    static Map<String, AllowEntry> readAllowlist() throws IOException {
        var lines = readResourceLines(ALLOWLIST);
        var errors = allowlistErrors(lines);
        if (!errors.isEmpty()) {
            throw new IllegalStateException("malformed colour allowlist: " + String.join("; ", errors));
        }
        var entries = new HashMap<String, AllowEntry>();
        for (var line : lines) {
            var trimmed = line.strip();
            if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                continue;
            }
            var parts = trimmed.split("\\|", -1);
            entries.put(parts[0].strip(), new AllowEntry(parts[0].strip(), parts[1].strip(),
                                parts[2].strip()));
        }
        return Map.copyOf(entries);
    }

    private static List<String> allowlistErrors(List<String> lines) {
        var errors = new ArrayList<String>();
        var seen = new HashMap<String, Integer>();
        for (int number = 1; number <= lines.size(); number++) {
            var trimmed = lines.get(number - 1).strip();
            if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                continue;
            }
            var parts = trimmed.split("\\|", -1);
            if (parts.length != 3) {
                errors.add("line " + number + " is not 'screen | owner-plan | justification'");
                continue;
            }
            var screen = parts[0].strip();
            var owner = parts[1].strip();
            var justification = parts[2].strip();
            if (screen.isEmpty() || owner.isEmpty() || justification.isEmpty()) {
                errors.add("line " + number + " has an empty field");
            }
            if (!owner.matches("PLAN-\\d+")) {
                errors.add("line " + number + " names no PLAN-NN owner: " + owner);
            }
            var previous = seen.put(screen, number);
            if (previous != null) {
                errors.add("line " + number + " repeats the screen of line " + previous + ": " + screen);
            }
        }
        return List.copyOf(errors);
    }

    private static List<String> readResourceLines(String resource) throws IOException {
        try (InputStream in = AttributeColourCheckIT.class.getClassLoader().getResourceAsStream(resource)) {
            if (in == null) {
                throw new IOException("missing resource " + resource);
            }
            return List.of(new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\n", -1));
        }
    }
}
