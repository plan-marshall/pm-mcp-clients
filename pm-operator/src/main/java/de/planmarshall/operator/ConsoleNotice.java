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

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.control.HoldKind;
import de.planmarshall.api.decision.DecisionEnvelope;
import de.planmarshall.api.decision.DecisionScope;
import de.planmarshall.api.decision.Reversibility;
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
    private static final String KEY_PROJECT_ID = "project_id";
    private static final String KEY_UNKNOWN = "common.unknown";
    private static final String PLAN_PREFIX = "plan ";
    private static final String EPIC_PREFIX = "epic ";
    private static final String DETAIL = "detail";
    private static final String EPIC = "epic";
    private static final String KEY_STYLE = "style";
    private static final String OTHER = "other";
    private static final String WHAT = "what";

    /** The name the stream gives an event it names no other way. */
    private static final String UNNAMED = "message";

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
                                Map.of(ID, id, SCOPE, catalogueScopeText(locale, scope), "gate",
                                                    Display.gate(locale, TerminalSanitizer.sanitizeLine(gate)))));
        } else {
            head.append(MessageCatalogue.format(locale, "operator.console.notice.waiver_plain",
                                Map.of(ID, id, SCOPE, catalogueScopeText(locale, scope))));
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
            case "disk_short" -> MessageCatalogue.format(locale, "operator.console.notice.disk_short", Map.of());
            case "kit_refused" -> MessageCatalogue.format(locale, "operator.console.notice.kit_refused",
                                Map.of("item", safeScope));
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
     * Formats the notice an SSE event becomes, without reading what it only addresses: a decision is
     * named by its id and its scope.
     *
     * @param locale    the interface locale
     * @param eventName the SSE event name, or {@code null} when the caller has none
     * @param event     the event: the members of its envelope and of its payload side by side
     * @return formatted notice, or {@code null} if event requires no notice
     */
    public static @Nullable String fromEventMap(String locale, @Nullable String eventName,
                        @Nullable Map<String, Object> event) {
        return fromEventMap(locale, eventName, event, null, new Style(false, false));
    }

    /**
     * Formats the notice an SSE event becomes with design roles: the event name decides the notice
     * through the shared table of {@link EventKind} (CLI-UC-P-04). The event names a decision by its
     * address only; what the notice says of the question is the decision's own resource.
     *
     * @param locale    the interface locale
     * @param eventName the SSE event name, or {@code null} when the caller has none
     * @param event     the event: the members of its envelope and of its payload side by side
     * @param decision  the decision as read at the address of a {@code decision.opened}, or {@code null}
     *                  where it could not be read
     * @param style     the colour roles and weights the terminal allows
     * @return formatted notice, or {@code null} if event requires no notice
     */
    static @Nullable String fromEventMap(String locale, @Nullable String eventName,
                        @Nullable Map<String, Object> event, @Nullable DecisionEnvelope decision, Style style) {
        Objects.requireNonNull(style, KEY_STYLE);
        if (event == null) {
            return null;
        }
        var kind = noticeKindOf(eventName, event, decision);
        if (kind == null) {
            return null;
        }
        return switch (kind) {
            case QUESTION -> decisionLine(locale, "decision", event, decision, style);
            case WAIVER -> decisionLine(locale, "waiver", event, decision, style);
            case ANSWERED_ELSEWHERE -> answeredElsewhere(locale, event, style);
            case INTEGRITY_HOLD, STALLED, OVERDUE, CONDITION, HELD, LANDING_FAILED ->
                eventHoldLine(locale, NeedsOperatorKind.fromWireOrOther(kind.notice()), event, style);
            case REPORT -> formatReportNotice(locale, event, style);
            // No event of the catalogue becomes one of these.
            case HOLD, PAIRED, FRESH_CODE, OPERATOR_WAIT, FINDINGS, SETUP, CREDENTIAL, CLEANUP_DUE, DISK_SHORT,
                KIT_REFUSED -> null;
        };
    }

    /**
     * Formats the one-line notice of a question or a waiver request. A decision that could not be read
     * is named by what its event says, its id and its scope, and nothing is made up about the rest.
     */
    private static @Nullable String decisionLine(String locale, String act, Map<String, Object> event,
                        @Nullable DecisionEnvelope decision, Style style) {
        var address = DecisionAddress.ofEvent(event);
        if (address == null) {
            return null;
        }
        var id = TerminalSanitizer.sanitizeLine(address.id());
        var subject = decision == null ? scopeText(locale, address) : subjectOf(locale, decision);
        var detail = "";
        if (decision != null) {
            detail = decision.isWaiver() ? waiverDetail(locale, decision) : questionDetail(locale, decision);
        }
        return noticeLine(locale, act, id, subject, detail, "answer " + id, style);
    }

    /**
     * What a question blocks, with the recommendation shown only for a reversible decision (the
     * decision dialogue hides it behind {@code ?r} for a costly or irreversible one).
     */
    private static String questionDetail(String locale, DecisionEnvelope decision) {
        var blocks = DecisionBlockWords.text(locale, decision.blocks());
        if (decision.scope() == DecisionScope.PROJECT_SETUP) {
            return setupDetail(locale, decision, blocks);
        }
        var recommendation = recommendationOf(decision);
        return recommendation == null ? blocks
                            : blocks + Glyphs.SEP + TerminalSanitizer.sanitizeLine(recommendation);
    }

    /** A setup's question names its step, where a plan's names its phase, and whether it can be undone. */
    private static String setupDetail(String locale, DecisionEnvelope decision, String blocks) {
        var phase = TerminalSanitizer.sanitizeLine(decision.askingPhase());
        var stepKey = "project.step." + phase;
        var step = MessageCatalogue.hasKey(locale, stepKey)
                            ? MessageCatalogue.format(locale, stepKey, Map.of()) : phase;
        var words = MessageCatalogue.format(locale,
                            "decision.reversibility." + decision.reversibility().value(), Map.of());
        return Stream.of(step, blocks, words).filter(text -> !text.isBlank()).collect(Collectors.joining(Glyphs.SEP));
    }

    /** Why a waiver is requested, else the gate it is requested for. */
    private static String waiverDetail(String locale, DecisionEnvelope decision) {
        var reason = decision.waiverReason();
        if (reason != null && !reason.isBlank()) {
            return TerminalSanitizer.sanitizeLine(reason);
        }
        var gate = decision.waiverGate();
        if (gate == null || gate.isBlank()) {
            return "";
        }
        return MessageCatalogue.format(locale, "operator.console.notice.gate",
                            Map.of("gate", Display.gate(locale, TerminalSanitizer.sanitizeLine(gate))));
    }

    /**
     * @return the decision's title or description as its subject, or what asked where it carries neither
     */
    private static String subjectOf(String locale, DecisionEnvelope decision) {
        if (!decision.title().isBlank()) {
            return TerminalSanitizer.sanitizeLine(decision.title());
        }
        var description = decision.description();
        if (description != null && !description.isBlank()) {
            return TerminalSanitizer.sanitizeLine(description);
        }
        return catalogueScopeText(locale, decision.subject());
    }

    /** What asked, in the words of its address: {@code plan fix-relay}. */
    private static String scopeText(String locale, DecisionAddress address) {
        var text = switch (address.scope()) {
            case PLAN -> PLAN_PREFIX + address.scopeId();
            case EPIC -> EPIC_PREFIX + address.scopeId();
            case PROJECT_SETUP -> KEY_PROJECT + " " + address.scopeId();
            case ENTRY, MACHINE -> address.scopeId();
            case null -> address.scopeId();
        };
        return catalogueScopeText(locale, text);
    }

    /**
     * Formats the one-line notice of what holds a plan or an epic, or of an item that waits.
     */
    private static String holdLine(String locale, NeedsOperatorKind kind, String scope, String command, Style style) {
        var safeScope = TerminalSanitizer.sanitizeLine(scope);
        var subject = switch (kind) {
            case CREDENTIAL -> credentialKey(locale, safeScope, "");
            case CLEANUP_DUE -> "";
            // The event names no disk, so the notice says what is wrong and the system view says where.
            case DISK_SHORT -> MessageCatalogue.format(locale, "overview.needs.disk_short", Map.of());
            default -> safeScope;
        };
        var detail = switch (kind) {
            case HELD -> MessageCatalogue.format(locale, "operator.console.badge.held", Map.of(COUNT, 1));
            case FINDINGS -> MessageCatalogue.format(locale, "operator.console.badge.findings", Map.of(COUNT, 1));
            default -> "";
        };
        return noticeLine(locale, kind.value(), "", subject, detail, command, style);
    }

    /** The line of a hold an event names, on what its envelope's scope names, with the command {@code needs} prints. */
    private static String eventHoldLine(String locale, NeedsOperatorKind kind, Map<String, Object> event,
                        Style style) {
        var level = levelOf(event);
        var scope = scopeOf(event);
        var epic = EPIC.equals(level);
        return holdLine(locale, kind, scope, command(kind, epic || PLAN_KEY.equals(level) ? scope : "", epic), style);
    }

    /** The one derivation of the command {@code needs}, the act {@code !} and the notice share. */
    private static String command(NeedsOperatorKind kind, String named, boolean epic) {
        var id = TerminalSanitizer.sanitizeLine(named);
        var place = id.isBlank() ? null : new WorkLocation(id, null, null);
        var item = new NeedsOperatorItem(kind, null, kind == NeedsOperatorKind.SETUP ? place : null,
                            epic ? place : null, epic ? null : place, null, "nothing");
        return OverviewFormatting.commandLine(OverviewFormatting.needsItemCommand(item));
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
        return holdLine(locale, item.kind(), where, command(item.kind(), where, ofAnEpic(item)), style);
    }

    /**
     * @param item a needs-operator item
     * @return whether it is the new findings of an epic, not of a plan
     */
    static boolean ofAnEpic(NeedsOperatorItemRef item) {
        var link = item.link();
        return item.kind() == NeedsOperatorKind.FINDINGS && (link == null || !link.contains("/plans/"));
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
     * @param event the event
     * @return the kind of the scope its envelope names, or {@code null}
     */
    static @Nullable String levelOf(Map<String, Object> event) {
        var declared = JsonTree.object(event, SCOPE);
        return declared != null ? stringOf(declared, "kind") : null;
    }

    /**
     * Resolves the notice kind of one event without its decision: a waiver request is known by its id.
     *
     * @param eventName the SSE event name, or {@code null}
     * @param event     the event
     * @return the notice kind, or {@code null} when the event becomes no notice
     */
    public static @Nullable EventKind noticeKindOf(@Nullable String eventName, Map<String, Object> event) {
        return noticeKindOf(eventName, event, null);
    }

    /**
     * Resolves the notice kind of one event: by the event name, which its envelope repeats, and for a
     * hold by the hold's own {@code kind}.
     *
     * @param eventName the SSE event name, or {@code null}
     * @param event     the event
     * @param decision  the decision a {@code decision.opened} addresses, or {@code null}
     * @return the notice kind, or {@code null} when the event becomes no notice
     */
    static @Nullable EventKind noticeKindOf(@Nullable String eventName, Map<String, Object> event,
                        @Nullable DecisionEnvelope decision) {
        var kind = EventKind.fromEventName(nameOf(eventName, event));
        if (kind == EventKind.HOLD) {
            var hold = HoldKind.fromValue(stringOf(event, "kind"));
            return hold == null ? null : EventKind.fromType(hold.value());
        }
        return kind == EventKind.QUESTION && isWaiver(event, decision) ? EventKind.WAIVER : kind;
    }

    /**
     * @param eventName the SSE event name, or {@code null}
     * @param event     the event
     * @return the name of the event: the stream's, else the one its envelope repeats, else nothing
     */
    public static String nameOf(@Nullable String eventName, Map<String, Object> event) {
        if (eventName != null && !eventName.isBlank() && !UNNAMED.equals(eventName)) {
            return eventName;
        }
        var repeated = stringOf(event, "event");
        return repeated == null ? "" : repeated;
    }

    /**
     * Formats the answered-elsewhere notice of a decision that another channel answered, or
     * {@code null} for an answer over the console's own channel: a console cannot tell its own
     * answer from another console's, and it never claims that nothing was sent from here about an
     * answer it may have sent itself. The event names the channel alone, so the line names no
     * device and no answer.
     *
     * @param locale the interface locale
     * @param event  the event
     * @return the notice, or {@code null}
     */
    private static @Nullable String answeredElsewhere(String locale, Map<String, Object> event, Style style) {
        var channel = stringOf(event, CHANNEL);
        var address = DecisionAddress.ofEvent(event);
        if (address == null || channel == null || channel.isBlank() || CHANNEL_CLI.equalsIgnoreCase(channel)) {
            return null;
        }
        return style.paint(Style.Role.MUTED, answeredElsewhere(locale, address.id(), channel));
    }

    /**
     * The same line for the answer dialogue, whose prompt the event closed.
     *
     * @param locale  the interface locale
     * @param id      the id of the decision
     * @param channel the wire name of the channel the answer came through
     * @return the line
     */
    static String answeredElsewhere(String locale, String id, String channel) {
        return DASH + MessageCatalogue.format(locale, "operator.console.question.answered_elsewhere_channel",
                            Map.of(ID, TerminalSanitizer.sanitizeLine(id), CHANNEL, channelText(locale, channel)));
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

    /** Whether a {@code decision.opened} is about a waiver request: the decision says so, else its id. */
    private static boolean isWaiver(Map<String, Object> event, @Nullable DecisionEnvelope decision) {
        if (decision != null) {
            return decision.isWaiver();
        }
        var address = DecisionAddress.ofEvent(event);
        return address != null && address.id().startsWith("WR-");
    }

    /**
     * @param source the decision as its resource gives it
     * @return {@code true} unless the decision says it is costly or cannot be undone
     */
    private static boolean isReversible(Map<String, Object> source) {
        var reversibility = stringOf(source, "reversibility");
        return reversibility == null || reversibility.isBlank() || "reversible".equalsIgnoreCase(reversibility);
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

    /** The key and label of the first part's recommended option, or {@code null} where none may be shown. */
    private static @Nullable String recommendationOf(DecisionEnvelope decision) {
        if (decision.reversibility() != Reversibility.REVERSIBLE || decision.parts().isEmpty()) {
            return null;
        }
        var part = decision.parts().getFirst();
        return part.options().stream().filter(option -> option.key().equals(part.recommendation()))
                            .findFirst().map(option -> option.key() + ") " + option.label()).orElse(null);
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
     * @param event the event
     * @return what its envelope says the event is on: the scope's id, else its project, else nothing
     */
    static String scopeOf(Map<String, Object> event) {
        var declared = JsonTree.object(event, SCOPE);
        if (declared != null) {
            for (var key : List.of(ID, KEY_PROJECT_ID)) {
                var value = stringOf(declared, key);
                if (value != null && !value.isBlank()) {
                    return value;
                }
            }
        }
        return "";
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
        // The event names the report and where it comes from; its text is read in the reports view.
        var id = stringOf(event, "report_id");
        var safeLeaf = TerminalSanitizer.sanitizeLine(reportLeaf(locale, event));
        var subject = MessageCatalogue.format(locale, "operator.console.notice.report_new", Map.of());
        if (id == null || id.isBlank()) {
            return style.paint(Style.Role.MUTED,
                                QUIET + MessageCatalogue.format(locale, "operator.console.notice.report_line",
                                                    Map.of("leaf", safeLeaf, SUBJECT, subject)));
        }
        return style.paint(Style.Role.MUTED,
                            QUIET + MessageCatalogue.format(locale, "operator.console.notice.report_line_open",
                                                Map.of("leaf", safeLeaf, SUBJECT, subject,
                                                                    ID, TerminalSanitizer.sanitizeLine(id))));
    }

    private static @Nullable String stringOf(Map<String, Object> event, String key) {
        var value = event.get(key);
        return value instanceof String text ? text : null;
    }

    /**
     * @param locale the interface locale
     * @param event  the data of a {@code report.sent}
     * @return the innermost place the report comes from: its plan, else its epic, else its project
     */
    private static String reportLeaf(String locale, Map<String, Object> event) {
        var from = JsonTree.object(event, "from");
        if (from != null) {
            for (var key : List.of(KEY_PLAN_ID, KEY_EPIC_ID, KEY_PROJECT_ID)) {
                var value = stringOf(from, key);
                if (value != null && !value.isBlank()) {
                    return value;
                }
            }
        }
        return MessageCatalogue.format(locale, KEY_UNKNOWN, Map.of());
    }
}
