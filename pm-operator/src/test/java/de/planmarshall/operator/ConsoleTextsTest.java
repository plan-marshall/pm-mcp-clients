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

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import de.planmarshall.api.control.HoldKind;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.overview.NeedsOperatorKind;
import de.planmarshall.operator.tui.Style;
import de.planmarshall.operator.tui.TuiKeyAction;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

/**
 * The console's texts in both languages: every badge, every notice kind, and the report lines come
 * from the catalogue, and the German pack renders as well as the English one.
 */
@DisplayName("console texts in both languages")
class ConsoleTextsTest {

    @Test
    @DisplayName("every hold notice kind renders in English and German")
    void holdNotices() {
        for (var kind : List.of("operator_wait", "integrity_hold", "stalled", "condition", "held",
                            "landing_failed", "findings", "setup", "custom")) {
            var en = ConsoleNotice.formatHoldNotice("en", kind, "fix-relay", "detail");
            var de = ConsoleNotice.formatHoldNotice("de", kind, "fix-relay", "detail");
            assertTrue(en.startsWith("\u25c6 "), en);
            assertTrue(de.startsWith("\u25c6 "), de);
            assertTrue(en.contains("fix-relay"), en);
            assertTrue(de.contains("fix-relay"), de);
        }
    }

    @Test
    @DisplayName("questions, waivers, pairing, and answered-elsewhere render in both languages")
    void noticeVariants() {
        assertTrue(ConsoleNotice.formatQuestion("de", "Q-1", "plan x", "blocks", "text", "option")
                            .contains("Frage Q-1"));
        assertTrue(ConsoleNotice.formatWaiverRequest("de", "WR-1", "plan x", "gate").contains("Waiver-Anfrage"));
        assertTrue(ConsoleNotice.formatWaiverRequest("de", "WR-1", "plan x", null).contains("Waiver-Anfrage"));
        assertTrue(ConsoleNotice.formatPairedNotice("de", "iPad").contains("Gekoppelt"));
        assertTrue(ConsoleNotice.formatAnsweredElsewhere("de", "Q-1", "web", "iPad", "yes").contains("Q-1"));
        assertTrue(ConsoleNotice.formatAnsweredElsewhere("de", "Q-1", "console", null, "yes").contains("Q-1"));
    }

    @Test
    @DisplayName("every event that announces something itself has its notice in both languages")
    void eventDispatch() {
        var scope = Map.<String, Object>of("kind", "plan", "id", "x");
        var events = new ArrayList<Map<String, Object>>();
        events.add(Map.of("event", "decision.opened", "scope", scope, "address", "x/Q-1", "revision", 1));
        events.add(Map.of("event", "decision.opened", "scope", scope, "address", "x/WR-1", "revision", 1));
        events.add(Map.of("event", "decision.answered", "scope", scope, "address", "x/Q-1", "revision", 1,
                            "channel", "web"));
        events.add(Map.of("event", "condition.raised", "scope", scope, "condition", "c"));
        events.add(Map.of("event", "report.sent", "scope", scope, "report_id", "r-1", "kind", "plan.ended",
                            "from", Map.of("project_id", "p")));
        for (var kind : HoldKind.values()) {
            events.add(Map.of("event", "hold.opened", "scope", scope, "hold_id", "h-1", "kind", kind.value()));
        }
        for (var event : events) {
            var name = String.valueOf(event.get("event"));
            assertNotNull(ConsoleNotice.fromEventMap("de", name, event), "no notice for " + event);
            assertNotNull(ConsoleNotice.fromEventMap("en", name, event), "no notice for " + event);
        }
    }

