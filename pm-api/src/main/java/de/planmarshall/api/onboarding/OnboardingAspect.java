/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.onboarding;

import org.jspecify.annotations.Nullable;

/**
 * The seven aspects of the machine onboarding, in the fixed order of the first run
 * (UC-ONB-3 to UC-ONB-9, state catalogue {@code onboard.language} to
 * {@code onboard.plan-defaults}).
 *
 * <p>A step is numbered as the design numbers it: 1 to {@value #FIRST_RUN_STEPS}, the ecosystems
 * being step 2. Every member of the wire that names a step carries that number: {@code onboard.step}
 * and {@code onboard.steps} of the runtime status, {@code completed_steps} and the keys of
 * {@code step_summaries} of an onboarding state, {@code done} and {@code of} of
 * {@code progress.changed}, and {@code aspects[].step} of the machine settings. A count of done
 * steps is the number of the last step that is done; a step nobody was asked is never counted as
 * done ({@link #stepBefore()}).
 *
 * <p>Each aspect is a compiled sub-workflow of the machine scope, called with
 * {@code onboard_run: first_run} in the guided run and with {@code onboard_run: reconfigure}
 * for a later run from the machine's settings.
 */
public enum OnboardingAspect {

    /** The interface and model languages ({@code language}). */
    LANGUAGE("language", 1, "onboard.step.language"),

    /** The enrolled harnesses and their default ({@code harness}). */
    HARNESSES("harness", 3, "onboard.step.harnesses"),

    /** The models plans may use ({@code catalogue}). */
    MODELS("catalogue", 4, "onboard.step.models"),

    /** The model assigned to every role ({@code roles}). */
    ROLES("roles", 5, "onboard.step.roles"),

    /** The credential store ({@code store}). */
    CREDENTIALS("store", 6, "onboard.step.credentials"),

    /** The machine's providers ({@code providers}). */
    PROVIDERS("providers", 7, "onboard.step.providers"),

    /** How plans run by default ({@code defaults}). */
    PLANS("defaults", 8, "onboard.step.plans");

    /**
     * The number of steps of the first run. Step 2, the ecosystems ({@code onboard.step.ecosystems}),
     * is a step of the run whose aspect this catalogue does not carry yet, so the count is one more
     * than the aspects listed here.
     */
    public static final int FIRST_RUN_STEPS = 8;

    /** The step of the ecosystems, which has a name and no aspect here. */
    private static final int ECOSYSTEMS_STEP = 2;

    /** The message key of the name of the ecosystems' step. */
    private static final String ECOSYSTEMS_STEP_NAME_KEY = "onboard.step.ecosystems";

    private final String wireValue;
    private final int step;
    private final String stepNameKey;

    OnboardingAspect(String wireValue, int step, String stepNameKey) {
        this.wireValue = wireValue;
        this.step = step;
        this.stepNameKey = stepNameKey;
    }

    /**
     * @return the wire value used in the aspect's state ids
     */
    public String wireValue() {
        return wireValue;
    }

    /**
     * @return the number of the aspect's step as the design numbers the first run, 1 to
     *         {@value #FIRST_RUN_STEPS}
     */
    public int step() {
        return step;
    }

    /**
     * The number of the last step that is done when a run stands in this aspect: the step of the
     * aspect before it. A step without an aspect lies between two aspects and was asked of nobody,
     * so it is not counted.
     *
     * @return the step of the aspect before this one, or {@code 0} for the first aspect
     */
    public int stepBefore() {
        int before = 0;
        for (var aspect : values()) {
            if (aspect.step < step) {
                before = Math.max(before, aspect.step);
            }
        }
        return before;
    }

    /**
     * The step a run goes on with after the last one that is done: the next step that has an
     * aspect.
     *
     * @param done the number of the last step that is done, {@code 0} when none is
     * @return the step, at most {@value #FIRST_RUN_STEPS}
     */
    public static int stepAfter(int done) {
        for (var aspect : values()) {
            if (aspect.step > done) {
                return aspect.step;
            }
        }
        return FIRST_RUN_STEPS;
    }

    /**
     * @param step a step of the first run, as the design numbers it
     * @return the aspect of the step, or {@code null} for a step without an aspect
     */
    public static @Nullable OnboardingAspect ofStep(int step) {
        for (var aspect : values()) {
            if (aspect.step == step) {
                return aspect;
            }
        }
        return null;
    }

    /**
     * The name of a step of the first run, also of the one whose aspect this catalogue does not
     * carry: the one source both clients name a step from.
     *
     * @param step a step of the first run, as the design numbers it
     * @return the message key of the step's name ({@code onboard.step.*}), or {@code null} for a
     *         number that is no step of the run
     */
    public static @Nullable String stepNameKeyOf(int step) {
        if (step == ECOSYSTEMS_STEP) {
            return ECOSYSTEMS_STEP_NAME_KEY;
        }
        var aspect = ofStep(step);
        return aspect != null ? aspect.stepNameKey : null;
    }

    /**
     * @return the message key of the aspect's step name ({@code onboard.step.*})
     */
    public String stepNameKey() {
        return stepNameKey;
    }

    /**
     * Resolves an aspect from its wire value or its enum name.
     *
     * @param value wire value, e.g. {@code harness}, or enum name, e.g. {@code HARNESSES}
     * @return the aspect, or {@code null} if unmatched
     */
    public static @Nullable OnboardingAspect fromWire(@Nullable String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        for (var aspect : values()) {
            if (aspect.wireValue.equalsIgnoreCase(value) || aspect.name().equalsIgnoreCase(value)) {
                return aspect;
            }
        }
        return null;
    }

    /**
     * Resolves an aspect from its wire value or its enum name.
     *
     * @param value wire value or enum name
     * @return the aspect
     * @throws IllegalArgumentException if the value is unknown
     */
    public static OnboardingAspect parse(String value) {
        var aspect = fromWire(value);
        if (aspect == null) {
            throw new IllegalArgumentException("Unknown OnboardingAspect: " + value);
        }
        return aspect;
    }
}
