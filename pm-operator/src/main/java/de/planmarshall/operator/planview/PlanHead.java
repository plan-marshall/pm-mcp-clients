/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator.planview;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.display.Display;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.process.ProcessEnded;
import de.planmarshall.api.process.ProcessTree;
import de.planmarshall.api.time.OpenWait;
import de.planmarshall.api.time.StateSentence;
import de.planmarshall.api.time.TimeGroup;
import de.planmarshall.api.time.WaitReason;
import de.planmarshall.operator.planview.PlanFacts.Asked;
import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.Style;

/**
 * The head of a plan's page: what the plan does or waits for and since when, what that is, and how far
 * it is ({@code doc/design/shared/time.adoc#sentence}). The full-screen view and {@code plan --print}
 * write the same lines.
 *
 * @param sign    the sign of the state
 * @param state   the sentence of the state
 * @param time    the time the state has lasted and how long it may take, or an empty text
 * @param command the command that answers what the plan asks, or an empty text
 * @param told    what runs, is asked or is waited for, a line each
 * @param facts   the phase, the start and the whole duration, in the order they stand
 */
record PlanHead(RouteSign sign, String state, String time, String command, List<String> told, List<String> facts) {

    private static final String DURATION = "duration";
    /** The role of the sign; a group that waits for others has none. */
    private static final Map<TimeGroup, Style.Role> ROLES = Map.of(TimeGroup.OPERATOR, Style.Role.ATTENTION,
                        TimeGroup.PAUSED, Style.Role.ATTENTION, TimeGroup.MODELS, Style.Role.RUNNING,
                        TimeGroup.BUILD, Style.Role.RUNNING, TimeGroup.RUNTIME, Style.Role.RUNNING);

    /** The sign of the part nobody recorded, which never counts as plan-marshall itself. */
    private static final RouteSign UNRECORDED = new RouteSign("?", null, null);

    /** The points a pause is said with; any other is only a pause. */
    private static final Set<String> POINTS = Set.of("task", "phase");

    /**
     * @param tree   the plan's process
     * @param facts  what is known beside it
     * @param route  the plan's route
     * @param ended  how it ended, or {@code null}
     * @param locale the interface locale
     * @param clock  the clock "now" means
     * @param ascii  whether the signs come from the ASCII table
     * @return the head
     */
    static PlanHead of(ProcessTree tree, PlanFacts facts, PlanRoute route, @Nullable ProcessEnded ended, String locale,
                        Clock clock, boolean ascii) {
        return new Writer(tree, facts, route, locale, clock, ascii).head(ended);
    }

    /** @return the sentence of the state with its time */
    String sentence() {
        return time.isEmpty() ? state : state + "  " + time;
    }

