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

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalInt;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.display.Display;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.source.git.LocalChangesPreview;
import de.planmarshall.api.start.EntryKind;
import de.planmarshall.api.start.EntryOpenRequest;
import de.planmarshall.api.start.EntryResource;
import de.planmarshall.api.start.RecipeParameter;
import de.planmarshall.api.start.RecipeRef;
import de.planmarshall.api.start.SourceKind;
import de.planmarshall.api.start.SourceKindOffer;
import de.planmarshall.api.start.SourceResource;
import de.planmarshall.api.start.SourceState;
import de.planmarshall.api.start.StartState;
import de.planmarshall.api.start.StartStateResource;
import de.planmarshall.operator.dialogue.ChoicePrompt;
import de.planmarshall.operator.dialogue.PromptWrap;
import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.Style;
import de.planmarshall.operator.tui.TuiLayout;

/**
 * The terminal client's starting dialogue (design <em>Terminal Client: Starting Work</em>): the
 * direct verbs {@code plan add}, {@code epic add}, and {@code recipe run} drive it. Every state the
 * server represents is rendered here; every answer the verb carries is applied before the operator
 * is asked, and a state without an answer stops a {@code --no-input} run with the state it needs.
 */
final class StartDialogue {

    /** The exit code of a verb stopped by {@code --no-input} at a state that needs the operator. */
    static final int EXIT_MISSING_INPUT = 3;
    private static final int EXIT_FAILURE = 1;
    private static final int EXIT_OK = 0;

    private static final String KEY_KIND = "kind";
    private static final String KEY_PROJECT = "project";
    private static final String KEY_REASON = "reason";
    private static final String KEY_TITLE = "title";
    private static final String KEY_TEXT = "text";
    private static final String KEY_REFERENCE = "reference";
    private static final String KEY_PATHS = "paths";
    private static final String KEY_BY_OTHERS = "by_others";
    private static final String KEY_PARAMETERS = "parameters";
    private static final String KEY_INDEX = "index";
    private static final String KEY_ORIGIN = "origin";
    private static final String KEY_STATE = "state";
    private static final String KEY_ENTRY = "entry";
    private static final String KEY_STATE_SOURCES = "start.sources";
    private static final String KEY_STATE_READY = "start.ready";
    private static final String KEY_STATE_RECIPE_PARAMETERS = "recipe.parameters";
    private static final String KEY_STATE_PROJECT = "start.project";
    private static final String KEY_STATE_ADOPT = "start-epic.adopt";
    private static final String KEY_STATE_ADOPT_FAILED = "start-epic.adopt-failed";
    private static final String KEY_DOCUMENTS = "start.source.documents";
    private static final String KEY_ADOPT_PROMPT = "start.adopt.prompt";
    private static final String KEY_CHAT = "operator.actions.key.chat";
    private static final String KEY_TRY_AGAIN = "operator.start.key.try_again";
    private static final String KEY_USE_ANYWAY = "operator.start.key.use_anyway";
    private static final String KEY_ACCEPT_UNTRUSTED = "operator.start.key.accept_untrusted";
    private static final String KEY_REMOVE = "operator.start.key.remove";
    private static final String INDENT = "  ";

    /** The columns the two line counts of a previewed file take beside its path. */
    private static final int COUNT_COLUMNS = 16;

    /** The width assumed for a terminal that names none. */
    private static final int DEFAULT_COLUMNS = 80;
    private static final String CHAT_DISABLED = "start.chat.disabled.";
    private static final String CHAT_PACK = "start.chat.";
    private static final String CHAT_OWN_GUARD = "start.chat.waits";
    private static final String KEY_BACK = "operator.key.back";
    private static final String KEY_FOLLOW = "operator.start.key.follow";
    private static final String KEY_NOT_NOW = "operator.start.key.not_now";
    private static final String LINK_BACK = "back";

    private final OperatorContext context;
    private final EntryKind kind;
    private final Map<String, String> environment;
    private final StartAnswers answers;
    private final StartApi api;
    private final StartPrompt prompt;
    private final StartRenderer renderer;
    private final Deque<SourceIntent> pending = new ArrayDeque<>();
    private final Map<String, String> parameterValues = new LinkedHashMap<>();

    private String project = "";
    private boolean fromWorkingDirectory;
    private boolean recipeMode;
    private boolean recipeSelected;
    private boolean adopted;
    private @Nullable String adoptedEpic;
    private @Nullable String titleOverride;
    private @Nullable String idOverride;
    /** Whether the last creation was refused and its ready step is still to be shown. */
    private boolean creationRefused;
    private @Nullable StartStateResource state;

    private StartDialogue(OperatorContext context, PrintWriter out, PrintWriter err, EntryKind kind,
                        StartAnswers answers) {
        this.context = Objects.requireNonNull(context, "context");
        this.kind = Objects.requireNonNull(kind, "kind");
        this.environment = Map.copyOf(context.environment());
        this.answers = Objects.requireNonNull(answers, "answers");
        this.api = new StartApi(Objects.requireNonNull(context, "context"));
        this.prompt = new StartPrompt(context, Objects.requireNonNull(out, "out"),
                            Objects.requireNonNull(err, "err"), context.clientEnvironment().locale(),
                            answers.noInput);
        this.renderer = new StartRenderer(prompt);
    }

    /**
     * Runs one starting verb. The refusals that end it with exit code {@code 1} — copy and move
     * together, an act the runtime refused, a refused start, and the project selector's own — go to
     * {@code err} ({@code 03-dialogues.adoc#refusals}); the dialogue itself goes to {@code out}. A
     * caller that shows one stream, a console or a view, passes the same writer twice.
     *
     * @param context the operator context
     * @param out     the verb's output
     * @param err     the verb's error output
     * @param kind    the kind of work
     * @param answers the answers the verb carries
     * @return the exit code
     * @throws IOException on transport failure
     */
    static int run(OperatorContext context, PrintWriter out, PrintWriter err, EntryKind kind,
                        StartAnswers answers) throws IOException {
        var dialogue = new StartDialogue(context, out, err, kind, answers);
        if (answers.copy && answers.move) {
            dialogue.prompt.refusalLine("start.documents.mode.conflict", Map.of());
            return EXIT_FAILURE;
        }
        if (answers.byOthers && answers.documents.stream().allMatch(String::isBlank)) {
            dialogue.prompt.refusalLine("start.documents.by_others_requires_documents", Map.of());
            return EXIT_FAILURE;
        }
        try {
            return dialogue.execute();
        } catch (StartPrompt.MissingInputException missing) {
            dialogue.printMissing(missing);
            return EXIT_MISSING_INPUT;
        } catch (StartPrompt.InterruptException interrupt) {
            return interrupt.leaveWith(out, dialogue.text("start.entry.left", Map.of()));
        } catch (StartPrompt.StartLeftException _) {
            dialogue.prompt.line("start.entry.left", Map.of());
            return EXIT_OK;
        } catch (StartApi.StartActException refused) {
            dialogue.prompt.refusalRaw(OutputSafety.stripControlSequences(
                                refused.message(dialogue.prompt.locale())));
            return EXIT_FAILURE;
        }
    }

