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

import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.experimental.UtilityClass;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.control.HoldKind;
import de.planmarshall.api.control.HoldRecord;
import de.planmarshall.api.control.WorkActions;
import de.planmarshall.api.decision.DecisionRoutes;
import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.http.HttpResponse;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.overview.NeedsOperatorItem;
import de.planmarshall.api.overview.NeedsOperatorKind;
import de.planmarshall.api.overview.NeedsOperatorPage;
import de.planmarshall.api.process.ProcessTree;
import de.planmarshall.api.time.OpenWait;
import de.planmarshall.api.time.PlanResource;
import de.planmarshall.operator.OperatorUrlUtil;
import de.planmarshall.operator.overview.OverviewFormatting;
import de.planmarshall.operator.planview.PlanFacts.Asked;

/**
 * Reads what stands beside a plan's process on its page: the plan's own resource with its time, its
 * actions, which say first that it is pausing, and its hold. The page is drawn from its process; what one
 * of these reads does not answer is left out and never guessed.
 */
@UtilityClass
public class PlanFactsReader {

    /** What stops a plan; a wait that takes too long goes on (time.adoc#rules). */
    private static final Set<NeedsOperatorKind> HOLDS = Arrays.stream(HoldKind.values()).filter(kind -> kind != HoldKind.OVERDUE)
                        .map(kind -> NeedsOperatorKind.parse(kind.value())).collect(Collectors.toUnmodifiableSet());

    private static final String PLANS = "/api/v1/plans/";
    private static final String PAUSING = "pausing";

    /** A way to ask the runtime, which counts what stays unanswered. */
    @FunctionalInterface
    public interface Runtime {
        /**
         * @param request the request
         * @return the answer, whatever its status
         * @throws IOException when the runtime does not answer
         */
        HttpResponse send(HttpRequest request) throws IOException;
    }

    /** Reads the hold of a plan. */
    @FunctionalInterface
    public interface Holds {
        /**
         * @param planId the plan
         * @return the hold in force, or {@code null}
         * @throws IOException when the runtime does not answer
         */
        @Nullable
        HoldRecord of(String planId) throws IOException;
    }

    /**
     * @param runtime the runtime
     * @param holds   the reader of a plan's hold
     * @param tree    the plan's process
     * @param needs   what needs the operator; {@code hasOlder} says that it may not be the whole list, and it is
     *                {@code null} where nothing is known
     * @param locale  the interface locale
     * @param now     the client's present
     * @return the facts
     */
    public static PlanFacts read(Runtime runtime, Holds holds, ProcessTree tree, @Nullable NeedsOperatorPage needs, String locale,
                        Instant now) {
        var resource = resource(runtime, tree.planId());
        var items = itemsOf(tree.planId(), needs);
        // A wait that takes too long stops nothing, so it is not what the plan asks.
        var own = items.stream().filter(item -> item.kind() != NeedsOperatorKind.OVERDUE).toList();
        var asked = isHeld(tree, resource) ? askedOfAHeldPlan(holds, tree.planId(), own, needs, resource, locale)
                            : asked(own, needs, resource, locale);
        return new PlanFacts(resource, now, asked, pausingPoint(runtime, tree, resource), own.size() < items.size());
    }

    /**
     * A hold lasts since its own record or its own item of the needs list says (time.adoc#sentence): what else the
     * plan asks is named where neither is known, without its time.
     */
    private static @Nullable Asked askedOfAHeldPlan(Holds holds, String planId, List<NeedsOperatorItem> items,
                        @Nullable NeedsOperatorPage needs, @Nullable PlanResource resource, String locale) {
        var hold = hold(holds, planId);
        if (hold != null && HoldKind.fromValue(hold.kind()) != HoldKind.OVERDUE) {
            return heldBy(hold, planId, locale);
        }
        var held = items.stream().filter(item -> HOLDS.contains(item.kind())).findFirst().orElse(null);
        if (held != null) {
            return new Asked(Asked.What.HOLD, OverviewFormatting.formatNeedsItemKind(held.kind(), locale),
                                resolving(List.of(planId), List.of()), held.since());
        }
        var other = asked(items, needs, resource, locale);
        return other == null ? null : new Asked(other.what(), other.text(), other.command(), null);
    }

    private static List<NeedsOperatorItem> itemsOf(String planId, @Nullable NeedsOperatorPage needs) {
        return needs == null ? List.of()
                            : needs.items().stream().filter(item -> item.plan() != null && planId.equals(item.plan().id())).toList();
    }

    private static @Nullable PlanResource resource(Runtime runtime, String planId) {
        try {
            var answer = runtime.send(HttpRequest.get(PLANS + OperatorUrlUtil.encodePathSegment(planId)));
            return answer.status() == 200 ? PlanResource.fromJson(answer.bodyText()) : null;
        } catch (IOException | IllegalArgumentException _) {
            return null;
        }
    }

    /** The first wait for the operator speaks for the plan, as in the sentence of its state. */
    private static boolean isHeld(ProcessTree tree, @Nullable PlanResource resource) {
        var first = PlanWaits.first(waitsOf(resource), wait -> true);
        return "held".equalsIgnoreCase(tree.phaseState()) || first != null && PlanWaits.isHold(first);
    }

