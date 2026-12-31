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
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.jline.reader.LineReader;
import org.jline.reader.LineReaderBuilder;
import org.jline.terminal.Terminal;
import org.jline.terminal.impl.DumbTerminal;

import de.planmarshall.api.control.HoldKind;
import de.planmarshall.api.json.JsonNumber;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.overview.NeedsOperatorItem;
import de.planmarshall.api.overview.NeedsOperatorKind;
import de.planmarshall.api.testsupport.RuntimeFixture;
import de.planmarshall.operator.overview.OverviewFormatting;
import de.planmarshall.operator.overview.OverviewGroup;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * The console's notice rule for {@code needs_operator.changed} (04-console.adoc#pushed): a notice is
 * raised for each item a change ADDS of a kind no other event announces — never for a decrease, and
 * never a second notice for an item {@code decision.opened}, {@code hold.opened} or
 * {@code condition.raised} already announced.
 */
@EnableGeneratorController
@DisplayName("The console's notices for what a change adds")
class ConsoleNeedsNoticeTest {

    private static final String DISPLAY_MARK = "\u001b[33m!\u001b[0m";
    private static final String NOTIFICATION = "\u001B]9;";

    @TempDir
    Path tempDir;

    private RuntimeFixture fixture;
    private ByteArrayOutputStream rendered;
    private Terminal terminal;
    private LineReader reader;

    @BeforeEach
    void setUp() throws Exception {
        fixture = RuntimeFixture.create();
        PmOperatorTest.writeLiveRecord(fixture);
        fixture.start((request, response) -> {
            if ("/api/v1/status".equals(request.target())) {
                response.json(200, """
                                    {"status":"ready","onboarded":true,"version":"0.9.0",
                                     "needs_operator":{},
                                     "web":{"enabled":false,"port":7420}}
                                    """);
            } else {
                response.send(404, null, "");
            }
        });
        rendered = new ByteArrayOutputStream();
        terminal = new DumbTerminal("xterm", "xterm-256color",
                            new ByteArrayInputStream(new byte[0]), rendered, StandardCharsets.UTF_8);
        reader = LineReaderBuilder.builder().terminal(terminal).build();
    }

    @AfterEach
    void tearDown() throws Exception {
        if (terminal != null) {
            terminal.close();
        }
        if (fixture != null) {
            fixture.close();
        }
    }

    @Test
    @DisplayName("a short disk and a refused kit item are announced with their acts and commands")
    void announcesTheDiskAndTheKitItem() {
        var kitItem = Generators.letterStrings(4, 12).next();
        var console = console();
        console.applyConsoleEvent("needs_operator.changed", machineEvent(), reader);

        console.applyConsoleEvent("needs_operator.changed", machineEvent(item("disk_short", "/api/v1/system"),
                            item("kit_refused", "/api/v1/kit/items/" + kitItem)), reader);

        var lines = TestText.plain(output());
        assertAll(
                            () -> assertTrue(lines.contains("! Show  disk almost full  \u2192  system"), lines),
                            () -> assertTrue(lines.contains("! Confirm  " + kitItem + "  \u2192  kit"), lines));
    }

    @Test
    @DisplayName("a decrease raises no notice and no bell")
    void decreaseRaisesNoNotice() {
        var key = Generators.letterStrings(4, 12).next();
        var credentialNotice = "Renew\u001b[0m  " + key;
        var console = console();
        // The first summary of a place is the baseline: what already waited is badged, not announced.
        console.applyConsoleEvent("needs_operator.changed", machineEvent(), reader);
        console.applyConsoleEvent("needs_operator.changed", machineEvent(item("credential", "/api/v1/credentials/" + key),
                            item("cleanup_due", "/api/v1/system/cleanup")), reader);
        var afterArrival = output();

        console.applyConsoleEvent("needs_operator.changed", machineEvent(item("credential", "/api/v1/credentials/" + key)), reader);
        var afterDecrease = output();

        assertAll(
                            () -> assertEquals(1, count(afterArrival, credentialNotice), afterArrival),
                            () -> assertEquals(1, count(afterArrival, "Clean up"), afterArrival),
                            () -> assertEquals(2, count(afterArrival, DISPLAY_MARK), afterArrival),
                            () -> assertEquals(2, count(afterArrival, NOTIFICATION), afterArrival),
                            () -> assertEquals(1, count(afterDecrease, credentialNotice), afterDecrease),
                            () -> assertEquals(1, count(afterDecrease, "Clean up"), afterDecrease),
                            () -> assertEquals(2, count(afterDecrease, DISPLAY_MARK), afterDecrease),
                            () -> assertEquals(2, count(afterDecrease, NOTIFICATION), afterDecrease)
        );
    }