    @Test
    @DisplayName("the shared overview keys render in both languages")
    void overviewKeys() {
        for (var action : TuiKeyAction.values()) {
            var key = action.textKey();
            var en = MessageCatalogue.format("en", key, Map.of("view", "by epic", "count", 2,
                                "events", "1 decision", "name", "fix-relay"));
            var de = MessageCatalogue.format("de", key, Map.of("view", "nach Epic", "count", 2,
                                "events", "1 Entscheidung", "name", "fix-relay"));
            assertNotEquals(key, en, key);
            assertNotEquals(key, de, key);
        }
        assertEquals("2 more above", MessageCatalogue.format("en", "operator.overview.more_above", Map.of("count", 2)));
        assertEquals("2 weitere unten", MessageCatalogue.format("de", "operator.overview.more_below", Map.of("count", 2)));
        assertEquals("\u2191 2 more",
                            MessageCatalogue.format("en", "operator.overview.more_above_arrow", Map.of("count", 2)));
        assertEquals("\u2193 2 weitere",
                            MessageCatalogue.format("de", "operator.overview.more_below_arrow", Map.of("count", 2)));
        assertEquals("5 reports", MessageCatalogue.format("en", "operator.overview.keys.reports", Map.of("count", 5)));
        assertEquals("5 Berichte", MessageCatalogue.format("de", "operator.overview.keys.reports", Map.of("count", 5)));
    }

    @Test
    @DisplayName("the report line names where the report comes from and the report id, as report.sent carries them")
    void reportNotices() {
        assertEquals("\u25aa fix-relay: New report \u00b7 reports open r-1",
                            ConsoleNotice.formatReportNotice("en", Map.of("report_id", "r-1", "kind", "plan.ended",
                                                "from", Map.of("project_id", "pm", "epic_id", "relay", "plan_id", "fix-relay"))));
        assertEquals("\u25aa relay: New report \u00b7 reports open r-2",
                            ConsoleNotice.formatReportNotice("en", Map.of("report_id", "r-2",
                                                "from", Map.of("project_id", "pm", "epic_id", "relay"))));
        assertEquals("\u25aa pm: Neuer Report \u00b7 reports open r-3",
                            ConsoleNotice.formatReportNotice("de", Map.of("report_id", "r-3",
                                                "from", Map.of("project_id", "pm"))));
        assertEquals("\u25aa unknown: New report",
                            ConsoleNotice.formatReportNotice("en", Map.of()));
    }

    /**
     * The inventory of kinds is the contract's enum, not a hand list: a kind the enum gains runs
     * here at once. The badge key is asserted rather than the rendered text alone, because for some
     * kinds the fallback badge ({@code {count} {kind word}}) reads the same as the kind's own badge
     * ({@code 1 cleanup due}), so only the key tells a removed branch from a present one.
     */
    @ParameterizedTest(name = "{0}")
    @EnumSource(value = NeedsOperatorKind.class, mode = EnumSource.Mode.EXCLUDE, names = "OTHER")
    @DisplayName("every canonical kind has its own badge in both languages, never the fallback")
    void canonicalKindsHaveTheirOwnBadge(NeedsOperatorKind kind) {
        var key = ConsolePrompt.badgeKey(kind.value());

        assertNotEquals(ConsolePrompt.BADGE_FALLBACK, key, kind + " falls to the fallback badge");
        for (var locale : List.of("en", "de")) {
            assertTrue(MessageCatalogue.hasKey(locale, key), locale + " lacks " + key);
            for (var count : List.of(1, 2)) {
                var badge = ConsolePrompt.formatBadge(locale, kind.value(), count);
                var otherBadge = MessageCatalogue.format(locale, ConsolePrompt.BADGE_FALLBACK, Map.of("count", count,
                                    "kind", MessageCatalogue.format(locale, "overview.needs.other", Map.of())));
                assertEquals(MessageCatalogue.format(locale, key, Map.of("count", count)), badge, kind + " " + locale);
                assertNotEquals(otherBadge, badge, kind + " " + locale + " renders as an unknown kind");
            }
        }
    }

    @Test
    @DisplayName("the aliases read the badge of their canonical kind, and an unknown kind the fallback")
    void aliasesAndUnknownKindBadges() {
        assertEquals(ConsolePrompt.badgeKey(NeedsOperatorKind.DECISION.value()), ConsolePrompt.badgeKey("question"));
        assertEquals(ConsolePrompt.badgeKey(NeedsOperatorKind.WAITS_FOR_YOU.value()),
                            ConsolePrompt.badgeKey("operator_wait"));
        assertEquals(ConsolePrompt.BADGE_FALLBACK, ConsolePrompt.badgeKey("custom"));
        assertEquals("1 another reason", ConsolePrompt.formatBadge("en", "custom", 1));
        assertEquals("2 anderer Grund", ConsolePrompt.formatBadge("de", "custom", 2));
        assertEquals("2 wait for you", ConsolePrompt.formatBadge("en", "operator_wait", 2));
        assertEquals("2 wait for you", ConsolePrompt.formatBadge("en", "waits_for_you", 2));
    }