    private int execute() throws IOException {
        var resolved = resolveProject();
        if (resolved == null) {
            return chooseProject();
        }
        project = resolved;
        return start();
    }

    /**
     * Lists the projects as {@code --project ?} does when none can be resolved, and starts in the one
     * the operator chooses. A run that may not ask stops with the state it needs; a project is never
     * made up.
     *
     * @return the exit code
     * @throws IOException on transport failure
     */
    private int chooseProject() throws IOException {
        if (!prompt.asks()) {
            StartPrompt.missing(KEY_STATE_PROJECT, text("operator.projects.select.title", Map.of()), null);
        }
        var selection = ProjectSelector.rewrite(context, prompt.out(), prompt.err(),
                            new String[]{"--project", "?"}, prompt.reader());
        if (!selection.proceed()) {
            return selection.exitCode();
        }
        project = selection.args().get(1);
        return start();
    }

    private int start() throws IOException {
        prepareAnswers();
        try {
            state = answers.entryId != null ? api.fetch(answers.entryId) : openEntry();
            if (kind == EntryKind.PLAN) {
                recipeMode = answers.recipeCommand || (answers.recipeKey != null && !answers.recipeKey.isBlank());
                if (!recipeMode && stateOf(state) == StartState.RECIPE) {
                    state = act("sources", Map.of());
                }
            }
            return loop();
        } catch (StartApi.AnswerNotUnderstoodException _) {
            return notUnderstood();
        }
    }

    /**
     * @param answer the state the runtime answered
     * @return the state it names, or {@code null} for one this client does not know, which is told as an
     *         answer not understood
     */
    private static @Nullable StartState stateOf(StartStateResource answer) {
        return StartState.fromWireOrNull(answer.operator().stateId());
    }

    private StartStateResource openEntry() throws IOException {
        var request = new EntryOpenRequest(kind, answers.description, answers.title,
                            kind.epic() ? null : answers.recipeKey, null);
        return api.open(project, request);
    }

    private int loop() throws IOException {
        while (true) {
            var current = Objects.requireNonNull(state, KEY_STATE);
            var reached = stateOf(current);
            if (reached == null) {
                return notUnderstood();
            }
            var exit = step(reached, current);
            if (exit.isPresent()) {
                return exit.getAsInt();
            }
        }
    }

    /**
     * Takes the step the entry stands at.
     *
     * @return the exit code where the dialogue ends with it, empty where it goes on
     */
    private OptionalInt step(StartState reached, StartStateResource current) throws IOException {
        switch (reached) {
            case CHOOSE, SOURCES, EPIC_SOURCES -> sources();
            case READY, EPIC_READY -> {
                return ready();
            }
            case COMMITTED, EPIC_COMMITTED -> {
                if (adopted) {
                    followAdopted();
                    return OptionalInt.of(EXIT_OK);
                }
                return OptionalInt.of(committed(current));
            }
            case RECIPE, RECIPE_CHOOSE -> recipeChoice();
            case RECIPE_PARAMETERS -> recipeParameters();
            case RECIPE_CREATE, RECIPE_STEP_CREATE -> {
                return create();
            }
            case EPIC_ADOPT -> {
                return adoption();
            }
            case EPIC_ADOPT_FAILED -> adoptionFailed();
            case REFUSED, EPIC_REFUSED -> {
                renderer.refused(Objects.requireNonNull(current.refusal(), "refusal"));
                return OptionalInt.of(EXIT_FAILURE);
            }
            default -> throw new IllegalStateException("unknown start state: " + reached);
        }
        return OptionalInt.empty();
    }

    // ---------------------------------------------------------------------------------------------
    // Sources

    private void sources() throws IOException {
        var entry = entry();
        var documentsChecking = entry.sources().stream()
                            .filter(source -> source.kind() == SourceKind.DOCUMENTS
                                                && source.state() == SourceState.CHECKING)
                            .findFirst().orElse(null);
        if (documentsChecking != null) {
            documentsMode();
            return;
        }
        var pendingSource = entry.sources().stream()
                            .filter(source -> source.state() == SourceState.FAILED
                                                || ((source.state() == SourceState.FLAGGED
                                                || source.state() == SourceState.UNSCREENED)
                                                && source.disposition() == null))
                            .findFirst().orElse(null);
        if (pendingSource != null) {
            resolvePending(pendingSource);
            return;
        }
        if (!pending.isEmpty()) {
            addPending(pending.poll());
            return;
        }
        if (recipeMode && !recipeSelected) {
            state = act("recipe", Map.of());
            return;
        }
        if (!prompt.asks()) {
            renderer.sources(state, 1, totalSteps(), project, fromWorkingDirectory);
            if (entry.canContinue()) {
                continueToReady();
                return;
            }
            StartPrompt.missing(KEY_STATE_SOURCES, text("start.need.source", Map.of()),
                                entry.entryId());
            return;
        }
        renderer.sources(state, 1, totalSteps(), project, fromWorkingDirectory);
        var row = renderer.sourcesPrompt(entry, offersBack());
        handleSourceKey(prompt.askRaw(wrapped(row), KEY_STATE_SOURCES, row, entry.entryId()));
    }

    private void handleSourceKey(String answer) throws IOException {
        var entry = entry();
        if (answer.isEmpty()) {
            if (entry.canContinue()) {
                continueToReady();
            } else {
                // Enter continues only a list that can continue; otherwise it is answered, not ignored.
                unoffered(answer, sourceKeys(entry));
            }
            return;
        }
        if (leaves(answer)) {
            throw new StartPrompt.StartLeftException();
        }
        if ("?".equals(answer)) {
            prompt.line("start.help.sources", Map.of());
            return;
        }
        var key = answer.toLowerCase(Locale.ROOT);
        var sourceKind = kindOfKey(key);
        if (sourceKind != null && offered(sourceKind)) {
            addOfKind(sourceKind);
        } else if (!otherSourceKey(entry, key)) {
            // A kind the list does not offer, x without a source, and any other input change nothing.
            notOffered(answer, sourceKeys(entry));
        }
    }

    private void addOfKind(SourceKind sourceKind) throws IOException {
        switch (sourceKind) {
            case DESCRIPTION -> addDescription();
            case DOCUMENTS -> addDocument();
            case ISSUE -> addExternal(SourceKind.ISSUE, "start.issue.field");
            case LESSON -> addLesson();
            case LOCAL_CHANGES -> addLocalChanges();
            case PULL_REQUEST -> addExternal(SourceKind.PULL_REQUEST, "start.pr.field");
        }
    }