    @Test
    @DisplayName("a plan-level decision change after decision.opened yields exactly one notice")
    void decisionChangeAfterDecisionOpenedYieldsOneNotice() {
        var decision = "Q-" + Generators.integers(100, 999).next();
        var plan = Generators.letterStrings(4, 12).next();
        var console = console();
        console.applyConsoleEvent("decision.opened", Map.of(
                            "event", "decision.opened", "scope", Map.of("kind", "plan", "id", plan),
                            "address", plan + "/" + decision, "revision", 1), reader);
        var scope = Map.of("kind", "plan", "id", plan);
        var item = item("decision", "/api/v1/plans/" + plan + "/decisions/" + decision);
        var summary = Map.of("count", 1, "items", List.of(item));
        console.applyConsoleEvent("needs_operator.changed", Map.of("event", "needs_operator.changed", "scope", scope,
                            "kind", "plan", "id", plan, "needs_operator", summary), reader);

        var text = output();
        assertAll(
                            () -> assertEquals(1, count(text, "Decide " + decision), text),
                            () -> assertEquals(1, count(text, DISPLAY_MARK), text),
                            () -> assertEquals(1, count(text, NOTIFICATION), text)
        );
    }

    @Test
    @DisplayName("a machine summary that adds a credential yields one notice naming the sanitized key")
    void addedCredentialYieldsOneNotice() {
        var head = Generators.letterStrings(2, 8).next();
        var tail = Generators.letterStrings(2, 8).next();
        var console = console();
        console.applyConsoleEvent("needs_operator.changed", machineEvent(), reader);
        console.applyConsoleEvent("needs_operator.changed", machineEvent(item("credential", "/api/v1/credentials/" + head + "\u0007" + tail)), reader);

        var text = output();
        assertAll(
                            () -> assertTrue(text.contains("Renew\u001b[0m  " + head + tail), text),
                            () -> assertFalse(text.contains(head + "\u0007" + tail),
                                                "no control character may reach the screen"),
                            () -> assertEquals(1, count(text, DISPLAY_MARK), text),
                            () -> assertEquals(1, count(text, NOTIFICATION), text)
        );
    }

    @Test
    @DisplayName("a credential arriving as the first event after a start whose status read showed none raises one notice")
    void firstCredentialAfterAnEmptyStartIsAnnounced() {
        var key = Generators.letterStrings(4, 12).next();
        var notices = new NeedsOperatorNotices();
        notices.seedFromStatus(Map.of("needs_operator", Map.of()));

        var raised = notices.noticesOf("en", "needs_operator.changed", machineEvent(item("credential", "/api/v1/credentials/" + key)));

        assertAll(
                            () -> assertEquals(1, raised.size(), raised.toString()),
                            () -> assertEquals("credential", raised.getFirst().kind()),
                            () -> assertTrue(raised.getFirst().text().contains("Renew  " + key + "  →  credentials"),
                                                raised.getFirst().text())
        );
    }

    @Test
    @DisplayName("an item the status read at start already showed raises no notice")
    void itemTheStartShowedIsNotAnnouncedAgain() {
        var key = Generators.letterStrings(4, 12).next();
        var notices = new NeedsOperatorNotices();
        notices.seedFromStatus(Map.of("needs_operator", Map.of("credential", 1)));

        var raised = notices.noticesOf("en", "needs_operator.changed", machineEvent(item("credential", "/api/v1/credentials/" + key)));

        assertTrue(raised.isEmpty(), raised.toString());
    }

    @Test
    @DisplayName("an item beyond what the status read showed is announced, one notice for the one added")
    void itemBeyondTheStartIsAnnounced() {
        var shown = Generators.letterStrings(4, 12).next();
        var added = shown + "-" + Generators.letterStrings(2, 6).next();
        var notices = new NeedsOperatorNotices();
        notices.seedFromStatus(Map.of("needs_operator", Map.of("credential", 1)));

        var raised = notices.noticesOf("en", "needs_operator.changed", machineEvent(item("credential", "/api/v1/credentials/" + shown),
                            item("credential", "/api/v1/credentials/" + added)));

        assertAll(
                            () -> assertEquals(1, raised.size(), raised.toString()),
                            () -> assertEquals(added, raised.getFirst().place())
        );
    }

