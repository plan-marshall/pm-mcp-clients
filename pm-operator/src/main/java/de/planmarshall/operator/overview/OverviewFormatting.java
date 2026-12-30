/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator.overview;

import java.time.Clock;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.jline.utils.WCWidth;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.control.HoldRecord;
import de.planmarshall.api.decision.DecisionRoutes;
import de.planmarshall.api.display.Display;
import de.planmarshall.api.identity.IdentityMark;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.overview.ActiveEpicSummary;
import de.planmarshall.api.overview.ActivePlanSummary;
import de.planmarshall.api.overview.NeedsOperatorItem;
import de.planmarshall.api.overview.NeedsOperatorKind;
import de.planmarshall.api.overview.ProjectSummary;
import de.planmarshall.api.overview.WorkLocation;
import de.planmarshall.operator.DecisionBlockWords;
import de.planmarshall.operator.OutputSafety;
import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.Style;
import de.planmarshall.operator.tui.TuiLayout;

/**
 * Pure formatting and ordering helpers for the full-screen overview
 * ({@code doc/design/shared/plan-overview.adoc}, {@code doc/design/terminal-client/15-overview.adoc}).
 */
public final class OverviewFormatting {

    /**
     * The cell in front of the word {@code plan}: blank. The word names the kind, so the plan carries
     * no sign ({@code doc/design/shared/plan-overview.adoc#distinction}); the cell keeps the column of
     * the epic's {@code ◇}. {@code ▸} is a closed branch only, and {@code ▫} marks a plan in a list
     * that shows its name alone ({@link Glyphs#PLAN}).
     */
    public static final String PLAN_KIND_CELL = " ";

    /** Glyph for an epic row ({@code ◇}). */
    public static final String EPIC_GLYPH = Glyphs.EPIC;

    private static final String KIND_PAUSED = "paused";
    private static final String STATE_RUNNING = "overview.state.running";
    private static final String STATE_PAUSING = "overview.state.pausing";
    private static final String STATE_PAUSED = "overview.state.paused";
    private static final String STATE_WAITING = "overview.state.waiting_for_you";
    private static final String STATE_HELD = "overview.state.held";
    private static final String SHORT_STATE_RUNNING = "overview.state.short.running";
    private static final String SHORT_STATE_PAUSING = "overview.state.short.pausing";
    private static final String SHORT_STATE_PAUSED = "overview.state.short.paused";
    private static final String SHORT_STATE_WAITING = "overview.state.short.waiting";
    private static final String SHORT_STATE_HELD = "overview.state.short.held";
    private static final String SHORT_STATE_FAILED = "overview.state.short.failed";
    private static final String SHORT_STATE_DONE = "overview.state.short.done";
    private static final String RUNNING = "running";
    private static final String PAUSING = "pausing";
    private static final String WAITING = "waiting";
    private static final String WAITING_FOR_YOU = "waiting_for_you";
    private static final String HELD = "held";
    private static final String FAILED = "failed";
    private static final String DONE = "done";
    private static final String COMPLETED = "completed";
    private static final String MERGED = "merged";
    private static final Map<String, String> PHASE_GLYPHS = Map.ofEntries(
                        Map.entry(RUNNING, Glyphs.RUNNING),
                        Map.entry(DONE, Glyphs.CHECK),
                        Map.entry(COMPLETED, Glyphs.CHECK),
                        Map.entry(MERGED, Glyphs.CHECK),
                        Map.entry(FAILED, Glyphs.CROSS),
                        Map.entry(WAITING, "!"),
                        Map.entry(WAITING_FOR_YOU, "!"),
                        Map.entry(KIND_PAUSED, Glyphs.PAUSED),
                        Map.entry(PAUSING, Glyphs.PAUSED),
                        Map.entry(HELD, Glyphs.PAUSED));
    private static final String CMD_ANSWER = "answer";
    private static final String CMD_PLANS = "plans";
    private static final String CMD_PLAN = "plan";
    private static final String CMD_EPIC = "epic";
    /** The word {@code project}: the verb of a project command and the name of a project argument. */
    private static final String PROJECT = "project";
    /** The kind {@code setup} and the sub-verb that opens a project's setup. */
    private static final String KIND_SETUP = "setup";
    private static final String NEEDS_BADGE_KEY = "overview.needs.badge";
    private static final String NEEDS_COUNT_KEY = "overview.needs.count";
    private static final String KEY_COUNT = "count";
    private static final String STATE_UNKNOWN_KEY = "state.unknown";

    private OverviewFormatting() {
    }

    /**
     * Sanitizes a single-line cell value via {@link OutputSafety#stripControlSequences(String)}.
     *
     * @param text raw text, may be {@code null}
     * @return sanitized single-line string
     */
    public static String clean(@Nullable String text) {
        return OutputSafety.stripControlSequences(text).replace('\n', ' ').replace('\t', ' ').trim();
    }

    /**
     * Checks whether a project needs operator attention.
     *
     * @param project the project summary
     * @return {@code true} if any plan/epic or project setup needs the operator
     */
    public static boolean needsOperator(ProjectSummary project) {
        Objects.requireNonNull(project, PROJECT);
        return project.needsOperatorCount() > 0 || project.setupNeedsOperator();
    }

    /**
     * Returns the effective operator attention count for a project row.
     *
     * @param project the project summary
     * @return attention count ({@code >= 0})
     */
    public static int projectAttentionCount(ProjectSummary project) {
        Objects.requireNonNull(project, PROJECT);
        if (project.needsOperatorCount() > 0) {
            return project.needsOperatorCount();
        }
        return project.setupNeedsOperator() ? 1 : 0;
    }