    /**
     * Shows the changed files with their line counts and adds them on {@code Enter}
     * ({@code 18-starting.adoc#local-changes}); {@code n} leaves them out, and nothing is recorded.
     * A checkout without changes, and a landing that does not commit them, are said and add nothing.
     */
    private void addLocalChanges() throws IOException {
        final LocalChangesPreview preview;
        try {
            preview = api.previewLocalChanges(entry().projectId());
        } catch (OperatorRefusedException refused) {
            // The sources chosen so far stay; the refusal ends this one alone.
            prompt.refusalRaw(OutputSafety.stripControlSequences(refused.message(prompt.locale())));
            return;
        }
        if (preview.changedFiles().isEmpty()) {
            prompt.line(Style.Role.ATTENTION, "start.cause.no_local_changes", Map.of());
            return;
        }
        if (!preview.eligible()) {
            var landing = preview.landing();
            prompt.line(Style.Role.ATTENTION, "start.sources.local_changes_landing", Map.of("landing",
                                landing == null ? "" : SettingNames.value(prompt.locale(), "landing", landing)));
            return;
        }
        printPreview(preview);
        var no = renderer.key(KEY_NOT_NOW);
        var question = text("start.local_changes.question", Map.of("key", no));
        while (true) {
            var answer = prompt.askRaw(INDENT + question, KEY_STATE_SOURCES, question, entry().entryId());
            if (answer.isEmpty()) {
                addSource(new SourceIntent(SourceKind.LOCAL_CHANGES, null));
                return;
            }
            if (no.equalsIgnoreCase(answer)) {
                return;
            }
            if (leaves(answer)) {
                throw new StartPrompt.StartLeftException();
            }
            if ("?".equals(answer)) {
                prompt.line("start.local_changes.explain", Map.of());
            } else {
                notOffered(answer, "Enter, " + no + ", ?, " + leaveKey());
            }
        }
    }

    /** Adds a source the call named; what {@code --local-changes} adds is printed first. */
    private void addPending(SourceIntent intent) throws IOException {
        if (intent.kind() == SourceKind.LOCAL_CHANGES && offered(intent.kind())) {
            previewGiven();
        }
        addSource(intent);
    }

    /** Prints what {@code --local-changes} adds; the argument itself is the confirmation. */
    private void previewGiven() throws IOException {
        final LocalChangesPreview preview;
        try {
            preview = api.previewLocalChanges(entry().projectId());
        } catch (IOException _) {
            // A preview that cannot be read changes nothing: adding the source has its own refusal.
            return;
        }
        if (preview.eligible() && !preview.changedFiles().isEmpty()) {
            printPreview(preview);
        }
    }

    private void printPreview(LocalChangesPreview preview) {
        prompt.raw(INDENT + prompt.paint(Style.Role.PLACE, text("start.local_changes.preview", Map.of(
                            KEY_PROJECT, OutputSafety.stripControlSequences(entry().projectId()), "branch",
                            OutputSafety.stripControlSequences(Objects.requireNonNullElse(preview.branch(), "HEAD"))))));
        int columns = prompt.reader().getTerminal().getColumns();
        int room = (columns > 0 ? columns : DEFAULT_COLUMNS) - 2 * INDENT.length() - COUNT_COLUMNS;
        var paths = preview.changedFiles().stream()
                            .map(file -> TuiLayout.truncatePath(OutputSafety.stripControlSequences(file.path()), room))
                            .toList();
        int width = paths.stream().mapToInt(TuiLayout::displayWidth).max().orElse(0);
        for (int index = 0; index < paths.size(); index++) {
            var file = preview.changedFiles().get(index);
            var path = paths.get(index);
            prompt.raw(INDENT + INDENT + path + " ".repeat(width - TuiLayout.displayWidth(path))
                                + String.format(Locale.ROOT, " %7s %7s", "+" + file.additions(),
                                Glyphs.MINUS + file.deletions()));
        }
    }

    /**
     * Takes a key of the sources prompt that names no kind: the chat, back or removing a source,
     * each only where the prompt offers it.
     *
     * @return whether the key was one of them
     */
    private boolean otherSourceKey(EntryResource entry, String key) throws IOException {
        if (renderer.key(KEY_CHAT).equals(key) && entry.recipe() == null) {
            openChat();
            return true;
        }
        if (renderer.key(KEY_BACK).equals(key) && offersBack()) {
            // Back from the sources of a recipe leaves the recipe: it is chosen again, as from its parameters.
            recipeSelected = false;
            state = act(LINK_BACK, Map.of());
            return true;
        }
        if (renderer.key(StartRenderer.KEY_REMOVE_ONE).equals(key) && !entry.sources().isEmpty()) {
            removeSource();
            return true;
        }
        return false;
    }

    /**
     * Wraps the sources prompt between its keys at the terminal's width, each further row indented
     * like the first.
     */
    private String wrapped(String row) {
        return PromptWrap.indented(row, prompt.reader().getTerminal().getColumns(), INDENT);
    }

    /**
     * @return whether the entry's links carry {@code back} in the state shown: the sources of a plan
     *         with no source stored do, an epic's and those of a follow-up, which starts with one, do not
     */
    private boolean offersBack() {
        return state.link(LINK_BACK) != null;
    }

    private @Nullable SourceKind kindOfKey(String key) {
        for (var sourceKind : SourceKind.values()) {
            if (renderer.keyOf(sourceKind).equals(key)) {
                return sourceKind;
            }
        }
        return null;
    }

    private String sourceKeys(EntryResource entry) {
        var keys = new ArrayList<String>();
        entry.kindOffers().stream().filter(SourceKindOffer::available)
                            .forEach(offer -> keys.add(renderer.keyOf(offer.kind())));
        if (entry.chatAvailable()) {
            keys.add(renderer.key(KEY_CHAT));
        }
        if (!entry.sources().isEmpty()) {
            keys.add(renderer.key(StartRenderer.KEY_REMOVE_ONE));
        }
        if (offersBack()) {
            keys.add(renderer.key(KEY_BACK));
        }
        keys.add(leaveKey());
        keys.add("?");
        return String.join(", ", keys);
    }

    private void addDescription() throws IOException {
        prompt.raw(text("start.source.description", Map.of()) + " " + text("start.description.ends", Map.of()));
        var text = new StringBuilder();
        while (true) {
            var line = prompt.askRaw("", KEY_STATE_SOURCES, text("start.source.description", Map.of()),
                                entry().entryId());
            if (line.isEmpty()) {
                break;
            }
            if (!text.isEmpty()) {
                text.append('\n');
            }
            text.append(line);
        }
        addSource(new SourceIntent(SourceKind.DESCRIPTION, text.toString()));
    }

    private void addDocument() throws IOException {
        var path = prompt.askRaw(text(KEY_DOCUMENTS, Map.of()), KEY_STATE_SOURCES,
                            text(KEY_DOCUMENTS, Map.of()), entry().entryId());
        if (path.isEmpty()) {
            return;
        }
        addSource(new SourceIntent(SourceKind.DOCUMENTS, path, answers.byOthers || askByOthers()));
    }

