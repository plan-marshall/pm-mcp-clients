/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.time;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.message.MessageCatalogue;

/**
 * The words of the time, once for both clients: the keys of the area {@code common} in English and
 * German, the order and the signs of the parts, and the sentence of a plan's state, which the table of
 * cases {@code time/state-sentence-cases.json} holds to the result the web client derives from it too.
 */
@DisplayName("TimeWordsTest")
@EnableGeneratorController
class TimeWordsTest {

    @Nested
    @DisplayName("The catalogue")
    class TheCatalogue {

        @ParameterizedTest(name = "{0}")
        @CsvSource(delimiter = '|', textBlock = """
                common.time.now.operator | waits for you | wartet auf dich
                common.time.past.operator | waited for you | wartete auf dich
                common.time.about.operator | The plan could not go on until you answered a question or resolved a blocking hold (outside file changes, unmet preconditions, dirty baseline, protected paths, or a stall). | Der Plan kam erst weiter, als du eine Frage beantwortet oder ein blockierendes Hemmnis gelöst hattest.
                common.time.now.build | a build runs | ein Build läuft
                common.time.past.build | builds by plan-marshall | Builds durch plan-marshall
                common.time.about.build | A build or a test run that plan-marshall itself had started was running, or waited for a free build slot. One that a model runs within its task counts as that model’s work. | Ein Build oder Testlauf, den plan-marshall selbst gestartet hatte, lief oder wartete auf einen freien Build-Slot. Einer, den ein Modell in seiner Aufgabe laufen lässt, zählt als Arbeit dieses Modells.
                common.time.now.models | a model works | ein Modell arbeitet
                common.time.past.models | models worked | Modelle arbeiteten
                common.time.about.models | A model worked on a task of the plan, with the builds and tests it ran itself. How long tasks waited for a free model slot is a figure inside this part. | Ein Modell arbeitete an einer Aufgabe des Plans, samt den Builds und Tests, die es selbst laufen ließ. Wie lange Aufgaben auf einen freien Modell-Slot warteten, steht als Zahl in diesem Teil.
                common.time.now.external | waits for CI and reviews | wartet auf CI und Reviews
                common.time.past.external | CI and reviews | CI und Reviews
                common.time.about.external | The plan waited for something outside this machine: the checks, the analysis, a reviewer, the merge queue or a provider. | Der Plan wartete auf etwas außerhalb dieser Maschine: die Checks, die Analyse, einen Reviewer, die Merge Queue oder einen Provider.
                common.time.now.other_work | waits for another plan | wartet auf einen anderen Plan
                common.time.past.other_work | waited for another plan | wartete auf einen anderen Plan
                common.time.about.other_work | Another plan had to merge or end first. | Ein anderer Plan musste erst mergen oder enden.
                common.time.now.paused | paused by you | von dir pausiert
                common.time.past.paused | paused | pausiert
                common.time.about.paused | The plan was paused and nothing waited for you. In older records the sleep of the machine is counted here too. | Der Plan war pausiert, und nichts wartete auf dich. In älteren Aufzeichnungen zählt auch der Schlaf der Maschine hierher.
                common.time.now.asleep | the machine sleeps | die Maschine schläft
                common.time.past.asleep | the machine slept | die Maschine schlief
                common.time.about.asleep | The machine was asleep or off, so nothing could run. A question that was open meanwhile does not count as waiting for you. | Die Maschine schlief oder war aus, also konnte nichts laufen. Eine Frage, die dabei offen war, zählt nicht als Warten auf dich.
                common.time.now.runtime | plan-marshall works | plan-marshall arbeitet
                common.time.past.runtime | plan-marshall itself | plan-marshall selbst
                common.time.about.runtime | What plan-marshall did itself between two steps, such as commits. | Was plan-marshall selbst zwischen zwei Schritten tat, etwa Commits.
                common.time.past.unmeasured | not measured | nicht gemessen
                common.time.about.unmeasured | The plan waited for something nobody recorded. The part has its own time and names what it was; it is never counted as plan-marshall itself. | Der Plan wartete auf etwas, das niemand aufgezeichnet hat. Der Teil hat seine eigene Zeit und nennt, worauf; er zählt nie als plan-marshall selbst.
                common.time.state.decision | waits for your decision | wartet auf deine Entscheidung
                common.time.state.held | held, waits for you | aufgehalten, wartet auf dich
                common.time.state.unrecorded | waits, not recorded for what | wartet, worauf ist nicht aufgezeichnet
                common.time.state.ci | waits for CI | wartet auf CI
                common.time.state.analysis | waits for the analysis | wartet auf die Analyse
                common.time.state.reviewer | waits for reviewer {name} | wartet auf Reviewer {name}
                common.time.state.review | waits for a review | wartet auf ein Review
                common.time.state.merge_queue | waits for the merge queue | wartet auf die Merge Queue
                common.time.state.provider | waits for the limit of a provider | wartet auf das Limit eines Providers
                common.time.state.other_plan | waits until “{plan}” has merged | wartet, bis „{plan}“ gemergt ist
                common.time.state.model_slot | waits for a free model slot | wartet auf einen freien Modell-Slot
                common.time.state.usage_limit | waits for the usage limit of {harness}, until {time} | wartet auf das Nutzungslimit von {harness}, bis {time}
                common.time.state.build_slot | waits for a build slot | wartet auf einen Build-Slot
                common.time.state.build | waits for a build | wartet auf einen Build
                common.time.state.retry | tries a step again | versucht einen Schritt noch einmal
                common.time.expected | expected {duration} | erwartet {duration}
                common.time.at_most | at most {duration} | höchstens {duration}
                common.time.in_all | {duration} in all | insgesamt {duration}
                common.time.started | started {time} | gestartet {time}
                common.time.last_change | last change {time} | letzte Änderung {time}
                common.time.waits_for | waits for {duration} | wartet seit {duration}
                common.time.held_for | held for {duration} | aufgehalten seit {duration}
                common.time.ran | ran {duration} | lief {duration}
                common.time.span | {from} to {to} | {from} bis {to}
                common.time.under_a_minute | under 1 min | unter 1 min
                common.time.share_under_one | under 1 % | unter 1 %
                common.time.beside.build | a build runs beside it, {duration}{bounded, select, yes { of at most {budget}} other {}} | daneben läuft ein Build, {duration}{bounded, select, yes { von höchstens {budget}} other {}}
                common.time.also_paused.short | also paused | auch pausiert
                common.time.also_paused | Also paused for {duration}. Your answer alone does not start it. | Auch seit {duration} pausiert. Deine Antwort allein startet ihn nicht.
                common.time.wait.ci | CI{number, select, none {} other { of #{number}}} | CI{number, select, none {} other { von #{number}}}
                common.time.wait.analysis | the analysis{number, select, none {} other { of #{number}}} | die Analyse{number, select, none {} other { von #{number}}}
                common.time.wait.reviewer | {name, select, none {a review} other {reviewer {name}}} | {name, select, none {ein Review} other {Reviewer {name}}}
                common.time.wait.merge_queue | the merge queue{number, select, none {} other {, #{number}}} | die Merge Queue{number, select, none {} other {, #{number}}}
                common.time.wait.provider | the limit of a provider | das Limit eines Providers
                common.time.wait.build | build “{step}” | Build „{step}“
                common.time.wait.other_plan | waited for “{plan}” | wartete auf „{plan}“
                common.time.wait.hold | {file} changed outside plan-marshall | {file} wurde außerhalb von plan-marshall geändert
                common.time.queued | {duration} of it waited for a free model slot | davon {duration} Warten auf einen freien Modell-Slot
                common.time.unrecorded | no record of the wait for {names} | keine Aufzeichnung vom Warten auf {names}
                common.time.unrecorded.ci | CI | CI
                common.time.unrecorded.review | reviewers | Reviewer
                common.time.unrecorded.merge_queue | the merge queue | die Merge Queue
                common.time.unrecorded.other_plan | another plan | einen anderen Plan
                common.time.unrecorded.provider | the limit of a provider | das Limit eines Providers
                common.time.unrecorded.build | builds | Builds
                common.time.unrecorded.hold | a hold | ein Hemmnis
                common.time.nothing_recorded | where the time went was not recorded | wo die Zeit blieb, wurde nicht aufgezeichnet
                common.time.epic.waiting | {count, plural, one {# of {total} plans waits} other {# of {total} plans wait}} for you | {count, plural, one {# von {total} Plänen wartet} other {# von {total} Plänen warten}} auf dich
                common.time.epic.running | {count, plural, one {# plan runs} other {# plans run}}, none waits for you | {count, plural, one {# Plan läuft} other {# Pläne laufen}}, keiner wartet auf dich
                common.time.longest_wait | the longest for {duration} | am längsten seit {duration}
                common.time.epic.waited | in {least, select, yes {at least } other {}}{duration} of it a plan waited for you | in {least, select, yes {mindestens } other {}}{duration} davon wartete ein Plan auf dich
                common.time.epic.deleted | {count, plural, one {# plan deleted} other {# plans deleted}} | {count, plural, one {# Plan gelöscht} other {# Pläne gelöscht}}
                common.time.epic.waiting_short | {count, plural, one {# waits} other {# wait}} for you | {count, plural, one {# wartet} other {# warten}} auf dich
                common.time.epic.plan_deleted | deleted {time} | gelöscht {time}
                common.time.epic.plan_deleted_time | deleted {time}, so nothing is known of its time any more | gelöscht {time}, darum ist über seine Zeit nichts mehr bekannt
                common.time.where | Where the time went | Wo die Zeit blieb
                common.time.most | most of it: {parts} | das meiste davon: {parts}
                common.time.longest | The longest single waits | Die längsten einzelnen Wartezeiten
                common.time.longest.recorded | Only waits with a record can stand here. | Hier stehen nur Wartezeiten, die aufgezeichnet wurden.
                common.time.column.part | part | Teil
                common.time.column.time | time | Zeit
                common.time.column.share | share | Anteil
                common.time.column.phase | phase | Phase
                common.time.column.runs | runs | Läufe
                common.time.column.parts | parts | Teile
                common.time.column.most | most of it | das meiste davon
                common.time.by_phase | By phase | Nach Phase
                """)
        @DisplayName("has each key of the time with its English and its German text")
        void hasEachKey(String key, String english, String german) {
            assertAll(() -> assertEquals(english, MessageCatalogue.get("en", key)),
                    () -> assertEquals(german, MessageCatalogue.get("de", key)));
        }