    /**
     * Checks whether a plan needs operator attention. A paused plan is never counted as needing the
     * operator merely for being paused; it is counted only if a decision, waiver, or hold is open.
     *
     * @param plan the active plan summary
     * @return {@code true} if the plan has an active operator wait or hold
     */
    public static boolean needsOperator(ActivePlanSummary plan) {
        Objects.requireNonNull(plan, "plan");
        var count = plan.needsOperatorCount();
        var kind = plan.needsOperatorKind();
        return count != null && count > 0 && kind != null && !kind.isBlank() && !KIND_PAUSED.equalsIgnoreCase(kind);
    }

    /**
     * Checks whether an epic (or any of its nested plans) needs operator attention.
     *
     * @param epic the active epic summary
     * @return {@code true} if the epic has an operator wait or hold
     */
    public static boolean needsOperator(ActiveEpicSummary epic) {
        Objects.requireNonNull(epic, "epic");
        var count = epic.needsOperatorCount();
        var kind = epic.needsOperatorKind();
        return count != null && count > 0 && kind != null && !kind.isBlank() && !KIND_PAUSED.equalsIgnoreCase(kind);
    }

    /**
     * Returns the projects in the order the runtime serves them.
     *
     * <p>The runtime already serves running work with those that need the operator first, then the
     * newest started; a client does not sort again, and activity moves no row
     * ({@code doc/design/shared/plan-overview.adoc#levels}). The time beside a row only says how
     * recently it was active.
     *
     * @param projects the input project list
     * @return the same order, as an immutable copy
     */
    public static List<ProjectSummary> sortProjects(List<ProjectSummary> projects) {
        Objects.requireNonNull(projects, "projects");
        return List.copyOf(projects);
    }

    /**
     * Returns the plans in the order the runtime serves them; activity moves no row.
     *
     * @param plans the input plan list
     * @return the same order, as an immutable copy
     */
    public static List<ActivePlanSummary> sortPlans(List<ActivePlanSummary> plans) {
        Objects.requireNonNull(plans);
        return List.copyOf(plans);
    }

    /**
     * Returns the epics in the order the runtime serves them; activity moves no row.
     *
     * @param epics the input epic list
     * @return the same order, as an immutable copy
     */
    public static List<ActiveEpicSummary> sortEpics(List<ActiveEpicSummary> epics) {
        Objects.requireNonNull(epics);
        return List.copyOf(epics);
    }

    /**
     * Counts how many plans of an epic count as running in its head, using the strict rule
     * ({@code phaseState == "running"} only; {@code doc/design/shared/plan-overview.adoc}).
     *
     * @param epic the active epic summary
     * @return number of plans in {@code epic.plans()} whose {@code phaseState} is {@code "running"}
     */
    public static int runningPlanCount(ActiveEpicSummary epic) {
        Objects.requireNonNull(epic, "epic");
        return (int) epic.plans().stream()
                            .filter(plan -> RUNNING.equals(plan.phaseState()))
                            .count();
    }

    /**
     * Maps an attention kind name to its {@link MessageCatalogue} key.
     *
     * @param kind the attention kind
     * @return message catalogue key, or null if unknown
     */
    public static @Nullable String needsKeyForKind(@Nullable String kind) {
        if (kind == null) {
            return null;
        }
        if (NeedsOperatorKind.fromValue(kind) == NeedsOperatorKind.WAIVER) {
            // The contract's kind, or the specification's spelling a runtime may still send: one word.
            return "overview.needs.waiver";
        }
        return switch (kind) {
            case "question", "decision" -> "overview.needs.decision";
            case "waits_for_you", "operator_wait" -> "overview.needs.waits_for_you";
            case "integrity_hold" -> "overview.needs.integrity_hold";
            case "stalled" -> "overview.needs.stalled";
            case "overdue" -> "overview.needs.overdue";
            case "condition" -> "overview.needs.condition";
            case "held" -> "overview.needs.held";
            case "landing_failed" -> "overview.needs.landing_failed";
            case "findings" -> "overview.needs.findings";
            case KIND_SETUP -> "overview.needs.setup";
            case "credential" -> "overview.needs.credential";
            case "cleanup_due" -> "overview.needs.cleanup_due";
            case "other" -> "overview.needs.other";
            default -> null;
        };
    }

    /**
     * Formats the attention marker for a project summary cell.
     *
     * @param locale the target locale
     * @param kind   the attention kind
     * @param count  the attention count
     * @return the formatted marker, or empty string if none
     */
    public static String formatAttentionMarker(String locale, @Nullable String kind, @Nullable Integer count) {
        if (count == null || count <= 0 || kind == null || kind.isBlank() || KIND_PAUSED.equalsIgnoreCase(kind)) {
            return "";
        }
        var key = needsKeyForKind(kind);
        var labelKey = key != null ? key : STATE_UNKNOWN_KEY;
        var label = MessageCatalogue.format(locale, labelKey, Map.of());
        if (count > 1) {
            var countPrefix = MessageCatalogue.format(locale, NEEDS_COUNT_KEY, Map.of(KEY_COUNT, count));
            return countPrefix + Glyphs.SEP + label;
        }
        return key != null
                            ? label
                            : MessageCatalogue.format(locale, NEEDS_BADGE_KEY, Map.of(KEY_COUNT, 1, "reason", label));
    }