    @Test
    @DisplayName("the badges carry their catalogue words and plurals, and the zero count yields none")
    void badges() {
        assertNull(ConsolePrompt.formatBadge("en", "question", 0));
        assertEquals("2 Fragen", ConsolePrompt.formatBadge("de", "question", 2));
        assertEquals("3 stehen", ConsolePrompt.formatBadge("de", "stalled", 3));
        assertNotEquals(ConsolePrompt.formatBadge("de", "stalled", 3), ConsolePrompt.formatBadge("en", "stalled", 3));
        assertEquals("1 Abschluss fehlgeschlagen", ConsolePrompt.formatBadge("de", "landing_failed", 1));
        assertEquals("2 Abschl\u00fcsse fehlgeschlagen", ConsolePrompt.formatBadge("de", "landing_failed", 2));
        assertEquals("1 Waiver-Anfrage", ConsolePrompt.formatBadge("de", "waiver", 1));
        assertEquals("2 waiver requests", ConsolePrompt.formatBadge("en", "waiver", 2));
    }

    @Test
    @DisplayName("the waiver keys follow the contract's kind: the old waiver_request keys are gone from both packs")
    void waiverKeysFollowTheKind() {
        for (var locale : List.of("en", "de")) {
            assertTrue(MessageCatalogue.hasKey(locale, "operator.console.badge.waivers"), locale);
            assertTrue(MessageCatalogue.hasKey(locale, "operator.console.notice.waiver"), locale);
            assertTrue(MessageCatalogue.hasKey(locale, "operator.console.notice.waiver_plain"), locale);
            assertFalse(MessageCatalogue.hasKey(locale, "operator.console.badge.waiver_requests"), locale);
            assertFalse(MessageCatalogue.hasKey(locale, "operator.console.notice.waiver_request"), locale);
            assertFalse(MessageCatalogue.hasKey(locale, "operator.console.notice.waiver_request_plain"), locale);
        }
    }

    @Test
    @DisplayName("the prompt, the reconnecting line and the badges render in both languages")
    void prompts() {
        var plain = new Style(false, false);
        assertEquals("pm \u203a ", ConsolePrompt.format("de", 0, null, false, plain));
        assertEquals("pm \u2717 verbinde neu \u203a ", ConsolePrompt.format("de", 0, null, true, plain));
        assertEquals("pm !2 \u203a ", ConsolePrompt.format("de", 2, null, false, plain));
        assertEquals("pm !2 \u203a ", ConsolePrompt.format("en", 2, "running", false, plain));
        assertEquals("Einrichtung 3/8", ConsolePrompt.formatMachineSetupBadge("de", 3, 8));
        assertEquals("Einrichtung pm 5/9", ConsolePrompt.formatProjectSetupBadge("de", "pm", 5, 9));
    }
}

@EnableGeneratorController
@DisplayName("ConsoleStatusBlock")
class ConsoleStatusBlockTest {

    private static final Style PLAIN = new Style(false, false);

    private static Map<String, Object> status(String lifecycle) {
        return Map.of(
                            "version", "0.9.1",
                            "lifecycle_state", lifecycle,
                            "web", Map.of("enabled", true, "port", 7420),
                            "paired_devices_count", 1,
                            "needs_operator", Map.of(
                                                "decision", 8,
                                                "findings", 2,
                                                "held", 5,
                                                "setup", 3));
    }

    @Test
    @DisplayName("renders the two-line status block with the breakdown at 120 columns")
    void rendersStatusBlockAt120() {
        var block = ConsoleStatusBlock.format("en", status("running"), 3, 2, 7, 120, PLAIN);
        var lines = block.split("\n");

        assertEquals(2, lines.length, block);
        assertEquals("pm-mcpd 0.9.1 running · web paired · 7 unread reports", lines[0]);
        assertEquals("! 18 need you   ▶ 3 run   ‖ 2 paused   : 8 decide · 2 review · 5 unblock · 3 machine",
                            lines[1]);
    }

