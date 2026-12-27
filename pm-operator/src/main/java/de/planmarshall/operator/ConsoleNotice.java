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

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.decision.DecisionScope;
import de.planmarshall.api.display.Display;
import de.planmarshall.api.event.EventKind;
import de.planmarshall.api.json.JsonNumber;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.overview.NeedsOperatorItem;
import de.planmarshall.api.overview.NeedsOperatorItemRef;
import de.planmarshall.api.overview.NeedsOperatorKind;
import de.planmarshall.api.overview.WorkLocation;
import de.planmarshall.operator.overview.OverviewFormatting;
import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.Style;

/**
 * Formats notice blocks printed above the prompt (via {@code LineReader.printAbove(...)}) when
 * runtime events arrive or asynchronous notifications are displayed (04-console.adoc#pushed).
 *
 * <p>Every text is a key of the message catalogue (area {@code operator}, {@code
 * operator.console.*}), and every value taken from the runtime is put through {@link
 * TerminalSanitizer} before it is composed, so a crafted value cannot move the cursor, write the
 * clipboard, set the window title, or fake a prompt. A value that fills a cell of a one-line
 * template is reduced to a single line; the one untrusted multi-line value, the body of a question,
 * is printed behind the notice's indent one line at a time, so no line of it starts at the
 * beginning of a terminal line.
 */
public final class ConsoleNotice {

    static final String DEFAULT_LOCALE = "en";
    private static final String BULLET = Glyphs.DIAMOND + " ";
    private static final String CHECK = Glyphs.CHECK + " ";
    private static final String DASH = Glyphs.DASH + " ";
    private static final String QUIET = Glyphs.SQUARE + " ";
    private static final String SCOPE = "scope";
    private static final String RECOMMENDATION = "recommendation";
    private static final String OPTION = "option";
    private static final String REASON = "reason";
    private static final String CONDITION = "condition";
    private static final String COUNT = "count";
    private static final String SUBJECT = "subject";
    private static final String ID = "id";
    private static final String LABEL = "label";
    private static final String CHANNEL = "channel";
    private static final String KEY_PROJECT = "project";
    private static final String PLAN_KEY = "plan";
    private static final String KIND_OPERATOR_WAIT = "operator_wait";
    private static final String KIND_LANDING_FAILED = "landing_failed";
    private static final String KIND_OVERDUE = "overdue";
    private static final String KIND_FINDINGS = "findings";
    private static final String KEY_PLAN_ID = "plan_id";
    private static final String KEY_EPIC_ID = "epic_id";
    private static final String KEY_UNKNOWN = "common.unknown";
    private static final String PLAN_PREFIX = "plan ";
    private static final String EPIC_PREFIX = "epic ";
    private static final String DETAIL = "detail";
    private static final String EPIC = "epic";
    private static final String KEY_STYLE = "style";
    private static final String OTHER = "other";
    private static final String SUBJECT_KIND = "subject_kind";
    private static final String WHAT = "what";

    /** The channel of an answer this console posted itself (02-operator-channel.adoc). */
    private static final String CHANNEL_CLI = "cli";

    private ConsoleNotice() {
    }

    /**
     * Sanitizes untrusted model or remote text by removing ANSI escape sequences and control
     * characters. The single rule lives in {@link TerminalSanitizer}; this is its console-facing
     * name.
     *
     * @param text the raw text
     * @return sanitized text safe for terminal rendering
     */
    public static String stripControlSequences(@Nullable String text) {
        return TerminalSanitizer.sanitize(text);
    }

    /**
     * Formats a decision / question notice block in English.
     *
     * @param id             the question id (e.g. "Q-007")
     * @param scope          the plan or epic scope (e.g. "plan fix-relay")
     * @param summary        summary note (e.g. "blocks the plan")
     * @param text           the question body text
     * @param recommendation recommendation string or {@code null}
     * @return multi-line formatted notice
     */
    public static String formatQuestion(String id, String scope, @Nullable String summary, @Nullable String text,
                        @Nullable String recommendation) {
        return formatQuestion(DEFAULT_LOCALE, id, scope, summary, text, recommendation);
    }

    /**
     * Formats a decision / question notice block.
     *
     * @param locale         the interface locale
     * @param id             the question id (e.g. "Q-007")
     * @param scope          the plan or epic scope (e.g. "plan fix-relay")
     * @param summary        summary note (e.g. "blocks the plan")
     * @param text           the question body text
     * @param recommendation recommendation string or {@code null}
     * @return multi-line formatted notice
     */
    public static String formatQuestion(String locale, String id, String scope, @Nullable String summary,
                        @Nullable String text, @Nullable String recommendation) {
        return formatQuestion(locale, id, scope, summary, text, recommendation, new Style(false, false));
    }