    /** Writes the head of one plan at one moment. */
    private record Writer(ProcessTree tree, PlanFacts facts, PlanRoute route, String locale, Clock clock,
    boolean ascii) {

        private PlanHead head(@Nullable ProcessEnded ended) {
            if (ended != null) {
                return endedHead(ended);
            }
            var wait = facts.waits().isEmpty() ? null : facts.waits().getFirst();
            var state = facts.pausingPoint() != null ? "pausing" : tree.phaseState();
            var decision = facts.asked() != null && facts.asked().what() == Asked.What.DECISION;
            var unmeasured = facts.time() != null && facts.time().now() != null && facts.time().now().unmeasured();
            var sentence = StateSentence.of(state, wait, decision, unmeasured);
            var group = groupOf(sentence, wait);
            var words = capital(words(sentence, wait, group));
            if (sentence.pausing()) {
                words = capital(pausing() + Glyphs.SEP + lower(words));
            }
            var sign = "common.time.state.unrecorded".equals(sentence.key()) ? UNRECORDED : signOf(group);
            return new PlanHead(sign, words, time(sentence, wait, group),
                                group != TimeGroup.OPERATOR || facts.asked() == null ? "" : facts.asked().command(),
                                told(sentence, wait, group), progress());
        }

        /** The point the plan pauses at stands there only where the runtime names one that has words. */
        private String pausing() {
            return facts.pausingPoint() == null || !POINTS.contains(facts.pausingPoint())
                                ? text("overview.state.short.pausing", Map.of())
                                : text("overview.state.pausing", Map.of("point", facts.pausingPoint()));
        }

        private PlanHead endedHead(ProcessEnded ended) {
            var when = ended.endedAt() == null ? "" : Display.time(locale, ended.endedAt(), Display.TimeStyle.SHORT, clock);
            var reason = PlanViewFormatting.clean(ended.reason());
            var told = new ArrayList<String>();
            addStartAndSpan(told);
            return new PlanHead(PlanEnd.sign(ended.outcome(), ascii), capital(PlanEnd.word(locale, ended.outcome())), when, "",
                                reason.isEmpty() ? List.of() : List.of(reason), told);
        }

        private RouteSign signOf(TimeGroup group) {
            return new RouteSign(ascii ? group.plainSign() : group.sign(), ROLES.get(group), null);
        }

        /** The part of the time the present second counts for. */
        private TimeGroup groupOf(StateSentence sentence, @Nullable OpenWait wait) {
            var known = wait == null ? null : wait.knownGroup();
            if (known != null && sentence.timeFrom() == StateSentence.TimeFrom.WAIT) {
                return known;
            }
            return switch (sentence.key()) {
                case "common.time.state.held", "common.time.state.decision", "common.time.now.operator",
                    "state.plan.waiting_for_you" -> TimeGroup.OPERATOR;
                case "common.time.now.paused", "state.plan.paused" -> TimeGroup.PAUSED;
                default -> facts.time() == null && route.runningTask() != null ? TimeGroup.MODELS : TimeGroup.RUNTIME;
            };
        }

        private String words(StateSentence sentence, @Nullable OpenWait wait, TimeGroup group) {
            var exact = wait != null && sentence.timeFrom() == StateSentence.TimeFrom.WAIT ? wordsOf(wait) : null;
            if (exact == null) {
                exact = wordsOfTheOnlyWait(group);
            }
            if (exact != null) {
                return exact;
            }
            if (group == TimeGroup.BUILD || (wait == null && group == TimeGroup.MODELS)) {
                return text("common.time.now." + group.wire(), Map.of());
            }
            // Without the plan's time nothing says what it does, only that it goes on.
            if (facts.time() == null && group == TimeGroup.RUNTIME) {
                return PlanViewFormatting.phaseState(locale, "pausing".equals(tree.phaseState()) ? "running"
                                    : tree.phaseState());
            }
            return stateWords(sentence, wait);
        }

        /** What the wait itself says beyond its group, or {@code null}. */
        private @Nullable String wordsOf(OpenWait wait) {
            var limit = wait.usageLimit();
            if (limit != null) {
                return text("common.time.state.usage_limit", Map.of("harness", PlanViewFormatting.clean(limit.harness()),
                                    "time", clockTime(limit.resetsAt())));
            }
            return wait.knownReason() == WaitReason.SERVER_RETRY ? text("common.time.state.retry", Map.of()) : null;
        }

        /** Words more exact than those of the group, where it waits for one thing alone, or {@code null}. */
        private @Nullable String wordsOfTheOnlyWait(TimeGroup group) {
            if (group == TimeGroup.BUILD && route.buildWaitsForASlot()) {
                return text("common.time.state.build_slot", Map.of());
            }
            var waits = waitsOf(group);
            return waits.size() == 1 && (group == TimeGroup.EXTERNAL || group == TimeGroup.OTHER_WORK)
                                ? PlanWaits.alone(locale, waits.getFirst())
                                : null;
        }

        /** The state of a plan whose wait has no known group may be one without a text of its own. */
        private String stateWords(StateSentence sentence, @Nullable OpenWait wait) {
            // That it is pausing stands before these words already.
            if (sentence.pausing() && wait != null && wait.knownGroup() == null) {
                return PlanViewFormatting.phaseState(locale, "running");
            }
            var said = text(sentence.key(), Map.of());
            return said.equals(sentence.key()) ? PlanViewFormatting.phaseState(locale, tree.phaseState()) : said;
        }

        private List<OpenWait> waitsOf(TimeGroup group) {
            return facts.waits().stream().filter(wait -> wait.knownGroup() == group).toList();
        }

        private String time(StateSentence sentence, @Nullable OpenWait first, TimeGroup group) {
            var waits = first == null ? List.<OpenWait>of()
                                : facts.waits().stream().filter(wait -> wait.group().equals(first.group())).toList();
            var since = since(sentence, waits, group);
            if (since == null) {
                var task = facts.time() == null && group == TimeGroup.MODELS ? route.runningTask() : null;
                return task == null || task.durationSeconds() == 0 ? "" : Display.duration(locale, task.durationSeconds());
            }
            var lasted = PlanWaits.lasting(locale, facts.since(since, clock.instant()));
            if (sentence.timeFrom() != StateSentence.TimeFrom.WAIT) {
                // A hold lasts as long as the operator lets it; what a build beside it may take is on its own line.
                return lasted;
            }
            var expected = waits.stream().map(OpenWait::expected).filter(Objects::nonNull).max(Comparator.naturalOrder());
            return expected.map(span -> lasted + Glyphs.SEP + text(first != null && first.knownGroup() == TimeGroup.BUILD
                                                    ? "common.time.at_most" : "common.time.expected",
                                Map.of(DURATION, Display.duration(locale, span.toSeconds())))).orElse(lasted);
        }

        /** What the operator is asked tells a time of its own only while the plan waits for them. */
        private @Nullable Instant since(StateSentence sentence, List<OpenWait> waits, TimeGroup group) {
            var served = served(sentence, waits);
            if (served != null) {
                return served;
            }
            return facts.asked() == null || group != TimeGroup.OPERATOR ? null : facts.asked().since();
        }

        private @Nullable Instant served(StateSentence sentence, List<OpenWait> waits) {
            if (sentence.timeFrom() == StateSentence.TimeFrom.WAIT) {
                return waits.stream().map(OpenWait::since).min(Comparator.naturalOrder()).orElse(null);
            }
            var now = facts.time() == null ? null : facts.time().now();
            return now == null || sentence.timeFrom() == StateSentence.TimeFrom.HOLD ? null : now.enteredAt();
        }

        private List<String> told(StateSentence sentence, @Nullable OpenWait first, TimeGroup group) {
            var lines = new ArrayList<String>();
            if (group == TimeGroup.OPERATOR) {
                if (facts.asked() != null) {
                    lines.add(facts.asked().text());
                }
            } else {
                var what = what(group);
                if (!what.isEmpty()) {
                    lines.add(what);
                }
            }
            if (facts.overdue()) {
                lines.add(signed(TimeGroup.OPERATOR, text("overview.needs.overdue", Map.of())));
            }
            if (first != null && group != TimeGroup.BUILD) {
                waitsOf(TimeGroup.BUILD).stream().findFirst().ifPresent(build -> lines.add(signed(TimeGroup.BUILD,
                                    route.buildWaitsForASlot() ? text("common.time.state.build_slot", Map.of()) : beside(build))));
            }
            if (sentence.alsoPaused()) {
                var paused = waitsOf(TimeGroup.PAUSED);
                lines.add(signed(TimeGroup.PAUSED, paused.isEmpty() ? text("common.time.also_paused.short", Map.of())
                                    : text("common.time.also_paused", Map.of(DURATION,
                                    PlanWaits.lasting(locale, facts.since(paused.getFirst().since(), clock.instant()))))));
            }
            return lines;
        }

        private String stepWords() {
            var step = route.stepName();
            return step == null ? "" : step;
        }

        private String what(TimeGroup group) {
            var waits = waitsOf(group);
            return switch (group) {
                case EXTERNAL, OTHER_WORK -> waits.size() < 2 ? "" : capital(waits.stream()
                                    .map(wait -> PlanWaits.name(locale, wait, facts)).collect(Collectors.joining(", ")));
                case BUILD -> waits.isEmpty() ? "" : capital(PlanWaits.name(locale, waits.getFirst(), facts));
                case MODELS -> {
                    var task = route.runningTask();
                    yield task != null ? PlanViewFormatting.clean(task.taskId()) + " " + PlanViewFormatting.clean(task.role())
                                        : stepWords();
                }
                case RUNTIME -> stepWords();
                case OPERATOR, PAUSED, ASLEEP -> "";
            };
        }

        private String beside(OpenWait build) {
            return text("common.time.beside.build", Map.of(
                                DURATION, PlanWaits.lasting(locale, facts.since(build.since(), clock.instant())),
                                "bounded", build.expected() == null ? "no" : "yes",
                                "budget", build.expected() == null ? "" : Display.duration(locale, build.expected().toSeconds())));
        }

        private String signed(TimeGroup group, String text) {
            return (ascii ? group.plainSign() : group.sign()) + " " + text;
        }

        private List<String> progress() {
            var parts = new ArrayList<String>();
            var tasks = route.phaseTasks();
            var phase = route.phaseName();
            parts.add(tasks.isEmpty() ? phase : phase + " " + PlanRoute.doneOf(tasks) + "/" + tasks.size());
            addStartAndSpan(parts);
            return parts;
        }

        private void addStartAndSpan(List<String> parts) {
            var time = facts.time();
            if (time != null) {
                parts.add(text("common.time.started", Map.of("time", clockTime(time.startedAt()))));
                var total = time.endedAt() == null ? time.total().plus(facts.elapsed(clock.instant())) : time.total();
                parts.add(inAll(total));
            } else if (tree.durationSeconds() > 0) {
                parts.add(inAll(Duration.ofSeconds(tree.durationSeconds())));
            }
        }

        private String inAll(Duration total) {
            return text("common.time.in_all", Map.of(DURATION, Display.duration(locale, total.toSeconds())));
        }

        /** The time of day alone for a moment of today, else the day before it. */
        private String clockTime(Instant moment) {
            var zone = clock.getZone();
            return LocalDate.ofInstant(moment, zone).equals(LocalDate.ofInstant(clock.instant(), zone))
                                ? DateTimeFormatter.ofPattern("HH:mm").format(moment.atZone(zone))
                                : Display.time(locale, moment, Display.TimeStyle.SHORT, clock);
        }

        private String text(String key, Map<String, Object> values) {
            return MessageCatalogue.format(locale, key, values);
        }

        private static String capital(String text) {
            return text.isEmpty() ? text : text.substring(0, 1).toUpperCase(Locale.ROOT) + text.substring(1);
        }

        private static String lower(String text) {
            return text.isEmpty() ? text : text.substring(0, 1).toLowerCase(Locale.ROOT) + text.substring(1);
        }
    }
}