    /**
     * Asks the check the pick carries: {@code o} marks the documents of this run as written by
     * others, Enter adds them unmarked (design <em>Starting Work</em>, Documents).
     *
     * @return {@code true} if the operator marked the documents they just picked
     */
    private boolean askByOthers() {
        if (!prompt.asks()) {
            return false;
        }
        var option = text("start.documents.by_others_option", Map.of());
        while (true) {
            var answer = prompt.askRaw(option, KEY_STATE_SOURCES, option, entry().entryId());
            if (answer.isEmpty()) {
                return false;
            }
            if ("o".equalsIgnoreCase(answer)) {
                return true;
            }
            if (leaves(answer)) {
                throw new StartPrompt.StartLeftException();
            }
            notOffered(answer, "o, " + leaveKey());
        }
    }

    private void addExternal(SourceKind sourceKind, String questionKey) throws IOException {
        var value = prompt.askRaw(text(questionKey, Map.of()), KEY_STATE_SOURCES,
                            text(questionKey, Map.of()), entry().entryId());
        if (!value.isEmpty()) {
            addSource(new SourceIntent(sourceKind, value));
        }
    }

    /**
     * The lesson source: the unclaimed lessons of the project, numbered and newest first, and the
     * number of one adds it (design <em>Starting Work</em>, a lesson). A run that asks nothing has
     * no list to choose from and names its lesson with {@code --lesson}.
     */
    private void addLesson() throws IOException {
        if (!prompt.asks()) {
            addExternal(SourceKind.LESSON, "start.source.lesson");
            return;
        }
        // The lessons are those of the project the entry belongs to, which a resumed entry names itself.
        var owner = entry().projectId();
        var lessons = api.unclaimedLessons(owner);
        if (lessons.isEmpty()) {
            prompt.line(Style.Role.MUTED, "start.sources.no_lessons", Map.of());
            return;
        }
        prompt.raw(INDENT + text("start.lesson.list", Map.of(KEY_PROJECT, OutputSafety.stripControlSequences(owner))));
        for (var index = 0; index < lessons.size(); index++) {
            var lesson = lessons.get(index);
            var age = text("start.lesson.age", Map.of("age",
                                Display.duration(prompt.locale(), lesson.recordedAt(), context.clock())));
            prompt.raw(INDENT + INDENT + text("start.lesson.row", Map.of("number", index + 1,
                                KEY_TITLE, TerminalSanitizer.sanitizeLine(lesson.title()), "age", age)));
        }
        var back = renderer.key(KEY_BACK);
        while (true) {
            var answer = prompt.askRaw("", KEY_STATE_SOURCES, text("start.source.lesson", Map.of()),
                                entry().entryId());
            if (answer.isEmpty() || back.equals(answer.toLowerCase(Locale.ROOT))) {
                return;
            }
            if (leaves(answer)) {
                throw new StartPrompt.StartLeftException();
            }
            var chosen = indexIn(answer, lessons.size());
            if (chosen > 0) {
                addSource(new SourceIntent(SourceKind.LESSON, lessons.get(chosen - 1).lessonId()));
                return;
            }
            notOffered(answer, (lessons.size() == 1 ? "1" : "1-" + lessons.size()) + ", " + back + ", " + leaveKey());
        }
    }

    private void documentsMode() throws IOException {
        var mode = answers.documentsMode();
        if (mode == null) {
            if (!prompt.asks()) {
                mode = "copy";
            } else {
                mode = askDocumentsMode();
            }
        }
        state = act("documents_mode:" + mode, Map.of());
    }

    private String askDocumentsMode() {
        while (true) {
            var answer = prompt.askRaw(text("start.documents.mode.prompt", Map.of()), KEY_STATE_SOURCES,
                                text(KEY_DOCUMENTS, Map.of()), entry().entryId());
            // Enter takes the preselected copy; 1, 2 and a are the keys the prompt shows.
            switch (answer.toLowerCase(Locale.ROOT)) {
                case "", "1" -> {
                    return "copy";
                }
                case "2" -> {
                    return "move";
                }
                case "a" -> {
                    return "copy_always";
                }
                default -> {
                    if (leaves(answer)) {
                        throw new StartPrompt.StartLeftException();
                    }
                    notOffered(answer, "1-2, a, " + leaveKey());
                }
            }
        }
    }

    private void resolvePending(SourceResource source) throws IOException {
        renderer.sourceLine(source);
        var acts = pendingActs(source);
        var keys = acts.stream().map(renderer::key).toList();
        var options = pendingOptions(acts);
        if (!prompt.asks()) {
            StartPrompt.missing(KEY_STATE_SOURCES, options, entry().entryId());
            return;
        }
        var answer = prompt.askRaw(options, KEY_STATE_SOURCES, options, entry().entryId());
        var key = answer.toLowerCase(Locale.ROOT);
        if (!keys.contains(key)) {
            if (leaves(answer)) {
                throw new StartPrompt.StartLeftException();
            }
            // Only the keys this source's state shows are offered; the source is shown again.
            unoffered(answer, String.join(", ", keys) + ", " + leaveKey());
            return;
        }
        var retry = renderer.key(KEY_TRY_AGAIN);
        var remove = renderer.key(KEY_REMOVE);
        if (retry.equals(key)) {
            state = act("retry:" + source.sourceId(), Map.of());
        } else if (remove.equals(key)) {
            state = act("remove:" + source.sourceId(), Map.of());
        } else {
            var reason = prompt.askReason(KEY_STATE_SOURCES, text("start.source.reason", Map.of()),
                                entry().entryId());
            state = act("accept:" + source.sourceId(), Map.of(KEY_REASON, reason));
        }
    }

    /**
     * The acts a source that waits for the operator offers, each named by the catalogue key of its
     * mnemonic: a failed or unscreened one tries again only where it names a cause that allows it, as
     * the runtime retries no other, a flagged one is used anyway, an unscreened one accepted as
     * untrusted, and every one can be removed.
     */
    private static List<String> pendingActs(SourceResource source) {
        var acts = new ArrayList<String>();
        if (source.state() == SourceState.FLAGGED) {
            acts.add(KEY_USE_ANYWAY);
        } else {
            var failure = source.failure();
            if (failure != null && failure.retryable()) {
                acts.add(KEY_TRY_AGAIN);
            }
            if (source.state() == SourceState.UNSCREENED) {
                acts.add(KEY_ACCEPT_UNTRUSTED);
            }
        }
        acts.add(KEY_REMOVE);
        return acts;
    }

    private String pendingOptions(List<String> acts) {
        var options = new ArrayList<String>();
        for (var act : acts) {
            options.add(text(switch (act) {
                case KEY_TRY_AGAIN -> "start.source.try_again";
                case KEY_USE_ANYWAY -> "start.source.use_anyway";
                case KEY_ACCEPT_UNTRUSTED -> "start.source.accept_untrusted";
                default -> "start.source.remove_option";
            }, Map.of("key", renderer.key(act))));
        }
        return String.join("   ", options);
    }