    @Test
    @DisplayName("measures the breakdown on the visible line, without the SGR sequences of its style")
    void styledBreakdownIsMeasuredWithoutSgr() {
        var styled = new Style(true, true);
        var block = ConsoleStatusBlock.format("en", status("running"), 3, 2, 7, 100, styled);

        assertTrue(block.contains("decide"), block);
    }

    @Test
    @DisplayName("omits the breakdown whole at 80 columns")
    void omitsBreakdownAt80() {
        var block = ConsoleStatusBlock.format("en", status("running"), 3, 2, 7, 80, PLAIN);
        var second = block.split("\n")[1];

        assertFalse(second.contains("decide"), block);
        assertTrue(second.length() <= 80, block);
    }

    @Test
    @DisplayName("renders the German block and the lifecycle state")
    void rendersGermanAndLifecycle() {
        var stopped = ConsoleStatusBlock.format("de", status("stopped"), 0, 0, 0, 120, PLAIN);
        var lines = stopped.split("\n");

        assertTrue(lines[0].startsWith("pm-mcpd 0.9.1 beendet · Web gekoppelt · 0 ungelesene Berichte"), stopped);
        assertTrue(lines[1].startsWith("! 18 brauchen dich   ▶ 0 laufen   ‖ 0 pausiert"), stopped);
        assertTrue(lines[1].contains("8 entscheiden · 2 prüfen · 5 lösen · 3 Maschine"), stopped);
    }

    @Test
    @DisplayName("counts all needs across the alias spellings")
    void countsNeeds() {
        var combined = Map.<String, Object>of("needs_operator", Map.of("waiver_request", 2, "decision", 3,
                            "cleanup_due", 1));

        assertEquals(6, ConsoleStatusBlock.needsCount(combined));
        assertEquals(0, ConsoleStatusBlock.needsCount(null));
    }

    @Test
    @DisplayName("reports the web state as paired, not paired or off")
    void webStates() {
        var unpaired = ConsoleStatusBlock.format("en", Map.of("version", "0.9.1",
                            "lifecycle_state", "running",
                            "web", Map.of("enabled", true), "paired_devices_count", 0), 0, 0, 0, 120, PLAIN);
        var off = ConsoleStatusBlock.format("en", Map.of("version", "0.9.1",
                            "lifecycle_state", "running",
                            "web", Map.of("enabled", false)), 0, 0, 0, 120, PLAIN);

        assertTrue(unpaired.contains("web not paired"), unpaired);
        assertTrue(off.contains("web off"), off);
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', value = {"en|pm-mcpd running · 7 unread reports", "de|pm-mcpd läuft · 7 ungelesene Berichte"})
    @DisplayName("leaves out a version and a web state the runtime did not send (CR2-247, CR2-250)")
    void leavesOutWhatIsUnknown(String locale, String expected) {
        var block = ConsoleStatusBlock.format(locale, Map.of("lifecycle_state", "running"), 0, 0, 7, 120, PLAIN);

        assertEquals(expected, block.split("\n")[0]);
    }

    @Test
    @DisplayName("says nothing of a pairing the runtime did not count, and nothing of a runtime it has no status of")
    void leavesOutAnUncountedPairing() {
        var uncounted = ConsoleStatusBlock.format("en", Map.of("version", "0.9.1", "web", Map.of("enabled", true)),
                            0, 0, 1, 120, PLAIN);
        var nothing = ConsoleStatusBlock.format("en", null, 0, 0, 1, 120, PLAIN);

        assertAll(
                            () -> assertEquals("pm-mcpd 0.9.1 running · 1 unread report", uncounted.split("\n")[0]),
                            () -> assertEquals("pm-mcpd · 1 unread report", nothing.split("\n")[0]));
    }

    @Test
    @DisplayName("a drain that names no remaining work says the count alone")
    void aDrainWithoutNamesSaysTheCount() {
        var block = ConsoleStatusBlock.format("en", Map.of("version", "0.9.1", "lifecycle_state", "draining",
                            "drain_remaining_count", 2), 0, 0, 0, 120, PLAIN);

        assertEquals("Stopping when what runs is done · 2 left", block.split("\n")[2]);
    }
}
