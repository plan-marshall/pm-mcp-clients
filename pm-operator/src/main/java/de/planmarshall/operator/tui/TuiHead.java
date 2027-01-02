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

import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * The lines that stand between the header and the rows of a level and never scroll: what a plan does and
 * how far it is ({@code doc/design/terminal-client/16-plan-view.adoc#full-screen-tree}). They are no rows,
 * so no key selects them.
 *
 * @param lines the lines
 */
public record TuiHead(List<Line> lines) {

    /**
     * One line of the head.
     *
     * @param segments the text, cut at its end where the line is too narrow
     * @param right    what stands at the right end and is never cut, or an empty text
     * @param link     the word of the line that is a link, or {@code null}
     */
    public record Line(List<TuiSegment> segments, String right, @Nullable TuiLink link) {
        /**
         * @param segments the text, cut at its end where the line is too narrow
         * @param right    what stands at the right end and is never cut, or an empty text
         * @param link     the word of the line that is a link, or {@code null}
         */
        public Line {
            segments = List.copyOf(segments);
            Objects.requireNonNull(right, "right");
        }

        /**
         * @param text the text of a line without a role, a right end or a link
         */
        public Line(String text) {
            this(List.of(TuiSegment.plain(text)), "", null);
        }
    }

    /**
     * @param lines the lines
     */
    public TuiHead {
        lines = List.copyOf(lines);
    }
}
