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
import de.planmarshall.operator.overview.OverviewFormatting;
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

    private static final Map<String, String> CONSOLE_DESCRIPTIONS = Map.of(
                        "exit", "operator.console.verb.exit",
                        "help", "operator.console.verb.help",
                        "tui", "operator.console.verb.tui");
    private static final String PROJECT_ID = "project_id";
    private static final String DISPLAY_NAME = "display_name";
    private static final String HEADING_IDS = "operator.completion.heading.ids";
    private static final String PAGE_QUERY = "?page=";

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
            var active = activeSpec(root.getSubcommands().get(verb), preceding);
            var last = preceding.getLast();
            var option = active != null && last.startsWith("-") ? findOption(active, last) : null;
            if (option != null && option.arity().max() > 0 && !current.startsWith("-")) {
                addOptionValues(locale, last, option, found);
            } else {
                addAfterVerb(locale, verb, active, preceding, current, found);
            }
        }
        // JLine filters and typo-matches the candidates: returning the whole model lets its
        // CompletionMatcherImpl offer a correction for a mistyped verb.
        candidates.addAll(found.values());
    }

    private static @Nullable CommandLine activeSpec(@Nullable CommandLine verbSpec, List<String> preceding) {
        var current = verbSpec;
        int index = 1;
        while (index < preceding.size() && current != null) {
            var token = preceding.get(index);
            if (token.startsWith("-")) {
                index = skipOptionValues(current, token, index, preceding);
            } else {
                var sub = current.getSubcommands().get(token);
                if (sub != null) {
                    current = sub;
                }
                index++;
            }
        }
        return current;
    }

    private static int skipOptionValues(CommandLine spec, String token, int index, List<String> preceding) {
        var option = findOption(spec, token);
        int next = index + 1;
        if (option == null || option.arity().max() <= 0) {
            return next;
        }
        int skipped = 0;
        while (skipped < option.arity().max() && next < preceding.size()
                            && !preceding.get(next).startsWith("-")) {
            next++;
            skipped++;
        }
        return next;
    }

    private static @Nullable OptionSpec findOption(CommandLine spec, String name) {
        for (var option : spec.getCommandSpec().options()) {
            if (Arrays.asList(option.names()).contains(name)) {
                return option;
            }
        }
        return null;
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
            var description = CONSOLE_DESCRIPTIONS.containsKey(name)
                                ? MessageCatalogue.format(locale, CONSOLE_DESCRIPTIONS.get(name), Map.of())
                                : descriptionOf(root.getSubcommands().get(name));
            add(found, new Candidate(name, name, group, description, null, null, true));
        }
    }

    private void addAfterVerb(String locale, String verb, @Nullable CommandLine spec, List<String> preceding,
                        String current, Map<String, Candidate> found) {
        var group = heading(locale, "operator.completion.heading.subcommands", Map.of("verb", verb));
        if (spec != null) {
            for (var sub : spec.getSubcommands().values()) {
                var name = sub.getCommandName();
                add(found, new Candidate(name, name, group, descriptionOf(sub), null, null, true));
            }
            addSpecOptions(locale, spec, group, found);
        }
        if (!current.startsWith("-")) {
            addLiveIds(locale, verb, preceding, found);
        }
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

    private void addOptionValues(String locale, String optionName, OptionSpec option, Map<String, Candidate> found) {
        if ("--by".equals(optionName)) {
            add(found, new Candidate("plan", "plan", null,
                                MessageCatalogue.format(locale, "overview.view.by_plan.title", Map.of()), null, null,
                                true));
            add(found, new Candidate("epic", "epic", null,
                                MessageCatalogue.format(locale, "overview.view.by_epic.title", Map.of()), null, null,
                                true));
            return;
        }
        if ("--project".equals(optionName)) {
            addProjects(locale, found);
            return;
        }
        var values = option.completionCandidates();
        if (values != null) {
            for (var value : values) {
                add(found, new Candidate(value, value, null, optionDescription(locale, option), null, null, true));
            }
        }
    }

    private void addProjects(String locale, Map<String, Candidate> found) {
        for (var project : projects()) {
            var id = project.getOrDefault(PROJECT_ID, "");
            var description = TerminalSanitizer.sanitizeLine(project.getOrDefault(DISPLAY_NAME, id));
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
        var items = needsItems();
        var sharedIds = OverviewFormatting.sharedDecisionIds(items);
        for (var item : items) {
            addAnswerId(item, sharedIds, group, waiting, found);
        }
    }

    private static void addAnswerId(NeedsOperatorItem item, Set<String> sharedIds, String group, String waiting,
                        Map<String, Candidate> found) {
        if (item.kind() != NeedsOperatorKind.DECISION && item.kind() != NeedsOperatorKind.WAIVER) {
            return;
        }
        var alone = OverviewFormatting.printedId(item);
        if (alone.isBlank()) {
            return;
        }
        // An id that decisions of several scopes have is completed by the address of each; an item whose scope
        // cannot be read has none.
        var command = OverviewFormatting.needsItemCommand(item);
        var shared = sharedIds.contains(alone);
        if (shared && !"answer".equals(command.getFirst())) {
            return;
        }
        var id = shared ? command.getLast() : alone;
        var title = item.plan() != null && item.plan().title() != null ? item.plan().title() : "";
        var description = TerminalSanitizer.sanitizeLine(title.isBlank() ? waiting : title + Glyphs.SEP + waiting);
        add(found, new Candidate(id, id, group, description, null, null, true));
    }

    private void addPlanIds(String locale, String verb, Map<String, Candidate> found) {
        var group = idsHeading(locale, verb, "operator.completion.kind.plan");
        for (var plan : waitingFirstPlans()) {
            var id = plan.getOrDefault("id", "");
            if (!id.isBlank()) {
                var title = plan.getOrDefault("title", id);
                var state = Display.word(locale, "plan", plan.getOrDefault("state", ""));
                var description = TerminalSanitizer.sanitizeLine(title + Glyphs.SEP + state);
                add(found, new Candidate(id, id, group, description, null, null, true));
            }
        }
    }

    private void addEpicIds(String locale, String verb, Map<String, Candidate> found) {
        var group = idsHeading(locale, verb, "operator.completion.kind.epic");
        for (var epic : epics()) {
            var id = epic.getOrDefault("id", "");
            if (!id.isBlank()) {
                var description = TerminalSanitizer.sanitizeLine(epic.getOrDefault("title", id));
                add(found, new Candidate(id, id, group, description, null, null, true));
            }
        }
    }

    private void addReportIds(String locale, Map<String, Candidate> found) {
        var group = heading(locale, HEADING_IDS, Map.of("verb", "reports open", "kind",
                            MessageCatalogue.format(locale, "operator.completion.kind.report", Map.of())));
        for (var report : reports()) {
            var id = report.getOrDefault("id", "");
            if (!id.isBlank()) {
                var description = TerminalSanitizer.sanitizeLine(report.getOrDefault("subject", id));
                add(found, new Candidate(id, id, group, description, null, null, true));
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
        var items = new ArrayList<NeedsOperatorItem>();
        int pageNumber = 1;
        while (true) {
            try {
                var path = pageNumber <= 1 ? MachineApiPaths.NEEDS_OPERATOR
                                    : MachineApiPaths.NEEDS_OPERATOR + PAGE_QUERY + pageNumber;
                var response = context.runtime(false).send(HttpRequest.get(path));
                if (response.status() != 200) {
                    return items;
                }
                var page = NeedsOperatorPage.fromJson(response.bodyText());
                items.addAll(page.items());
                if (!page.hasOlder() || pageNumber >= page.totalPages()) {
                    return items;
                }
                pageNumber++;
            } catch (IOException _) {
                return items;
            }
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
        var state = new SearchState();
        try {
            boolean done = false;
            while (!done) {
                terminal.writer().print("\r" + Style.eraseLine() + prompt + query);
                terminal.writer().flush();
                int c = terminal.reader().read();
                if (c < 0 || c == 3 || c == 27) {
                    done = true;
                } else if (c == '\r' || c == '\n') {
                    if (state.line != null) {
                        replaceBuffer(state.line);
                    }
                    done = true;
                } else {
                    handleKey(c, query, state);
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

    private void handleKey(int c, StringBuilder query, SearchState state) {
        if (c == 127 || c == 8) {
            if (deleteLast(query)) {
                refreshNewest(query, state);
            }
        } else if (c == 18) {
            walkOlder(query, state);
        } else if (c >= 32) {
            query.append((char) c);
            refreshNewest(query, state);
        }
    }

    private static boolean deleteLast(StringBuilder query) {
        if (query.isEmpty()) {
            return false;
        }
        query.deleteCharAt(query.length() - 1);
        return true;
    }

    private void walkOlder(StringBuilder query, SearchState state) {
        // Ctrl+R walks to the older match before the selected one, keeping it for Enter.
        var history = reader.getHistory();
        if (history.isEmpty()) {
            return;
        }
        int start = state.index >= 0 ? state.index - 1 : history.last();
        var older = findBefore(query.toString(), start);
        if (older != null) {
            state.index = older.index();
            state.line = older.line();
        }
    }

    private void refreshNewest(StringBuilder query, SearchState state) {
        var newest = findBefore(query.toString(), reader.getHistory().last());
        state.index = newest != null ? newest.index() : -1;
        state.line = newest != null ? newest.line() : null;
    }

    private void replaceBuffer(String text) {
        var buffer = reader.getBuffer();
        buffer.clear();
        buffer.write(text);
    }

    private @Nullable HistoryHit findBefore(String query, int start) {
        var history = reader.getHistory();
        if (query.isEmpty() || history.isEmpty()) {
            return null;
        }
        for (int i = Math.min(start, history.last()); i >= history.first(); i--) {
            var entry = history.get(i);
            if (entry != null && entry.contains(query)) {
                return new HistoryHit(i, entry);
            }
        }
        return null;
    }

    private static final class SearchState {
        private int index = -1;
        private @Nullable String line;
    }

    private record HistoryHit(int index, String line) {
    }
}
