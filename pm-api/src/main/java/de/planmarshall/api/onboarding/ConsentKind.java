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

import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * The closed list of consent kinds of the use cases (UC-ONB-1..10, consents table): every action
 * that looks at the machine or acts on it is preceded by a consent state of its kind.
 *
 * <p>The title of a kind is the name of the action in lists and remembered lines; whether it can
 * be remembered and what <em>no</em> does are part of the kind.
 */
public enum ConsentKind {

    /** Look for the executables of the harnesses the profiles know, and run their version probe. */
    SCAN_HARNESSES("scan_harnesses", Remembering.OFFERED, NoBehavior.STAYS),

    /** Download the makers' icons of the found harnesses once, through the runtime. */
    FETCH_ICONS("fetch_icons", Remembering.OFFERED, NoBehavior.GOES_ON),

    /** Run the login probe of each chosen harness. */
    PROBE_HARNESS_LOGIN("probe_harness_login", Remembering.OFFERED, NoBehavior.STAYS),

    /** Run an unknown harness to verify its draft profile. */
    VERIFY_HARNESS_PROFILE("verify_harness_profile", Remembering.NEVER, NoBehavior.STAYS),

    /** Run the model probe of each enrolled harness. */
    PROBE_HARNESS_MODELS("probe_harness_models", Remembering.OFFERED, NoBehavior.STAYS),

    /** A task of the steward on the default harness, with its expected tokens. */
    MODEL_ADVICE("model_advice", Remembering.OFFERED, NoBehavior.GOES_ON),

    /** Write, read, and delete one test entry in the chosen OS credential store. */
    CHECK_CREDENTIAL_STORE("check_credential_store", Remembering.OFFERED, NoBehavior.STAYS),

    /** Look for the CLI tools of the providers and the credentials already stored. */
    SCAN_PROVIDERS("scan_providers", Remembering.OFFERED, NoBehavior.STAYS),

    /** Call each chosen provider with its credential, and run its CLI tool. */
    VERIFY_PROVIDERS("verify_providers", Remembering.OFFERED, NoBehavior.STAYS),

    /** Read a project's checkout and run its host tools' version probes. */
    INSPECT_CHECKOUT("inspect_checkout", Remembering.OFFERED, NoBehavior.STAYS),

    /** Run the named scripts of a project's checkout, each with its arguments. */
    RUN_CHECKOUT_SCRIPTS("run_checkout_scripts", Remembering.OFFERED, NoBehavior.GOES_ON),

    /** A role task whose expected tokens are shown first. */
    MODEL_COST("model_cost", Remembering.OFFERED, NoBehavior.GOES_ON),

    /** Ask the organisation's registry for a newer release of this machine's platform. */
    CHECK_UPDATES("check_updates", Remembering.OFFERED, NoBehavior.GOES_ON),

    /** Replace a skill of the machine's kit by an update whose intake raised nothing, without the confirmation. */
    UPDATE_KIT_SKILL("update_kit_skill", Remembering.ONLY, NoBehavior.STAYS),

    /** Replace an MCP server of the machine's kit by such an update, without the confirmation. */
    UPDATE_KIT_SERVER("update_kit_server", Remembering.ONLY, NoBehavior.STAYS),

    /** Replace the skills adopted from a project's checkout by such an update, without the confirmation. */
    UPDATE_PROJECT_SKILL("update_project_skill", Remembering.ONLY, NoBehavior.STAYS),

    /** Ask the release source each item of the kit records for a newer release, once a day. */
    CHECK_KIT_UPDATES("check_kit_updates", Remembering.ONLY, NoBehavior.GOES_ON),

    /** Upgrade to a newer version the check found, as soon as no work runs. */
    INSTALL_RELEASE("install_release", Remembering.ONLY, NoBehavior.GOES_ON),

    /** Look for a local speech model of the speech role and run its check. */
    SCAN_SPEECH_MODEL("scan_speech_model", Remembering.OFFERED, NoBehavior.GOES_ON),

    /** Let the browser's own recognition turn what the operator dictates into text. */
    TRANSCRIBE_BROWSER("transcribe_browser", Remembering.ONLY, NoBehavior.GOES_ON),

