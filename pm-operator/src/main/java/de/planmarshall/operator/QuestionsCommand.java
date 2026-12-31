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
import java.time.Instant;
import java.time.format.DateTimeParseException;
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

    private static final String KEY_COUNT = "count";
    private static final String COMMON_UNKNOWN = "common.unknown";
    private static final String KEY_PROJECT = "project";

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
            printQuestions(out, parsed, addresses, context.clientEnvironment().locale(), context.clock(),
                                context.isConsoleActive());
            return 0;
        }
        throw new OperatorRefusedException("questions", response);
    }

    private static void printQuestions(PrintWriter out, @Nullable Object parsed,
                        @Nullable List<DecisionAddress> addresses, String locale, Clock clock, boolean console) {
        if (parsed instanceof List<?> list && !list.isEmpty()) {
            boolean allWaivers = list.stream().allMatch(item -> item instanceof Map<?, ?> m
                                && isWaiver(m, text(m.get("id"))));

            if (allWaivers) {
                out.println(MessageCatalogue.format(locale, "operator.questions.waivers_pending",
                                    Map.of(KEY_COUNT, list.size())));
            } else {
                out.println(MessageCatalogue.format(locale, "operator.questions.open_pending",
                                    Map.of(KEY_COUNT, list.size())));
            }

            // Each column is as wide as its longest cell, the scope's as far as the width leaves room for
            // the rest, so a waiver and a question stand in the same columns and the phase never reads as
            // a part of the scope before it.
            var columns = columnsOf(out, list, addresses, locale);
            for (var item : list) {
                printQuestionItem(out, item, addresses, locale, clock, columns);
            }
            // The list names the command that answers one, as needs and find do on their rows.
            out.println(MessageCatalogue.format(locale, "operator.questions.answer_hint",
                                Map.of("prefix", console ? "" : "pm-operator ")));
        } else {
            out.println(MessageCatalogue.format(locale, "operator.questions.none", Map.of()));
        }
        out.flush();
    }

    /** The widths of the id and the scope column of one list. */
    private record Columns(PrintWriter out, int id, int scope) {

        String row(String id, String scope, String rest) {
            return "  " + AsciiOutput.pad(out, id, this.id) + "  " + AsciiOutput.pad(out, scope, this.scope) + "  "
                                + rest;
        }

        String below(String text) {
            return " ".repeat(2 + id + 2) + text;
        }
    }

    private static Columns columnsOf(PrintWriter out, List<?> list, @Nullable List<DecisionAddress> addresses,
                        String locale) {
        int id = 0;
        int scope = 0;
        int rest = 0;
        for (var item : list) {
            if (item instanceof Map<?, ?> q) {
                id = Math.max(id, AsciiOutput.cells(out, addressOf(q, addresses)));
                scope = Math.max(scope, AsciiOutput.cells(out, scopeOf(q, locale)));
                rest = Math.max(rest, AsciiOutput.cells(out, restOf(q, locale)));
            }
        }
        // The scope gives way to what stands behind it: a longer name takes its own row past the
        // width, never the rows of the others.
        int given = Math.max(0, AsciiOutput.room(out) - 2 - id - 2 - 2 - rest);
        return new Columns(out, id, Math.min(scope, given));
    }

    private static void printQuestionItem(PrintWriter out, Object item, @Nullable List<DecisionAddress> addresses,
                        String locale, Clock clock, Columns columns) {
        if (!(item instanceof Map<?, ?> q)) {
            out.println("  " + OutputSafety.stripControlSequences(String.valueOf(item)));
            return;
        }
        var id = addressOf(q, addresses);
        var scope = scopeOf(q, locale);
        var title = titleOf(q);
        var waitingStr = waitingSince(q, locale, clock);
        if (isWaiver(q, text(q.get("id")))) {
            out.println(columns.row(id, scope, gateOf(q, locale)));
            var below = columns.below(quoted(title, waitingStr));
            if (!below.isBlank()) {
                out.println(below);
            }
        } else {
            printDecision(out, q, locale, new Shown(id, scope, title, waitingStr), columns);
        }
    }

    /** What one row of the list shows of a decision. */
    private record Shown(String id, String scope, String title, String waiting) {
    }

    private static String quoted(String title, String waiting) {
        return title.isEmpty() ? "" : "\"" + title + "\"" + waiting;
    }

    /** What stands behind the scope: a waiver's gate, or a decision's phase, what it blocks and its reversibility. */
    private static String restOf(Map<?, ?> q, String locale) {
        return isWaiver(q, text(q.get("id"))) ? gateOf(q, locale) : metaOf(q, locale);
    }

    private static String gateOf(Map<?, ?> q, String locale) {
        var gate = q.get("waiver_gate");
        if (gate == null) {
            gate = q.get("gate");
        }
        var gateStr = gate != null
                            ? Display.gate(locale, OutputSafety.stripControlSequences(gate.toString()))
                            : MessageCatalogue.format(locale, "operator.questions.gate_fallback", Map.of());
        return MessageCatalogue.format(locale, "operator.questions.waiver_prefix", Map.of()) + " " + gateStr;
    }

    private static String metaOf(Map<?, ?> q, String locale) {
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
        return String.join(Glyphs.SEP, metaParts);
    }

    private static void printDecision(PrintWriter out, Map<?, ?> q, String locale, Shown shown, Columns columns) {
        out.println(columns.row(shown.id(), shown.scope(), metaOf(q, locale)).stripTrailing());
        var recommendation = ConsoleNotice.reversibleRecommendation(JsonTree.asObject(q));
        if (recommendation == null) {
            out.println(columns.below("\"" + shown.title() + "\"" + shown.waiting()));
            return;
        }
        // The dialogue hides the recommendation of a costly decision behind a key, so the list names
        // only one that can be undone.
        out.println(columns.below("\"" + shown.title() + "\""));
        out.println(columns.below(MessageCatalogue.format(locale, "operator.questions.recommended",
                            Map.of("option", TerminalSanitizer.sanitizeLine(recommendation))) + shown.waiting()));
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

    /**
     * The scope of a decision in the words of the interface language: the kind's word of the
     * catalogue and the name, never the text the runtime serves as {@code subject}, which is English
     * ({@code 01-commands.adoc}: only names are the same in every language).
     *
     * @param q      the decision as served
     * @param locale the interface locale
     * @return the scope's cell
     */
    private static String scopeOf(Map<?, ?> q, String locale) {
        var subject = text(q.get("subject"));
        var scope = text(q.get("scope"));
        var plan = text(q.get("plan"));
        if (scope.isEmpty() && !plan.isEmpty()) {
            scope = "plan";
        }
        if ("setup".equals(scope) && q.get(KEY_PROJECT) != null) {
            return MessageCatalogue.format(locale, "operator.questions.scope.setup",
                                Map.of(KEY_PROJECT, text(q.get(KEY_PROJECT))));
        }
        var kindKey = "common.kind." + scope;
        if (scope.isEmpty() || !MessageCatalogue.hasKey(locale, kindKey)) {
            return subject.isEmpty() ? scope : subject;
        }
        String name;
        if ("plan".equals(scope) && !plan.isEmpty()) {
            name = plan;
        } else {
            name = subject.startsWith(scope + " ") ? subject.substring(scope.length() + 1) : subject;
        }
        var word = MessageCatalogue.format(locale, kindKey, Map.of());
        return name.isEmpty() ? word : word + " " + name;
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
        // The moment with its day: a bare clock time only for a question of today
        // (texts-and-languages.adoc, a moment).
        var raw = OutputSafety.stripControlSequences(deliveredAt.toString());
        String ws;
        try {
            ws = Display.time(locale, Instant.parse(raw.trim()), Display.TimeStyle.SHORT, clock);
        } catch (DateTimeParseException _) {
            ws = raw;
        }
        return ws.isEmpty() ? "" : "   " + MessageCatalogue.format(locale, "operator.questions.waiting_since",
                            Map.of("time", ws));
    }

    private static String text(@Nullable Object raw) {
        return raw != null ? OutputSafety.stripControlSequences(raw.toString()) : "";
    }
}
