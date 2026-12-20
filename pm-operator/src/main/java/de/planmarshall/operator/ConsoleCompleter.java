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
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.jline.reader.Candidate;
import org.jline.reader.Completer;
import org.jline.reader.CompletingParsedLine;
import org.jline.reader.LineReader;
import org.jline.reader.ParsedLine;
import org.jline.reader.Widget;
import org.jline.reader.impl.CompletionMatcherImpl;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.MachineApiPaths;
import de.planmarshall.api.display.Display;
import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.overview.NeedsOperatorItem;
import de.planmarshall.api.overview.NeedsOperatorKind;
import de.planmarshall.api.overview.NeedsOperatorPage;
import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.Style;

import picocli.CommandLine;
import picocli.CommandLine.Model.OptionSpec;

/**
 * The console's completer of the agreed design: the candidates come from picocli's command model
 * (verbs, sub-verbs and options with their one-line descriptions), and where an id is expected
 * they come from the runtime with the item's title and state, the items that wait first, then
 * those that run, then the rest.
 */
final class ConsoleCompleter implements Completer {

    private static final Set<String> CONSOLE_ONLY = Set.of("exit", "help", "tui");
    private static final Map<String, String> CONSOLE_DESCRIPTIONS = Map.of(
                        "exit", "operator.console.verb.exit",
                        "help", "operator.console.verb.help",
                        "tui", "operator.console.verb.tui");
    private static final String PROJECT_ID = "project_id";
    private static final String DISPLAY_NAME = "display_name";
    private static final String HEADING_IDS = "operator.completion.heading.ids";

    private final OperatorContext context;
    private final CommandLine root;

    ConsoleCompleter(OperatorContext context) {
        this.context = Objects.requireNonNull(context, "context");
        var sink = new PrintWriter(new StringWriter());
        this.root = PmOperator.rootCommandLine(context, sink, sink);
    }

    /**
     * @return the picocli command line the candidates are built from
     */
    CommandLine model() {
        return root;
    }

    @Override
    public void complete(LineReader reader, ParsedLine line, List<Candidate> candidates) {
        var locale = context.clientEnvironment().locale();
        var buffer = line.line();
        var cursor = Math.clamp(line.cursor(), 0, buffer.length());
        var typed = buffer.substring(0, cursor);
        var preceding = new ArrayList<String>();
        var current = currentWord(typed, preceding);
        var found = new LinkedHashMap<String, Candidate>();
        if (preceding.isEmpty()) {
            addVerbs(locale, "", found);
        } else if ("help".equals(preceding.getFirst()) && preceding.size() == 1) {
            addVerbs(locale, "help", found);
        } else {
            var verb = normalizeVerb(preceding.getFirst());
            var spec = root.getSubcommands().get(verb);
            var valueOf = preceding.getLast();
            if ("--project".equals(valueOf) && !current.startsWith("-")) {
                addProjects(locale, found);
            } else if (spec != null && preceding.size() >= 2 && valueOf.startsWith("-")
                                && preceding.size() == 2) {
                addOptionValues(locale, spec, valueOf, found);
            } else {
                addAfterVerb(locale, verb, spec, preceding, current, found);
            }
        }
        var prefix = current.toLowerCase(Locale.ROOT);
        for (var candidate : found.values()) {
            if (candidate.value().toLowerCase(Locale.ROOT).startsWith(prefix)) {
                candidates.add(candidate);
            }
        }
    }

    private static String currentWord(String typed, List<String> preceding) {
        if (typed.isEmpty() || Character.isWhitespace(typed.charAt(typed.length() - 1))) {
            addTokens(typed, preceding);
            return "";
        }
        int start = typed.length();
        while (start > 0 && !Character.isWhitespace(typed.charAt(start - 1))) {
            start--;
        }
        addTokens(typed.substring(0, start), preceding);
        return typed.substring(start);
    }

    private static void addTokens(String text, List<String> tokens) {
        for (var token : text.trim().split("\\s+")) {
            if (!token.isEmpty()) {
                tokens.add(token);
            }
        }
    }

    private static String normalizeVerb(String verb) {
        if ("!".equals(verb)) {
            return "needs";
        }
        return "tui".equals(verb) ? "plans" : verb;
    }

    private void addVerbs(String locale, String verb, Map<String, Candidate> found) {
        var group = heading(locale, "operator.completion.heading.subcommands", Map.of("verb", verb));
        for (var name : OperatorVerbs.completer()) {
            var description = CONSOLE_ONLY.contains(name)
                                ? MessageCatalogue.format(locale, CONSOLE_DESCRIPTIONS.get(name), Map.of())
                                : descriptionOf(root.getSubcommands().get(name));
            add(found, new Candidate(name, name, group, description, null, null, true));
        }
    }