    /** Send what the operator dictates to the chosen speech provider, with its credential. */
    TRANSCRIBE_PROVIDER("transcribe_provider", Remembering.ONLY, NoBehavior.GOES_ON),

    /** The automatic run: every consent of the steps it needs, listed in full, for this run only. */
    AUTO_RUN("auto_run", Remembering.NEVER, NoBehavior.BACK_TO_MODE);

    /** What <em>no</em> does with a consent of the kind. */
    public enum NoBehavior {

        /** For a required action the state stays and nothing was done. */
        STAYS("stays"),

        /** For an optional action the process goes on without it. */
        GOES_ON("goes_on"),

        /** The automatic run's <em>no</em> goes back to {@code onboard.mode}. */
        BACK_TO_MODE("back_to_mode");

        private final String wireValue;

        NoBehavior(String wireValue) {
            this.wireValue = wireValue;
        }

        /**
         * @return the wire value
         */
        public String wireValue() {
            return wireValue;
        }
    }

    /** Whether a consent of a kind is remembered, and whether it is given for one run at all. */
    private enum Remembering {

        /** The consent is for one run only. */
        NEVER(List.of(ConsentAnswer.YES, ConsentAnswer.NO)),

        /** The consent is given for one run or remembered. */
        OFFERED(List.of(ConsentAnswer.YES, ConsentAnswer.YES_REMEMBER, ConsentAnswer.NO)),

        /**
         * The consent allows what the clients use or the runtime does later, not an action of its
         * state, so it is remembered or not given.
         */
        ONLY(List.of(ConsentAnswer.YES_REMEMBER, ConsentAnswer.NO));

        private final List<ConsentAnswer> answers;

        Remembering(List<ConsentAnswer> answers) {
            this.answers = answers;
        }
    }

    private final String wireValue;
    private final Remembering remembering;
    private final NoBehavior noBehavior;

    ConsentKind(String wireValue, Remembering remembering, NoBehavior noBehavior) {
        this.wireValue = wireValue;
        this.remembering = remembering;
        this.noBehavior = noBehavior;
    }

    /**
     * @return the wire value of the kind, e.g. {@code scan_harnesses}
     */
    public String wireValue() {
        return wireValue;
    }

    /**
     * @return {@code true} if the consent can be remembered ({@code yes, and don't ask again})
     */
    public boolean rememberable() {
        return remembering != Remembering.NEVER;
    }

    /**
     * @return {@code true} if the consent is only remembered: {@code yes} for one run is not
     *         offered
     */
    public boolean onlyRemembered() {
        return remembering == Remembering.ONLY;
    }

    /**
     * @return the answers the consent state of the kind offers, in the order it shows them
     */
    public List<ConsentAnswer> answers() {
        return remembering.answers;
    }

    /**
     * @return what <em>no</em> does with a consent of the kind
     */
    public NoBehavior noBehavior() {
        return noBehavior;
    }

    /**
     * @return the message key of the kind's title in lists and remembered lines
     */
    public String titleKey() {
        return this == AUTO_RUN ? "onboard.auto.consent.title" : "common.consent.kind." + wireValue;
    }

    /**
     * Resolves a consent kind from its wire value or its enum name.
     *
     * @param value wire value, e.g. {@code scan_harnesses}, or enum name
     * @return the kind, or {@code null} if unmatched
     */
    public static @Nullable ConsentKind fromWire(@Nullable String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        for (var kind : values()) {
            if (kind.wireValue.equalsIgnoreCase(value) || kind.name().equalsIgnoreCase(value)) {
                return kind;
            }
        }
        return null;
    }

    /**
     * Resolves a consent kind from its wire value or its enum name.
     *
     * @param value wire value or enum name
     * @return the kind
     * @throws IllegalArgumentException if the value is unknown
     */
    public static ConsentKind parse(String value) {
        var kind = fromWire(value);
        if (kind == null) {
            throw new IllegalArgumentException("Unknown ConsentKind: " + value);
        }
        return kind;
    }
}