    @Test
    @DisplayName("the start baseline is used up by the place that takes it: a later place's first item is announced")
    void startBaselineIsUsedUpByTheFirstPlace() {
        var shown = Generators.letterStrings(4, 12).next();
        var added = shown + "-" + Generators.letterStrings(2, 6).next();
        var plan = Generators.letterStrings(4, 12).next();
        var notices = new NeedsOperatorNotices();
        notices.seedFromStatus(Map.of("needs_operator", Map.of("credential", 1)));

        var first = notices.noticesOf("en", "needs_operator.changed", machineEvent(item("credential", "/api/v1/credentials/" + shown)));
        var second = notices.noticesOf("en", "needs_operator.changed", Map.of(
                            "kind", "plan", "id", plan,
                            "needs_operator", Map.of("count", 1, "items",
                                                List.of(item("credential", "/api/v1/credentials/" + added)))));

        assertAll(
                            () -> assertTrue(first.isEmpty(), first.toString()),
                            () -> assertEquals(1, second.size(), second.toString()),
                            () -> assertEquals(added, second.getFirst().place())
        );
    }

    @Test
    @DisplayName("a negative count in the status read showed nothing: the first item is announced")
    void negativeStatusCountShowsNothing() {
        var key = Generators.letterStrings(4, 12).next();
        var negative = JsonNumber.of(-(long) Generators.integers(1, 1000).next());
        var notices = new NeedsOperatorNotices();
        notices.seedFromStatus(Map.of("needs_operator", Map.of("credential", negative)));

        var raised = notices.noticesOf("en", "needs_operator.changed", machineEvent(item("credential", "/api/v1/credentials/" + key)));

        assertEquals(1, raised.size(), raised.toString());
    }

