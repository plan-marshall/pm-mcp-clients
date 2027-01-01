/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator.planview;

import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.process.NodeState;
import de.planmarshall.api.process.ProcessEnded;
import de.planmarshall.api.process.ProcessTree;
import de.planmarshall.operator.planview.PlanViewLevel.EndedInfo;
import de.planmarshall.operator.tui.Glyphs;
import lombok.experimental.UtilityClass;

/**
 * How a plan ended, in the words of {@code doc/design/shared/work-actions.adoc#outcomes}.
 */
@UtilityClass
final class PlanEnd {

    private static final Set<String> REACHED = Set.of("completed", "merged", "no_change", "released", "handed_back");
    private static final Set<String> MISSED = Set.of("cancelled", "abandoned", "returned", "aborted");

    /**
     * @param locale  the interface locale
     * @param outcome the outcome as the runtime sent it
     * @return its word
     */
    String word(String locale, String outcome) {
        return MessageCatalogue.format(locale, "overview.ended.outcome",
                            Map.of("outcome", outcome.strip().toLowerCase(Locale.ROOT)));
    }

    /**
     * @param outcome the outcome as the runtime sent it
     * @param ascii   whether the sign comes from the ASCII table
     * @return its sign, a neutral one for an outcome that says neither success nor failure; its word stands beside it as the name of the line
     */
    RouteSign sign(String outcome, boolean ascii) {
        var known = outcome.strip().toLowerCase(Locale.ROOT);
        if (!REACHED.contains(known) && !MISSED.contains(known)) {
            return new RouteSign(ascii ? Glyphs.ascii(Glyphs.SQUARE) : Glyphs.SQUARE, null, null);
        }
        var sign = RouteSign.of(REACHED.contains(known) ? NodeState.DONE : NodeState.FAILED, ascii);
        return new RouteSign(sign.glyph(), sign.role(), null);
    }

    /**
     * @param tree the plan's process
     * @param info what the list the plan was opened from knows of its end, or {@code null}
     * @return how the plan ended, or {@code null} while it has not
     */
    @Nullable
    ProcessEnded of(ProcessTree tree, @Nullable EndedInfo info) {
        var served = tree.ended();
        if (info != null) {
            return served == null ? new ProcessEnded(info.outcome(), info.reason(), info.endedAt())
                                : new ProcessEnded(ProcessEnded.UNNAMED.equals(served.outcome()) ? info.outcome() : served.outcome(),
                                                    served.reason() == null ? info.reason() : served.reason(),
                                                    served.endedAt() == null ? info.endedAt() : served.endedAt());
        }
        if (served != null) {
            return served;
        }
        return "ended".equalsIgnoreCase(tree.phaseState()) ? new ProcessEnded(ProcessEnded.UNNAMED, null, null) : null;
    }
}