    /**
     * Formats the localized phase state of a plan ({@code running}, {@code pausing after the task},
     * {@code pausing after the phase}, {@code paused}, {@code waiting for you}, {@code held}).
     *
     * @param locale       the target locale
     * @param phaseState   the raw phase state
     * @param pausingPoint the pausing point ({@code "task"} or {@code "phase"}), may be {@code null}
     * @return localized state label
     */
    public static String formatPhaseState(String locale, @Nullable String phaseState, @Nullable String pausingPoint) {
        if (phaseState == null || phaseState.isBlank()) {
            return MessageCatalogue.format(locale, STATE_RUNNING, Map.of());
        }
        return switch (phaseState) {
            case RUNNING -> MessageCatalogue.format(locale, STATE_RUNNING, Map.of());
            case PAUSING -> MessageCatalogue.format(locale, STATE_PAUSING,
                                Map.of("point", pausingPoint != null && !pausingPoint.isBlank() ? clean(pausingPoint) : "phase"));
            case KIND_PAUSED -> MessageCatalogue.format(locale, STATE_PAUSED, Map.of());
            case WAITING, WAITING_FOR_YOU -> MessageCatalogue.format(locale, STATE_WAITING, Map.of());
            case HELD -> MessageCatalogue.format(locale, STATE_HELD, Map.of());
            default -> clean(phaseState);
        };
    }

    /**
     * Formats the short closed word the grid's state column carries for a plan's phase state. The
     * longer wording ({@code waiting for you}, {@code pausing after the task}) moves to the facts.
     *
     * @param locale     the target locale
     * @param phaseState the raw phase state, or {@code null}
     * @return the short state word
     */
    public static String shortPhaseState(String locale, @Nullable String phaseState) {
        if (phaseState == null || phaseState.isBlank()) {
            return MessageCatalogue.format(locale, SHORT_STATE_RUNNING, Map.of());
        }
        return switch (phaseState) {
            case RUNNING -> MessageCatalogue.format(locale, SHORT_STATE_RUNNING, Map.of());
            case PAUSING -> MessageCatalogue.format(locale, SHORT_STATE_PAUSING, Map.of());
            case KIND_PAUSED -> MessageCatalogue.format(locale, SHORT_STATE_PAUSED, Map.of());
            case WAITING, WAITING_FOR_YOU -> MessageCatalogue.format(locale, SHORT_STATE_WAITING, Map.of());
            case HELD -> MessageCatalogue.format(locale, SHORT_STATE_HELD, Map.of());
            case FAILED -> MessageCatalogue.format(locale, SHORT_STATE_FAILED, Map.of());
            case DONE, COMPLETED, MERGED -> MessageCatalogue.format(locale, SHORT_STATE_DONE, Map.of());
            default -> clean(phaseState);
        };
    }

    /**
     * @param phaseState the raw phase state, or {@code null}
     * @return the glyph the state column carries
     */
    public static String stateGlyph(@Nullable String phaseState) {
        if (phaseState == null || phaseState.isBlank()) {
            return Glyphs.RUNNING;
        }
        return PHASE_GLYPHS.getOrDefault(phaseState, Glyphs.RUNNING);
    }

    /**
     * @return the phase-state words {@link #stateGlyph(String)} draws a specific glyph for
     */
    public static Set<String> stateGlyphPhases() {
        return PHASE_GLYPHS.keySet();
    }

    /**
     * @param phaseState the raw phase state, or {@code null}
     * @return the role the design gives the state, or {@code null} for a state it does not colour
     */
    public static Style.@Nullable Role stateRole(@Nullable String phaseState) {
        if (phaseState == null || phaseState.isBlank()) {
            return Style.Role.RUNNING;
        }
        return switch (phaseState) {
            case RUNNING -> Style.Role.RUNNING;
            case PAUSING, KIND_PAUSED, HELD, WAITING, WAITING_FOR_YOU -> Style.Role.ATTENTION;
            case FAILED -> Style.Role.DANGER;
            case DONE, COMPLETED, MERGED -> Style.Role.DONE;
            default -> null;
        };
    }

    /**
     * Formats the need cell of the grid: the operator-attention kind, with one {@code !} in front.
     * The marker {@link #formatAttentionMarker} already carries the {@code !} for a count above one
     * or an unknown kind; the cell adds it only where it is missing, so it never doubles.
     *
     * @param locale the target locale
     * @param kind   the attention kind, or {@code null}
     * @param count  the attention count, or {@code null}
     * @return the need cell's text, or empty when nothing waits
     */
    public static String needText(String locale, @Nullable String kind, @Nullable Integer count) {
        var fullKey = needsKeyForKind(kind);
        if (fullKey == null) {
            // An unknown kind keeps the badge the marker already builds, count included.
            return formatAttentionMarker(locale, kind, count);
        }
        var marker = formatAttentionMarker(locale, kind, count);
        if (marker.isEmpty()) {
            return "";
        }
        var parsed = NeedsOperatorKind.fromValue(kind);
        var label = parsed != null ? shortNeedsItemKind(parsed, locale) : shortKindWord(locale, fullKey);
        if (count != null && count > 1) {
            return MessageCatalogue.format(locale, NEEDS_COUNT_KEY, Map.of(KEY_COUNT, count))
                                + Glyphs.SEP + label;
        }
        return "! " + label;
    }

    /**
     * Formats the hold text a plan's summary line carries ({@code plan.view.holds}), localizing
     * the hold's kind through {@code control.hold.kind.*} where the catalogue holds one.
     *
     * @param locale the target locale
     * @param hold   the plan's hold, or {@code null}
     * @return the hold text, or {@code null} when there is no hold
     */
    public static @Nullable String holdText(String locale, @Nullable HoldRecord hold) {
        if (hold == null) {
            return null;
        }
        var kindKey = "control.hold.kind." + hold.kind();
        var kind = hold.kind() != null && MessageCatalogue.hasKey(locale, kindKey)
                            ? MessageCatalogue.format(locale, kindKey, Map.of())
                            : clean(hold.kind());
        return MessageCatalogue.format(locale, "plan.view.holds", Map.of("kind", kind));
    }