    private void addAfterVerb(String locale, String verb, @Nullable CommandLine spec, List<String> preceding,
                        String current, Map<String, Candidate> found) {
        var subcommands = spec != null ? spec.getSubcommands() : Map.<String, CommandLine>of();
        var group = heading(locale, "operator.completion.heading.subcommands", Map.of("verb", verb));
        if (subcommands.isEmpty()) {
            addSpecOptions(locale, spec, group, found);
        } else {
            addSubcommandCandidates(locale, spec, preceding, group, found);
        }
        if (!current.startsWith("-")) {
            addLiveIds(locale, verb, preceding, found);
        }
    }

    private void addSubcommandCandidates(String locale, @Nullable CommandLine spec, List<String> preceding,
                        String group, Map<String, Candidate> found) {
        var currentSpec = spec;
        for (int i = 1; i < preceding.size() && currentSpec != null; i++) {
            var next = currentSpec.getSubcommands().get(preceding.get(i));
            if (next == null) {
                break;
            }
            currentSpec = next;
        }
        if (currentSpec == null) {
            return;
        }
        for (var sub : currentSpec.getSubcommands().values()) {
            var name = sub.getCommandName();
            add(found, new Candidate(name, name, group, descriptionOf(sub), null, null, true));
        }
        addSpecOptions(locale, currentSpec, group, found);
    }

    private void addSpecOptions(String locale, @Nullable CommandLine spec, String group,
                        Map<String, Candidate> found) {
        if (spec == null) {
            return;
        }
        for (var option : spec.getCommandSpec().options()) {
            var description = optionDescription(locale, option);
            for (var name : option.names()) {
                add(found, new Candidate(name, name, group, description, null, null, true));
            }
        }
    }

    private static String optionDescription(String locale, OptionSpec option) {
        var key = option.descriptionKey();
        if (key != null && !key.isBlank() && MessageCatalogue.hasKey(locale, key)) {
            return MessageCatalogue.format(locale, key, Map.of());
        }
        var description = option.description();
        return description != null && description.length > 0 && description[0] != null ? description[0] : "";
    }

    private void addOptionValues(String locale, CommandLine spec, String optionName, Map<String, Candidate> found) {
        if ("--by".equals(optionName)) {
            add(found, new Candidate("plan", "plan", null,
                                MessageCatalogue.format(locale, "overview.view.by_plan.title", Map.of()), null, null,
                                true));
            add(found, new Candidate("epic", "epic", null,
                                MessageCatalogue.format(locale, "overview.view.by_epic.title", Map.of()), null, null,
                                true));
            return;
        }
        for (var option : spec.getCommandSpec().options()) {
            if (!Arrays.asList(option.names()).contains(optionName)) {
                continue;
            }
            var values = option.completionCandidates();
            if (values != null) {
                for (var value : values) {
                    add(found, new Candidate(value, value, null, optionDescription(locale, option), null, null, true));
                }
            }
        }
    }

    private void addProjects(String locale, Map<String, Candidate> found) {
        for (var project : projects()) {
            var id = project.getOrDefault(PROJECT_ID, "");
            var description = project.getOrDefault(DISPLAY_NAME, id);
            add(found, new Candidate(id, id, null, description, null, null, true));
        }
        add(found, new Candidate(".", ".", null,
                            MessageCatalogue.format(locale, "operator.completion.project.dot", Map.of()), null, null,
                            true));
        add(found, new Candidate("?", "?", null,
                            MessageCatalogue.format(locale, "operator.completion.project.choose", Map.of()), null, null,
                            true));
    }

    private void addLiveIds(String locale, String verb, List<String> preceding, Map<String, Candidate> found) {
        if ("answer".equals(verb) && preceding.size() == 1) {
            addAnswerIds(locale, verb, found);
        } else if ("plan".equals(verb) && (preceding.size() == 1
                            || (preceding.size() >= 2 && "resolve".equals(preceding.get(1))))) {
            addPlanIds(locale, verb, found);
        } else if ("epic".equals(verb) && preceding.size() == 1) {
            addEpicIds(locale, verb, found);
        } else if ("reports".equals(verb) && preceding.size() == 2 && "open".equals(preceding.get(1))) {
            addReportIds(locale, found);
        }
    }

    private void addAnswerIds(String locale, String verb, Map<String, Candidate> found) {
        var group = idsHeading(locale, verb, "operator.completion.kind.decision");
        var waiting = Display.word(locale, "plan", "waiting_for_you");
        for (var item : needsItems()) {
            addAnswerId(item, group, waiting, found);
        }
    }

