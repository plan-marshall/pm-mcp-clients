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

import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * One run of text of a row's first line and the colour role it carries, or no role.
 *
 * <p>A segment carries the role, never an escape sequence: {@link TuiLayout} maps the role to the
 * terminal's attributes, so a segment's text goes through the same ASCII conversion and the same
 * truncation as every other cell, and a screen written under {@code LANG=C} carries no byte above
 * {@code 0x7F} even where a role applies. Width is counted on the segment's visible text —
 * {@link TuiLayout#displayWidth(String)} — so a single-line segment occupies exactly its code
 * points' cells and nothing more.
 *
 * @param text the visible text of the segment
 * @param role the role the layout renders it with, or {@code null} for the terminal's default
 */
public record TuiSegment(String text, Style.@Nullable Role role) {

    /**
     * @param text the visible text of the segment
     * @param role the role the layout renders it with, or {@code null}
     */
    public TuiSegment {
        Objects.requireNonNull(text, "text");
    }

    /**
     * @param text the visible text
     * @return a segment that carries no role
     */
    public static TuiSegment plain(String text) {
        return new TuiSegment(text, null);
    }

    /**
     * @param text the visible text
     * @param role the role the layout renders it with
     * @return a segment that carries {@code role}
     */
    public static TuiSegment styled(String text, Style.Role role) {
        return new TuiSegment(text, Objects.requireNonNull(role, "role"));
    }
}