        @Test
        @DisplayName("calls a paused plan pausiert in German and keeps aufgehalten for a hold")
        void namesAPausedPlan() {
            assertEquals("pausiert", MessageCatalogue.get("de", "state.plan.paused"));
            assertEquals("aufgehalten", MessageCatalogue.get("de", "state.plan.held"));
        }

        @Test
        @DisplayName("heads the time of a completion report")
        void headsTheTimeOfAReport() {
            assertEquals("Time", MessageCatalogue.get("en", "report.completion.time"));
            assertEquals("Zeit", MessageCatalogue.get("de", "report.completion.time"));
        }

        @Test
        @DisplayName("has a word while it lasts, one looking back and what is counted for every group")
        void hasTheWordsOfEveryGroup() {
            for (var group : TimeGroup.values()) {
                for (var family : List.of("now", "past", "about")) {
                    var key = "common.time." + family + "." + group.wire();
                    assertTrue(MessageCatalogue.hasKey("en", key), key);
                    assertTrue(MessageCatalogue.hasKey("de", key), key);
                }
            }
            assertFalse(MessageCatalogue.hasKey("en", "common.time.now.unmeasured"),
                    "what was not measured has no word of its own: the sentence of the state names a wait nobody recorded");
        }

        @Test
        @DisplayName("fills the parameters of a text in both languages")
        void fillsTheParameters() {
            var harness = Generators.letterStrings(3, 12).next();
            var time = Generators.letterStrings(3, 8).next();
            var duration = Generators.letterStrings(3, 8).next();
            var budget = Generators.letterStrings(3, 8).next();
            var number = String.valueOf(Generators.integers(1, 9999).next());
            int total = Generators.integers(3, 99).next();
            int count = Generators.integers(2, total).next();

            assertAll(
                    () -> assertEquals("waits for the usage limit of " + harness + ", until " + time, MessageCatalogue
                            .format("en", "common.time.state.usage_limit", Map.of("harness", harness, "time", time))),
                    () -> assertEquals("a build runs beside it, " + duration + " of at most " + budget,
                            MessageCatalogue.format("en", "common.time.beside.build",
                                    Map.of("duration", duration, "bounded", "yes", "budget", budget))),
                    () -> assertEquals("daneben läuft ein Build, " + duration, MessageCatalogue.format("de",
                            "common.time.beside.build", Map.of("duration", duration, "bounded", "no", "budget", ""))),
                    () -> assertEquals("CI of #" + number, MessageCatalogue.format("en", "common.time.wait.ci",
                            Map.of("number", number))),
                    () -> assertEquals("CI", MessageCatalogue.format("de", "common.time.wait.ci",
                            Map.of("number", "none"))),
                    () -> assertEquals(count + " von " + total + " Plänen warten auf dich", MessageCatalogue.format(
                            "de", "common.time.epic.waiting", Map.of("count", count, "total", total))),
                    () -> assertEquals("in at least " + duration + " of it a plan waited for you", MessageCatalogue
                            .format("en", "common.time.epic.waited", Map.of("least", "yes", "duration", duration))));
        }
    }