    private static void addAnswerId(NeedsOperatorItem item, String group, String waiting,
                        Map<String, Candidate> found) {
        if (item.kind() != NeedsOperatorKind.DECISION && item.kind() != NeedsOperatorKind.WAIVER) {
            return;
        }
        var id = NeedsListSession.tailOf(item.link());
        if (id.isBlank()) {
            return;
        }
        var title = item.plan() != null && item.plan().title() != null ? item.plan().title() : "";
        var description = title.isBlank() ? waiting : title + Glyphs.SEP + waiting;
        add(found, new Candidate(id, id, group, description, null, null, true));
    }

    private void addPlanIds(String locale, String verb, Map<String, Candidate> found) {
        var group = idsHeading(locale, verb, "operator.completion.kind.plan");
        for (var plan : waitingFirstPlans()) {
            var id = plan.getOrDefault("id", "");
            if (!id.isBlank()) {
                var title = plan.getOrDefault("title", id);
                var state = Display.word(locale, "plan", plan.getOrDefault("state", ""));
                add(found, new Candidate(id, id, group, title + Glyphs.SEP + state, null, null, true));
            }
        }
    }

    private void addEpicIds(String locale, String verb, Map<String, Candidate> found) {
        var group = idsHeading(locale, verb, "operator.completion.kind.epic");
        for (var epic : epics()) {
            var id = epic.getOrDefault("id", "");
            if (!id.isBlank()) {
                add(found, new Candidate(id, id, group, epic.getOrDefault("title", id), null, null, true));
            }
        }
    }

    private void addReportIds(String locale, Map<String, Candidate> found) {
        var group = heading(locale, HEADING_IDS, Map.of("verb", "reports open", "kind",
                            MessageCatalogue.format(locale, "operator.completion.kind.report", Map.of())));
        for (var report : reports()) {
            var id = report.getOrDefault("id", "");
            if (!id.isBlank()) {
                add(found, new Candidate(id, id, group, report.getOrDefault("subject", id), null, null, true));
            }
        }
    }

    private static String idsHeading(String locale, String verb, String kindKey) {
        return heading(locale, HEADING_IDS, Map.of("verb", verb, "kind",
                            MessageCatalogue.format(locale, kindKey, Map.of())));
    }

    private static void add(Map<String, Candidate> found, Candidate candidate) {
        if (!candidate.value().isBlank()) {
            found.putIfAbsent(candidate.value(), candidate);
        }
    }

    private static String descriptionOf(@Nullable CommandLine command) {
        if (command == null) {
            return "";
        }
        var description = command.getCommandSpec().usageMessage().description();
        return description != null && description.length > 0 && description[0] != null ? description[0] : "";
    }

    private static String heading(String locale, String key, Map<String, String> params) {
        return MessageCatalogue.format(locale, key, params);
    }

    private List<Map<String, String>> waitingFirstPlans() {
        var plans = new ArrayList<Map<String, String>>();
        var waiting = new HashSet<String>();
        for (var item : needsItems()) {
            if (item.plan() != null) {
                waiting.add(item.plan().id());
            }
        }
        for (var plan : objects("/api/v1/plans", "plans")) {
            plans.add(plan);
        }
        plans.sort(Comparator.comparingInt(plan -> rank(plan, waiting)));
        return plans;
    }

    private static int rank(Map<String, String> plan, Set<String> waiting) {
        var id = plan.getOrDefault("id", "");
        var state = plan.getOrDefault("state", "");
        if (waiting.contains(id) || "waiting_for_you".equals(state) || "held".equals(state)) {
            return 0;
        }
        if ("running".equals(state) || "pausing".equals(state)) {
            return 1;
        }
        return 2;
    }

    private List<Map<String, String>> projects() {
        var projects = new ArrayList<Map<String, String>>();
        for (var item : objects("/api/v1/projects", "projects")) {
            var map = new LinkedHashMap<String, String>();
            map.put(PROJECT_ID, item.getOrDefault(PROJECT_ID, ""));
            map.put(DISPLAY_NAME, item.getOrDefault(DISPLAY_NAME, map.get(PROJECT_ID)));
            projects.add(map);
        }
        return projects;
    }

    private List<Map<String, String>> epics() {
        return objects("/api/v1/epics", "epics");
    }

    private List<Map<String, String>> reports() {
        return objects("/api/v1/reports", "items");
    }

    private List<Map<String, String>> objects(String path, String member) {
        var result = new ArrayList<Map<String, String>>();
        var body = readJson(path);
        if (body == null || !(body.get(member) instanceof List<?> list)) {
            return result;
        }
        for (var element : list) {
            var map = JsonTree.asObject(element);
            if (map == null) {
                continue;
            }
            var flat = new LinkedHashMap<String, String>();
            for (var entry : map.entrySet()) {
                if (entry.getValue() instanceof String text) {
                    flat.put(entry.getKey(), text);
                }
            }
            result.add(flat);
        }
        return result;
    }