    private void removeSource() throws IOException {
        var sources = entry().sources();
        while (true) {
            var answer = prompt.askRaw(text("start.sources.remove_which",
                                Map.of("count", sources.size())), KEY_STATE_SOURCES,
                                text("start.sources.remove_one", Map.of()), entry().entryId());
            if (answer.isEmpty()) {
                // Enter names no source: the list is shown again with nothing removed.
                return;
            }
            if (leaves(answer)) {
                throw new StartPrompt.StartLeftException();
            }
            var index = indexIn(answer, sources.size());
            if (index > 0) {
                state = act("remove:" + sources.get(index - 1).sourceId(), Map.of());
                return;
            }
            notOffered(answer, range(sources.size()) + ", " + leaveKey());
        }
    }

    private void addSource(SourceIntent intent) throws IOException {
        var offer = offer(intent.kind());
        if (offer == null || !offer.available()) {
            var reasonKey = offer != null ? offer.reasonKey() : null;
            if (reasonKey != null) {
                prompt.raw(text(reasonKey, offer.reasonArgs()));
            }
            return;
        }
        var body = new LinkedHashMap<String, Object>();
        var link = intent.kind() == SourceKind.DOCUMENTS ? "pick"
                            : "add_" + intent.kind().wireValue();
        switch (intent.kind()) {
            case DESCRIPTION -> body.put(KEY_TEXT, intent.value() != null ? intent.value() : "");
            case DOCUMENTS -> body.put(KEY_PATHS,
                                List.of(intent.value() != null ? intent.value() : ""));
            case ISSUE, LESSON, PULL_REQUEST -> body.put(KEY_REFERENCE,
                                intent.value() != null ? intent.value() : "");
            default -> {
                // no body
            }
        }
        if (intent.byOthers()) {
            body.put(KEY_BY_OTHERS, true);
        }
        state = act(link, body);
    }

    private void continueToReady() throws IOException {
        state = act("start", Map.of());
    }

    // ---------------------------------------------------------------------------------------------
    // Ready

    /**
     * @return the exit code when the dialogue is done, empty while it goes on
     */
    private OptionalInt ready() throws IOException {
        if (!pending.isEmpty()) {
            addPending(pending.poll());
            return OptionalInt.empty();
        }
        var entry = entry();
        if (creationRefused) {
            // What was typed while the refused creation ran answers no step the operator has not seen.
            TypedAhead.discard(prompt.reader().getTerminal());
            creationRefused = false;
        }
        renderer.ready(state, 2, totalSteps(), typedTitle(), typedId());
        if (!prompt.asks()) {
            return create();
        }
        var answer = prompt.askRaw(text("start.ready.prompt", Map.of(KEY_KIND, kind.wireValue())),
                            KEY_STATE_READY, text("start.ready.prompt", Map.of(KEY_KIND, kind.wireValue())),
                            entry.entryId());
        if (answer.isEmpty()) {
            return create();
        }
        if ("e".equalsIgnoreCase(answer)) {
            editReady(entry);
            return OptionalInt.empty();
        }
        if (leaves(answer)) {
            throw new StartPrompt.StartLeftException();
        }
        // The ready step offers Enter, e and ?; anything else changes nothing and is asked again.
        unoffered(answer, "e, " + leaveKey() + ", ?");
        return OptionalInt.empty();
    }

    private void editReady(EntryResource entry) {
        var title = prompt.askRaw(text("start.ready.title_row", Map.of(KEY_TITLE, "",
                            KEY_ORIGIN, text("start.ready.title_origin", Map.of()))), KEY_STATE_READY,
                            text("start.ready.title_row", Map.of(KEY_TITLE, "",
                                                KEY_ORIGIN, text("start.ready.title_origin", Map.of()))),
                            entry.entryId());
        if (!title.isEmpty()) {
            titleOverride = title;
        }
        var ready = state.ready();
        if (ready != null && ready.idEditable()) {
            var typed = typedId();
            var row = typed != null ? text("start.ready.id_typed", Map.of("id", typed))
                                : text("start.ready.id_row", Map.of("id", ready.planId(),
                                KEY_ORIGIN, text("start.ready.id_origin_free", Map.of())));
            var id = prompt.askRaw(row, KEY_STATE_READY, row, entry.entryId());
            if (!id.isEmpty()) {
                idOverride = id;
            }
        }
    }

    /**
     * @return the title typed at the ready step or given with the verb, or {@code null} for the proposed one
     */
    private @Nullable String typedTitle() {
        return typed(titleOverride != null ? titleOverride : answers.title);
    }

    /**
     * @return the id typed at the ready step or given with the verb, or {@code null} for the proposed one
     */
    private @Nullable String typedId() {
        return typed(idOverride != null ? idOverride : answers.id);
    }

    private static @Nullable String typed(@Nullable String value) {
        return value != null && !value.isBlank() ? value : null;
    }

    /**
     * Creates the work. Only the committed state of the entry's kind is a start; the ready state with
     * a refusal says that nothing was created, and the operator stands at the ready step again.
     *
     * @return the exit code when the dialogue is done, empty while it goes on
     */
    private OptionalInt create() throws IOException {
        var body = new LinkedHashMap<String, Object>();
        var title = typedTitle();
        var id = typedId();
        if (title != null) {
            body.put(KEY_TITLE, title);
        }
        if (id != null) {
            body.put(kind.epic() ? StartStateResource.ARG_EPIC_SLUG : StartStateResource.ARG_PLAN_SLUG, id);
        }
        var answer = api.act(entry().entryId(), "create", body);
        var refusal = answer.commitRefused();
        if (refusal == null) {
            return OptionalInt.of(committed(answer));
        }
        if (!prompt.asks()) {
            prompt.refusalLine("start.create.failed", Map.of("name", renderer.nameOf(answer),
                                "cause", renderer.cause(refusal)));
            return OptionalInt.of(EXIT_FAILURE);
        }
        renderer.commitRefused(refusal);
        creationRefused = true;
        if (refusal.reason().refusesId()) {
            idOverride = null;
            answers.id = null;
        }
        state = answer;
        return OptionalInt.empty();
    }

    /**
     * Announces the work of a committed entry and offers the ways on.
     *
     * @param answer the state the runtime answered
     * @return the exit code: a state that is not the committed one of this kind, or one that names no
     *         work, is never announced as a start
     */
    private int committed(StartStateResource answer) throws IOException {
        var created = answer.entry();
        var name = created != null ? created.planId() : null;
        if (stateOf(answer) != StartState.committedOf(kind) || name == null || name.isBlank()) {
            return notUnderstood();
        }
        prompt.line(Style.Role.DONE, "start.started.console_title",
                            Map.of("name", OutputSafety.stripControlSequences(name)));
        if (kind.epic()) {
            decompose(name);
        }
        followOrBack(name);
        return EXIT_OK;
    }

