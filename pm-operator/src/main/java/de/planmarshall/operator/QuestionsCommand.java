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

import java.io.IOException;
import java.io.PrintWriter;
import java.time.Clock;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Callable;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.display.Display;
import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.operator.tui.Glyphs;

import picocli.CommandLine.Command;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Option;
import picocli.CommandLine.Spec;

/**
 * {@code pm-operator questions}: lists open decisions and questions across plans and projects (UC-PLN-2).
 */
@Command(name = "questions", description = "Lists open decisions and questions.")
@OperatorVerb
public final class QuestionsCommand implements Callable<Integer> {

    private static final String COMMON_UNKNOWN = "common.unknown";

    private final OperatorContext context;

    @Spec
    CommandSpec spec = CommandSpec.create();

    @Option(names = "--project", description = "Filter by project ID")
    @Nullable
    String project;

    @Option(names = "--plan", description = "Filter by plan ID")
    @Nullable
    String plan;

    @Option(names = "--json", descriptionKey = "operator.json.option.questions",
                        description = "Prints the open decisions and questions as JSON.")
    boolean json;

    QuestionsCommand(OperatorContext context) {
        this.context = context;
    }

    @Override
    public Integer call() throws IOException {
        var out = spec.commandLine().getOut();
        var path = OperatorUrlUtil.appendScope("/api/v1/decisions", project, plan);
        var response = context.runtime(true).send(HttpRequest.get(path));
        if (response.status() == 404) {
            response = context.runtime(true).send(
                                HttpRequest.get(OperatorUrlUtil.appendScope("/api/v1/questions", project, plan)));
        }
        if (response.status() == 200) {
            if (json) {
                // The runtime's own document, passed through (Q-26 of 2026-12-08).
                out.println(response.bodyText());
                out.flush();
                return 0;
            }
            var parsed = JsonTree.parse(response.body());
            // An id is short only where no other open decision carries it, also outside the filter.
            var addresses = project == null && plan == null ? DecisionAddress.of(parsed)
                                : DecisionAddress.openDecisions(context.runtime(true));
            printQuestions(out, parsed, addresses, context.clientEnvironment().locale(), context.clock());
            return 0;
        }
        throw new OperatorRefusedException("questions", response);
    }

    private static void printQuestions(PrintWriter out, @Nullable Object parsed,
                        @Nullable List<DecisionAddress> addresses, String locale, Clock clock) {
        if (parsed instanceof List<?> list && !list.isEmpty()) {
            boolean allWaivers = list.stream().allMatch(item -> item instanceof Map<?, ?> m
                                && isWaiver(m, text(m.get("id"))));

            if (allWaivers) {
                out.println(MessageCatalogue.format(locale, "operator.questions.waivers_pending",
                                    Map.of("count", list.size())));
            } else {
                out.println(MessageCatalogue.format(locale, "operator.questions.open_pending",
                                    Map.of("count", list.size())));
            }

            for (var item : list) {
                printQuestionItem(out, item, addresses, locale, clock);
            }
        } else {
            out.println(MessageCatalogue.format(locale, "operator.questions.none", Map.of()));
        }
        out.flush();
    }

    private static void printQuestionItem(PrintWriter out, Object item, @Nullable List<DecisionAddress> addresses,
                        String locale, Clock clock) {
        if (!(item instanceof Map<?, ?> q)) {
            out.println("  " + OutputSafety.stripControlSequences(String.valueOf(item)));
            return;
        }
        var id = addressOf(q, addresses);
        var scope = scopeOf(q);
        var title = titleOf(q);
        var waitingStr = waitingSince(q, locale, clock);
        if (isWaiver(q, text(q.get("id")))) {
            printWaiver(out, q, locale, id, scope, title, waitingStr);
        } else {
            printDecision(out, q, locale, id, scope, title, waitingStr);
        }
    }

