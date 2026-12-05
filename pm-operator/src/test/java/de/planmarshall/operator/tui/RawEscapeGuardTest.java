/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator.tui;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The raw-escape and glyph-literal guard of CLI-VD-P-01 and CLI-VD-P-02: a test that fails on a raw
 * {@code ESC[} outside {@link Style} or a glyph literal outside {@link Glyphs}, scanned over every
 * source of the operator tree.
 *
 * <p>Input-key constants are exempt from the {@code ESC[} rule because a key sequence is a key, not
 * a style; {@link Style} itself is exempt because it is where the SGR sequences live. The OSC
 * literals (the clipboard's OSC 52, the notification's OSC 9, the window title's OSC 0/2 and the
 * hyperlink's OSC 8) are no {@code ESC[} sequence, so the guard neither flags them nor needs to:
 * they are terminal protocol, not colour.
 */
@DisplayName("raw escape and glyph literal guard")
class RawEscapeGuardTest {

    /** The non-ASCII glyphs of {@link Glyphs#utf8Table()}. */
    private static final Set<Integer> GLYPHS = Glyphs.utf8Table().codePoints()
                        .filter(codePoint -> codePoint > 0x7F)
                        .boxed()
                        .collect(Collectors.toUnmodifiableSet());

    /** A {@code \}{@code uXXXX} escape. */
    private static final Pattern UNICODE_ESCAPE = Pattern.compile("\\\\u([0-9a-fA-F]{4})");

    /** A raw CSI sequence: {@code \}{@code u001b[}, the octal {@code \}{@code 033[} or {@code \}{@code 33[}. */
    private static final Pattern RAW_CSI = Pattern.compile("\\\\u001[bB]\\[|\\\\033\\[|\\\\33\\[");

    /** The class the glyph table lives in; glyph literals are its own. */
    private static final Set<String> GLYPH_EXEMPT = Set.of("Glyphs.java");

    /** The style class, where a raw CSI is the style itself. */
    private static final Set<String> CSI_EXEMPT = Set.of("Style.java");

    /** The input-key constants of the registry, which are keys and not styling. */
    private static final Set<String> INPUT_KEY_CSI = Set.of("\\u001b[5~", "\\u001b[6~");

    @Test
    @DisplayName("no main source carries a glyph literal outside Glyphs")
    void noGlyphLiteral() throws IOException {
        var violations = collect(file -> !GLYPH_EXEMPT.contains(file.getFileName().toString()),
                            RawEscapeGuardTest::carriesGlyph);

        assertTrue(violations.isEmpty(), () -> "glyph literals belong in Glyphs:\n" + String.join("\n", violations));
    }

    @Test
    @DisplayName("no main source carries a raw CSI sequence outside Style")
    void noRawCsi() throws IOException {
        var violations = collect(file -> !CSI_EXEMPT.contains(file.getFileName().toString()),
                            literal -> !INPUT_KEY_CSI.contains(literal) && carriesCsi(literal));

        assertTrue(violations.isEmpty(),
                            () -> "raw CSI sequences belong in Style:\n" + String.join("\n", violations));
    }

    @Test
    @DisplayName("the guard fails on a planted glyph and a planted raw escape")
    void failsOnPlantedLiteral() {
        var glyph = scan("class S { String a = \"" + "\\" + "u2713\"; }", "Sample.java");
        var csi = scan("class S { String a = \"" + "\\" + "u001b[31m\"; }", "Sample.java");
        var octal = scan("class S { String a = \"" + "\\" + "33[31m\"; }", "Sample.java");
        var literalEsc = scan("class S { String a = \"" + Character.toString(27) + "[31m\"; }", "Sample.java");

        assertFalse(glyph.isEmpty(), "a planted glyph literal is flagged");
        assertFalse(csi.isEmpty(), "a planted raw CSI is flagged");
        assertFalse(octal.isEmpty(), "the octal spelling of a raw CSI is flagged");
        assertFalse(literalEsc.isEmpty(), "a literal ESC character is flagged");
    }

    @Test
    @DisplayName("the guard passes on a comment and on an OSC literal")
    void passesOnCommentAndOsc() {
        var sample = "class S { // \u2713\nString a = \"" + "\\" + "u001B]0;\"; }";

        assertTrue(scan(sample, "Sample.java").isEmpty(), sample);
    }

    private static List<String> collect(Predicate<Path> usable, Predicate<String> check) throws IOException {
        var violations = new ArrayList<String>();
        for (var source : sources()) {
            if (!usable.test(source)) {
                continue;
            }
            literals(Files.readString(source, StandardCharsets.UTF_8)).stream()
                                .filter(literal -> check.test(literal.text()))
                                .forEach(literal -> violations.add(
                                                    source.getFileName() + ":" + literal.line() + "  \""
                                                                        + literal.text() + "\""));
        }
        return violations;
    }

    private static boolean carriesGlyph(String literal) {
        if (literal.codePoints().anyMatch(GLYPHS::contains)) {
            return true;
        }
        var matcher = UNICODE_ESCAPE.matcher(literal);
        while (matcher.find()) {
            if (GLYPHS.contains(Integer.parseInt(matcher.group(1), 16))) {
                return true;
            }
        }
        return false;
    }

    private static boolean carriesCsi(String literal) {
        return RAW_CSI.matcher(literal).find() || literal.contains("\u001b[");
    }

    private static List<String> scan(String text, String name) {
        var violations = new ArrayList<String>();
        for (var literal : literals(text)) {
            if (carriesGlyph(literal.text()) || carriesCsi(literal.text())) {
                violations.add(name + ":" + literal.line() + "  \"" + literal.text() + "\"");
            }
        }
        return violations;
    }

    private static List<Path> sources() throws IOException {
        var directory = Path.of("src", "main", "java", "de", "planmarshall", "operator");
        if (!Files.isDirectory(directory)) {
            directory = Path.of("pm-operator", "src", "main", "java", "de", "planmarshall", "operator");
        }
        assertTrue(Files.isDirectory(directory), "the operator sources must be found from " + Path.of("").toAbsolutePath());
        try (Stream<Path> files = Files.walk(directory)) {
            return files.filter(Files::isRegularFile)
                                .filter(path -> path.getFileName().toString().endsWith(".java"))
                                .sorted()
                                .toList();
        }
    }

    /**
     * @param text the source to read
     * @return the content of every string and character literal with its line, comments skipped
     */
    private static List<Literal> literals(String text) {
        var found = new ArrayList<Literal>();
        int line = 1;
        int index = 0;
        while (index < text.length()) {
            char c = text.charAt(index);
            if (c == '\n') {
                line++;
                index++;
            } else if (c == '/' && index + 1 < text.length() && text.charAt(index + 1) == '/') {
                int end = text.indexOf('\n', index);
                if (end < 0) {
                    break;
                }
                index = end;
            } else if (c == '/' && index + 1 < text.length() && text.charAt(index + 1) == '*') {
                int end = text.indexOf("*/", index + 2);
                if (end < 0) {
                    break;
                }
                line += (int) text.substring(index, end).chars().filter(ch -> ch == '\n').count();
                index = end + 2;
            } else if (c == '"' && text.startsWith("\"\"\"", index)) {
                int end = textBlockEnd(text, index + 3);
                found.add(new Literal(text.substring(index + 3, end), line));
                line += (int) text.substring(index, end).chars().filter(ch -> ch == '\n').count();
                index = end + 3;
            } else if (c == '"' || c == '\'') {
                int end = literalEnd(text, index + 1, c);
                found.add(new Literal(text.substring(index + 1, Math.min(end, text.length())), line));
                index = Math.min(end + 1, text.length());
            } else {
                index++;
            }
        }
        return found;
    }

    private static int literalEnd(String text, int from, char quote) {
        int index = from;
        while (index < text.length() && text.charAt(index) != quote && text.charAt(index) != '\n') {
            index += text.charAt(index) == '\\' ? 2 : 1;
        }
        return index;
    }

    private static int textBlockEnd(String text, int from) {
        int index = from;
        while (index < text.length()) {
            if (text.charAt(index) == '\\') {
                index += 2;
            } else if (text.startsWith("\"\"\"", index)) {
                return index;
            } else {
                index++;
            }
        }
        return text.length();
    }

    /**
     * @param text the content of a string or character literal
     * @param line the line it starts on
     */
    private record Literal(String text, int line) {
    }
}