    @Test
    @DisplayName("a count beyond the int range in the status read is the largest count: nothing is announced")
    void hugeStatusCountIsClampedToTheLargest() {
        var key = Generators.letterStrings(4, 12).next();
        var huge = JsonNumber.of(Integer.MAX_VALUE + (long) Generators.integers(1, 1000).next());
        var notices = new NeedsOperatorNotices();
        notices.seedFromStatus(Map.of("needs_operator", Map.of("credential", huge)));

        var raised = notices.noticesOf("en", "needs_operator.changed", machineEvent(item("credential", "/api/v1/credentials/" + key)));

        assertTrue(raised.isEmpty(), raised.toString());
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(HoldKind.class)
    @DisplayName("every hold kind has its notice, badge, short word, act word and command in en and de, never another reason")
    void everyHoldKindHasItsWords(HoldKind kind) throws Exception {
        var plan = Generators.letterStrings(4, 12).next();
        var needsKind = NeedsOperatorKind.fromWireOrOther(kind.value());
        var command = OverviewFormatting.needsItemCommand(NeedsOperatorItem.fromMap(
                            Map.of("kind", kind.value(), "plan", Map.of("id", plan))));
        var badgeKey = ConsolePrompt.badgeKey(kind.value());

        assertAll(
                            () -> assertNotEquals(NeedsOperatorKind.OTHER, needsKind, "the kind falls to the fallback"),
                            () -> assertNotEquals(ConsolePrompt.BADGE_FALLBACK, badgeKey),
                            () -> assertEquals(List.of("plan", plan), command, "the command opens the hold's plan"),
                            () -> assertEquals(OverviewGroup.of(needsKind) == OverviewGroup.REVIEW,
                                                kind == HoldKind.LANDING_FAILED, "a hold is unblocked, a failed landing reviewed")
        );
        for (var locale : List.of("en", "de")) {
            var otherWord = MessageCatalogue.format(locale, "overview.needs.other", Map.of());
            var act = MessageCatalogue.format(locale, "operator.overview.act." + kind.value(), Map.of());
            var notice = TestText.plain(String.valueOf(ConsoleNotice.fromEventMap(locale, "hold.opened",
                                holdOpened(kind.value(), plan, "plan"))));
            assertAll(locale,
                                () -> assertTrue(MessageCatalogue.hasKey(locale, badgeKey), badgeKey),
                                () -> assertTrue(MessageCatalogue.hasKey(locale, "overview.needs." + kind.value())),
                                () -> assertTrue(MessageCatalogue.hasKey(locale, "overview.needs.short." + kind.value())),
                                () -> assertTrue(MessageCatalogue.hasKey(locale, "operator.overview.act." + kind.value())),
                                () -> assertTrue(MessageCatalogue.hasKey(locale, "operator.console.notice." + kind.value())),
                                () -> assertTrue(MessageCatalogue.hasKey(locale, "control.hold.kind." + kind.value())),
                                () -> assertNotEquals(otherWord, OverviewFormatting.needText(locale, kind.value(), 1)),
                                () -> assertNotEquals(otherWord, OverviewFormatting.shortNeedsItemKind(needsKind, locale)),
                                () -> assertTrue(notice.startsWith("! " + act + "  "), notice),
                                () -> assertTrue(notice.contains(plan), notice),
                                () -> assertFalse(notice.contains(otherWord), notice),
                                () -> assertFalse(notice.endsWith("plans"), notice)
            );
        }
    }

    @Test
    @DisplayName("hold.opened of kind overdue raises the overdue notice with the command that opens the plan")
    void overdueHoldRaisesItsNotice() {
        var plan = Generators.letterStrings(4, 12).next();
        var console = console();

        console.applyConsoleEvent("hold.opened", holdOpened("overdue", plan, "plan"), reader);

        var printed = TestText.plain(output());
        assertTrue(printed.contains("! Check  " + plan + "  →  plan " + plan), printed);
    }

    @Test
    @DisplayName("an epic's overdue hold opens the epic, in German with its own act word")
    void overdueHoldOfAnEpicOpensTheEpic() {
        var epic = Generators.letterStrings(4, 12).next();

        var english = TestText.plain(String.valueOf(ConsoleNotice.fromEventMap("en", "hold.opened",
                            holdOpened("overdue", epic, "epic"))));
        var german = TestText.plain(String.valueOf(ConsoleNotice.fromEventMap("de", "hold.opened",
                            holdOpened("overdue", epic, "epic"))));

        assertAll(
                            () -> assertEquals("! Check  " + epic + "  →  epic " + epic, english),
                            () -> assertEquals("! Nachsehen  " + epic + "  →  epic " + epic, german)
        );
    }

    /** Every kind of hold, on a plan and on an epic. */
    static Stream<Arguments> holdsOnWork() {
        return Stream.of(HoldKind.values())
                            .flatMap(kind -> Stream.of("plan", "epic").map(level -> Arguments.of(kind.value(), level)));
    }

    /** The act word the notice of each hold kind starts with: the catalogue's text, kept literal. */
    private static final Map<String, String> ACT_OF_A_HOLD = Map.of(
                        "stalled", "Restart", "overdue", "Check", "condition", "Fix",
                        "integrity_hold", "Accept", "held", "Release", "landing_failed", "Retry");

    @ParameterizedTest(name = "{0} of a {1}")
    @MethodSource("holdsOnWork")
    @DisplayName("the notice of a hold in the catalogue's form is the act, what the envelope's scope names and the command of needs")
    void noticeOfAHoldInTheCataloguesForm(String kind, String subjectKind) throws Exception {
        var subject = Generators.letterStrings(4, 12).next();
        var needs = String.join(" ", OverviewFormatting.needsItemCommand(NeedsOperatorItem.fromMap(
                            Map.of("kind", kind, subjectKind, Map.of("id", subject)))));

        var notice = TestText.plain(String.valueOf(ConsoleNotice.fromEventMap("en", "hold.opened",
                            holdOpened(kind, subject, subjectKind))));

        assertAll(
                            () -> assertEquals(subjectKind + " " + subject, needs, "the command of needs"),
                            () -> assertEquals("! " + ACT_OF_A_HOLD.get(kind) + "  " + subject
                                                + ("held".equals(kind) ? " \u00b7 1 held" : "") + "  \u2192  "
                                                + subjectKind + " " + subject, notice)
        );
    }

    @ParameterizedTest(name = "of a {0}")
    @ValueSource(strings = {"plan", "epic"})
    @DisplayName("a member outside the catalogue does not move a hold: subject_kind and subject_id are not read")
    void membersOutsideTheCatalogueAreNotRead(String subjectKind) {
        var subject = Generators.letterStrings(4, 12).next();
        var other = "plan".equals(subjectKind) ? "epic" : "plan";
        var event = new HashMap<>(holdOpened("stalled", subject, subjectKind));
        event.put("subject_kind", other);
        event.put("subject_id", Generators.letterStrings(13, 20).next());

        var printed = commandOf(ConsoleNotice.fromEventMap("en", "hold.opened", event));

        assertEquals(subjectKind + " " + subject, printed);
    }

    @ParameterizedTest(name = "of a {0}")
    @CsvSource({"plan,/api/v1/plans/,reports", "epic,/api/v1/epics/,epic findings"})
    @DisplayName("the findings of a plan open the reports, as needs says, and those of an epic its findings")
    void findingsOpenWhatNeedsOpens(String subjectKind, String below, String command) {
        var subject = Generators.letterStrings(4, 12).next();
        var console = console();

        console.applyConsoleEvent("needs_operator.changed", machineEvent(item("findings", below + subject)), reader);

        var text = output();
        var printed = TestText.plain(text);
        assertAll(
                            () -> assertTrue(printed.contains("Review  " + subject + " \u00b7 1 new finding  \u2192  "
                                                + ("plan".equals(subjectKind) ? command : command + " " + subject)), printed),
                            () -> assertTrue(text.contains(NOTIFICATION + subjectKind + " " + subject
                                                + " needs you: new findings\u0007"), text)
        );
    }

    @Test
    @DisplayName("a project's setup that waits is announced and notified as the project's")
    void setupIsNotifiedAsTheProjects() {
        var project = Generators.letterStrings(4, 12).next();
        var console = console();

        console.applyConsoleEvent("needs_operator.changed", machineEvent(item("setup", "/api/v1/projects/" + project)),
                            reader);

        var text = output();
        assertAll(
                            () -> assertTrue(TestText.plain(text).contains("Set up  " + project + "  \u2192  project setup "
                                                + project), text),
                            () -> assertTrue(text.contains(NOTIFICATION + "project " + project + " needs you: setup\u0007"), text)
        );
    }

    @Test
    @DisplayName("the summaries of two scopes are compared each with its own: a repeated one adds nothing")
    void everyScopeHasItsOwnSummary() {
        var plan = Generators.letterStrings(4, 12).next();
        var key = Generators.letterStrings(4, 12).next();
        var notices = new NeedsOperatorNotices();
        var ofThePlan = Map.<String, Object>of("kind", "plan", "id", plan, "needs_operator",
                            Map.of("count", 1, "items", List.of(item("credential", "/api/v1/credentials/" + key))));

        var first = notices.noticesOf("en", "needs_operator.changed", ofThePlan);
        var machine = notices.noticesOf("en", "needs_operator.changed", machineEvent());
        var repeated = notices.noticesOf("en", "needs_operator.changed", ofThePlan);

        assertAll(
                            () -> assertEquals(1, first.size(), first.toString()),
                            () -> assertTrue(machine.isEmpty(), machine.toString()),
                            () -> assertTrue(repeated.isEmpty(), repeated.toString())
        );
    }

    /** The command of a notice line: the text behind its last arrow. */
    private static String commandOf(String notice) {
        var plain = TestText.plain(String.valueOf(notice));
        return plain.substring(plain.lastIndexOf("  →  ") + "  →  ".length());
    }

    private static String holdId() {
        return "H-" + Generators.integers(1, 9999).next();
    }

    /** A hold event as the catalogue has it: what it is on is the envelope's scope, and it names no cause. */
    private static Map<String, Object> holdOpened(String kind, String subject, String subjectKind) {
        return Map.of("event", "hold.opened", "scope", Map.of("kind", subjectKind, "id", subject),
                            "hold_id", holdId(), "kind", kind);
    }

    private PmConsole console() {
        var environment = fixture.environment();
        // A terminal that shows desktop notifications, so that their count can be asserted.
        environment.put("TERM_PROGRAM", "iTerm.app");
        var context = new OperatorContext(environment, tempDir, true,
                            ClientEnvironment.capture(environment),
                            () -> terminal, null);
        return new PmConsole(context);
    }

    private String output() {
        terminal.writer().flush();
        return rendered.toString(StandardCharsets.UTF_8);
    }

    private static int count(String text, String needle) {
        int found = 0;
        int at = text.indexOf(needle);
        while (at >= 0) {
            found++;
            at = text.indexOf(needle, at + needle.length());
        }
        return found;
    }

    private static Map<String, Object> item(String kind, String link) {
        return Map.of("kind", kind, "link", link);
    }

    private static Map<String, Object> machineEvent(Map<String, Object>... items) {
        var summary = new ArrayList<Map<String, Object>>(List.of(items));
        return Map.of("event", "needs_operator.changed", "kind", "machine",
                            "needs_operator", Map.of("count", summary.size(), "items", summary));
    }
}
