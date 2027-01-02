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

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.time.OpenWait;
import de.planmarshall.api.time.PlanResource;
import de.planmarshall.api.time.PlanTime;

/**
 * What a plan's page shows beside its process: where its time went, what it asks the operator, what
 * holds it, and whether it is pausing.
 *
 * @param resource     the plan's resource, which carries its time, or {@code null} where it could not be read
 * @param readAt       the moment the resource was read
 * @param asked        what waits for the operator, or {@code null}
 * @param pausingPoint the point a pausing plan holds at ({@code task}, {@code phase}, or empty where the
 *                     runtime names none), or {@code null} while the plan is not pausing
 * @param overdue      whether a wait takes longer than it may, which stops nothing
 */
public record PlanFacts(@Nullable PlanResource resource, Instant readAt, @Nullable Asked asked,
@Nullable String pausingPoint, boolean overdue) {

    /** Nothing is known beside the process. */
    public static final PlanFacts NONE = new PlanFacts(null, Instant.EPOCH, null, null, false);

    /**
     * What a plan asks the operator, or what holds it.
     *
     * @param what    which of them it is
     * @param text     the question, or the kind of what waits
     * @param command  the command that answers it, or an empty text
     * @param since    since when it waits, or {@code null}
     */
    public record Asked(What what, String text, String command, @Nullable Instant since) {

        /** What waits for the operator. */
        public enum What {
            /** A decision. */
            DECISION,
            /** A hold. */
            HOLD,
            /** Anything else, such as a waiver. */
            OTHER
        }

        /**
         * @param what    which of them it is
         * @param text     the question, or the kind of what waits
         * @param command  the command that answers it, or an empty text
         * @param since    since when it waits, or {@code null}
         */
        public Asked {
            Objects.requireNonNull(what, "what");
            Objects.requireNonNull(text, "text");
            Objects.requireNonNull(command, "command");
        }
    }

    /**
     * @param resource     the plan's resource, or {@code null}
     * @param readAt       the moment the resource was read
     * @param asked        what waits for the operator, or {@code null}
     * @param pausingPoint the point a pausing plan holds at, or {@code null}
     * @param overdue      whether a wait takes longer than it may
     */
    public PlanFacts {
        Objects.requireNonNull(readAt, "readAt");
    }

    /** @return where the plan's time went, or {@code null} where the runtime serves none */
    @Nullable
    PlanTime time() {
        return resource == null ? null : resource.time();
    }

    /** @return what the plan waits for now, the wait that speaks for it first */
    List<OpenWait> waits() {
        var time = time();
        return time == null || time.now() == null ? List.of() : time.now().waits();
    }

    /**
     * The time since a moment the runtime named. It is counted from the moment the runtime answered,
     * and what has passed here since then is added, so the two clocks need not agree.
     *
     * @param since the moment
     * @param now   the client's present
     * @return the time since then, never negative
     */
    Duration since(Instant since, Instant now) {
        var time = time();
        var age = time == null ? Duration.between(since, now) : Duration.between(since, time.asOf()).plus(elapsed(now));
        return age.isNegative() ? Duration.ZERO : age;
    }

    /**
     * @param now the client's present
     * @return the time since the resource was read, never negative
     */
    Duration elapsed(Instant now) {
        var elapsed = Duration.between(readAt, now);
        return elapsed.isNegative() ? Duration.ZERO : elapsed;
    }
}