    /**
     * Formats a decision / question notice block with design roles.
     *
     * @param locale         the interface locale
     * @param id             the question id (e.g. "Q-007")
     * @param scope          the plan or epic scope (e.g. "plan fix-relay")
     * @param summary        summary note (e.g. "blocks the plan")
     * @param text           the question body text
     * @param recommendation recommendation string or {@code null}
     * @param style          the colour roles and weights the terminal allows
     * @return multi-line formatted notice
     */
    public static String formatQuestion(String locale, String id, String scope, @Nullable String summary,
                        @Nullable String text, @Nullable String recommendation, Style style) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(scope, SCOPE);
        Objects.requireNonNull(style, KEY_STYLE);
        var head = new StringBuilder(BULLET);
        head.append(MessageCatalogue.format(locale, "operator.console.question.notice",
                            Map.of(ID, id, SCOPE, scope)));
        if (summary != null && !summary.isBlank()) {
            head.append(Glyphs.SEP).append(TerminalSanitizer.sanitizeLine(summary));
        }
        var sb = new StringBuilder(style.paint(Style.Role.ATTENTION, head.toString())).append('\n');
        if (text != null && !text.isBlank()) {
            appendBody(sb, locale, text);
        }
        if (recommendation != null && !recommendation.isBlank()) {
            sb.append(MessageCatalogue.format(locale, "operator.console.question.recommended",
                                Map.of(OPTION, TerminalSanitizer.sanitizeLine(recommendation)))).append('\n');
        }
        sb.append(style.paint(Style.Role.MUTED,
                            MessageCatalogue.format(locale, "operator.console.question.hint", Map.of(ID, id))));
        return sb.toString();
    }

    /**
     * Appends an untrusted multi-line body behind the notice's indent, one line at a time: every
     * line of the sanitized text, the first included, goes through the catalogue's body template,
     * so no line of it starts at the beginning of a terminal line and none can imitate a prompt
     * (04-console.adoc#output-safety). The line structure of a real multi-line text is kept.
     *
     * @param sb     the notice being composed
     * @param locale the interface locale
     * @param text   the raw body text
     */
    private static void appendBody(StringBuilder sb, String locale, String text) {
        for (var line : TerminalSanitizer.sanitize(text).split("\n")) {
            sb.append(MessageCatalogue.format(locale, "operator.console.question.body",
                                Map.of("text", line))).append('\n');
        }
    }

    /**
     * Formats a waiver request notice block in English.
     *
     * @param id    the waiver request id (e.g. "WR-2")
     * @param scope the plan scope (e.g. "plan fix-relay")
     * @param gate  the target gate (e.g. "integration-tests")
     * @return multi-line formatted notice
     */
    public static String formatWaiverRequest(String id, String scope, @Nullable String gate) {
        return formatWaiverRequest(DEFAULT_LOCALE, id, scope, gate);
    }

    /**
     * Formats a waiver request notice block.
     *
     * @param locale the interface locale
     * @param id     the waiver request id (e.g. "WR-2")
     * @param scope  the plan scope (e.g. "plan fix-relay")
     * @param gate   the target gate (e.g. "integration-tests")
     * @return multi-line formatted notice
     */
    public static String formatWaiverRequest(String locale, String id, String scope, @Nullable String gate) {
        return formatWaiverRequest(locale, id, scope, gate, new Style(false, false));
    }

    /**
     * Formats a waiver request notice block with design roles.
     *
     * @param locale the interface locale
     * @param id     the waiver request id (e.g. "WR-2")
     * @param scope  the plan scope (e.g. "plan fix-relay")
     * @param gate   the target gate (e.g. "integration-tests")
     * @param style  the colour roles and weights the terminal allows
     * @return multi-line formatted notice
     */
    public static String formatWaiverRequest(String locale, String id, String scope, @Nullable String gate,
                        Style style) {
        return formatWaiverRequest(locale, id, scope, gate, null, style);
    }

    /**
     * Formats a waiver request notice block with its reason line when the request carries one.
     *
     * @param locale the interface locale
     * @param id     the waiver request id (e.g. "WR-2")
     * @param scope  the plan scope (e.g. "plan fix-relay")
     * @param gate   the target gate (e.g. "integration-tests")
     * @param reason why the waiver is requested, or {@code null}
     * @param style  the colour roles and weights the terminal allows
     * @return multi-line formatted notice
     */
    public static String formatWaiverRequest(String locale, String id, String scope, @Nullable String gate,
                        @Nullable String reason, Style style) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(scope, SCOPE);
        Objects.requireNonNull(style, KEY_STYLE);
        var head = new StringBuilder(BULLET);
        if (gate != null && !gate.isBlank()) {
            head.append(MessageCatalogue.format(locale, "operator.console.notice.waiver",
                                Map.of(ID, id, SCOPE, catalogueScope(locale, scope), "gate",
                                                    Display.gate(locale, TerminalSanitizer.sanitizeLine(gate)))));
        } else {
            head.append(MessageCatalogue.format(locale, "operator.console.notice.waiver_plain",
                                Map.of(ID, id, SCOPE, catalogueScope(locale, scope))));
        }
        var notice = style.paint(Style.Role.ATTENTION, head.toString()) + '\n'
                            + style.paint(Style.Role.MUTED,
                            MessageCatalogue.format(locale, "operator.console.question.hint",
                                                Map.of(ID, id)));
        if (reason != null && !reason.isBlank()) {
            notice += '\n' + MessageCatalogue.format(locale, "operator.console.notice.waiver.reason",
                                Map.of(REASON, TerminalSanitizer.sanitizeLine(reason)));
        }
        return notice;
    }

    /**
     * Formats a notice for holds, pauses, waits, or findings in English.
     *
     * @param kind   the notice kind
     * @param scope  the plan or epic scope
     * @param detail additional explanation
     * @return formatted single-line notice
     */
    public static String formatHoldNotice(String kind, String scope, @Nullable String detail) {
        return formatHoldNotice(DEFAULT_LOCALE, kind, scope, detail);
    }

    /**
     * Formats a notice for holds, pauses, waits, or findings.
     *
     * @param locale the interface locale
     * @param kind   the notice kind
     * @param scope  the plan or epic scope
     * @param detail additional explanation
     * @return formatted single-line notice
     */
    public static String formatHoldNotice(String locale, String kind, String scope, @Nullable String detail) {
        return formatHoldNotice(locale, kind, scope, detail, new Style(false, false));
    }

    /**
     * Formats a notice for holds, pauses, waits, or findings with design roles.
     *
     * @param locale the interface locale
     * @param kind   the notice kind
     * @param scope  the plan or epic scope
     * @param detail additional explanation
     * @param style  the colour roles and weights the terminal allows
     * @return formatted single-line notice
     */
    public static String formatHoldNotice(String locale, String kind, String scope, @Nullable String detail,
                        Style style) {
        return formatHoldNotice(locale, kind, scope, detail, OTHER, style);
    }

    private static String formatHoldNotice(String locale, String kind, String scope, @Nullable String detail,
                        String what, Style style) {
        Objects.requireNonNull(style, KEY_STYLE);
        var safeScope = TerminalSanitizer.sanitizeLine(scope);
        var safeDetail = TerminalSanitizer.sanitizeLine(detail);
        var count = leadingCount(safeDetail);
        var text = switch (kind) {
            case KIND_OPERATOR_WAIT -> MessageCatalogue.format(locale, "operator.console.notice.operator_wait",
                                Map.of("name", safeScope, WHAT, safeDetail));
            case "integrity_hold" -> MessageCatalogue.format(locale, "operator.console.notice.integrity_hold",
                                Map.of(PLAN_KEY, safeScope, REASON, safeDetail));
            case "stalled" -> MessageCatalogue.format(locale, "operator.console.notice.stalled",
                                Map.of(PLAN_KEY, safeScope, REASON, safeDetail));
            case KIND_OVERDUE -> MessageCatalogue.format(locale, "operator.console.notice.overdue",
                                Map.of(PLAN_KEY, safeScope, REASON, safeDetail));
            case CONDITION -> MessageCatalogue.format(locale, "operator.console.notice.condition",
                                Map.of(PLAN_KEY, safeScope, CONDITION, safeDetail));
            case "held" -> MessageCatalogue.format(locale, "operator.console.notice.held",
                                Map.of(EPIC, safeScope, COUNT, count));
            case KIND_LANDING_FAILED -> MessageCatalogue.format(locale, "operator.console.notice.landing_failed",
                                Map.of(EPIC, safeScope, WHAT, what, REASON, safeDetail));
            case KIND_FINDINGS -> MessageCatalogue.format(locale, "operator.console.notice.findings",
                                Map.of(EPIC, safeScope, COUNT, count));
            case "setup" -> MessageCatalogue.format(locale, "operator.console.notice.setup",
                                Map.of(KEY_PROJECT, safeScope, WHAT, safeDetail));
            case "credential" -> MessageCatalogue.format(locale, "operator.console.notice.credential",
                                Map.of("key", credentialKey(locale, safeScope, safeDetail)));
            case "cleanup_due" -> MessageCatalogue.format(locale, "operator.console.notice.cleanup_due",
                                Map.of());
            default -> MessageCatalogue.format(locale, "operator.console.notice.generic",
                                Map.of("kind", otherKindLabel(locale), SCOPE, safeScope, DETAIL, safeDetail));
        };
        var role = KIND_LANDING_FAILED.equals(kind) ? Style.Role.DANGER : Style.Role.ATTENTION;
        return style.paint(role, BULLET + text);
    }

    /**
     * @param detail the sanitized notice detail, whose leading number is the count of an epic's
     *               held items or new findings
     * @return the leading whole number, or {@code 1} when the detail names none
     */
    private static int leadingCount(String detail) {
        var end = 0;
        while (end < detail.length() && Character.isWhitespace(detail.charAt(end))) {
            end++;
        }
        var start = end;
        while (end < detail.length() && Character.isDigit(detail.charAt(end))) {
            end++;
        }
        if (start == end) {
            return 1;
        }
        try {
            return Math.max(1, Integer.parseInt(detail.substring(start, end)));
        } catch (NumberFormatException _) {
            return 1;
        }
    }

    /**
     * The word a notice names a kind by that has no notice of its own: {@code other}, the client's
     * fallback for a reason this version does not know. The catalogue's text, never the wire word,
     * which a newer runtime chose and no operator reads.
     *
     * @param locale the interface locale
     * @return the catalogue's text of the fallback kind
     */
    private static String otherKindLabel(String locale) {
        return MessageCatalogue.format(locale, "overview.needs." + NeedsOperatorKind.OTHER.value(), Map.of());
    }

    /**
     * @param locale     the interface locale
     * @param scope      the sanitized scope, the key where it names one
     * @param safeDetail the sanitized detail
     * @return the credential's key, or the catalogue's own word for one the event does not name
     */
    private static String credentialKey(String locale, String scope, String safeDetail) {
        if (!scope.isBlank()) {
            return scope;
        }
        if (!safeDetail.isBlank()) {
            return safeDetail;
        }
        return MessageCatalogue.format(locale, KEY_UNKNOWN, Map.of());
    }

    /**
     * Formats a browser pairing notification in English.
     *
     * @param label device label (e.g. "local (Firefox on mbp-oliver)")
     * @return formatted notice
     */
    public static String formatPairedNotice(String label) {
        return formatPairedNotice(DEFAULT_LOCALE, label);
    }

    /**
     * Formats a browser pairing notification.
     *
     * @param locale the interface locale
     * @param label  device label (e.g. "local (Firefox on mbp-oliver)")
     * @return formatted notice
     */
    public static String formatPairedNotice(String locale, String label) {
        return formatPairedNotice(locale, label, new Style(false, false));
    }

    /**
     * Formats a browser pairing notification with design roles.
     *
     * @param locale the interface locale
     * @param label  device label (e.g. "local (Firefox on mbp-oliver)")
     * @param style  the colour roles and weights the terminal allows
     * @return formatted notice
     */
    public static String formatPairedNotice(String locale, String label, Style style) {
        return style.paint(Style.Role.DONE, CHECK + MessageCatalogue.format(locale, "operator.console.paired",
                            Map.of(LABEL, TerminalSanitizer.sanitizeLine(label))));
    }

    /**
     * Formats a fresh pairing code notification after the previous code was redeemed.
     *
     * @param code       fresh pairing code
     * @param validUntil validity time string
     * @param url        pairing URL
     * @return formatted notice
     */
    public static String formatFreshCodeNotice(String code, String validUntil, String url) {
        return formatFreshCodeNotice(DEFAULT_LOCALE, code, validUntil, url);
    }

    /**
     * Formats a fresh pairing code notification after the previous code was redeemed.
     *
     * @param locale     the interface locale
     * @param code       fresh pairing code
     * @param validUntil validity time string
     * @param url        pairing URL
     * @return formatted notice
     */
    public static String formatFreshCodeNotice(String locale, String code, String validUntil, String url) {
        return formatFreshCodeNotice(locale, code, validUntil, url, new Style(false, false));
    }

    /**
     * Formats a fresh pairing code notification after the previous code was redeemed, with design
     * roles.
     *
     * @param locale     the interface locale
     * @param code       fresh pairing code
     * @param validUntil validity time string
     * @param url        pairing URL
     * @param style      the colour roles and weights the terminal allows
     * @return formatted notice
     */
    public static String formatFreshCodeNotice(String locale, String code, String validUntil, String url, Style style) {
        // The catalogue's line carries its own check mark.
        return style.paint(Style.Role.DONE,
                            MessageCatalogue.format(locale, "operator.console.new_code",
                                                Map.of("code", code, "time", validUntil)))
                            + "\n" + style.paint(Style.Role.MUTED,
                            MessageCatalogue.format(locale, "operator.console.url_indent",
                                                Map.of("url", TerminalSanitizer.sanitizeLine(url))));
    }

    /**
     * Formats an answered-elsewhere notice in English.
     *
     * @param id      question ID
     * @param channel channel name ("web app", "console")
     * @param device  device description
     * @param answer  chosen option or answer
     * @return formatted notice
     */
    public static String formatAnsweredElsewhere(String id, String channel, @Nullable String device,
                        @Nullable String answer) {
        return formatAnsweredElsewhere(DEFAULT_LOCALE, id, channel, device, answer);
    }

    /**
     * Formats an answered-elsewhere notice.
     *
     * @param locale  the interface locale
     * @param id      question ID
     * @param channel channel name ("web app", "console")
     * @param device  device description
     * @param answer  chosen option or answer
     * @return formatted notice
     */
    public static String formatAnsweredElsewhere(String locale, String id, String channel, @Nullable String device,
                        @Nullable String answer) {
        return formatAnsweredElsewhere(locale, id, channel, device, answer, new Style(false, false));
    }

    /**
     * Formats an answered-elsewhere notice with design roles.
     *
     * @param locale  the interface locale
     * @param id      question ID
     * @param channel channel name ("web app", "console")
     * @param device  device description
     * @param answer  chosen option or answer
     * @param style   the colour roles and weights the terminal allows
     * @return formatted notice
     */
    public static String formatAnsweredElsewhere(String locale, String id, String channel, @Nullable String device,
                        @Nullable String answer, Style style) {
        var safeAnswer = TerminalSanitizer.sanitizeLine(answer);
        if (device != null && !device.isBlank()) {
            return style.paint(Style.Role.MUTED,
                                DASH + MessageCatalogue.format(locale, "operator.console.question.answered_elsewhere",
                                                    Map.of(ID, id, CHANNEL, channel,
                                                                        "device", TerminalSanitizer.sanitizeLine(device),
                                                                        OPTION, safeAnswer)));
        }
        return style.paint(Style.Role.MUTED,
                            DASH + MessageCatalogue.format(locale,
                                                "operator.console.question.answered_elsewhere_plain",
                                                Map.of(ID, id, CHANNEL, channel, OPTION, safeAnswer)));
    }

    /**
     * Parses a generic event map from the SSE stream and formats the corresponding notice, if any.
     *
     * @param event the event data map
     * @return formatted notice, or {@code null} if event requires no notice
     */
    public static @Nullable String fromEventMap(@Nullable Map<String, Object> event) {
        return fromEventMap(DEFAULT_LOCALE, null, event);
    }

    /**
     * Parses a generic event map from the SSE stream and formats the corresponding notice, if any.
     *
     * @param locale the interface locale
     * @param event  the event data map
     * @return formatted notice, or {@code null} if event requires no notice
     */
    public static @Nullable String fromEventMap(String locale, @Nullable Map<String, Object> event) {
        return fromEventMap(locale, null, event);
    }

    /**
     * Formats the notice an SSE event becomes: the event name decides the notice through the
     * shared table of {@link EventKind}, and the {@code type} member of the data is the fallback
     * only (CLI-UC-P-04).
     *
     * @param locale    the interface locale
     * @param eventName the SSE event name, or {@code null} when the caller has none
     * @param event     the event data map
     * @return formatted notice, or {@code null} if event requires no notice
     */
    public static @Nullable String fromEventMap(String locale, @Nullable String eventName,
                        @Nullable Map<String, Object> event) {
        return fromEventMap(locale, eventName, event, new Style(false, false));
    }

    /**
     * Formats the notice an SSE event becomes with design roles: the event name decides the notice
     * through the shared table of {@link EventKind}, and the {@code type} member of the data is the
     * fallback only (CLI-UC-P-04).
     *
     * @param locale    the interface locale
     * @param eventName the SSE event name, or {@code null} when the caller has none
     * @param event     the event data map
     * @param style     the colour roles and weights the terminal allows
     * @return formatted notice, or {@code null} if event requires no notice
     */
    public static @Nullable String fromEventMap(String locale, @Nullable String eventName,
                        @Nullable Map<String, Object> event, Style style) {
        Objects.requireNonNull(style, KEY_STYLE);
        if (event == null) {
            return null;
        }
        var payload = payloadOf(event);
        var kind = noticeKindOf(eventName, event);
        if (kind == null) {
            return null;
        }
        return switch (kind) {
            case QUESTION -> questionLine(locale, payload, style);
            case WAIVER -> waiverLine(locale, payload, style);
            case ANSWERED_ELSEWHERE -> answeredElsewhere(locale, payload, style);
            case PAIRED -> formatPairedNotice(locale, pairedLabel(locale, payload), style);
            case FRESH_CODE -> freshCodeNotice(locale, payload, style);
            case OPERATOR_WAIT, INTEGRITY_HOLD, STALLED, OVERDUE, CONDITION, HELD, LANDING_FAILED, FINDINGS, SETUP,
                CREDENTIAL, CLEANUP_DUE ->
                eventHoldLine(locale, kind.notice(), event, detailOf(payload), style);
            case REPORT -> formatReportNotice(locale, reportOf(payload), style);
            case HOLD -> null;
        };
    }

    /**
     * Formats the one-line notice of a question, with the recommendation shown only for a
     * reversible decision (the decision dialogue hides it behind {@code ?r} for a costly or
     * irreversible one).
     */
    private static String questionLine(String locale, Map<String, Object> payload, Style style) {
        var source = decisionSource(payload);
        var id = TerminalSanitizer.sanitizeLine(textOr(source, ID, textOr(payload, ID, "Q-???")));
        var subject = subjectOf(locale, source, payload);
        var summary = summaryOf(locale, source);
        var recommendation = isReversible(source) ? recommendationOf(source) : null;
        var safeRecommendation = recommendation != null
                            ? TerminalSanitizer.sanitizeLine(recommendation) : null;
        var detail = safeRecommendation != null ? summary + Glyphs.SEP + safeRecommendation : summary;
        if (DecisionAddress.scopeOf(stringOf(source, SCOPE)) == DecisionScope.PROJECT_SETUP) {
            detail = setupDetail(locale, source, summary);
        }
        return noticeLine(locale, "decision", id, subject, detail, "answer " + id, style);
    }

    /** A setup's question names its step, where a plan's names its phase, and whether it can be undone. */
    private static String setupDetail(String locale, Map<String, Object> source, String summary) {
        var phase = TerminalSanitizer.sanitizeLine(textOr(source, "asking_phase", ""));
        var stepKey = "project.step." + phase;
        var step = MessageCatalogue.hasKey(locale, stepKey)
                            ? MessageCatalogue.format(locale, stepKey, Map.of()) : phase;
        var key = "decision.reversibility." + textOr(source, "reversibility", "reversible");
        var words = MessageCatalogue.hasKey(locale, key) ? MessageCatalogue.format(locale, key, Map.of()) : "";
        return Stream.of(step, summary, words).filter(text -> !text.isBlank()).collect(Collectors.joining(Glyphs.SEP));
    }

    /**
     * @param source the decision envelope
     * @return {@code true} unless the decision says it is costly or cannot be undone
     */
    private static boolean isReversible(Map<String, Object> source) {
        var reversibility = stringOf(source, "reversibility");
        return reversibility == null || reversibility.isBlank() || "reversible".equalsIgnoreCase(reversibility);
    }

    /**
     * Formats the one-line notice of a waiver request, with its reason when the event carries one.
     */
    private static String waiverLine(String locale, Map<String, Object> payload, Style style) {
        var source = decisionSource(payload);
        var id = TerminalSanitizer.sanitizeLine(textOr(source, ID, textOr(payload, ID, "WR-?")));
        var subject = subjectOf(locale, source, payload);
        var reason = firstText(source, payload, REASON, "cause", null);
        var detail = reason != null && !reason.isBlank()
                            ? TerminalSanitizer.sanitizeLine(reason)
                            : gateDetail(locale, firstText(source, payload, "waiver_gate", "gate", null));
        return noticeLine(locale, "waiver", id, subject, detail, "answer " + id, style);
    }

    private static String gateDetail(String locale, @Nullable String gate) {
        if (gate == null || gate.isBlank()) {
            return "";
        }
        return MessageCatalogue.format(locale, "operator.console.notice.gate",
                            Map.of("gate", Display.gate(locale, TerminalSanitizer.sanitizeLine(gate))));
    }

    /**
     * @return the decision's title or summary as its subject, or the scope when it carries neither
     */
    private static String subjectOf(String locale, Map<String, Object> source, Map<String, Object> payload) {
        var title = firstText(source, payload, "title", "summary", null);
        if (title != null && !title.isBlank()) {
            return TerminalSanitizer.sanitizeLine(title);
        }
        var description = firstText(source, payload, "description", "text", null);
        if (description != null && !description.isBlank()) {
            return TerminalSanitizer.sanitizeLine(description);
        }
        return catalogueScope(locale, scopeForNotice(source, payload));
    }

    /**
     * Formats the one-line notice of a hold or wait kind.
     */
    private static String holdLine(String locale, String kind, String scope, @Nullable String detail, boolean epic,
                        String command, Style style) {
        var safeScope = TerminalSanitizer.sanitizeLine(scope);
        var safeDetail = TerminalSanitizer.sanitizeLine(detail);
        var contractKind = KIND_OPERATOR_WAIT.equals(kind) ? "waits_for_you" : kind;
        String subject;
        String alternative = "";
        switch (kind) {
            case KIND_OPERATOR_WAIT -> {
                subject = (epic ? EPIC_PREFIX : PLAN_PREFIX) + safeScope;
                alternative = safeDetail;
            }
            case "held" -> {
                subject = safeScope;
                alternative = MessageCatalogue.format(locale, "operator.console.badge.held",
                                    Map.of(COUNT, leadingCount(safeDetail)));
            }
            case KIND_FINDINGS -> {
                subject = safeScope;
                alternative = MessageCatalogue.format(locale, "operator.console.badge.findings",
                                    Map.of(COUNT, leadingCount(safeDetail)));
            }
            case "credential" -> {
                subject = credentialSubject(locale, safeScope, safeDetail);
                alternative = safeScope.isBlank() ? "" : safeDetail;
            }
            case "cleanup_due" -> {
                subject = "";
                alternative = "";
            }
            default -> {
                subject = safeScope;
                alternative = safeDetail;
            }
        }
        return noticeLine(locale, contractKind, "", subject, alternative, command, style);
    }

    /** The line of a hold, a wait or a landing an event names, with the command {@code needs} prints. */
    private static String eventHoldLine(String locale, String kind, Map<String, Object> event, @Nullable String detail,
                        Style style) {
        var epic = onEpic(kind, event);
        var scope = holdSubject(event, epic);
        return holdLine(locale, kind, scope, detail, epic, command(contractKind(kind), withoutLevel(scope), epic),
                            style);
    }

    private static NeedsOperatorKind contractKind(String kind) {
        return NeedsOperatorKind.fromWireOrOther(KIND_OPERATOR_WAIT.equals(kind) ? "waits_for_you" : kind);
    }

    /** Whether {@code needs} opens the epic of an item that names a plan and an epic, read from its own command. */
    private static boolean opensTheEpic(NeedsOperatorKind kind) {
        var item = new NeedsOperatorItem(kind, null, null, new WorkLocation(EPIC, null, null),
                            new WorkLocation(PLAN_KEY, null, null), null, "nothing");
        return EPIC.equals(OverviewFormatting.needsItemCommand(item).getFirst());
    }

    /** The one derivation of the command {@code needs}, the act {@code !} and the notice share. */
    private static String command(NeedsOperatorKind kind, String named, boolean epic) {
        var id = TerminalSanitizer.sanitizeLine(named);
        var place = id.isBlank() ? null : new WorkLocation(id, null, null);
        var item = new NeedsOperatorItem(kind, null, kind == NeedsOperatorKind.SETUP ? place : null,
                            epic ? place : null, epic ? null : place, null, "nothing");
        return OverviewFormatting.commandLine(OverviewFormatting.needsItemCommand(item));
    }

    private static String withoutLevel(String scope) {
        for (var level : List.of(EPIC_PREFIX, PLAN_PREFIX)) {
            if (scope.startsWith(level)) {
                return scope.substring(level.length());
            }
        }
        return scope;
    }

    private static String credentialSubject(String locale, String safeScope, String safeDetail) {
        if (!safeScope.isBlank()) {
            return safeScope;
        }
        return safeDetail.isBlank() ? MessageCatalogue.format(locale, KEY_UNKNOWN, Map.of()) : safeDetail;
    }

    /**
     * Formats one one-line notice: {@code ! Act id  subject · detail  →  command}, the act and id
     * and the command in bold, the leading {@code !} in the attention colour.
     */
    static String noticeLine(String locale, String kind, String id, String subject, String detail, String command,
                        Style style) {
        Objects.requireNonNull(style, KEY_STYLE);
        var act = MessageCatalogue.format(locale, "operator.overview.act." + kind, Map.of());
        boolean hasId = !id.isBlank();
        boolean hasSubject = !subject.isBlank();
        boolean hasDetail = !detail.isBlank();
        var body = MessageCatalogue.format(locale, noticeLineKey(hasId, hasSubject, hasDetail),
                            Map.of("act", act, "id", hasId ? id : "", SUBJECT, subject, DETAIL, detail, "command", command));
        var sep = body.indexOf("  ");
        if (sep > 0) {
            body = style.paint(Style.Role.PLACE, body.substring(0, sep)) + body.substring(sep);
        }
        if (!command.isBlank()) {
            var idx = body.lastIndexOf(command);
            if (idx >= 0) {
                body = body.substring(0, idx) + style.paint(Style.Role.PLACE, command)
                                    + body.substring(idx + command.length());
            }
        }
        return style.paint(Style.Role.ATTENTION, Glyphs.NEEDS) + " " + body;
    }

    private static String noticeLineKey(boolean hasId, boolean hasSubject, boolean hasDetail) {
        if (!hasId && !hasSubject && !hasDetail) {
            return "operator.console.notice.line.act_only";
        }
        if (hasId && hasDetail) {
            return "operator.console.notice.line";
        }
        if (hasId) {
            return "operator.console.notice.line.plain";
        }
        return hasDetail ? "operator.console.notice.line.no_id" : "operator.console.notice.line.no_id_plain";
    }

    /**
     * @param locale the interface locale
     * @param item   the item
     * @param where  the place the item names
     * @param style  the colour roles and weights the terminal allows
     * @return the one-line notice of a needs-operator item that no other event announces
     */
    static String formatNeedsLine(String locale, NeedsOperatorItemRef item, String where, Style style) {
        var link = item.link();
        var epic = item.kind() == NeedsOperatorKind.FINDINGS && (link == null || !link.contains("/plans/"));
        return holdLine(locale, item.kind().value(), where, "", epic, command(item.kind(), where, epic), style);
    }

    /**
     * @param raw a scope text such as {@code plan fix-relay}
     * @return the scope with its wire word replaced by the catalogue's word
     */
    static String catalogueScopeText(String locale, @Nullable String raw) {
        if (raw == null || raw.isBlank()) {
            return "";
        }
        var text = TerminalSanitizer.sanitizeLine(raw);
        var space = text.indexOf(' ');
        var first = space < 0 ? text : text.substring(0, space);
        var lower = first.toLowerCase(Locale.ROOT);
        if (List.of(PLAN_KEY, EPIC, KEY_PROJECT, "machine").contains(lower)
                            && MessageCatalogue.hasKey(locale, "common.kind." + lower)) {
            var word = MessageCatalogue.format(locale, "common.kind." + lower, Map.of());
            return space < 0 ? word : word + text.substring(space);
        }
        return text;
    }

    private static String catalogueScope(String locale, String scope) {
        return catalogueScopeText(locale, scope);
    }

    private static String scopeForNotice(Map<String, Object> source, Map<String, Object> event) {
        var subject = firstText(source, event, SUBJECT, SCOPE, null);
        var scope = firstText(source, event, SCOPE, SUBJECT, null);
        if (subject != null && !subject.isBlank()
                            && (scope == null || scope.isBlank() || isBareScopeWord(scope))) {
            return subject;
        }
        if (scope != null && !scope.isBlank()) {
            return scope;
        }
        return subject != null ? subject : "plan";
    }

    private static boolean isBareScopeWord(String text) {
        return List.of(PLAN_KEY, EPIC, KEY_PROJECT, "machine").contains(text.trim().toLowerCase(Locale.ROOT));
    }

    /**
     * @param locale  the interface locale
     * @param payload the event data
     * @return the label the paired device carries, or the catalogue's own word when it names none
     */
    private static String pairedLabel(String locale, Map<String, Object> payload) {
        var label = stringOf(payload, LABEL);
        return label != null && !label.isBlank() ? label : MessageCatalogue.format(locale, KEY_UNKNOWN, Map.of());
    }

    /**
     * @param locale  the interface locale
     * @param payload the event data
     * @return the fresh code's notice, or {@code null} when the event names no code: a code the
     *         event does not carry is no code to show
     */
    private static @Nullable String freshCodeNotice(String locale, Map<String, Object> payload, Style style) {
        var code = stringOf(payload, "code");
        if (code == null || code.isBlank()) {
            return null;
        }
        return formatFreshCodeNotice(locale, TerminalSanitizer.sanitize(code),
                            TerminalSanitizer.sanitize(textOr(payload, "valid_until", "")),
                            textOr(payload, "url", ""), style);
    }

    /**
     * Formats the notice of an operator wait, which names its level: an epic's wait reads
     * {@code Epic <id> waits for you}, a plan's {@code Plan <id> waits for you} (design <em>Console</em>,
     * {@code operator.console.notice.operator_wait}).
     *
     * @param locale the interface locale
     * @param scope  the plan or epic that waits
     * @param detail what it waits for
     * @param epic   whether the wait is an epic's
     * @param style  the colour roles and weights the terminal allows
     * @return the notice line
     */
    static String formatOperatorWait(String locale, String scope, @Nullable String detail, boolean epic, Style style) {
        return style.paint(Style.Role.ATTENTION,
                            BULLET + MessageCatalogue.format(locale,
                                                epic ? "operator.console.notice.operator_wait.epic"
                                                                    : "operator.console.notice.operator_wait",
                                                Map.of("name", TerminalSanitizer.sanitizeLine(scope),
                                                                    WHAT, TerminalSanitizer.sanitizeLine(detail))));
    }

    /**
     * What a hold, a wait or a landing is on, read one way for the notice line and the desktop
     * notification: the {@code subject_kind} it names, else the scope it declares, else the plan or the
     * epic it names by id. Where it names both or neither, its kind decides, as in {@code needs}.
     *
     * @param kind  the notice kind
     * @param event the event frame
     * @return {@code true} when the event is on an epic, {@code false} when it is on a plan
     */
    static boolean onEpic(String kind, Map<String, Object> event) {
        var payload = payloadOf(event);
        for (var level : Arrays.asList(stringOf(payload, SUBJECT_KIND), stringOf(event, SUBJECT_KIND),
                            declaredLevel(event), declaredLevel(payload))) {
            if (EPIC.equals(level) || PLAN_KEY.equals(level)) {
                return EPIC.equals(level);
            }
        }
        var scope = scopeOf(event);
        if (scope.startsWith(EPIC_PREFIX) || scope.startsWith(PLAN_PREFIX)) {
            return scope.startsWith(EPIC_PREFIX);
        }
        var epic = firstText(payload, event, EPIC, KEY_EPIC_ID, null) != null;
        var plan = firstText(payload, event, PLAN_KEY, KEY_PLAN_ID, null) != null;
        return epic == plan ? opensTheEpic(contractKind(kind)) : epic;
    }

    private static @Nullable String declaredLevel(Map<String, Object> map) {
        var declared = JsonTree.object(map, SCOPE);
        return declared != null ? stringOf(declared, "kind") : null;
    }

    /**
     * @param event the event frame
     * @param epic  whether the event is on an epic
     * @return the subject the event names, else the id it names for that level, else its scope
     */
    static String holdSubject(Map<String, Object> event, boolean epic) {
        var payload = payloadOf(event);
        if (firstText(payload, event, "subject_id", SUBJECT, null) == null
                            && firstText(payload, event, SCOPE, SCOPE, null) == null) {
            var own = epic ? firstText(payload, event, EPIC, KEY_EPIC_ID, null)
                                : firstText(payload, event, PLAN_KEY, KEY_PLAN_ID, null);
            if (own != null && !own.isBlank()) {
                return own;
            }
        }
        return scopeOf(event);
    }

    /**
     * The data of one streamed event: the runtime frames every event in its envelope
     * ({@code event}, {@code id}, {@code at}, {@code scope}, {@code data}), so the payload is the
     * {@code data} member; a legacy event that carries its fields at the top is its own payload.
     *
     * @param event the parsed event frame
     * @return the payload to render from
     */
    public static Map<String, Object> payloadOf(Map<String, Object> event) {
        var data = JsonTree.object(event, "data");
        return data != null ? data : event;
    }

    /**
     * Resolves the notice kind of one event: the event name first, the data's {@code type} only as
     * the fallback, and the hold family's own {@code kind} for a hold.
     *
     * @param eventName the SSE event name, or {@code null}
     * @param event     the event data
     * @return the notice kind, or {@code null} when the event becomes no notice
     */
    public static @Nullable EventKind noticeKindOf(@Nullable String eventName, Map<String, Object> event) {
        var payload = payloadOf(event);
        var byName = EventKind.fromEventName(eventName);
        if (byName == null) {
            byName = EventKind.fromEventName(JsonTree.string(event, "event"));
        }
        if (byName == EventKind.HOLD) {
            return EventKind.fromType(stringOf(payload, "kind"));
        }
        if (byName != null) {
            return byName == EventKind.QUESTION && isWaiver(payload) ? EventKind.WAIVER : byName;
        }
        var byType = EventKind.fromType(textOr(payload, "type", ""));
        if (byType == EventKind.QUESTION && isWaiver(payload)) {
            return EventKind.WAIVER;
        }
        return byType == EventKind.HOLD ? EventKind.fromType(stringOf(payload, "kind")) : byType;
    }

    /**
     * Formats the answered-elsewhere notice of a decision that another channel answered, or
     * {@code null} for an answer over the console's own channel: a console cannot tell its own
     * answer from another console's, and it never claims that nothing was sent from here about an
     * answer it may have sent itself.
     *
     * @param locale the interface locale
     * @param event  the event data
     * @return the notice, or {@code null}
     */
    private static @Nullable String answeredElsewhere(String locale, Map<String, Object> event, Style style) {
        var channel = stringOf(event, CHANNEL);
        if (channel == null || channel.isBlank() || CHANNEL_CLI.equalsIgnoreCase(channel)) {
            return null;
        }
        return formatAnsweredElsewhere(locale,
                            TerminalSanitizer.sanitizeLine(textOr(event, ID, "Q-???")),
                            channelText(locale, channel),
                            stringOf(event, "device"),
                            stringOf(event, "answer"),
                            style);
    }

    /**
     * The same line for the answer dialogue, whose own answer was refused because of it.
     *
     * @param locale  the interface locale
     * @param id      the id of the decision
     * @param channel the wire name of the channel the answer came through
     * @param device  the device, or {@code null}
     * @param answer  the answer that was given
     * @return the line
     */
    static String answeredElsewhere(String locale, String id, String channel, @Nullable String device,
                        String answer) {
        return formatAnsweredElsewhere(locale, id, channelText(locale, channel), device, answer);
    }

    private static String channelText(String locale, String channel) {
        var key = "operator.console.channel." + channel;
        return MessageCatalogue.hasKey(locale, key)
                            ? MessageCatalogue.format(locale, key, Map.of())
                            : TerminalSanitizer.sanitizeLine(channel);
    }

    /**
     * @param event the event data
     * @return the decision envelope the event nests, or the data itself when it is the envelope
     */
    private static Map<String, Object> decisionSource(Map<String, Object> event) {
        var decision = JsonTree.object(event, "decision");
        if (decision == null) {
            decision = JsonTree.object(event, "question");
        }
        return decision != null ? decision : event;
    }

    /**
     * Names the decision an event is about, so that the console can tell whether a dialogue's own
     * answer concerns the notice the event raised. The scope is the decision's {@code subject} as
     * the runtime writes it ({@code plan fix-relay}), which is also what the answering dialogue
     * reads; where the event carries none, the kind and id of the scope its frame declares.
     *
     * @param event the parsed event frame
     * @return the decision by scope and id, or {@code null} when the event names no id or no scope
     */
    static ConsoleNoticeHold.@Nullable Item decisionItemOf(Map<String, Object> event) {
        var payload = payloadOf(event);
        var source = decisionSource(payload);
        var id = firstText(source, payload, ID, ID, null);
        var scope = firstText(source, payload, SUBJECT, SUBJECT, null);
        if (scope == null || scope.isBlank()) {
            scope = declaredScope(event);
        }
        if (id == null || id.isBlank() || scope == null || scope.isBlank()) {
            return null;
        }
        return new ConsoleNoticeHold.Item(scope, id);
    }

    /**
     * @param event the parsed event frame
     * @return the scope the frame declares as its kind and id ({@code plan fix-relay}), the scope it
     *         spells as one text, or {@code null}
     */
    private static @Nullable String declaredScope(Map<String, Object> event) {
        var declared = JsonTree.object(event, SCOPE);
        if (declared == null) {
            return stringOf(event, SCOPE);
        }
        var kind = stringOf(declared, "kind");
        var id = stringOf(declared, ID);
        return kind == null || id == null ? null : kind + " " + id;
    }

    /**
     * @param event the event data, or the decision envelope
     * @return {@code true} when the runtime opened a waiver request rather than a question
     */
    private static boolean isWaiver(Map<String, Object> event) {
        var source = decisionSource(event);
        return Boolean.TRUE.equals(JsonTree.bool(source, "is_waiver"))
                            || "waiver".equals(stringOf(source, "kind"))
                            || stringOf(source, "waiver_gate") != null
                            || textOr(source, ID, "").startsWith("WR-");
    }

    /**
     * @param locale the interface locale
     * @param source the decision envelope
     * @return the decision's word for what it blocks — the unknown word where the wire omits it,
     *         never a summary or a title standing in for a missing value
     */
    private static String summaryOf(String locale, Map<String, Object> source) {
        return DecisionBlockWords.text(locale, stringOf(source, "blocks"));
    }

    /**
     * @param source the decision envelope, or {@code null}
     * @return the label of the first part's recommended option, or {@code null} where none is named or
     *         the decision cannot simply be undone
     */
    static @Nullable String reversibleRecommendation(@Nullable Map<String, Object> source) {
        var parts = source == null || !isReversible(source) ? null : JsonTree.asArray(source.get("parts"));
        var part = parts == null || parts.isEmpty() ? null : JsonTree.asObject(parts.getFirst());
        var key = part == null ? null : stringOf(part, RECOMMENDATION);
        return key == null ? null : optionLabel(part, key);
    }

    private static @Nullable String recommendationOf(Map<String, Object> source) {
        var parts = JsonTree.asArray(source.get("parts"));
        if (parts != null && !parts.isEmpty()) {
            var part = JsonTree.asObject(parts.get(0));
            if (part != null) {
                var key = stringOf(part, RECOMMENDATION);
                var label = key != null ? optionLabel(part, key) : null;
                if (label != null) {
                    return key + ") " + label;
                }
            }
        }
        return stringOf(source, RECOMMENDATION);
    }

    private static @Nullable String optionLabel(Map<String, Object> part, String key) {
        var options = JsonTree.asArray(part.get("options"));
        if (options == null) {
            return null;
        }
        for (var option : options) {
            var map = JsonTree.asObject(option);
            if (map != null && key.equals(stringOf(map, "key"))) {
                return stringOf(map, LABEL);
            }
        }
        return null;
    }

    /**
     * @param source the map to read first
     * @param event  the map to read when {@code source} carries no value
     * @param first  the first key to try
     * @param second the second key to try
     * @param absent the value to answer when neither map carries either key
     * @return the first present text
     */
    private static @Nullable String firstText(Map<String, Object> source, Map<String, Object> event,
                        String first, String second, @Nullable String absent) {
        var value = stringOf(source, first);
        if (value == null) {
            value = stringOf(source, second);
        }
        if (value == null && source != event) {
            value = firstText(event, event, first, second, absent);
        }
        return value != null ? value : absent;
    }

    private static String textOr(Map<String, Object> map, String key, String absent) {
        var value = stringOf(map, key);
        return value != null ? value : absent;
    }

    /**
     * @param event the event frame, its payload, or a decision envelope
     * @return the scope a notice names: the subject of a hold, the subject of a decision, the plan,
     *         epic, or scope it carries, or the scope the runtime's envelope declares
     */
    static String scopeOf(Map<String, Object> event) {
        var payload = payloadOf(event);
        var candidates = List.of(event, payload, decisionSource(payload), decisionSource(event));
        for (var candidate : candidates) {
            var found = firstScopeString(candidate);
            if (found != null) {
                return found;
            }
        }
        var declared = JsonTree.object(event, SCOPE);
        if (declared != null) {
            var id = stringOf(declared, ID);
            if (id != null && !id.isBlank()) {
                return id;
            }
            var projectId = stringOf(declared, "project_id");
            if (projectId != null && !projectId.isBlank()) {
                return projectId;
            }
        }
        var project = stringOf(event, KEY_PROJECT);
        return project != null && !project.isBlank() ? project : "";
    }

    private static @Nullable String firstScopeString(Map<String, Object> map) {
        for (var key : List.of(SCOPE, "subject_id", SUBJECT, "epic", "plan", KEY_PLAN_ID, KEY_EPIC_ID, "credential_key")) {
            var value = stringOf(map, key);
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        var link = stringOf(map, "link");
        if (link != null && link.startsWith("/api/v1/credentials/")) {
            return link.substring("/api/v1/credentials/".length());
        }
        return null;
    }

    /**
     * @param event the event data
     * @return the detail a notice names: what the hold holds it for, else the reason it carries
     */
    private static String detailOf(Map<String, Object> event) {
        for (var key : List.of(DETAIL, REASON, "cause")) {
            var value = stringOf(event, key);
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return "";
    }

    /**
     * @param event the event data
     * @return the report the event carries, or the data itself when it is the report
     */
    private static Map<String, Object> reportOf(Map<String, Object> event) {
        var report = JsonTree.object(event, "report");
        return report != null ? report : event;
    }

    /**
     * Formats a quiet notice for an incoming report pushed over SSE.
     *
     * @param event the event map
     * @return formatted quiet notice string
     */
    public static @Nullable String formatReportNotice(Map<String, Object> event) {
        return formatReportNotice(DEFAULT_LOCALE, event);
    }

    /**
     * Reads a count the runtime sent: the parsed event tree carries its numbers as {@link JsonNumber}.
     *
     * @param value the count, or {@code null}
     * @return the count clamped to the whole numbers of an {@code int}, or {@code 0} when the value is no
     *         whole number
     */
    static int wholeCount(@Nullable Object value) {
        if (value instanceof JsonNumber jsonNumber) {
            try {
                return Math.clamp(jsonNumber.longValue(), 0, Integer.MAX_VALUE);
            } catch (NumberFormatException _) {
                return 0;
            }
        }
        return value instanceof Number number ? Math.clamp(number.longValue(), 0, Integer.MAX_VALUE) : 0;
    }

    /**
     * Formats a quiet notice for an incoming report pushed over SSE.
     *
     * @param locale the interface locale
     * @param event  the event map
     * @return formatted quiet notice string
     */
    public static @Nullable String formatReportNotice(String locale, Map<String, Object> event) {
        return formatReportNotice(locale, event, new Style(false, false));
    }

    /**
     * Formats a quiet notice for an incoming report pushed over SSE with design roles.
     *
     * @param locale the interface locale
     * @param event  the event map
     * @param style  the colour roles and weights the terminal allows
     * @return formatted quiet notice string
     */
    public static @Nullable String formatReportNotice(String locale, Map<String, Object> event, Style style) {
        Objects.requireNonNull(style, KEY_STYLE);
        var count = wholeCount(event.get(COUNT));
        if (count > 1) {
            var scope = String.valueOf(event.getOrDefault(SCOPE, event.getOrDefault(KEY_PROJECT, "plan-marshall")));
            return style.paint(Style.Role.MUTED,
                                QUIET + MessageCatalogue.format(locale, "operator.console.notice.reports_many",
                                                    Map.of(COUNT, count, SCOPE, TerminalSanitizer.sanitizeLine(scope))));
        }
        var id = String.valueOf(event.getOrDefault(ID, ""));
        var subject = stringOf(event, SUBJECT);
        var leaf = extractLeaf(event);

        if (subject == null || subject.isBlank()) {
            subject = stringOf(event, "summary");
        }
        if (subject == null || subject.isBlank()) {
            subject = MessageCatalogue.format(locale, "operator.console.notice.report_new", Map.of());
        }
        var safeLeaf = TerminalSanitizer.sanitizeLine(leaf);
        var safeSubject = TerminalSanitizer.sanitizeLine(subject);
        if (id.isBlank()) {
            return style.paint(Style.Role.MUTED,
                                QUIET + MessageCatalogue.format(locale, "operator.console.notice.report_line",
                                                    Map.of("leaf", safeLeaf, SUBJECT, safeSubject)));
        }
        return style.paint(Style.Role.MUTED,
                            QUIET + MessageCatalogue.format(locale, "operator.console.notice.report_line_open",
                                                Map.of("leaf", safeLeaf, SUBJECT, safeSubject,
                                                                    ID, TerminalSanitizer.sanitizeLine(id))));
    }

    private static @Nullable String stringOf(Map<String, Object> event, String key) {
        var value = event.get(key);
        return value instanceof String text ? text : null;
    }

    private static String extractLeaf(Map<String, Object> event) {
        var from = stringOf(event, "from");
        if (from != null && !from.isBlank()) {
            if (from.contains(">")) {
                return from.substring(from.lastIndexOf('>') + 1).trim();
            } else if (from.contains(Glyphs.CHEVRON)) {
                return from.substring(from.lastIndexOf(Glyphs.CHEVRON.charAt(0)) + 1).trim();
            }
            return from.trim();
        }
        if (event.get("plan") != null) {
            return String.valueOf(event.get("plan"));
        }
        if (event.get(KEY_PROJECT) != null) {
            return String.valueOf(event.get(KEY_PROJECT));
        }
        return "plan";
    }
}