    private static List<OpenWait> waitsOf(@Nullable PlanResource resource) {
        return resource == null || resource.time() == null || resource.time().now() == null ? List.of()
                            : resource.time().now().waits();
    }

    private static @Nullable HoldRecord hold(Holds holds, String planId) {
        try {
            return holds.of(planId);
        } catch (IOException | IllegalArgumentException _) {
            return null;
        }
    }

    private static Asked heldBy(HoldRecord hold, String planId, String locale) {
        var file = PlanViewFormatting.clean(hold.filePath());
        var kind = OverviewFormatting.holdText(locale, hold);
        var text = file.isEmpty() ? kind : MessageCatalogue.format(locale, "common.time.wait.hold", Map.of("file", file));
        return new Asked(Asked.What.HOLD, text == null ? "" : text,
                            resolving(List.of(planId, hold.holdId()), List.copyOf(hold.acts())), hold.since());
    }

    /** The acts stand behind the ids, unless an id begins with a dash: it then stands behind the end of the options. */
    private static String resolving(List<String> ids, List<String> acts) {
        var verb = "plan resolve";
        var act = acts.isEmpty() ? "" : " --act " + String.join(" | ", acts);
        var named = " " + OverviewFormatting.commandLine(ids);
        return PlanViewFormatting.clean(ids.stream().anyMatch(id -> id.startsWith("-")) ? verb + act + " --" + named
                            : verb + named + act);
    }

    /** The question the plan's own wait names, from the list of needs where it stands there; else the first of the list. */
    private static @Nullable Asked asked(List<NeedsOperatorItem> own, @Nullable NeedsOperatorPage needs,
                        @Nullable PlanResource resource, String locale) {
        var wait = PlanWaits.first(waitsOf(resource), open -> !PlanWaits.isHold(open));
        var address = wait == null ? null : PlanWaits.questionOf(wait);
        var item = own.stream().filter(need -> address == null || isAbout(need, address)).findFirst().orElse(null);
        if (needs != null && item != null) {
            return askedIn(item, needs, locale);
        }
        return wait == null || address == null ? null
                            : new Asked(Asked.What.DECISION, PlanWaits.question(wait, address), answering(address), wait.since());
    }

    private static boolean isAbout(NeedsOperatorItem item, String address) {
        var link = item.link();
        var named = link == null ? null : DecisionRoutes.addressIn(link);
        return address.equals(link) || named != null && named.equals(DecisionRoutes.addressIn(address));
    }

    private static Asked askedIn(NeedsOperatorItem item, NeedsOperatorPage needs, String locale) {
        var kind = item.kind() == NeedsOperatorKind.DECISION ? Asked.What.DECISION : Asked.What.OTHER;
        var what = item.title() == null || item.title().isBlank()
                            ? OverviewFormatting.formatNeedsItemKind(item.kind(), locale)
                            : PlanViewFormatting.clean(item.title());
        var printedId = OverviewFormatting.printedId(item);
        var id = PlanViewFormatting.clean(printedId);
        // By the id alone where no other item has it, as in the list of needs (04-console.adoc#pushed); an item that
        // was not read may have it.
        boolean unique = !needs.hasOlder()
                            && !OverviewFormatting.sharedDecisionIds(needs.items()).contains(printedId);
        var command = unique || id.isEmpty() ? OverviewFormatting.formatNeedsItemCommand(item)
                            : byAddress(OverviewFormatting.needsItemCommand(item));
        return id.isEmpty() ? new Asked(kind, what, "", item.since())
                            : new Asked(kind, id + " " + what,
                            PlanViewFormatting.clean(command), item.since());
    }

    /** The list does not have the question, so nothing says whether its id is unique: the scope that asked stands before it. */
    private static String answering(String path) {
        var address = DecisionRoutes.addressIn(path);
        return PlanViewFormatting.clean(byAddress(List.of("answer", address == null ? path.substring(path.lastIndexOf('/') + 1)
                            : address.scopeId() + "/" + address.questionId())));
    }

    /** An address that begins with a dash is no option. */
    private static String byAddress(List<String> command) {
        var words = new ArrayList<>(command);
        if (words.getLast().startsWith("-")) {
            words.add(words.size() - 1, "--");
        }
        return OverviewFormatting.commandLine(words);
    }

    /** A plan is pausing as soon as one of the answers says so (CR2-108). */
    private static @Nullable String pausingPoint(Runtime runtime, ProcessTree tree, @Nullable PlanResource resource) {
        var said = PAUSING.equalsIgnoreCase(tree.phaseState())
                            || resource != null && PAUSING.equalsIgnoreCase(resource.phaseState());
        try {
            var answer = runtime.send(HttpRequest.get(PLANS + OperatorUrlUtil.encodePathSegment(tree.planId()) + "/actions"));
            if (answer.status() == 200) {
                var actions = WorkActions.fromJson(answer.bodyText());
                if (said || PAUSING.equalsIgnoreCase(actions.state())) {
                    return actions.pausingPoint() == null ? "" : actions.pausingPoint();
                }
            }
        } catch (IOException | IllegalArgumentException _) {
            // The plan's own answer still says whether it is pausing, only its point stays unknown.
        }
        return said ? "" : null;
    }
}
