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

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import lombok.experimental.UtilityClass;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.display.Display;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.time.OpenWait;
import de.planmarshall.api.time.StateSentence;
import de.planmarshall.api.time.TimeGroup;
import de.planmarshall.api.time.WaitSubjectKind;

/**
 * The words for what a plan waits for. The runtime names the reason and the thing, the client writes the
 * words ({@code doc/design/shared/time.adoc#sentence}).
 */
@UtilityClass
final class PlanWaits {

    private static final Pattern NUMBER = Pattern.compile("#(\\d{1,18})");
    private static final String HELD = "common.time.state.held";
    private static final String NONE = "none";

    /**
     * @param locale the interface locale
     * @param wait   the wait
     * @param facts  what is known beside the process, which names a question and a hold
     * @return the thing the plan waits for, such as {@code CI of #214}
     */
    String name(String locale, OpenWait wait, PlanFacts facts) {
        if (wait.knownGroup() == TimeGroup.OPERATOR) {
            return asked(locale, wait, facts);
        }
        var label = wait.subject() == null ? "" : PlanViewFormatting.clean(wait.subject().label());
        return switch (wait.knownReason()) {
            case CI -> numbered(locale, "common.time.wait.ci", label);
            case MERGE_QUEUE, MERGE_MUTEX -> numbered(locale, "common.time.wait.merge_queue", label);
            case REVIEW_BOT_WINDOW -> text(locale, "common.time.wait.reviewer",
                                Map.of("name", label.isEmpty() ? NONE : label));
            case PROVIDER_RATE_LIMIT -> text(locale, "common.time.wait.provider", Map.of());
            case BUILD -> label.isEmpty() ? text(locale, "common.time.now.build", Map.of())
                                : text(locale, "common.time.wait.build", Map.of("step", label));
            case PREREQUISITE -> text(locale, "common.time.state.other_plan", Map.of("plan", label.isEmpty()
                                && wait.subject() != null ? lastSegment(wait.subject().address()) : label));
            case null, default -> label.isEmpty() ? groupWords(locale, wait) : label;
        };
    }

    /** What the plan asks belongs to one of its waits; another one says only what it says itself. */
    private static String asked(String locale, OpenWait wait, PlanFacts facts) {
        var hold = isHold(wait);
        var address = hold ? null : questionOf(wait);
        var asked = facts.asked();
        if (asked != null && (asked.what() == PlanFacts.Asked.What.HOLD) == hold
                            && (address == null ? wait.equals(first(facts.waits(), open -> isHold(open) == hold))
                            : (asked.text() + " ").startsWith(lastSegment(address) + " "))) {
            return asked.text();
        }
        if (address != null) {
            return question(wait, address);
        }
        return text(locale, hold ? HELD : "common.time.now.operator", Map.of());
    }

    /**
     * @param waits  what a plan waits for
     * @param wanted which of the waits for the operator are meant
     * @return the first of them, or {@code null}
     */
    @Nullable
    OpenWait first(List<OpenWait> waits, Predicate<OpenWait> wanted) {
        return waits.stream().filter(wait -> wait.knownGroup() == TimeGroup.OPERATOR).filter(wanted).findFirst().orElse(null);
    }

    /**
     * @param wait a wait
     * @return the address of the decision it waits for, or {@code null} where it names none
     */
    @Nullable
    String questionOf(OpenWait wait) {
        var subject = wait.subject();
        return subject == null || subject.knownKind() != WaitSubjectKind.DECISION ? null : subject.address();
    }

    /**
     * @param wait    a wait for a decision
     * @param address the address of the decision
     * @return the decision's id and what the runtime says of it
     */
    String question(OpenWait wait, String address) {
        var id = lastSegment(address);
        var label = wait.subject() == null ? "" : PlanViewFormatting.clean(wait.subject().label());
        return label.startsWith(id) ? label : (id + " " + label).strip();
    }

    /**
     * @param wait a wait
     * @return whether it is a hold and not a question, as the sentence of the plan's state decides it
     */
    boolean isHold(OpenWait wait) {
        return HELD.equals(StateSentence.of(null, wait, false, false).key());
    }

    private static String groupWords(String locale, OpenWait wait) {
        var group = wait.knownGroup();
        return group == null ? PlanViewFormatting.clean(wait.reason())
                            : text(locale, "common.time.now." + group.wire(), Map.of());
    }

    private static String numbered(String locale, String key, String label) {
        var number = NUMBER.matcher(label);
        return text(locale, key, Map.of("number", number.find() ? number.group(1) : NONE));
    }

    private static String lastSegment(@Nullable String address) {
        return address == null ? "" : PlanViewFormatting.clean(address.substring(address.lastIndexOf('/') + 1));
    }

    /**
     * The sentence of a plan that waits for one thing outside alone, which its own page can name.
     *
     * @param locale the interface locale
     * @param wait   the one external wait
     * @return the sentence, or {@code null} where the reason has none of its own
     */
    @Nullable
    String alone(String locale, OpenWait wait) {
        var label = wait.subject() == null ? "" : PlanViewFormatting.clean(wait.subject().label());
        return switch (wait.knownReason()) {
            case CI -> text(locale, "common.time.state.ci", Map.of());
            case MERGE_QUEUE, MERGE_MUTEX -> text(locale, "common.time.state.merge_queue", Map.of());
            case REVIEW_BOT_WINDOW -> label.isEmpty() ? text(locale, "common.time.state.review", Map.of())
                                : text(locale, "common.time.state.reviewer", Map.of("name", label));
            case PROVIDER_RATE_LIMIT -> text(locale, "common.time.state.provider", Map.of());
            case PREREQUISITE -> label.isEmpty() ? null
                                : text(locale, "common.time.state.other_plan", Map.of("plan", label));
            case null, default -> null;
        };
    }

    /**
     * @param locale the interface locale
     * @param span   the time something lasts by now
     * @return the time; below a minute a bound, so it does not count seconds on a page nobody reads that often
     */
    String lasting(String locale, Duration span) {
        return span.toMinutes() < 1 ? "< " + Display.duration(locale, Duration.ofMinutes(1).toSeconds())
                            : Display.duration(locale, span.toSeconds());
    }

    private static String text(String locale, String key, Map<String, Object> values) {
        return MessageCatalogue.format(locale, key, values);
    }
}
