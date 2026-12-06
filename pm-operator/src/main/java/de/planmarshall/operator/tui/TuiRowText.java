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

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;

/**
 * Turns a composed line into the segments of a row: a caller that already knows its text keeps
 * composing one line and names the parts the design gives a role, and every part it does not name
 * stays plain.
 *
 * <p>A mark is taken at its first occurrence after the part before it, so the order of the marks is
 * the order of the line, and a mark the line does not hold adds no role — the line still reads
 * byte-for-byte as it was composed.
 */
@UtilityClass
public class TuiRowText {

    /**
     * One part of a line and the role the design gives it.
     *
     * @param text the visible text of the part
     * @param role the role
     */
    public record Mark(String text, Style.Role role) {
    }

    /**
     * @param line  the composed line
     * @param marks the parts that carry a role, in the order they appear
     * @return the line as segments: the marked parts in their role, everything else plain
     */
    public static List<TuiSegment> segments(String line, Mark... marks) {
        var segments = new ArrayList<TuiSegment>(marks.length * 2 + 1);
        var offset = 0;
        for (var mark : marks) {
            if (!mark.text().isEmpty()) {
                var index = line.indexOf(mark.text(), offset);
                if (index >= 0) {
                    if (index > offset) {
                        segments.add(TuiSegment.plain(line.substring(offset, index)));
                    }
                    segments.add(TuiSegment.styled(mark.text(), mark.role()));
                    offset = index + mark.text().length();
                }
            }
        }
        if (offset < line.length()) {
            segments.add(TuiSegment.plain(line.substring(offset)));
        }
        return List.copyOf(segments);
    }
}
