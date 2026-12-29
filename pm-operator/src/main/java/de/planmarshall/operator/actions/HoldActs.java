/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator.actions;

import java.util.Map;
import java.util.Set;

import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.operator.tui.Glyphs;

/**
 * The label and the mnemonic of the acts a hold offers.
 *
 * <p>Which acts a hold has is the runtime's word ({@code HoldRecord.acts()},
 * {@code doc/design/shared/work-actions.adoc#holds}); the menu and the hold dialogue read their labels and
 * keys from here, so they cannot drift apart.
 */
public final class HoldActs {

    /** The act that accepts an integrity hold's changed file. */
    public static final String ACCEPT = "accept";

    /** The act that aborts a plan held by an integrity hold. */
    public static final String ABORT = "abort";

    /** The act that ends a held plan. */
    public static final String END_PLAN = "end_plan";

    /** The act that cancels a held epic. */
    public static final String CANCEL_EPIC = "cancel_epic";

    /** The act that shows a failed landing's pull request. */
    public static final String SHOW_PR = "show_pr";

    /** The act that gives up a move's removal from git. */
    public static final String GIVE_UP_REMOVAL = "give_up_removal";

    /** The act that lets an overdue wait observe what it awaits at once. */
    public static final String OBSERVE_NOW = "observe_now";

    /** The act that cancels the CI runs an overdue wait awaits. */
    public static final String CANCEL_RUN = "cancel_run";

    private static final String KEY_PREFIX = "operator.actions.key.";

    private static final Set<String> WITHOUT_CONSENT = Set.of("retry", "recycle", OBSERVE_NOW, SHOW_PR, "grant",
                        "add_credential", "raise_budget");

    private HoldActs() {
    }

    /**
     * @param locale the interface locale
     * @param act    the runtime's act
     * @return whether the catalogue names the act and its key, so that a menu or a prompt can offer it
     */
    public static boolean isKnown(String locale, String act) {
        return MessageCatalogue.hasKey(locale, labelKey(act)) && MessageCatalogue.hasKey(locale, KEY_PREFIX + keyName(act));
    }

    /**
     * @param act the runtime's act
     * @return whether the act is sent without a question because it can be undone or changes nothing; every
     *         other act, one this version does not know included, confirms first
     */
    public static boolean needsNoConsent(String act) {
        return WITHOUT_CONSENT.contains(act);
    }

    /**
     * @param locale the interface locale
     * @param act    the runtime's act
     * @return the localized label of the act
     */
    public static String label(String locale, String act) {
        return MessageCatalogue.format(locale, labelKey(act), Map.of());
    }

    private static String labelKey(String act) {
        return switch (act) {
            case ACCEPT -> "control.hold.act.accept_change";
            case ABORT -> "control.hold.act.abort_plan";
            case END_PLAN -> "control.hold.act.end_plan";
            case CANCEL_EPIC -> "control.hold.act.cancel_epic";
            case SHOW_PR -> "operator.actions.hold.act.show_pr";
            case GIVE_UP_REMOVAL -> "control.hold.act.give_up_removal";
            case OBSERVE_NOW -> "control.hold.act.observe_now";
            case CANCEL_RUN -> "control.hold.act.cancel_run";
            case "retry" -> "control.hold.act.retry";
            case "recycle" -> "control.hold.act.recycle";
            case "grant" -> "operator.actions.hold.act.grant";
            case "add_credential" -> "operator.actions.hold.act.add_credential";
            case "raise_budget" -> "operator.actions.hold.act.raise_budget";
            default -> "control.hold.act." + act;
        };
    }

    /**
     * @param locale the interface locale
     * @param act    the runtime's act
     * @return the label of the act without the dots that promise a dialogue, for the dialogue itself
     */
    public static String question(String locale, String act) {
        var label = label(locale, act);
        return label.endsWith(Glyphs.ELLIPSIS) ? label.substring(0, label.length() - Glyphs.ELLIPSIS.length()) : label;
    }

    /**
     * @param act the runtime's act
     * @return the catalogue name of the act's mnemonic
     */
    public static String keyName(String act) {
        return switch (act) {
            case ACCEPT -> "accept_change";
            case ABORT -> "abort_plan";
            default -> act;
        };
    }
}
