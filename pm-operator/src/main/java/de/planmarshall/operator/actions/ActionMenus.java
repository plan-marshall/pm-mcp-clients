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

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.control.ActionAvailability;
import de.planmarshall.api.control.HoldRecord;
import de.planmarshall.api.control.WorkActions;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.TuiMenuEntry;

/**
 * Builds the entries of the actions menu from what the runtime offers for one subject.
 *
 * <p>The entries follow what the runtime offers: only an action it lists is shown, and a disabled
 * one keeps the reason the runtime names. The decision a waiting plan waits for comes first, named
 * by the runtime's decisions read because the actions resource does not carry it
 * ({@code doc/design/terminal-client/19-actions.adoc#full-screen}); the acts of a plan's or an epic's hold
 * come next and are taken from the hold record. An act the catalogue has no label or key for is left out:
 * its name on the wire is no text for a person.
 */
public final class ActionMenus {

    private static final String KEY_PREFIX = "operator.actions.key.";
    private static final String KEY_PLAN_CHAT = "control.plan.chat";
    private static final String ELLIPSIS = Glyphs.ELLIPSIS;
    private static final String ACTION_CHAT = "chat";
    private static final String ACTION_DECIDE = "decide";
    private static final String ACTION_CANCEL = "cancel";
    private static final String ACTION_RETRY = "retry";
    private static final Set<String> WAITING_STATES = Set.of("waiting", "waiting_for_you");

    private ActionMenus() {
    }

    /**
     * @param state the plan's state as the runtime names it
     * @return {@code true} when the design gives that state the decision it waits for first
     */
    public static boolean waitsForDecision(String state) {
        return WAITING_STATES.contains(state);
    }

    /**
     * @param locale       the interface locale
     * @param actions      the actions the runtime offers for the plan
     * @param hold         the plan's hold, or {@code null} when it has none
     * @param openDecision the decision a waiting plan waits for, or {@code null}
     * @param rowId        the row the menu is drawn below, or {@code null}
     * @return the plan's menu, or {@code null} where the runtime offers no action this client knows
     */
    public static @Nullable ActionsMenu plan(String locale, WorkActions actions, @Nullable HoldRecord hold,
                        @Nullable String openDecision, @Nullable String rowId) {
        var entries = new ArrayList<TuiMenuEntry>();
        var used = new HashSet<String>();
        addDecision(entries, used, locale, actions.state(), openDecision);
        boolean holdEnds = false;
        if (hold != null) {
            holdEnds = addHoldActs(entries, used, locale, hold, HoldActs.END_PLAN);
        }
        for (var availability : actions.actions()) {
            var action = availability.action();
            if (holdEnds && (ACTION_CANCEL.equals(action) || "abandon".equals(action))) {
                continue;
            }
            var label = planLabel(locale, action);
            if (label != null) {
                add(entries, used, availability, label, locale);
            }
        }
        return entries.isEmpty() ? null
                            : new ActionsMenu(actions.subjectId(), ActionsMenu.Subject.PLAN, rowId, entries);
    }

    /**
     * @param locale   the interface locale
     * @param actions  the actions the runtime offers for the epic
     * @param hold     the epic's hold, or {@code null} when it has none
     * @param labels   the epic facts the menu's labels are built from
     * @param rowId    the row the menu is drawn below, or {@code null}
     * @return the epic's menu, or {@code null} where the runtime offers no action this client knows
     */
    public static @Nullable ActionsMenu epic(String locale, WorkActions actions, @Nullable HoldRecord hold,
                        EpicLabels labels, @Nullable String rowId) {
        var entries = new ArrayList<TuiMenuEntry>();
        var used = new HashSet<String>();
        boolean holdCancels = hold != null && addHoldActs(entries, used, locale, hold, HoldActs.CANCEL_EPIC);
        for (var availability : actions.actions()) {
            var action = availability.action();
            if (holdCancels && ACTION_CANCEL.equals(action)) {
                continue;
            }
            var label = epicLabel(locale, action, labels);
            if (label != null) {
                add(entries, used, availability, label, locale);
            }
        }
        return entries.isEmpty() ? null
                            : new ActionsMenu(actions.subjectId(), ActionsMenu.Subject.EPIC, rowId, entries);
    }