    @Nested
    @DisplayName("The parts")
    class TheParts {

        @Test
        @DisplayName("stand in one order in every place: what the operator can change first")
        void standInOneOrder() {
            assertEquals(List.of("operator", "build", "models", "external", "other_work", "paused", "asleep",
                    "runtime"), Arrays.stream(TimeGroup.values()).map(TimeGroup::wire).toList());
        }

        @ParameterizedTest(name = "{0}")
        @CsvSource(delimiter = ';', value = {"operator;!;!", "build;≡;=", "models;▶;|", "external;↗;@",
                "other_work;»;&", "paused;‖;||", "asleep;z;z", "runtime;·;-"})
        @DisplayName("have one sign each, and a plain one where UTF-8 is missing")
        void haveTheirSigns(String wire, String sign, String plain) {
            var group = TimeGroup.of(wire);

            assertNotNull(group, wire);
            assertEquals(sign, group.sign());
            assertEquals(plain, group.plainSign());
        }

        @Test
        @DisplayName("give what was not measured its own sign, though it is no group")
        void signOfWhatWasNotMeasured() {
            assertEquals("?", Unmeasured.SIGN);
            assertEquals("?", Unmeasured.PLAIN_SIGN);
        }
    }

    @Nested
    @DisplayName("The sentence of a plan's state")
    class TheSentence {