    /**
     * @param locale the target locale
     * @param kind   the needs-operator kind
     * @return the short kind word the need cell carries, or the kind's own label
     */
    public static String shortNeedsItemKind(NeedsOperatorKind kind, String locale) {
        var fullKey = needsKeyForKind(kind.value());
        return fullKey != null ? shortKindWord(locale, fullKey)
                            : MessageCatalogue.format(locale, STATE_UNKNOWN_KEY, Map.of());
    }

    /**
     * @param locale  the target locale
     * @param fullKey the catalogue key of the kind's long word
     * @return the catalogue's short word when it carries one, else the long word
     */
    private static String shortKindWord(String locale, String fullKey) {
        var shortKey = fullKey.replace("overview.needs.", "overview.needs.short.");
        return MessageCatalogue.format(locale, MessageCatalogue.hasKey(locale, shortKey) ? shortKey : fullKey,
                            Map.of());
    }

    /**
     * Formats a relative activity timestamp through the display layer (e.g. {@code "2 min ago"}).
     *
     * @param locale  target locale
     * @param instant activity instant
     * @param clock   reference clock
     * @return formatted relative time
     */
    public static String formatRelativeActivity(String locale, @Nullable Instant instant, Clock clock) {
        return Display.time(locale, instant, clock);
    }

    /**
     * Formats a relative activity timestamp for a project row (e.g. {@code "2 min ago"}).
     *
     * @param locale       target locale
     * @param timestampIso ISO-8601 timestamp or pre-formatted string
     * @param clock        reference clock
     * @return formatted relative time
     */
    public static String formatRelativeActivity(String locale, @Nullable String timestampIso, Clock clock) {
        if (timestampIso == null || timestampIso.isBlank()) {
            return "";
        }
        var parsed = parseInstant(timestampIso);
        if (parsed == null) {
            return clean(timestampIso);
        }
        return formatRelativeActivity(locale, parsed, clock);
    }

    /**
     * Formats the ended-at timestamp for an ended work item through the display layer's short
     * moment style ({@code today 14:02}, {@code Mon 18:40}, {@code 12 Sep, 09:10}).
     *
     * @param locale  target locale
     * @param instant ended instant
     * @param clock   reference clock
     * @return formatted ended time
     */
    public static String formatEndedTime(String locale, @Nullable Instant instant, Clock clock) {
        return Display.time(locale, instant, Display.TimeStyle.SHORT, clock);
    }

    /**
     * Formats the ended-at timestamp for an ended work item.
     *
     * @param locale       target locale
     * @param timestampIso ISO-8601 timestamp or pre-formatted string
     * @param clock        reference clock
     * @return formatted ended time
     */
    public static String formatEndedTime(String locale, @Nullable String timestampIso, Clock clock) {
        if (timestampIso == null || timestampIso.isBlank()) {
            return "";
        }
        var parsed = parseInstant(timestampIso);
        if (parsed == null) {
            return clean(timestampIso);
        }
        return formatEndedTime(locale, parsed, clock);
    }

    /**
     * Formats an OSC 8 terminal hyperlink ({@code ESC ] 8 ; ; <url> ST <label> ESC ] 8 ; ; ST})
     * after sanitizing both URL and label. When {@code url} is {@code null} or blank, returns the
     * sanitized label.
     *
     * @param url   target URL, may be {@code null}
     * @param label visible link text
     * @return OSC 8 link string or plain sanitized label
     */
    public static String osc8Link(@Nullable String url, String label) {
        var safeLabel = clean(label);
        if (url == null || url.isBlank()) {
            return safeLabel;
        }
        var safeUrl = clean(url);
        if (safeUrl.isEmpty()) {
            return safeLabel;
        }
        return "\u001B]8;;" + safeUrl + "\u001B\\" + safeLabel + "\u001B]8;;\u001B\\";
    }