    private int notUnderstood() {
        prompt.refusalLine("start.create.unknown_answer", Map.of(KEY_KIND, kind.wireValue()));
        return EXIT_FAILURE;
    }

    /** Asks for the cut of the started epic. Leaving it leaves the cut, never the start, which is done. */
    private void decompose(String epic) throws IOException {
        try {
            new EpicDecompositionDialogue(api, prompt, project, epic, answers.instruction).run();
        } catch (StartPrompt.InterruptException interrupt) {
            // The cut said itself that its draft is kept; an interrupt leaves with its exit code.
            throw interrupt;
        } catch (StartPrompt.StartLeftException _) {
            prompt.line("start.decomposition.left_kept", Map.of("epic", OutputSafety.stripControlSequences(epic)));
        }
    }

    /**
     * Offers the two ways on after a start ({@code 18-starting.adoc}): the plan's or the epic's own
     * view, or the project's actions in the explorer. {@code Enter}, the leave key, {@code Ctrl+C}
     * and the end of the input leave without another word, because the work has started.
     *
     * @param name the id of the work that started
     */
    private void followOrBack(String name) throws IOException {
        var follow = renderer.key(KEY_FOLLOW);
        var back = renderer.key(KEY_BACK);
        var row = text("start.started.next", Map.of("follow", follow, "back", back));
        while (prompt.asks()) {
            var answer = askAfterStart(INDENT + INDENT + row);
            if (answer == null || answer.isEmpty()) {
                return;
            }
            if (follow.equalsIgnoreCase(answer)) {
                open(kind.wireValue(), name);
                return;
            }
            if (back.equalsIgnoreCase(answer)) {
                open(KEY_PROJECT, project);
                return;
            }
            unoffered(answer, follow + ", " + back + ", ?");
        }
    }

    /** Offers an adopted epic's view on {@code Enter} ({@code 18-starting.adoc}). */
    private void followAdopted() throws IOException {
        while (prompt.asks()) {
            var answer = askAfterStart(text("start.adopt.follow", Map.of()));
            if (answer == null) {
                return;
            }
            if (answer.isEmpty()) {
                open(EntryKind.EPIC.wireValue(), Objects.requireNonNull(adoptedEpic, "adoptedEpic"));
                return;
            }
            unoffered(answer, "Enter, " + leaveKey() + ", ?");
        }
    }

    /**
     * @param question the rendered question
     * @return the answer, or {@code null} when the operator left: nothing is open any more
     */
    private @Nullable String askAfterStart(String question) {
        try {
            var answer = prompt.askRaw(question, "start.committed", question, null);
            return leaves(answer) ? null : answer;
        } catch (StartPrompt.StartLeftException _) {
            return null;
        }
    }

    private void open(String target, String id) throws IOException {
        ActionSupport.open(context, prompt.out(), new WorkChatDialogue.OpenTarget(target, id, null));
    }

    // ---------------------------------------------------------------------------------------------
    // Recipes

    private void recipeChoice() throws IOException {
        // The state carries the recipes the entry accepts; the machine's list holds recipes the
        // project does not offer, which the entry would refuse to choose.
        var recipes = state.recipes();
        if (recipes.isEmpty()) {
            prompt.line("start.recipe.empty", Map.of(KEY_PROJECT, project));
            throw new StartPrompt.StartLeftException();
        }
        var key = answers.recipeKey;
        if (key == null || key.isBlank()) {
            if (!prompt.asks()) {
                StartPrompt.missing(state.state().wireValue(), text("start.recipe.choose.title", Map.of()),
                                    entry().entryId());
            }
            renderer.recipes(recipes);
            var answer = prompt.askRaw(text("start.source.prompt", Map.of()), state.state().wireValue(),
                                text("start.recipe.choose.title", Map.of()), entry().entryId());
            if (leaves(answer)) {
                throw new StartPrompt.StartLeftException();
            }
            key = recipeKeyAt(recipes, answer);
            if (key == null) {
                // An answer that names no recipe of the list chooses nothing; the list is shown again.
                unoffered(answer, range(recipes.size()) + ", " + leaveKey());
                return;
            }
        }
        state = act("choose:" + key, Map.of());
        if (answers.recipeKey != null && answers.recipeKey.equals(key)) {
            answers.recipeKey = null;
        }
        recipeSelected = true;
    }

    private @Nullable String recipeKeyAt(List<RecipeRef> recipes, String answer) {
        try {
            var index = Integer.parseInt(answer);
            return index >= 1 && index <= recipes.size() ? recipes.get(index - 1).key() : null;
        } catch (NumberFormatException _) {
            return recipes.stream().filter(recipe -> recipe.key().equals(answer)).map(RecipeRef::key)
                                .findFirst().orElse(null);
        }
    }

    private void recipeParameters() throws IOException {
        var entry = entry();
        var recipe = entry.recipe();
        if (recipe == null) {
            state = act("back", Map.of());
            return;
        }
        var parameters = resolvedParameters(recipe);
        renderer.parameters(recipe, parameters);
        if (parameters.stream().anyMatch(parameter -> !parameter.available())) {
            answerUnavailableParameter(entry);
            return;
        }
        if (prompt.asks() && !askParameters(entry, recipe, parameters)) {
            return;
        }
        var body = new LinkedHashMap<String, Object>();
        var values = new LinkedHashMap<String, Object>();
        for (var parameter : parameters) {
            var value = parameterValues.getOrDefault(parameter.name(),
                                parameter.value() != null ? parameter.value() : "");
            values.put(parameter.name(), value);
        }
        body.put(KEY_PARAMETERS, values);
        state = act("set", body);
    }

    /** Only b and q remain while a parameter has no option. */
    private void answerUnavailableParameter(EntryResource entry) throws IOException {
        var answer = prompt.askRaw(text("start.source.prompt", Map.of()), KEY_STATE_RECIPE_PARAMETERS,
                            text("start.recipe.no_option", Map.of("parameter", "", KEY_REASON, "")),
                            entry.entryId());
        if ("b".equalsIgnoreCase(answer)) {
            recipeSelected = false;
            state = act("back", Map.of());
            return;
        }
        if (leaves(answer)) {
            throw new StartPrompt.StartLeftException();
        }
        unoffered(answer, "b, " + leaveKey());
    }

    /**
     * Asks which parameter to change.
     *
     * @return {@code true} when the parameters are to be set now, {@code false} when the answer went
     *         back or named no parameter, so the state is shown again
     */
    private boolean askParameters(EntryResource entry, RecipeRef recipe, List<RecipeParameter> parameters)
                        throws IOException {
        var answer = prompt.askRaw(text("start.recipe.set", Map.of("range",
                            "1-" + parameters.size())), KEY_STATE_RECIPE_PARAMETERS,
                            text("start.recipe.parameters.title", Map.of("recipe", recipe.key())),
                            entry.entryId());
        if ("b".equalsIgnoreCase(answer)) {
            recipeSelected = false;
            state = act("back", Map.of());
            return false;
        }
        if (leaves(answer)) {
            throw new StartPrompt.StartLeftException();
        }
        if (!answer.isEmpty() && !changeParameter(parameters, answer)) {
            // An answer that names no parameter sends nothing; the parameters are shown again.
            unoffered(answer, range(parameters.size()) + ", b, " + leaveKey() + ", ?");
            return false;
        }
        return true;
    }