    private @Nullable Map<String, Object> readJson(String path) {
        try {
            var response = context.runtime(false).send(HttpRequest.get(path));
            if (response.status() != 200) {
                return null;
            }
            return JsonTree.asObject(JsonTree.parse(response.body()));
        } catch (IOException _) {
            return null;
        }
    }

    private List<NeedsOperatorItem> needsItems() {
        try {
            var response = context.runtime(false).send(HttpRequest.get(MachineApiPaths.NEEDS_OPERATOR));
            if (response.status() != 200) {
                return List.of();
            }
            return NeedsOperatorPage.fromJson(response.bodyText()).items();
        } catch (IOException _) {
            return List.of();
        }
    }
}

/**
 * The console's completion matcher: JLine's own typo matching, with the typed word itself left out
 * of the menu, so a mistyped verb offers only the verbs the catalogue holds.
 */
final class ConsoleCompletionMatcher extends CompletionMatcherImpl {

    private String word = "";

    @Override
    public void compile(Map<LineReader.Option, Boolean> options, boolean prefix, CompletingParsedLine line,
                        boolean caseInsensitive, int errors, String originalGroupName) {
        this.word = Objects.requireNonNull(line, "line").word();
        super.compile(options, prefix, line, caseInsensitive, errors, originalGroupName);
    }

    @Override
    public List<Candidate> matches(List<Candidate> candidates) {
        Objects.requireNonNull(candidates, "candidates");
        return super.matches(candidates).stream()
                            .filter(candidate -> candidate.complete() || !word.equals(candidate.value()))
                            .toList();
    }
}

/**
 * The console's reverse history search: it shows the catalogue's own search label in the interface
 * language instead of JLine's hard-coded {@code bck-i-search:}, finds the most recent history entry
 * that contains the typed text, and {@code Ctrl+R} walks older matches.
 */
final class ConsoleHistorySearch implements Widget {

    /** The widget's name in the reader's widget table. */
    static final String NAME = "pm-history-search";

    private final OperatorContext context;
    private final LineReader reader;

    ConsoleHistorySearch(OperatorContext context, LineReader reader) {
        this.context = Objects.requireNonNull(context, "context");
        this.reader = Objects.requireNonNull(reader, "reader");
    }

    @Override
    public boolean apply() {
        var terminal = reader.getTerminal();
        var locale = context.clientEnvironment().locale();
        var prompt = MessageCatalogue.format(locale, "operator.console.history.search", Map.of());
        var query = new StringBuilder();
        var match = new String[]{null};
        try {
            boolean done = false;
            while (!done) {
                terminal.writer().print("\r" + Style.eraseLine() + prompt + query);
                terminal.writer().flush();
                int c = terminal.reader().read();
                if (c < 0 || c == 3 || c == 27) {
                    done = true;
                } else if (c == '\r' || c == '\n') {
                    if (match[0] != null) {
                        replaceBuffer(match[0]);
                    }
                    done = true;
                } else {
                    handleKey(c, query, match);
                }
            }
        } catch (IOException _) {
            // A reader failure leaves the line as it was.
        } finally {
            terminal.writer().print("\r" + Style.eraseLine());
            terminal.writer().flush();
        }
        reader.callWidget(LineReader.REDRAW_LINE);
        return true;
    }

    private void handleKey(int c, StringBuilder query, String[] match) {
        if (c == 127 || c == 8) {
            if (!query.isEmpty()) {
                query.deleteCharAt(query.length() - 1);
            }
        } else if (c == 18) {
            // Ctrl+R walks to the older match before the current one.
            var start = match[0] != null ? indexOf(match[0]) - 1 : reader.getHistory().size() - 1;
            var older = findBefore(query.toString(), start);
            if (older != null) {
                match[0] = older;
            }
        } else if (c >= 32) {
            query.append((char) c);
        }
        if (!query.isEmpty()) {
            match[0] = findBefore(query.toString(), reader.getHistory().size() - 1);
        }
    }

    private void replaceBuffer(String text) {
        var buffer = reader.getBuffer();
        buffer.clear();
        buffer.write(text);
    }

    private int indexOf(String line) {
        for (int i = reader.getHistory().size() - 1; i >= 0; i--) {
            if (line.equals(reader.getHistory().get(i))) {
                return i;
            }
        }
        return reader.getHistory().size() - 1;
    }

    private @Nullable String findBefore(String query, int start) {
        if (query.isEmpty()) {
            return null;
        }
        for (int i = Math.min(start, reader.getHistory().size() - 1); i >= 0; i--) {
            var entry = reader.getHistory().get(i);
            if (entry != null && entry.contains(query)) {
                return entry;
            }
        }
        return null;
    }
}