    /**
     * The epic facts the menu's labels are built from.
     *
     * @param nextPlan        the plan the next-work action would start, or {@code null}
     * @param waitReasons     why no plan can start, one line per row; the constructor copies them,
     *                        so a later change to the caller's list leaves the menu as it is
     * @param autoStart       whether the epic starts its plans by itself
     * @param overlapMaxFiles how many files a plan may share with a running one
     * @param findingsNew     the number of new findings
     * @param watchesOpen     the number of open watches
     */
    public record EpicLabels(@Nullable String nextPlan, List<String> waitReasons, boolean autoStart,
    int overlapMaxFiles, int findingsNew, int watchesOpen) {

        public EpicLabels {
            waitReasons = List.copyOf(waitReasons);
        }
    }

    /**
     * @param locale    the interface locale
     * @param subjectId the id of the ended plan or epic
     * @param subject   the ended subject's display name
     * @param rowId     the row the menu is drawn below, or {@code null}
     * @return the ended item's menu, which offers the read-only chat alone
     */
    public static ActionsMenu ended(String locale, String subjectId, String subject, @Nullable String rowId) {
        var label = MessageCatalogue.format(locale, "operator.actions.ended", Map.of("name", subject));
        var chat = MessageCatalogue.format(locale, KEY_PLAN_CHAT, Map.of()) + ELLIPSIS;
        var entry = TuiMenuEntry.enabled(key(locale, ACTION_CHAT), ACTION_CHAT, label + "   " + chat);
        return new ActionsMenu(subjectId, ActionsMenu.Subject.ENDED, rowId, List.of(entry));
    }

    /**
     * @param locale   the interface locale
     * @param landingId the id of the alongside landing
     * @param kind     what lands: {@code unit}, or {@code removal} for a move's removal from git
     * @param rowId    the row the menu is drawn below, or {@code null}
     * @return the landing's menu: the runtime serves no hold record of a landing beside a plan, so its acts
     *         are those of its kind
     */
    public static ActionsMenu landing(String locale, String landingId, @Nullable String kind,
                        @Nullable String rowId) {
        var entries = new ArrayList<TuiMenuEntry>();
        var used = new HashSet<String>();
        addHoldAct(entries, used, locale, null, ACTION_RETRY);
        addHoldAct(entries, used, locale, null, HoldActs.SHOW_PR);
        if ("removal".equals(kind)) {
            addHoldAct(entries, used, locale, null, HoldActs.GIVE_UP_REMOVAL);
        }
        return new ActionsMenu(landingId, ActionsMenu.Subject.LANDING, rowId, entries);
    }

    private static void addDecision(List<TuiMenuEntry> entries, Set<String> used,
                        String locale, String state, @Nullable String openDecision) {
        if (openDecision == null || openDecision.isBlank() || !waitsForDecision(state)) {
            return;
        }
        var trigger = key(locale, ACTION_DECIDE);
        used.add(trigger);
        entries.add(TuiMenuEntry.enabled(trigger, ACTION_DECIDE,
                            MessageCatalogue.format(locale, "operator.actions.decide",
                                                Map.of("id", openDecision))));
    }

    /**
     * @param ownEnd the act that ends what the menu is of: the end of one plan of an epic stands beside the
     *               epic's own end
     * @return whether the hold's own acts end the menu's subject, so the menu does not offer that end twice
     */
    private static boolean addHoldActs(List<TuiMenuEntry> entries, Set<String> used,
                        String locale, HoldRecord hold, String ownEnd) {
        for (var act : hold.acts()) {
            addHoldAct(entries, used, locale, hold, act);
        }
        return hold.offers(HoldActs.ABORT) || hold.offers(HoldActs.CANCEL) || hold.offers(ownEnd);
    }

