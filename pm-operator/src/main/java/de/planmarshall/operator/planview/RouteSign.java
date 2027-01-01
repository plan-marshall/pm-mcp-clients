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

import org.jspecify.annotations.Nullable;

import de.planmarshall.api.process.NodeState;
import de.planmarshall.api.time.TimeGroup;
import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.Style;

/**
 * The sign of a line of a plan's route and the word a printed line has beside it, where a screen
 * reader or a log has the line alone ({@code shared/plan-route.adoc#terminal}).
 *
 * @param glyph   the sign
 * @param role    the role it is drawn with, or {@code null}
 * @param wordKey the catalogue key of its word, or {@code null} for a line that has no state
 */
record RouteSign(String glyph, Style.@Nullable Role role, @Nullable String wordKey) {

    private static final String HERE = "plan.route.word.here";
    private static final String WAITS = "plan.route.word.waits";

    /** A line that opens and has no state of its own. */
    static RouteSign fold(boolean ascii) {
        return new RouteSign(ascii ? Glyphs.ascii(Glyphs.COLLAPSED) : Glyphs.COLLAPSED, null, null);
    }

    static RouteSign of(NodeState state, boolean ascii) {
        return new RouteSign(Glyphs.stateGlyph(state, ascii), role(state), switch (state) {
            case DONE -> "plan.node.state.done";
            case RUNNING -> "plan.node.state.running";
            case WAITING_FOR_OPERATOR -> HERE;
            case FAILED -> "plan.node.state.failed";
            case PLANNED -> "plan.node.state.planned";
            case NOT_TAKEN -> "plan.node.state.not_taken";
            case NOT_IN_PLAN -> "plan.node.state.not_in_plan";
        });
    }

    /** What is on the way to where the plan stands while nothing of it runs. */
    static RouteSign here(boolean needsOperator, boolean ascii) {
        var state = needsOperator ? NodeState.WAITING_FOR_OPERATOR : NodeState.RUNNING;
        return of(state, ascii).saying(HERE);
    }

    /** What waits itself. */
    static RouteSign waits(TimeGroup group, boolean ascii) {
        return new RouteSign(ascii ? group.plainSign() : group.sign(), group == TimeGroup.OPERATOR
                            ? Style.Role.ATTENTION : null, WAITS);
    }

    static RouteSign toDo(boolean ascii) {
        return of(NodeState.PLANNED, ascii).saying("plan.route.word.to_do");
    }

    static RouteSign toCome(boolean ascii) {
        return of(NodeState.PLANNED, ascii).saying("plan.route.word.to_come");
    }

    RouteSign saying(String key) {
        return new RouteSign(glyph, role, key);
    }

    private static Style.@Nullable Role role(NodeState state) {
        return switch (state) {
            case DONE -> Style.Role.DONE;
            case FAILED -> Style.Role.DANGER;
            case RUNNING -> Style.Role.RUNNING;
            case WAITING_FOR_OPERATOR -> Style.Role.ATTENTION;
            case PLANNED, NOT_TAKEN, NOT_IN_PLAN -> null;
        };
    }
}