    private List<RecipeParameter> resolvedParameters(RecipeRef recipe) {
        var parameters = new ArrayList<RecipeParameter>();
        for (var parameter : recipe.parameters()) {
            var value = parameterValues.getOrDefault(parameter.name(), parameter.value());
            parameters.add(new RecipeParameter(parameter.name(), value, parameter.options(),
                                parameter.proposed(), parameter.available(), parameter.reason()));
        }
        return parameters;
    }

    /**
     * Applies {@code n=value} or asks the value of parameter {@code n}.
     *
     * @return {@code false} if the answer names no parameter of the list
     */
    private boolean changeParameter(List<RecipeParameter> parameters, String answer) {
        var separator = answer.indexOf('=');
        if (separator > 0) {
            var index = indexIn(answer.substring(0, separator).trim(), parameters.size());
            if (index == 0) {
                return false;
            }
            parameterValues.put(parameters.get(index - 1).name(), answer.substring(separator + 1).trim());
            return true;
        }
        var index = indexIn(answer, parameters.size());
        if (index == 0) {
            return false;
        }
        var parameter = parameters.get(index - 1);
        var value = prompt.askRaw(text("start.recipe.param_plain", Map.of(KEY_INDEX, index,
                            "name", parameter.name(), "value", parameter.value() != null
                                                ? parameter.value() : "")),
                            KEY_STATE_RECIPE_PARAMETERS, text("start.recipe.parameters.title", Map.of()),
                            entry().entryId());
        if (!value.isEmpty()) {
            parameterValues.put(parameter.name(), value);
        }
        return true;
    }

    // ---------------------------------------------------------------------------------------------
    // Epic adoption

    /**
     * @return the exit code after an answer that is none of an adoption, empty where the dialogue goes on
     */
    private OptionalInt adoption() throws IOException {
        var entry = entry();
        if (answers.adopt != null && !answers.adopt.isBlank()) {
            return adopt(answers.adopt);
        }
        if (!prompt.asks()) {
            StartPrompt.missing(KEY_STATE_ADOPT, text(KEY_ADOPT_PROMPT, Map.of()), entry.entryId());
            return OptionalInt.empty();
        }
        renderer.adoption(entry);
        var answer = prompt.askRaw(text(KEY_ADOPT_PROMPT, Map.of()), KEY_STATE_ADOPT,
                            text(KEY_ADOPT_PROMPT, Map.of()), entry.entryId());
        if ("n".equalsIgnoreCase(answer)) {
            state = act("new", Map.of());
            return OptionalInt.empty();
        }
        if (leaves(answer)) {
            throw new StartPrompt.StartLeftException();
        }
        var index = indexIn(answer, entry.adoptableEpics().size());
        if (index > 0) {
            return adopt(entry.adoptableEpics().get(index - 1).epicId());
        }
        // An answer that names no epic of the offer adopts nothing; the offer is shown again.
        unoffered(answer, range(entry.adoptableEpics().size()) + ", n, " + leaveKey() + ", ?");
        return OptionalInt.empty();
    }

    private OptionalInt adopt(String epicId) throws IOException {
        var entryId = entry().entryId();
        try {
            state = api.act(entryId, "adopt:" + epicId, Map.of());
        } catch (StartApi.StartActException _) {
            answers.adopt = null;
            state = api.fetch(entryId);
            return OptionalInt.empty();
        }
        var reached = stateOf(state);
        if (reached == StartState.EPIC_ADOPT_FAILED) {
            // The runtime adopted nothing; the state it answered says why, and the loop shows it.
            answers.adopt = null;
            return OptionalInt.empty();
        }
        if (reached != StartState.EPIC_COMMITTED) {
            // Going on from another state would act on it, and create an epic nobody asked for.
            return OptionalInt.of(notUnderstood());
        }
        prompt.line(Style.Role.DONE, "start.adopt.done", Map.of("epic", OutputSafety.stripControlSequences(epicId)));
        adopted = true;
        adoptedEpic = epicId;
        return OptionalInt.empty();
    }