        static List<Map<String, Object>> entries() throws IOException {
            try (var stream = TimeWordsTest.class.getResourceAsStream("/time/state-sentence-cases.json")) {
                var table = JsonTree.asObject(JsonTree.parse(new String(stream.readAllBytes(),
                        StandardCharsets.UTF_8)));
                var entries = new ArrayList<Map<String, Object>>();
                for (var entry : JsonTree.asArray(table.get("cases"))) {
                    entries.add(JsonTree.asObject(entry));
                }
                return entries;
            }
        }

        @Test
        @DisplayName("shares the hold reasons and the order of the groups with the table the web client reads too")
        void sharesItsVocabulary() throws Exception {
            try (var stream = TimeWordsTest.class.getResourceAsStream("/time/state-sentence-cases.json")) {
                var table = JsonTree.asObject(JsonTree.parse(new String(stream.readAllBytes(),
                        StandardCharsets.UTF_8)));

                assertAll(
                        () -> assertEquals(
                                StateSentence.HOLD_REASONS, Set.copyOf(JsonTree.asArray(table.get("hold_reasons")))),
                        () -> assertEquals(JsonTree.asArray(table.get("groups")),
                                Arrays.stream(TimeGroup.values()).map(TimeGroup::wire).toList()));
            }
        }

        static Stream<Arguments> cases() throws IOException {
            return entries().stream().map(entry -> Arguments.of(JsonTree.string(entry, "name"), entry));
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource("cases")
        @DisplayName("is the one the table of cases names")
        void isTheOneTheTableNames(String name, Map<String, Object> entry) {
            var waitMap = JsonTree.object(entry, "wait");
            var wait = waitMap == null ? null : new OpenWait(JsonTree.string(waitMap, "group"),
                    JsonTree.string(waitMap, "reason"), Instant.EPOCH);

            var sentence = StateSentence.of(JsonTree.string(entry, "phase_state"), wait,
                    Boolean.TRUE.equals(entry.get("decision_known")), Boolean.TRUE.equals(entry.get("unmeasured")));

            assertAll(name,
                    () -> assertEquals(JsonTree.string(entry, "key"), sentence.key()),
                    () -> assertEquals(entry.get("pausing"), sentence.pausing()),
                    () -> assertEquals(entry.get("also_paused"), sentence.alsoPaused()),
                    () -> assertEquals(JsonTree.string(entry, "time_from"), sentence.timeFrom().wire()));
        }

        @Test
        @DisplayName("has a text in both languages for every key the table names")
        void hasATextForEveryKey() throws Exception {
            assertFalse(entries().isEmpty());
            entries().stream().map(entry -> JsonTree.string(entry, "key")).distinct()
                    .forEach(key -> {
                        assertTrue(MessageCatalogue.hasKey("en", key), key);
                        assertTrue(MessageCatalogue.hasKey("de", key), key);
                    });
        }
    }
}