    static @Nullable Instant parseInstant(@Nullable String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            return Instant.parse(text.trim());
        } catch (DateTimeParseException _) {
            return null;
        }
    }

    /**
     * Formats the localized label of a {@link NeedsOperatorKind}.
     *
     * @param kind   the kind
     * @param locale the target locale
     * @return localized kind label
     */
    public static String formatNeedsItemKind(@Nullable NeedsOperatorKind kind, String locale) {
        if (kind == null) {
            return "";
        }
        var value = kind.value();
        var key = needsKeyForKind(value);
        if (key != null) {
            return MessageCatalogue.format(locale, key, Map.of());
        }
        return MessageCatalogue.format(locale, STATE_UNKNOWN_KEY, Map.of());
    }

    /**
     * A project's or an epic's name as the terminal prints it: led by its identity mark in brackets
     * ({@code doc/design/terminal-client/15-overview.adoc}), or alone when the runtime sends no mark.
     * The terminal never derives a mark of its own.
     *
     * @param mark the mark the runtime sends, or {@code null}
     * @param name the name as it may be printed
     * @return the name, with its mark in front when there is one
     */
    public static String marked(@Nullable IdentityMark mark, String name) {
        return mark == null ? name : mark.bracketed() + " " + name;
    }

    /**
     * Formats the subject of a {@link NeedsOperatorItem}: the title of the place it belongs to, and
     * where the store carries no title, what {@link Display#title(String, String, String)} names in
     * its place — never a bare id the operator cannot read. A machine item belongs to no place: the
     * design draws its kind mark and the reason bracket and no title, and the row's need cell already
     * names the reason, so its subject is empty and never the kind word a second time
     * ({@code doc/design/shared/needs-and-find.adoc#waits}).
     *
     * @param item   the needs-operator item
     * @param locale the target locale
     * @return clean subject string, empty for the machine's own items
     */
    public static String formatNeedsItemSubject(NeedsOperatorItem item, String locale) {
        var place = firstPlaceOf(item);
        if (place != null) {
            // A plan has no mark of its own: its row leads with the mark of its project.
            var mark = place.equals(item.plan()) && item.project() != null ? item.project().mark() : place.mark();
            return marked(mark, clean(Display.title(locale, place.title(), place.id())));
        }
        if (item.kind() == NeedsOperatorKind.CLEANUP_DUE || item.kind() == NeedsOperatorKind.CREDENTIAL) {
            // The machine's own items carry the reason in the need cell; a subject would repeat it.
            return "";
        }
        return MessageCatalogue.format(locale, "common.kind.machine", Map.of());
    }

    /**
     * @param item the needs-operator item
     * @return the narrowest place it belongs to — its plan, else its epic, else its project — or
     *         {@code null} when it belongs to no place
     */
    private static @Nullable WorkLocation firstPlaceOf(NeedsOperatorItem item) {
        if (item.plan() != null && !item.plan().id().isBlank()) {
            return item.plan();
        }
        if (item.epic() != null && !item.epic().id().isBlank()) {
            return item.epic();
        }
        if (item.project() != null && !item.project().id().isBlank()) {
            return item.project();
        }
        return null;
    }

    /**
     * Formats the blocking description of a {@link NeedsOperatorItem}: the decision's own words for
     * the value ({@code decision.blocks.*}, {@code nothing} through {@code decision.blocks.none}),
     * never the wire token; a value outside the vocabulary shows the unknown word.
     *
     * @param blocks the blocks target
     * @param locale the target locale
     * @return localized blocking string
     */
    public static String formatNeedsItemBlocks(@Nullable String blocks, String locale) {
        return DecisionBlockWords.text(locale, blocks);
    }

    /**
     * Formats the relative since timestamp of a {@link NeedsOperatorItem}.
     *
     * @param since  the start instant
     * @param locale the target locale
     * @param clock  the reference clock
     * @return formatted since string
     */
    public static String formatNeedsItemSince(@Nullable Instant since, String locale, Clock clock) {
        if (since == null) {
            return "";
        }
        var formatted = Display.time(locale, since, Display.TimeStyle.SHORT, clock);
        if (formatted.isBlank()) {
            formatted = Display.time(locale, since, clock);
        }
        return MessageCatalogue.format(locale, "overview.needs.since", Map.of("time", formatted));
    }

    /**
     * Formats the resolving command for a {@link NeedsOperatorItem}: the words of
     * {@link #needsItemCommand(NeedsOperatorItem)}, the one derivation the printed line and the
     * overview's {@code !} share, with the short form of a decision.
     *
     * @param item the needs-operator item
     * @return resolving command string
     */
    public static String formatNeedsItemCommand(NeedsOperatorItem item) {
        var command = needsItemCommand(item);
        return commandLine(CMD_ANSWER.equals(command.getFirst()) ? List.of(CMD_ANSWER, printedId(item)) : command);
    }

    /**
     * Formats the resolving command of one row of a list: a decision by its short id where that is unique in
     * the list, and by its address across scopes where it is not ({@code 04-console.adoc#answering}).
     *
     * @param item      the needs-operator item
     * @param sharedIds the ids several decisions of the list have ({@link #sharedDecisionIds(List)})
     * @return resolving command string
     */
    static String formatNeedsItemCommand(NeedsOperatorItem item, Set<String> sharedIds) {
        return sharedIds.contains(printedId(item)) ? commandLine(needsItemCommand(item))
                            : formatNeedsItemCommand(item);
    }

    /**
     * @param items the items of one list
     * @return the ids that decisions of several scopes have in it
     */
    public static Set<String> sharedDecisionIds(List<NeedsOperatorItem> items) {
        var addresses = new HashMap<String, Set<String>>();
        for (var item : items) {
            var command = needsItemCommand(item);
            if (CMD_ANSWER.equals(command.getFirst())) {
                addresses.computeIfAbsent(printedId(item), _ -> new HashSet<>()).add(command.getLast());
            }
        }
        addresses.values().removeIf(named -> named.size() < 2);
        return Set.copyOf(addresses.keySet());
    }

    /**
     * Formats the printed need rows for the scrollback ({@code needs}, {@code status} and the
     * printed epic): each column is sized once from the widest value of the rows printed, so a
     * later column starts at the same cell offset on every row; the command is always whole. The
     * subject and optional columns give way first, then the act column when the printed number plus
     * the command alone leave no room; a command that still exceeds the width stays whole and
     * overflows.
     *
     * @param items       the items in print order
     * @param firstNumber the number of the first item
     * @param locale      the interface locale
     * @param clock       the reference clock
     * @param width       the maximum columns each line may occupy
     * @param ascii       whether the output alphabet is ASCII
     * @return the printed rows in item order
     */
    public static List<String> printedNeedsRows(List<NeedsOperatorItem> items, int firstNumber, String locale,
                        Clock clock, int width, boolean ascii) {
        var sharedIds = sharedDecisionIds(items);
        var parts = new ArrayList<PrintedNeedParts>(items.size());
        for (int index = 0; index < items.size(); index++) {
            parts.add(printedNeedsParts(firstNumber + index, items.get(index), sharedIds, locale, clock, ascii));
        }
        var columns = printedNeedsColumns(parts, width);
        var rows = new ArrayList<String>(parts.size());
        for (var part : parts) {
            rows.add(renderPrintedNeedsRow(part, columns, ascii));
        }
        return List.copyOf(rows);
    }

    /**
     * Formats one printed need row for the scrollback ({@code needs}, {@code status} and the printed
     * epic): the number in reserved width, the act verb, the decision or waiver id, the subject,
     * the scope, the age and the command. The subject and optional columns give way first, then the
     * act column when the printed number plus the command alone leave no room; the command is always
     * whole and overflows only when the number and the command alone exceed the width.
     *
     * @param number the item's number, from 1
     * @param item   the item
     * @param locale the interface locale
     * @param clock  the reference clock
     * @param width  the maximum columns the line may occupy
     * @return the printed row
     */
    public static String printedNeedsRow(int number, NeedsOperatorItem item, String locale, Clock clock,
                        int width) {
        return printedNeedsRow(number, item, locale, clock, width, false);
    }

    /**
     * Formats a printed need row for the final output alphabet. Under the ASCII table the fields
     * are converted before their visible width is measured, so an ellipsis that becomes three dots
     * or a transliterated umlaut never pushes the row past {@code width}.
     *
     * @param number the item's number, from 1
     * @param item   the item
     * @param locale the interface locale
     * @param clock  the reference clock
     * @param width  the maximum columns the line may occupy
     * @param ascii  whether the output alphabet is ASCII
     * @return the printed row
     */
    public static String printedNeedsRow(int number, NeedsOperatorItem item, String locale, Clock clock,
                        int width, boolean ascii) {
        var part = printedNeedsParts(number, item, Set.of(), locale, clock, ascii);
        return renderPrintedNeedsRow(part, printedNeedsColumns(List.of(part), width), ascii);
    }

    private record PrintedNeedParts(int number, String act, String id, String scope, String subject,
    String age, String command) {
    }

    private record PrintedNeedsColumns(int numberWidth, int actWidth, boolean id, boolean scope, boolean age,
    int subjectWidth) {
    }

    private static PrintedNeedParts printedNeedsParts(int number, NeedsOperatorItem item, Set<String> sharedIds,
                        String locale, Clock clock, boolean ascii) {
        var act = printedText(
                            MessageCatalogue.format(locale, "operator.overview.act." + item.kind().value(), Map.of()),
                            ascii);
        var id = printedText(clean(printedId(item)), ascii);
        var subject = printedText(formatNeedsItemSubject(item, locale), ascii);
        var scope = printedText(printedScope(item, locale), ascii);
        var age = printedText(item.since() == null ? "" : Display.duration(locale, item.since(), clock), ascii);
        var command = printedText(clean(formatNeedsItemCommand(item, sharedIds)), ascii);
        return new PrintedNeedParts(number, act, id, scope, subject, age, command);
    }

    private record PrintedNeedMeasure(int numberWidth, int actWidth, int maxCommand, boolean id, boolean scope,
    boolean age, boolean anySubject) {
    }

    private record OptionalColumns(boolean id, boolean scope, boolean age) {

        boolean any() {
            return id || scope || age;
        }

        OptionalColumns dropNext() {
            if (age) {
                return new OptionalColumns(id, scope, false);
            }
            if (scope) {
                return new OptionalColumns(id, false, false);
            }
            return new OptionalColumns(false, false, false);
        }
    }

    private static PrintedNeedsColumns printedNeedsColumns(List<PrintedNeedParts> parts, int width) {
        int target = Math.max(20, width);
        var measure = measurePrintedNeeds(parts);
        var optional = new OptionalColumns(measure.id(), measure.scope(), measure.age());
        int subjectMin = measure.anySubject() ? 6 : 0;
        int subject = subjectWidth(target, measure.numberWidth(), measure.actWidth(), optional, measure.maxCommand());
        while (subject < subjectMin && optional.any()) {
            optional = optional.dropNext();
            subject = subjectWidth(target, measure.numberWidth(), measure.actWidth(), optional, measure.maxCommand());
        }
        int actWidth = measure.actWidth();
        while (subject < subjectMin && actWidth > 1) {
            actWidth = Math.max(1, actWidth - (subjectMin - subject));
            subject = subjectWidth(target, measure.numberWidth(), actWidth, optional, measure.maxCommand());
        }
        if (subject < -1 && actWidth > 0) {
            actWidth = 0;
            subject = subjectWidth(target, measure.numberWidth(), actWidth, optional, measure.maxCommand());
        }
        return new PrintedNeedsColumns(measure.numberWidth(), actWidth, optional.id(), optional.scope(),
                            optional.age(), Math.max(0, subject));
    }

    private static PrintedNeedMeasure measurePrintedNeeds(List<PrintedNeedParts> parts) {
        int numberWidth = 2;
        int actWidth = 1;
        int maxCommand = 0;
        boolean id = false;
        boolean scope = false;
        boolean age = false;
        boolean anySubject = false;
        for (var part : parts) {
            numberWidth = Math.max(numberWidth, Integer.toString(part.number()).length());
            actWidth = Math.max(actWidth, TuiLayout.displayWidth(part.act()));
            maxCommand = Math.max(maxCommand, TuiLayout.displayWidth(part.command()));
            id = id || !part.id().isBlank();
            scope = scope || !part.scope().isBlank();
            age = age || !part.age().isBlank();
            anySubject = anySubject || !part.subject().isBlank();
        }
        return new PrintedNeedMeasure(numberWidth, actWidth, maxCommand, id, scope, age, anySubject);
    }

    private static int subjectWidth(int target, int numberWidth, int actWidth, OptionalColumns optional,
                        int maxCommand) {
        int widths = (optional.id() ? 6 : 0) + (optional.scope() ? 8 : 0) + (optional.age() ? 6 : 0);
        int act = actWidth > 0 ? 1 : 0;
        int columns = 2 + act + (optional.id() ? 1 : 0) + (optional.scope() ? 1 : 0)
                            + (optional.age() ? 1 : 0);
        int fixed = numberWidth + Math.max(0, actWidth) + maxCommand + widths + columns;
        return target - fixed;
    }

    private static String renderPrintedNeedsRow(PrintedNeedParts part, PrintedNeedsColumns columns,
                        boolean ascii) {
        var cells = new ArrayList<String>();
        var number = Integer.toString(part.number());
        cells.add(" ".repeat(Math.max(0, columns.numberWidth() - number.length())) + number);
        if (columns.actWidth() > 0) {
            cells.add(padPrinted(part.act(), columns.actWidth(), ascii));
        }
        if (columns.id()) {
            cells.add(padPrinted(part.id(), 6, ascii));
        }
        if (columns.scope()) {
            cells.add(padPrinted(part.scope(), 8, ascii));
        }
        if (columns.subjectWidth() > 0) {
            cells.add(padPrinted(part.subject(), columns.subjectWidth(), ascii));
        }
        if (columns.age()) {
            cells.add(padLeftPrinted(part.age(), 6, ascii));
        }
        var line = new StringBuilder(String.join(" ", cells));
        if (!part.command().isEmpty()) {
            line.append(' ').append(part.command());
        }
        return line.toString();
    }

    private static String printedText(String text, boolean ascii) {
        return ascii ? Glyphs.ascii(text) : text;
    }

    private static String truncatePrinted(String text, int maxColumns, boolean ascii) {
        if (TuiLayout.displayWidth(text) <= maxColumns) {
            return text;
        }
        var suffix = ascii ? "..." : Glyphs.ELLIPSIS;
        int suffixWidth = TuiLayout.displayWidth(suffix);
        if (maxColumns <= suffixWidth) {
            return maxColumns >= suffixWidth ? suffix : "";
        }
        int budget = maxColumns - suffixWidth;
        var head = new StringBuilder();
        int used = 0;
        int index = 0;
        while (index < text.length()) {
            int codePoint = text.codePointAt(index);
            int cells = Math.max(0, WCWidth.wcwidth(codePoint));
            if (used + cells > budget) {
                break;
            }
            head.appendCodePoint(codePoint);
            used += cells;
            index += Character.charCount(codePoint);
        }
        return head.append(suffix).toString();
    }

    private static String padPrinted(String text, int width, boolean ascii) {
        var safe = truncatePrinted(text, width, ascii);
        int padding = width - TuiLayout.displayWidth(safe);
        return padding <= 0 ? safe : safe + " ".repeat(padding);
    }

    private static String padLeftPrinted(String text, int width, boolean ascii) {
        var safe = truncatePrinted(text, width, ascii);
        int padding = width - TuiLayout.displayWidth(safe);
        return padding <= 0 ? safe : " ".repeat(padding) + safe;
    }

    /**
     * @param item the item
     * @param locale the interface locale
     * @param clock the reference clock
     * @return the printed row fitted to 80 columns
     */
    public static String printedNeedsRow(int number, NeedsOperatorItem item, String locale, Clock clock) {
        return printedNeedsRow(number, item, locale, clock, 80, false);
    }

    /**
     * Fits a rendered line (which may carry ANSI attributes) into the given columns, counting only
     * visible cells, preserving the attribute sequences and ending a cut line with the ellipsis.
     *
     * @param line       the rendered line
     * @param maxColumns the columns it may occupy
     * @return the line, whole when it fits
     */
    public static String fitPrintedLine(String line, int maxColumns) {
        return fitPrintedLine(line, maxColumns, false);
    }

    /**
     * Fits a rendered line into the final output alphabet. Under the ASCII table the line is
     * converted before its visible width is measured and the cut suffix is the three ASCII dots,
     * so neither transliteration nor the ellipsis expansion pushes the line past its columns.
     *
     * @param line       the rendered line
     * @param maxColumns the columns it may occupy
     * @param ascii      whether the output alphabet is ASCII
     * @return the line, whole when it fits
     */
    public static String fitPrintedLine(String line, int maxColumns, boolean ascii) {
        var source = ascii ? Glyphs.ascii(line) : line;
        if (maxColumns <= 0) {
            return "";
        }
        if (visibleWidth(source) <= maxColumns) {
            return source;
        }
        var suffix = ascii ? "..." : Glyphs.ELLIPSIS;
        var budget = maxColumns - TuiLayout.displayWidth(suffix);
        if (budget <= 0) {
            return TuiLayout.displayWidth(suffix) <= maxColumns ? suffix : "";
        }
        var out = new StringBuilder();
        int used = 0;
        int index = 0;
        boolean hadEscape = false;
        while (index < source.length()) {
            char ch = source.charAt(index);
            if (ch == '\u001b') {
                hadEscape = true;
                int end = escapeEnd(source, index);
                out.append(source, index, end);
                index = end;
            } else {
                int codePoint = source.codePointAt(index);
                int cells = Math.max(0, WCWidth.wcwidth(codePoint));
                if (used + cells > budget) {
                    break;
                }
                out.appendCodePoint(codePoint);
                used += cells;
                index += Character.charCount(codePoint);
            }
        }
        out.append(suffix);
        if (hadEscape) {
            out.append(Style.reset());
        }
        return out.toString();
    }

    private static int visibleWidth(String line) {
        int width = 0;
        int index = 0;
        while (index < line.length()) {
            char ch = line.charAt(index);
            if (ch == '\u001b') {
                index = escapeEnd(line, index);
                continue;
            }
            int codePoint = line.codePointAt(index);
            width += Math.max(0, WCWidth.wcwidth(codePoint));
            index += Character.charCount(codePoint);
        }
        return width;
    }

    private static int escapeEnd(String line, int start) {
        if (start + 1 >= line.length()) {
            return line.length();
        }
        char next = line.charAt(start + 1);
        if (next == '[') {
            return csiEnd(line, start + 2);
        }
        if (next == ']') {
            return oscEnd(line, start + 2);
        }
        return Math.min(line.length(), start + 2);
    }

    private static int csiEnd(String line, int start) {
        int index = start;
        while (index < line.length()) {
            char ch = line.charAt(index++);
            if (ch >= '@' && ch <= '~') {
                return index;
            }
        }
        return line.length();
    }

    private static int oscEnd(String line, int start) {
        int index = start;
        while (index < line.length()) {
            char ch = line.charAt(index++);
            if (ch == '\u0007') {
                return index;
            }
            if (ch == '\u001b' && index < line.length() && line.charAt(index) == '\\') {
                return index + 1;
            }
        }
        return line.length();
    }

    /**
     * @param item the needs-operator item
     * @return the id of its decision or waiver alone, or an empty string where it names none
     */
    public static String printedId(NeedsOperatorItem item) {
        if (item.kind() != NeedsOperatorKind.DECISION && item.kind() != NeedsOperatorKind.WAIVER) {
            return "";
        }
        var link = item.link();
        if (link == null || link.isBlank() || !link.contains("/decisions/") && !link.contains("/waivers/")) {
            return "";
        }
        var address = DecisionRoutes.addressIn(link);
        if (address != null) {
            return address.questionId();
        }
        var slash = link.lastIndexOf('/');
        return slash >= 0 && slash + 1 < link.length() ? link.substring(slash + 1) : link;
    }

    private static String printedScope(NeedsOperatorItem item, String locale) {
        if (item.plan() != null && !item.plan().id().isBlank()) {
            return MessageCatalogue.format(locale, "common.kind.plan", Map.of());
        }
        if (item.epic() != null && !item.epic().id().isBlank()) {
            return MessageCatalogue.format(locale, "common.kind.epic", Map.of());
        }
        if (item.project() != null && !item.project().id().isBlank()) {
            return MessageCatalogue.format(locale, "common.kind.project", Map.of());
        }
        return MessageCatalogue.format(locale, "common.kind.machine", Map.of());
    }

    /**
     * Derives the command that opens a {@link NeedsOperatorItem}, as the kind table of
     * {@code doc/design/terminal-client/04-console.adoc#pushed} names it, word by word. The list
     * printed by {@code needs} and the act {@code !} runs in the overview are both this command, so
     * what the operator reads is what {@code !} runs; the list shortens a decision's address to its id
     * where that is unique, the command that is run never does. Every command it can give is a registered verb
     * that resolves, and none of them joins a store of its own: the decision id comes from the
     * item's own link, which the runtime fills ({@code doc/design/shared/needs-and-find.adoc#terminal}).
     *
     * @param item the needs-operator item
     * @return the verb and its arguments, never empty
     */
    public static List<String> needsItemCommand(NeedsOperatorItem item) {
        var planId = idOf(item.plan());
        var epicId = idOf(item.epic());
        var projId = idOf(item.project());

        return switch (item.kind()) {
            case DECISION, WAIVER -> decisionCommand(item.link());
            case FINDINGS -> epicId != null ? List.of(CMD_EPIC, "findings", epicId) : List.of("reports");
            case SETUP -> projId != null ? List.of(PROJECT, KIND_SETUP, projId) : List.of(PROJECT, KIND_SETUP);
            case CREDENTIAL -> List.of("credentials");
            case CLEANUP_DUE -> List.of("cleanup");
            case HELD, LANDING_FAILED -> epicOrPlanCommand(planId, epicId);
            case CONDITION, STALLED, OVERDUE, INTEGRITY_HOLD, WAITS_FOR_YOU -> planOrEpicCommand(planId, epicId);
            case OTHER -> List.of(CMD_PLANS);
        };
    }

    /**
     * Writes a command as the operator types it: a word that holds a space, a quote or a backslash stands in
     * quotes, so that the console reads the line back as the same words.
     *
     * @param words the command, word by word
     * @return the line to type
     */
    public static String commandLine(List<String> words) {
        var line = new StringBuilder();
        for (var word : words) {
            if (!line.isEmpty()) {
                line.append(' ');
            }
            if (word.isEmpty() || word.chars().anyMatch(c -> Character.isWhitespace(c) || c == '"' || c == '\\')) {
                line.append('"').append(word.replace("\\", "\\\\").replace("\"", "\\\"")).append('"');
            } else {
                line.append(word);
            }
        }
        return line.toString();
    }

    private static @Nullable String idOf(@Nullable WorkLocation place) {
        return place != null && !place.id().isBlank() ? place.id() : null;
    }

    private static List<String> decisionCommand(@Nullable String link) {
        var address = link == null ? null : DecisionRoutes.addressIn(link);
        if (address != null) {
            return List.of(CMD_ANSWER, address.scopeId() + "/" + address.questionId());
        }
        // A link that names no decision in a scope opens the list of the open questions, never a bare
        // `answer` the verb refuses, nor an id another scope can have too.
        return List.of("questions");
    }

    /**
     * A hold of an epic — {@code held}, or a {@code landing_failed} — opens the epic that owns it
     * ({@code 04-console.adoc#pushed}). An item that names only a plan opens that plan: a plan's id
     * names no epic, so {@code epic <planId>} would resolve nothing.
     *
     * @param planId the plan the item names, or {@code null}
     * @param epicId the epic that owns it, or {@code null}
     * @return the command that opens the place
     */
    private static List<String> epicOrPlanCommand(@Nullable String planId, @Nullable String epicId) {
        if (epicId != null) {
            return List.of(CMD_EPIC, epicId);
        }
        if (planId != null) {
            return List.of(CMD_PLAN, planId);
        }
        return List.of(CMD_PLANS);
    }

    private static List<String> planOrEpicCommand(@Nullable String planId, @Nullable String epicId) {
        if (planId != null) {
            return List.of(CMD_PLAN, planId);
        }
        if (epicId != null) {
            return List.of(CMD_EPIC, epicId);
        }
        return List.of(CMD_PLANS);
    }
}