    private void adoptionFailed() throws IOException {
        var failure = Objects.requireNonNull(state.adoptionFailure(), "adoption failure");
        renderer.adoptionFailure(failure);
        if (!prompt.asks()) {
            StartPrompt.missing(KEY_STATE_ADOPT_FAILED, text("start.adopt.failed.retry", Map.of()),
                                entry().entryId());
            return;
        }
        var answer = prompt.askRaw(text(KEY_ADOPT_PROMPT, Map.of()), KEY_STATE_ADOPT_FAILED,
                            text("start.adopt.failed.retry", Map.of()), entry().entryId());
        switch (answer.toLowerCase(Locale.ROOT)) {
            case "t" -> {
                answers.adopt = null;
                state = act("retry", Map.of());
            }
            case "b" -> {
                answers.adopt = null;
                state = act("back", Map.of());
            }
            case "x" -> {
                state = act("abandon", Map.of());
                prompt.line(Style.Role.DANGER, "start.entry.abandoned", Map.of());
                throw new StartPrompt.StartLeftException();
            }
            default -> {
                if (leaves(answer)) {
                    throw new StartPrompt.StartLeftException();
                }
                // the cause is shown again with the keys it offers
                unoffered(answer, "t, b, x, " + leaveKey());
            }
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Chat

    /**
     * Says why the chat is not offered. The runtime names the reason as one of the specification's
     * closed codes ({@code role_undefined}, {@code role_unqualified}, {@code no_planning_role}),
     * bare or as a key of the start's pack, or as the key of the start's own guard
     * ({@code start.chat.waits}); each has a sentence in the catalogue. A reason this client does not know gets a neutral sentence: the raw code is the
     * runtime's and is never printed.
     */
    private String chatReason(@Nullable String disabled) {
        if (disabled == null || disabled.isBlank()) {
            return "";
        }
        var args = Map.of(KEY_KIND, kind.wireValue());
        if (CHAT_OWN_GUARD.equals(disabled)) {
            return text(disabled, args);
        }
        // A runtime that names the code as a key of the start's pack means the same closed code.
        var code = disabled.startsWith(CHAT_PACK) ? disabled.substring(CHAT_PACK.length()) : disabled;
        var coded = CHAT_DISABLED + code;
        return text(MessageCatalogue.hasKey(prompt.locale(), coded) ? coded : CHAT_DISABLED + "unknown", args);
    }

    private void openChat() throws IOException {
        var entry = entry();
        if (!entry.chatAvailable()) {
            prompt.line(Style.Role.ATTENTION, "start.chat.waits_title",
                                Map.of(KEY_REASON, chatReason(entry.chatDisabledReason())));
            return;
        }
        // The chat is the entry's own chat resource (Starting Work, Chatting About the Request): it is
        // opened on the entry's chat route, and a refusal is said and leaves the sources as they are.
        var entryId = entry.entryId();
        var displaySubject = text("start.chat.subject", Map.of(KEY_KIND, kind.wireValue(), KEY_PROJECT, project));
        var carrierSubject = text("start.chat.subject.dative",
                            Map.of(KEY_KIND, kind.wireValue(), KEY_PROJECT, project));
        try {
            WorkChatDialogue.run(context, prompt, KEY_ENTRY, entryId, displaySubject, carrierSubject, false);
        } catch (OperatorRefusedException refused) {
            prompt.raw(OutputSafety.stripControlSequences(refused.message(prompt.locale())));
        }
        state = api.fetch(entryId);
    }

    // ---------------------------------------------------------------------------------------------
    // Answers, project, and helpers

    private void prepareAnswers() {
        if (StartAnswers.STDIN.equals(answers.description)) {
            answers.description = readStandardInput();
        }
        if (answers.description != null && !answers.description.isBlank()) {
            pending.add(new SourceIntent(SourceKind.DESCRIPTION, answers.description));
        }
        answers.documents.forEach(path -> pending.add(
                            new SourceIntent(SourceKind.DOCUMENTS, path, answers.byOthers)));
        answers.issues.forEach(issue -> pending.add(new SourceIntent(SourceKind.ISSUE, issue)));
        if (answers.lesson != null) {
            pending.add(new SourceIntent(SourceKind.LESSON, answers.lesson));
        }
        if (answers.localChanges) {
            pending.add(new SourceIntent(SourceKind.LOCAL_CHANGES, null));
        }
        if (answers.pullRequest != null) {
            pending.add(new SourceIntent(SourceKind.PULL_REQUEST, answers.pullRequest));
        }
        answers.parameters.forEach(parameterValues::put);
    }

    /**
     * @return the project the verb names, the configured one, the one the working directory names, or
     *         the only one enrolled; {@code null} when none of them resolves
     * @throws IOException on transport failure
     */
    private @Nullable String resolveProject() throws IOException {
        if (answers.project != null && !answers.project.isBlank() && !".".equals(answers.project)) {
            return answers.project;
        }
        var configured = environment.get("PM_PROJECT");
        if (configured != null && !configured.isBlank()) {
            return configured;
        }
        var ids = api.projects();
        var directory = Path.of("").toAbsolutePath().getFileName();
        var name = directory != null ? directory.toString() : "";
        var exact = ids.stream().filter(id -> id.equalsIgnoreCase(name)).findFirst().orElse(null);
        if (exact != null) {
            fromWorkingDirectory = true;
            return exact;
        }
        var prefix = ids.stream().filter(id -> name.toLowerCase(Locale.ROOT)
                            .startsWith(id.toLowerCase(Locale.ROOT))).findFirst().orElse(null);
        if (prefix != null) {
            fromWorkingDirectory = true;
            return prefix;
        }
        if (ids.size() == 1) {
            return ids.getFirst();
        }
        return null;
    }

    private StartStateResource act(String linkId, Map<String, Object> body) throws IOException {
        return api.act(entry().entryId(), linkId, body);
    }

    private EntryResource entry() {
        return Objects.requireNonNull(state.entry(), KEY_ENTRY);
    }

    private boolean offered(SourceKind sourceKind) {
        return entry().kindOffers().stream()
                            .anyMatch(offer -> offer.kind() == sourceKind && offer.available());
    }

    private @Nullable SourceKindOffer offer(SourceKind sourceKind) {
        return entry().kindOffers().stream().filter(offer -> offer.kind() == sourceKind)
                            .findFirst().orElse(null);
    }

    private boolean leaves(String answer) {
        return ChoicePrompt.isLeave(prompt.locale(), answer);
    }

    private String leaveKey() {
        return prompt.locale().toLowerCase(Locale.ROOT).startsWith("de") ? "v" : "q";
    }

    /**
     * Answers an input the prompt does not offer: Enter where the prompt has no primary link, {@code ?}
     * where the state has nothing more to explain, and any other input with the keys it offers
     * (design <em>Dialogues</em>, links as keys). Nothing is sent.
     */
    private void unoffered(String answer, String offered) {
        if (answer.isEmpty()) {
            prompt.line(Style.Role.ATTENTION, "operator.dialogue.enter_no_default", Map.of());
        } else if ("?".equals(answer)) {
            prompt.line(Style.Role.MUTED, "operator.dialogue.no_explanation", Map.of());
        } else {
            notOffered(answer, offered);
        }
    }

    private void notOffered(String answer, String offered) {
        prompt.line(Style.Role.ATTENTION, "operator.dialogue.not_offered",
                            Map.of("input", TerminalSanitizer.sanitizeLine(answer),
                                                "offered", offered));
    }

    /**
     * @return the 1-based index the answer names within {@code 1..size}, or {@code 0} if it names none
     */
    private static int indexIn(String answer, int size) {
        try {
            var index = Integer.parseInt(answer.trim());
            return index >= 1 && index <= size ? index : 0;
        } catch (NumberFormatException _) {
            return 0;
        }
    }

    private static String range(int size) {
        return size == 1 ? "1" : "1-" + size;
    }

    private int totalSteps() {
        return kind.epic() ? 3 : 2;
    }

    private void printMissing(StartPrompt.MissingInputException missing) {
        prompt.line(Style.Role.ATTENTION, "start.no_input.need", Map.of(
                            KEY_STATE, missing.state(),
                            "need", missing.need()));
        if (missing.entryId() != null) {
            prompt.raw(JsonTree.write(Map.of(
                                KEY_STATE, missing.state(),
                                "need", missing.need(),
                                KEY_ENTRY, missing.entryId())));
        }
    }

    private static String readStandardInput() {
        try (var reader = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8))) {
            var text = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                if (!text.isEmpty()) {
                    text.append('\n');
                }
                text.append(line);
            }
            return text.toString().strip();
        } catch (IOException e) {
            throw new IllegalStateException("cannot read standard input: " + e.getMessage(), e);
        }
    }

    private String text(String key, Map<String, ?> args) {
        return MessageCatalogue.format(prompt.locale(), Objects.requireNonNull(key, "key"),
                            Objects.requireNonNull(args, "args"));
    }

    /**
     * One source the verb carries, applied in the order the command line names them. A document
     * carries the mark of documents written by others on its pick.
     */
    private record SourceIntent(SourceKind kind, @Nullable String value, boolean byOthers) {

        SourceIntent(SourceKind kind, @Nullable String value) {
            this(kind, value, false);
        }
    }
}
