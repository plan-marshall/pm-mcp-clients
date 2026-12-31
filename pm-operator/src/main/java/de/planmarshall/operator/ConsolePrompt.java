/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator;

import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.overview.NeedsOperatorKind;
import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.Style;

/**
 * Formats the terminal client prompt of the agreed console design: {@code pm › } when nothing
 * needs the operator, {@code pm !18 › } while items wait, and the lifecycle or connection state
 * while the runtime is stopping, upgrading, stopped or reconnecting.
 *
 * <p>The prompt itself is the same in every language; the lifecycle and connection words and the
 * badge texts come from the message catalogue, each with its plural
 * (04-console.adoc#prompt).
 */
public final class ConsolePrompt {

    static final String PROMPT_BASE = "pm";
    static final String PROMPT_SUFFIX = " " + Glyphs.CHEVRON + " ";
    private static final String DEFAULT_LOCALE = "en";
    private static final String BADGE_QUESTIONS = "operator.console.badge.questions";
    private static final String BADGE_WAIVERS = "operator.console.badge.waivers";
    static final String BADGE_FALLBACK = "operator.console.badge.fallback";
    private static final String QUESTION_WORD = "question";
    private static final String COUNT = "count";

    private ConsolePrompt() {
    }

    /**
     * Formats the prompt of the agreed console design: {@code pm › } when nothing needs the
     * operator, {@code pm !18 › } with the count of what needs the operator, and the lifecycle or
     * connection state in place of the count while the runtime is stopping, upgrading, stopped or
     * reconnecting.
     *
     * @param needs        the count of items that need the operator
     * @param lifecycle    the runtime's lifecycle state, or {@code null} while it runs
     * @param reconnecting {@code true} if the event stream is lost
     * @param style        the colour roles and weights the terminal allows
     * @return the formatted prompt string
     */
    public static String format(int needs, @Nullable String lifecycle, boolean reconnecting, Style style) {
        return format(DEFAULT_LOCALE, needs, lifecycle, reconnecting, style);
    }

    /**
     * Formats the prompt of the agreed console design in one interface language.
     *
     * @param locale       the interface locale
     * @param needs        the count of items that need the operator
     * @param lifecycle    the runtime's lifecycle state, or {@code null} while it runs
     * @param reconnecting {@code true} if the event stream is lost
     * @param style        the colour roles and weights the terminal allows
     * @return the formatted prompt string
     */
    public static String format(String locale, int needs, @Nullable String lifecycle, boolean reconnecting,
                        Style style) {
        Objects.requireNonNull(style, "style");
        var base = style.paint(Style.Role.PLACE, PROMPT_BASE);
        if (reconnecting) {
            var text = MessageCatalogue.format(locale, "operator.frame.reconnecting", Map.of());
            return base + " " + style.paint(Style.Role.DANGER, text) + PROMPT_SUFFIX;
        }
        if (lifecycle != null && !lifecycle.isBlank() && !"running".equalsIgnoreCase(lifecycle)) {
            var state = lifecycle.toLowerCase(Locale.ROOT);
            if ("draining".equals(state)) {
                state = "stopping";
            }
            if ("stopped".equals(state)) {
                return base + " ("
                                    + MessageCatalogue.format(locale, "operator.system.prompt_stopped", Map.of())
                                    + ")" + PROMPT_SUFFIX;
            }
            var word = MessageCatalogue.format(locale, "operator.system.badge", Map.of("state", state));
            return base + " [" + word + "]" + PROMPT_SUFFIX;
        }
        if (needs <= 0) {
            return base + PROMPT_SUFFIX;
        }
        return base + " " + style.paint(Style.Role.ATTENTION, "!") + needs + PROMPT_SUFFIX;
    }

    /**
     * Formats a badge for a waiting item count according to 04-console.adoc.
     *
     * @param kind  the item kind
     * @param count the waiting count
     * @return the formatted badge text, or {@code null} if count &lt;= 0
     */
    public static @Nullable String formatBadge(String kind, int count) {
        return formatBadge(DEFAULT_LOCALE, kind, count);
    }

    /**
     * Formats a badge for a waiting item count according to 04-console.adoc.
     *
     * @param locale the interface locale
     * @param kind   the item kind
     * @param count  the waiting count
     * @return the formatted badge text, or {@code null} if count &lt;= 0
     */
    public static @Nullable String formatBadge(String locale, String kind, int count) {
        Objects.requireNonNull(kind, "kind");
        if (count <= 0) {
            return null;
        }
        return MessageCatalogue.format(locale, badgeKey(kind),
                            Map.of(COUNT, count, "kind", kindWord(locale, kind)));
    }

