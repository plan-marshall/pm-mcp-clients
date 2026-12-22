/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.identity;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.json.JsonTree;

/**
 * The identity mark of a project or of an epic: two letters, a colour and, only where the operator
 * chose one, a glyph.
 * <p>
 * The runtime chooses and sends the mark. A client never derives one: where the wire carries none, the
 * client shows none. The member that carries it is {@value #MEMBER} on the record of the project or
 * epic itself, and {@value #PROJECT_MEMBER} or {@value #EPIC_MEMBER} on a record that only names one.
 *
 * @param letters an upper case letter followed by an upper case letter or a digit
 * @param colour  the colour's wire name, a hue or an epic tone; not a closed set for a reader
 * @param glyph   the glyph's wire name, or {@code null} when the operator chose none
 */
public record IdentityMark(String letters, String colour, @Nullable String glyph) {

    /** The wire member of the mark of the record's own project or epic. */
    public static final String MEMBER = "mark";

    /** The wire member of the mark of a project a record names. */
    public static final String PROJECT_MEMBER = "project_mark";

    /** The wire member of the mark of an epic a record names. */
    public static final String EPIC_MEMBER = "epic_mark";

    /** The member of a mark that carries its glyph. */
    public static final String GLYPH_MEMBER = "glyph";

    private static final String KEY_LETTERS = "letters";
    private static final String KEY_COLOUR = "colour";
    private static final Pattern GRAMMAR = Pattern.compile("[A-Z][A-Z0-9]");

    /**
     * @throws IllegalArgumentException when the letters do not follow their grammar or the colour is
     *                                  blank
     */
    public IdentityMark {
        Objects.requireNonNull(letters, KEY_LETTERS);
        Objects.requireNonNull(colour, KEY_COLOUR);
        if (!GRAMMAR.matcher(letters).matches()) {
            throw new IllegalArgumentException("Identity mark letters must be [A-Z][A-Z0-9]");
        }
        if (colour.isBlank()) {
            throw new IllegalArgumentException("Identity mark colour must not be blank");
        }
    }

    /**
     * Reads a mark from a parsed JSON value. A value that is no well-formed mark reads as no mark: a
     * client then shows the name alone rather than letters the runtime did not send.
     *
     * @param value the parsed value of the member, or {@code null} when it is absent
     * @return the mark, or {@code null} when the value holds none
     */
    public static @Nullable IdentityMark fromValue(@Nullable Object value) {
        var map = JsonTree.asObject(value);
        if (map == null) {
            return null;
        }
        var letters = JsonTree.string(map, KEY_LETTERS);
        var colour = JsonTree.string(map, KEY_COLOUR);
        if (letters == null || colour == null || colour.isBlank() || !GRAMMAR.matcher(letters).matches()) {
            return null;
        }
        return new IdentityMark(letters, colour, JsonTree.string(map, GLYPH_MEMBER));
    }

    /**
     * Writes a mark as a member of a record's map; no mark writes no member.
     *
     * @param target the map of the record
     * @param member the wire member
     * @param mark   the mark, or {@code null}
     */
    public static void write(Map<String, Object> target, String member, @Nullable IdentityMark mark) {
        if (mark != null) {
            target.put(member, mark.toMap());
        }
    }

    /**
     * @return the map representation
     */
    public Map<String, Object> toMap() {
        var map = new LinkedHashMap<String, Object>();
        map.put(KEY_LETTERS, letters);
        map.put(KEY_COLOUR, colour);
        if (glyph != null) {
            map.put(GLYPH_MEMBER, glyph);
        }
        return map;
    }

    /**
     * @return the letters in brackets, the form a terminal prints before the name
     */
    public String bracketed() {
        return "[" + letters + "]";
    }
}
