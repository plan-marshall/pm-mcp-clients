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
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.control.HoldRecord;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.operator.TerminalSanitizer;
import de.planmarshall.operator.tui.Glyphs;

/**
 * The label and the mnemonic of the acts a hold offers.
 *
 * <p>Which acts a hold has is the runtime's word ({@code HoldRecord.acts()},
 * {@code doc/design/shared/work-actions.adoc#holds}); the menu and the hold dialogue read their labels and
 * keys from here, so they cannot drift apart.
 */
public final class HoldActs {

    /** The act that accepts an integrity hold's changed file (legacy wire name). */
    public static final String ACCEPT = "accept";

    /** The contract act that accepts an integrity hold's changed file. */
    public static final String ACCEPT_EDIT = "accept-edit";

    /** The act that takes changed git metadata as the project's baseline. */
    public static final String REBASELINE = "rebaseline";

    /** The contract act that retries a stalled or failed scope at once. */
    public static final String RETRY_NOW = "retry_now";

    /** The contract act that recycles the worker of a stalled task. */
    public static final String RECYCLE_WORKER = "recycle_worker";

    /** The contract act that cancels the held plan or epic. */
    public static final String CANCEL = "cancel";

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
    private static final String RETRY = "retry";
    private static final String RECYCLE = "recycle";
    private static final String LABEL_CANCEL_EPIC = "control.hold.act.cancel_epic";
    private static final String LABEL_ABORT_PLAN = "control.hold.act.abort_plan";
    private static final String LABEL_END_PLAN = "control.hold.act.end_plan";

    private static final Set<String> WITHOUT_CONSENT = Set.of(RETRY, RECYCLE, RETRY_NOW, RECYCLE_WORKER,
                        OBSERVE_NOW, SHOW_PR, "refuse_paths", "stage_again");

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

    /**
     * @param locale the interface locale
     * @param hold   the hold the act is offered by, for the scope of its cancel wording
     * @param act    the runtime's act
     * @return the localized label of the act
     */
    public static String label(String locale, @Nullable HoldRecord hold, String act) {
        if (CANCEL.equals(act)) {
            return MessageCatalogue.format(locale, cancelLabelKey(hold), Map.of());
        }
        if ("commit_or_restore".equals(act)) {
            var path = hold != null && hold.filePath() != null
                                ? TerminalSanitizer.sanitizeLine(hold.filePath()) : "";
            return MessageCatalogue.format(locale, labelKey(act), Map.of("path", path));
        }
        return label(locale, act);
    }

    private static String cancelLabelKey(@Nullable HoldRecord hold) {
        if (hold != null && "epic".equals(hold.subjectKind())) {
            return LABEL_CANCEL_EPIC;
        }
        if (hold != null && "integrity_hold".equals(hold.kind())) {
            return LABEL_ABORT_PLAN;
        }
        return LABEL_END_PLAN;
    }

    private static String labelKey(String act) {
        return switch (act) {
            case ACCEPT, ACCEPT_EDIT -> "control.hold.act.accept_change";
            case ABORT -> LABEL_ABORT_PLAN;
            case END_PLAN, CANCEL -> LABEL_END_PLAN;
            case CANCEL_EPIC -> LABEL_CANCEL_EPIC;
            case SHOW_PR -> "operator.actions.hold.act.show_pr";
            case GIVE_UP_REMOVAL -> "control.hold.act.give_up_removal";
            case OBSERVE_NOW -> "control.hold.act.observe_now";
            case CANCEL_RUN -> "control.hold.act.cancel_run";
            case REBASELINE -> "control.hold.act.rebaseline";
            case RETRY, RETRY_NOW -> "control.hold.act.retry";
            case RECYCLE, RECYCLE_WORKER -> "control.hold.act.recycle";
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
     * @param locale the interface locale
     * @param hold   the hold the act is offered by
     * @param act    the runtime's act
     * @return the label of the act without the dots that promise a dialogue
     */
    public static String question(String locale, @Nullable HoldRecord hold, String act) {
        var label = label(locale, hold, act);
        return label.endsWith(Glyphs.ELLIPSIS) ? label.substring(0, label.length() - Glyphs.ELLIPSIS.length()) : label;
    }

    /**
     * @param act the runtime's act
     * @return the catalogue name of the act's mnemonic
     */
    public static String keyName(String act) {
        return switch (act) {
            case ACCEPT, ACCEPT_EDIT -> "accept_change";
            case ABORT -> "abort_plan";
            case RETRY_NOW -> RETRY;
            case RECYCLE_WORKER -> RECYCLE;
            case CANCEL -> END_PLAN;
            default -> act;
        };
    }
}