    private static void printWaiver(PrintWriter out, Map<?, ?> q, String locale, String id, String scope,
                        String title, String waitingStr) {
        var gate = q.get("waiver_gate");
        if (gate == null) {
            gate = q.get("gate");
        }
        var gateFallback = MessageCatalogue.format(locale, "operator.questions.gate_fallback", Map.of());
        var gateStr = gate != null
                            ? Display.gate(locale, OutputSafety.stripControlSequences(gate.toString()))
                            : gateFallback;
        var waiverPrefix = MessageCatalogue.format(locale, "operator.questions.waiver_prefix", Map.of());
        out.printf("  %-4s  %-15s %s %s%n", id, scope, waiverPrefix, gateStr);
        if (!title.isEmpty()) {
            out.printf("        \"%s\"%s%n", title, waitingStr);
        }
    }

    private static void printDecision(PrintWriter out, Map<?, ?> q, String locale, String id, String scope,
                        String title, String waitingStr) {
        var phase = q.get("asking_phase");
        if (phase == null) {
            phase = q.get("phase");
        }
        var phaseStr = phase != null ? OutputSafety.stripControlSequences(phase.toString()) : "";

        var blocks = q.get("blocks");
        var blocksWord = DecisionBlockWords.text(locale, blocks == null ? null : blocks.toString());

        var rev = q.get("reversibility");
        var revKey = rev != null
                            ? "decision.reversibility." + rev.toString().toLowerCase(Locale.ROOT)
                            : "decision.reversibility.reversible";
        var revWord = MessageCatalogue.format(locale,
                            MessageCatalogue.hasKey(locale, revKey) ? revKey : COMMON_UNKNOWN,
                            Map.of());

        var metaParts = List.of(phaseStr, blocksWord, revWord).stream()
                            .filter(s -> s != null && !s.isBlank()).toList();
        out.printf("  %-6s %-15s %s%n", id, scope, String.join(Glyphs.SEP, metaParts));
        var recommendation = ConsoleNotice.reversibleRecommendation(JsonTree.asObject(q));
        if (recommendation == null) {
            out.printf("         \"%s\"%s%n", title, waitingStr);
            return;
        }
        // The dialogue hides the recommendation of a costly decision behind a key, so the list names
        // only one that can be undone.
        out.printf("         \"%s\"%n", title);
        out.printf("         %s%s%n", MessageCatalogue.format(locale, "operator.questions.recommended",
                            Map.of("option", TerminalSanitizer.sanitizeLine(recommendation))), waitingStr);
    }

    /** The short id, or the full address where the same id waits in another scope as well. */
    private static String addressOf(Map<?, ?> q, @Nullable List<DecisionAddress> addresses) {
        var id = text(q.get("id"));
        if (addresses != null && addresses.stream().filter(open -> open.id().equals(q.get("id"))).distinct().count() < 2) {
            return id;
        }
        return DecisionAddress.of(List.of(q)).stream().findFirst()
                            .map(open -> text(open.address())).orElse(id);
    }

    private static boolean isWaiver(Map<?, ?> q, String id) {
        return Boolean.TRUE.equals(q.get("is_waiver"))
                            || id.startsWith("WR-")
                            || "waiver".equalsIgnoreCase(String.valueOf(q.get("kind")));
    }

    private static String scopeOf(Map<?, ?> q) {
        var scopeObj = q.get("subject");
        if (scopeObj == null) {
            var planVal = q.get("plan");
            scopeObj = planVal != null ? "plan " + planVal : q.get("scope");
        }
        return text(scopeObj);
    }

    private static String titleOf(Map<?, ?> q) {
        var titleObj = q.get("title");
        if (titleObj == null) {
            titleObj = q.get("question");
        }
        return text(titleObj);
    }

    private static String waitingSince(Map<?, ?> q, String locale, Clock clock) {
        var deliveredAt = q.get("delivered_at");
        if (deliveredAt == null) {
            return "";
        }
        var ws = Display.eventTime(OutputSafety.stripControlSequences(deliveredAt.toString()), clock);
        return ws.isEmpty() ? "" : "   " + MessageCatalogue.format(locale, "operator.questions.waiting_since",
                            Map.of("time", ws));
    }

    private static String text(@Nullable Object raw) {
        return raw != null ? OutputSafety.stripControlSequences(raw.toString()) : "";
    }
}