    private static void addHoldAct(List<TuiMenuEntry> entries, Set<String> used,
                        String locale, @Nullable HoldRecord hold, String act) {
        if (!HoldActs.isKnown(locale, act)) {
            return;
        }
        var label = HoldActs.label(locale, hold, act);
        entries.add(TuiMenuEntry.enabled(freeKey(used, key(locale, act), label), act, label));
    }

    /**
     * @param used  the keys that are taken; the key this answers is added to them
     * @param own   the act's own key
     * @param label the act's label
     * @return the act's own key, or where another entry of the menu has it, the first letter of the label
     *         that is still free, so that no two entries answer to one key and none is lost; never {@code a},
     *         which closes the menu
     */
    public static String freeKey(Set<String> used, String own, String label) {
        if (used.add(own)) {
            return own;
        }
        return label.toLowerCase(Locale.ROOT).chars().filter(Character::isLetter).mapToObj(Character::toString)
                            .filter(letter -> !"a".equals(letter) && used.add(letter)).findFirst().orElse(own);
    }

    private static void add(List<TuiMenuEntry> entries, Set<String> used,
                        ActionAvailability availability, String label, String locale) {
        var trigger = freeKey(used, key(locale, availability.action()), label);
        if (availability.available()) {
            entries.add(TuiMenuEntry.enabled(trigger, availability.action(), label));
        } else {
            String reason = availability.reason();
            if (reason == null) {
                reason = "";
            }
            entries.add(TuiMenuEntry.disabled(trigger, availability.action(), label, reason));
        }
    }

    private static @Nullable String planLabel(String locale, String action) {
        return switch (action) {
            case "pause" -> text(locale, "control.plan.pause") + ELLIPSIS;
            case "start" -> text(locale, "control.plan.start");
            case ACTION_CANCEL -> MessageCatalogue.format(locale, "operator.actions.cancel.confirm",
                                Map.of("action", ACTION_CANCEL)) + ELLIPSIS;
            case "abandon" -> text(locale, "control.plan.abandon");
            case "chat" -> text(locale, KEY_PLAN_CHAT) + ELLIPSIS;
            case "settings" -> text(locale, "control.plan.settings");
            default -> null;
        };
    }

    private static @Nullable String epicLabel(String locale, String action, EpicLabels labels) {
        return switch (action) {
            case "next" -> labels.nextPlan() != null
                                ? MessageCatalogue.format(locale, "control.epic.next",
                                Map.of("plan", labels.nextPlan()))
                                : MessageCatalogue.format(locale, "control.epic.next_none",
                                Map.of("reasons", String.join(", ", labels.waitReasons())));
            case "auto" -> MessageCatalogue.format(locale, "control.epic.auto",
                                Map.of("mode", labels.autoStart() ? "on" : "off"));
            case "common_files" -> MessageCatalogue.format(locale, "control.epic.overlap",
                                Map.of("count", labels.overlapMaxFiles()));
            case "decompose" -> text(locale, "control.epic.decompose_again") + ELLIPSIS;
            case "findings" -> count(text(locale, "control.epic.findings_review"), labels.findingsNew());
            case "watches" -> count(text(locale, "control.epic.watches_review"), labels.watchesOpen());
            case "chat" -> text(locale, KEY_PLAN_CHAT) + ELLIPSIS;
            case "archive" -> text(locale, "control.epic.archive");
            case ACTION_CANCEL -> text(locale, "control.epic.cancel");
            default -> null;
        };
    }

    private static String count(String label, int count) {
        return count > 0 ? label + " (" + count + ")" : label;
    }

    private static String key(String locale, String action) {
        var name = switch (action) {
            case "decompose" -> "decompose_again";
            case "findings" -> "findings_review";
            case "watches" -> "watches_review";
            default -> HoldActs.keyName(action);
        };
        return MessageCatalogue.format(locale, KEY_PREFIX + name, Map.of());
    }

    private static String text(String locale, String key) {
        return MessageCatalogue.format(locale, key, Map.of());
    }
}