    /**
     * The catalogue key of the badge of a kind: every kind of the contract has its own badge. The
     * word is resolved to the contract's kind first, so the badge reads every word
     * {@link NeedsOperatorKind#fromValue} reads, and in addition the console's word {@code question}
     * for a decision; a word this version does not know reads the fallback badge,
     * which names the kind by its shared word.
     *
     * @param kind the item kind
     * @return the badge key of the kind, or {@link #BADGE_FALLBACK} for a kind this version does not know
     */
    static String badgeKey(String kind) {
        return switch (badgeKind(kind)) {
            case DECISION -> BADGE_QUESTIONS;
            case WAIVER -> BADGE_WAIVERS;
            case WAITS_FOR_YOU -> "operator.console.badge.operator_waits";
            case INTEGRITY_HOLD -> "operator.console.badge.integrity_holds";
            case STALLED -> "operator.console.badge.stalled";
            case OVERDUE -> "operator.console.badge.overdue";
            case CONDITION -> "operator.console.badge.conditions";
            case HELD -> "operator.console.badge.held";
            case LANDING_FAILED -> "operator.console.badge.landing_failed";
            case FINDINGS -> "operator.console.badge.findings";
            case SETUP -> "operator.console.badge.setup_needs";
            case CREDENTIAL -> "operator.console.badge.credential";
            case CLEANUP_DUE -> "operator.console.badge.cleanup_due";
            case DISK_SHORT -> "operator.console.badge.disk_short";
            case KIT_REFUSED -> "operator.console.badge.kit_refused";
            case OTHER -> BADGE_FALLBACK;
        };
    }

    /**
     * The kind a badge is selected by: the console word {@code question} is not a word of the
     * contract and is read as a {@link NeedsOperatorKind#DECISION} here; every other word is
     * resolved by {@link NeedsOperatorKind#fromWireOrOther}.
     *
     * @param kind the item kind
     * @return the resolved kind, {@link NeedsOperatorKind#OTHER} for a word this version does not know
     */
    private static NeedsOperatorKind badgeKind(String kind) {
        if (QUESTION_WORD.equalsIgnoreCase(kind.trim())) {
            return NeedsOperatorKind.DECISION;
        }
        return NeedsOperatorKind.fromWireOrOther(kind);
    }

    /**
     * The word a fallback badge names its kind by: the runtime's word is resolved to the contract's
     * kind first ({@link NeedsOperatorKind#fromWireOrOther}, which reads the aliases and answers
     * {@code other} for a word this version does not know), and the word is the catalogue's text of
     * that kind (shared/texts-and-languages.adoc). The key is built from the resolved kind only, so a
     * runtime word that happens to name another key of the pack ({@code title}, {@code count}) reads
     * as another reason, never as that key's text.
     *
     * @param locale the interface locale
     * @param kind   the item kind
     * @return the shared word of the resolved kind ({@code overview.needs.<kind>}), or the word of a
     *         reason this version does not know ({@code common.unknown}) — never the wire word
     */
    static String kindWord(String locale, @Nullable String kind) {
        if (kind == null || kind.isBlank()) {
            return MessageCatalogue.format(locale, "common.unknown", Map.of());
        }
        var resolved = NeedsOperatorKind.fromWireOrOther(kind);
        return MessageCatalogue.format(locale, "overview.needs." + resolved.value(), Map.of());
    }

    /**
     * Formats a badge for machine onboarding step.
     *
     * @param currentStep the step the run stopped at: the one it goes on with after the last step done
     * @param totalSteps  total steps (8)
     * @return formatted setup badge e.g. "setup 3/8"
     */
    public static String formatMachineSetupBadge(int currentStep, int totalSteps) {
        return formatMachineSetupBadge(DEFAULT_LOCALE, currentStep, totalSteps);
    }

    /**
     * Formats a badge for machine onboarding step.
     *
     * @param locale      the interface locale
     * @param currentStep the step the run stopped at: the one it goes on with after the last step done
     * @param totalSteps  total steps (8)
     * @return formatted setup badge e.g. "setup 3/8"
     */
    public static String formatMachineSetupBadge(String locale, int currentStep, int totalSteps) {
        return MessageCatalogue.format(locale, "operator.console.badge.setup",
                            Map.of("done", currentStep, "total", totalSteps));
    }

    /**
     * Formats a badge for project onboarding step.
     *
     * @param projectId   project ID or checkout directory name
     * @param currentStep 1-based current step
     * @param totalSteps  total steps
     * @return formatted project setup badge e.g. "setup pm-mcp-clients 5/9"
     */
    public static String formatProjectSetupBadge(String projectId, int currentStep, int totalSteps) {
        return formatProjectSetupBadge(DEFAULT_LOCALE, projectId, currentStep, totalSteps);
    }

    /**
     * Formats a badge for project onboarding step.
     *
     * @param locale      the interface locale
     * @param projectId   project ID or checkout directory name
     * @param currentStep 1-based current step
     * @param totalSteps  total steps
     * @return formatted project setup badge e.g. "setup pm-mcp-clients 5/9"
     */
    public static String formatProjectSetupBadge(String locale, String projectId, int currentStep, int totalSteps) {
        // A project's name comes from its checkout's directory: it is untrusted text and reaches
        // the prompt and the window title, so it is sanitised like every other runtime text.
        return MessageCatalogue.format(locale, "operator.console.badge.setup_project",
                            Map.of("project", TerminalSanitizer.sanitizeLine(
                                                                    Objects.requireNonNull(projectId, "projectId")),
                                                "done", currentStep, "total", totalSteps));
    }
}
