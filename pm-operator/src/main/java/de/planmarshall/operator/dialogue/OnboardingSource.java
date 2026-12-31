/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator.dialogue;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.onboarding.OnboardingAspect;
import de.planmarshall.api.runtime.RuntimeClient;
import de.planmarshall.operator.OperatorGate;
import de.planmarshall.operator.OperatorRefusedException;

/**
 * The machine onboarding as a {@link StateDialogue.Source}: the runtime's onboarding state machine
 * ({@code CLI-UC-S-06}, {@code CLI-UC-P-01}). A chosen link is sent as {@code POST
 * /api/v1/onboarding/step} with the link's id and the values of its typed fields, which is how both
 * clients drive the machine onboarding.
 */
@SuppressWarnings("java:S1075")
public final class OnboardingSource implements StateDialogue.Source {

    /** The path of the current onboarding state. */
    public static final String STATE_PATH = "/api/v1/onboarding/state";

    /** The path a chosen link is sent to. */
    public static final String STEP_PATH = "/api/v1/onboarding/step";

    /** The state the automatic run ends in: its {@code change:<aspect>} links run one aspect again. */
    private static final String RESULT_STATE = "auto.result";
    private static final String CHANGE_PREFIX = "change:";
    private static final String SETTINGS_PREFIX = "settings.";
    /** The settings' state, whose {@code reconfigure:<aspect>} links run one aspect again as well. */
    private static final String SETTINGS_STATE = "settings.choose";
    private static final String RECONFIGURE_PREFIX = "reconfigure:";
    /** The fact by which a later run's own state names the aspect it runs again. */
    private static final String FACT_ASPECT = "aspect";

    private final RuntimeClient runtime;
    private final OperatorGate gate;
    private final List<OnboardingAspect> aspects;
    private final int totalSteps;
    private String lastStateId = "";
    /**
     * Whether the run stands in an aspect it entered by a {@code change:<aspect>} link of the
     * automatic run's result, or by a {@code reconfigure:<aspect>} link of the settings a step out
     * of such a change led to, or in one whose state serves the aspect it runs again. The run stands
     * in the states of the first run, and their ids do not say it, so the source keeps it from the
     * link that entered the aspect until the runtime reports the result again or a state outside the
     * steps. A setup started again inside such a run has only what the state serves.
     */
    private boolean changing;

    /**
     * @param runtime the runtime client
     * @param gate    the operator gate an answer is sent through
     */
    public OnboardingSource(RuntimeClient runtime, OperatorGate gate) {
        this(runtime, gate, List.of(OnboardingAspect.values()));
    }

    /**
     * @param runtime the runtime client
     * @param gate    the operator gate an answer is sent through
     * @param aspects the machine onboarding aspects whose states the dialogue names as a step; the
     *                number of steps is the first run's own
     *                ({@link OnboardingAspect#FIRST_RUN_STEPS}), whatever the list holds
     */
    public OnboardingSource(RuntimeClient runtime, OperatorGate gate, List<OnboardingAspect> aspects) {
        this(runtime, gate, aspects, OnboardingAspect.FIRST_RUN_STEPS);
    }

    /**
     * @param runtime    the runtime client
     * @param gate       the operator gate an answer is sent through
     * @param totalSteps the total steps of the onboarding run
     */
    OnboardingSource(RuntimeClient runtime, OperatorGate gate, int totalSteps) {
        this(runtime, gate, List.of(OnboardingAspect.values()), totalSteps);
    }

    private OnboardingSource(RuntimeClient runtime, OperatorGate gate, List<OnboardingAspect> aspects, int totalSteps) {
        this.runtime = Objects.requireNonNull(runtime, "runtime");
        this.gate = Objects.requireNonNull(gate, "gate");
        this.aspects = List.copyOf(Objects.requireNonNull(aspects, "aspects"));
        this.totalSteps = totalSteps;
    }

    /**
     * @return the machine onboarding aspects
     */
    List<OnboardingAspect> aspects() {
        return aspects;
    }

    @Override
    public StateDialogue.Frame fetch() throws IOException {
        var response = runtime.send(HttpRequest.get(STATE_PATH));
        if (response.status() != 200) {
            throw new IOException("the onboarding state answered HTTP " + response.status());
        }
        return noted(StateDialogue.fromJson(response.bodyText(), totalSteps, false));
    }

    @Override
    public boolean laterRun() {
        return changing;
    }

    @Override
    public StateDialogue.Frame choose(String linkId) throws IOException {
        return choose(linkId, Map.of());
    }

    @Override
    public StateDialogue.Frame choose(String linkId, Map<String, Object> values) throws IOException {
        gate.verifyAct();
        var entersChange = (RESULT_STATE.equals(lastStateId) && linkId.startsWith(CHANGE_PREFIX))
                            || (SETTINGS_STATE.equals(lastStateId) && linkId.startsWith(RECONFIGURE_PREFIX));
        var body = new LinkedHashMap<String, Object>();
        body.putAll(values);
        // A typed value named link never overwrites the link id the state is answering.
        body.put("link", linkId);
        var response = runtime.send(HttpRequest.json("POST", STEP_PATH,
                            JsonTree.write(body)));
        if (response.status() != 200) {
            throw new OperatorRefusedException("onboard", response);
        }
        if (entersChange) {
            changing = true;
        }
        return noted(StateDialogue.fromJson(response.bodyText(), totalSteps, false));
    }

    /**
     * Keeps the state the runtime reported, and ends a change of the result where the run returned
     * from it: to the result, or to the settings its step out leads to. No link of the aspect's
     * states ends the setup, so the run reaches its end through one of the two. A step's state that
     * serves the aspect it runs again ({@code aspect}) is a later run's own; the first run's state of
     * the same id serves none.
     *
     * @param frame the state the runtime reported
     * @return the same state
     */
    private StateDialogue.Frame noted(StateDialogue.Frame frame) {
        lastStateId = frame.stateId();
        if (RESULT_STATE.equals(lastStateId) || lastStateId.startsWith(SETTINGS_PREFIX)) {
            changing = false;
        } else if (frame.facts().get(FACT_ASPECT) instanceof String aspect && !aspect.isBlank()) {
            changing = true;
        }
        return frame;
    }
}
