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
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.display.Display;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.source.git.LocalChangesPreview;
import de.planmarshall.api.start.CommitRefusal;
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
import de.planmarshall.operator.dialogue.PromptKeys;
import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.Style;
import de.planmarshall.operator.tui.TuiLayout;

import picocli.CommandLine.Model.CommandSpec;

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
    private static final String FOLLOW_KEY = "start.started.follow";
    /** What Enter does at a field that already holds a value. */
    private static final String ENTER_KEEP = "operator.dialogue.enter_keep";
    private static final String RECIPE_PARAM = "recipe";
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
    private static final String KEY_EDIT = "operator.key.edit";
    private static final String KEY_START_NEW = "operator.start.key.start_new";
    private static final String KEY_ABANDON = "operator.start.key.abandon";
    private static final String TEXT_BACK = "start.sources.back";
    private static final String TEXT_TRY_AGAIN = "start.source.try_again";
    private static final String TEXT_DESCRIPTION = "start.source.description";

    /** The key that marks the documents of this run as written by others. */
    private static final String BY_OTHERS = "o";

    /** The key that copies the documents of this run and of every later one. */
    private static final String COPY_ALWAYS = "a";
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
    /**
     * The free id the runtime proposed after refusing a taken one, with the title it was refused
     * under: it is sent as the id while the ready step still shows it under that title.
     */
    private @Nullable String freeIdProposed;
    private @Nullable String freeIdTitle;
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
     * Refuses what the options of a starting verb contradict each other in: copy and move together, and
     * documents of others without a document. The verb calls it before it checks the operator, because
     * the line itself shows it ({@code 01-commands.adoc#exit-codes}).
     *
     * @param context     the operator context
     * @param spec        the starting verb
     * @param copyAndMove whether the line carries both ways to take the documents
     * @param byOthers    whether the documents are said to be written by others
     * @param documents   every list of documents the verb takes
     * @throws picocli.CommandLine.ParameterException the usage error of the contradiction
     */
    @SafeVarargs
    static void refuseContradiction(OperatorContext context, CommandSpec spec, boolean copyAndMove, boolean byOthers,
                        List<String>... documents) {
        if (copyAndMove) {
            throw Usage.refuse(spec, context.locale(), "start.documents.mode.conflict", Map.of());
        }
        if (byOthers && Stream.of(documents).flatMap(List::stream).allMatch(String::isBlank)) {
            throw Usage.refuse(spec, context.locale(), "start.documents.by_others_requires_documents", Map.of());
        }
    }

    /**
     * Runs one starting verb, whose line has passed {@link #refuseContradiction}. The refusals that end it
     * with exit code {@code 1} — an act the runtime refused, a refused start, and the project selector's
     * own — go to the verb's error output ({@code 03-dialogues.adoc#refusals}); the dialogue itself goes to
     * its output.
     *
     * @param context the operator context
     * @param spec    the starting verb, whose output and error output the dialogue writes to
     * @param kind    the kind of work
     * @param answers the answers the verb carries
     * @return the exit code
     * @throws IOException on transport failure
     */
    static int run(OperatorContext context, CommandSpec spec, EntryKind kind, StartAnswers answers)
                        throws IOException {
        var out = spec.commandLine().getOut();
        var err = spec.commandLine().getErr();
        var dialogue = new StartDialogue(context, out, err, kind, answers);
        try {
            return dialogue.execute();
        } catch (StartPrompt.MissingInputException missing) {
            dialogue.printMissing(missing);
            return EXIT_MISSING_INPUT;
        } catch (StartPrompt.StartLeftException left) {
            return left.leaveWith(out, dialogue.text("start.entry.left", Map.of()));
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
            StartPrompt.missing(KEY_STATE_PROJECT, "--project <project_id>", null);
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
                return OptionalInt.of(afterCommit(current));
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
            default -> throw new IllegalStateException(text("start.state_unknown",
                                Map.of(KEY_STATE, OutputSafety.stripControlSequences(String.valueOf(reached)))));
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
        // A flagged or unscreened source waits until it is accepted, as the runtime lets Continue pass
        // for no other disposition of it.
        var pendingSource = entry.sources().stream()
                            .filter(source -> source.state() == SourceState.FAILED
                                                || ((source.state() == SourceState.FLAGGED
                                                || source.state() == SourceState.UNSCREENED)
                                                && source.blocksContinue()))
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
            state = act(RECIPE_PARAM, Map.of());
            return;
        }
        if (!prompt.asks()) {
            renderer.sources(state, 1, totalSteps(), project, fromWorkingDirectory);
            if (entry.canContinue()) {
                continueToReady();
                return;
            }
            StartPrompt.missing(KEY_STATE_SOURCES, sourceOptions(entry),
                                entry.entryId());
            return;
        }
        renderer.sources(state, 1, totalSteps(), project, fromWorkingDirectory);
        if (!entry.chatAvailable() && entry.recipe() == null && entry.chatDisabledReason() != null) {
            prompt.line(Style.Role.MUTED, "start.chat.waits_title",
                                Map.of(KEY_REASON, chatReason(entry.chatDisabledReason())));
        }
        takeSourceKey(entry, prompt.askKeys(sourceKeys(entry), KEY_STATE_SOURCES, sourceOptions(entry),
                            entry.entryId(), text("start.help.sources", Map.of("leave", ChoicePrompt.leaveKey(prompt.locale())))));
    }

    /**
     * @param entry the entry
     * @return the arguments of the verb that name a source, for the kinds the entry offers
     */
    private static String sourceOptions(EntryResource entry) {
        return entry.kindOffers().stream().filter(SourceKindOffer::available)
                            .map(offer -> switch (offer.kind()) {
                                case DESCRIPTION -> "--description <text>";
                                case DOCUMENTS -> "--document <path>";
                                case ISSUE -> "--issue <issue>";
                                case LESSON -> "--lesson <lesson_id>";
                                case LOCAL_CHANGES -> "--local-changes";
                                case PULL_REQUEST -> "--pull-request <pull_request>";
                            }).collect(Collectors.joining("|"));
    }

    /**
     * The keys of the sources prompt: Enter where the list can continue, the kinds the entry takes, and the
     * chat, removing a source and back, each only where the state offers it.
     */
    private PromptKeys sourceKeys(EntryResource entry) {
        var keys = PromptKeys.of(prompt.locale());
        if (entry.canContinue()) {
            keys.enter(text("start.sources.continue", Map.of()));
        }
        entry.kindOffers().stream().filter(SourceKindOffer::available)
                            .forEach(offer -> keys.key(renderer.keyOf(offer.kind()), renderer.kindLabel(offer.kind())));
        if (entry.chatAvailable()) {
            keys.key(renderer.key(KEY_CHAT), text("start.sources.chat", Map.of()));
        }
        if (!entry.sources().isEmpty()) {
            keys.key(renderer.key(StartRenderer.KEY_REMOVE_ONE), text("start.sources.remove_one", Map.of()));
        }
        if (offersBack()) {
            keys.key(renderer.key(KEY_BACK), text(TEXT_BACK, Map.of()));
        }
        return keys;
    }

    private void takeSourceKey(EntryResource entry, String key) throws IOException {
        var sourceKind = kindOfKey(key);
        if (PromptKeys.BY_ENTER.equals(key)) {
            continueToReady();
        } else if (sourceKind != null && offered(sourceKind)) {
            addOfKind(sourceKind);
        } else if (renderer.key(KEY_CHAT).equals(key) && entry.chatAvailable()) {
            openChat();
        } else if (renderer.key(StartRenderer.KEY_REMOVE_ONE).equals(key)) {
            removeSource();
        } else {
            // Back from the sources of a recipe leaves the recipe: it is chosen again, as from its parameters.
            recipeSelected = false;
            state = act(LINK_BACK, Map.of());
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
        var keys = PromptKeys.of(prompt.locale()).enter(text("start.local_changes.add", Map.of()))
                            .key(renderer.key(KEY_NOT_NOW), text("start.source.not_now", Map.of()));
        var answer = prompt.askKeys(keys, KEY_STATE_SOURCES, text("start.local_changes.add", Map.of()),
                            entry().entryId(), text("start.local_changes.explain", Map.of()));
        if (PromptKeys.BY_ENTER.equals(answer)) {
            addSource(new SourceIntent(SourceKind.LOCAL_CHANGES, null));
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

    private void addDescription() throws IOException {
        prompt.raw(text(TEXT_DESCRIPTION, Map.of()) + " " + text("start.description.ends", Map.of()));
        var text = new StringBuilder();
        while (true) {
            // The first line is a field with its keys; behind it every line is text, a single letter too.
            var line = text.isEmpty()
                                ? prompt.askField(text(TEXT_DESCRIPTION, Map.of()), KEY_STATE_SOURCES,
                                text(TEXT_DESCRIPTION, Map.of()), entry().entryId(), null)
                                : prompt.askRaw("", KEY_STATE_SOURCES, text(TEXT_DESCRIPTION, Map.of()),
                                entry().entryId());
            if (line.isEmpty()) {
                break;
            }
            if (!text.isEmpty()) {
                text.append('\n');
            }
            text.append(line);
        }
        if (!text.isEmpty()) {
            addSource(new SourceIntent(SourceKind.DESCRIPTION, text.toString()));
        }
    }

    private void addDocument() throws IOException {
        var path = prompt.askField(text(KEY_DOCUMENTS, Map.of()), KEY_STATE_SOURCES,
                            "--document <path>", entry().entryId(), null);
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
        var keys = PromptKeys.of(prompt.locale()).enter(text("start.documents.add", Map.of()))
                            .key(BY_OTHERS, text("start.documents.by_others_option", Map.of()));
        return BY_OTHERS.equals(prompt.askKeys(keys, KEY_STATE_SOURCES, text(KEY_DOCUMENTS, Map.of()),
                            entry().entryId(), null));
    }

    private void addExternal(SourceKind sourceKind, String questionKey) throws IOException {
        var value = prompt.askField(text(questionKey, Map.of()), KEY_STATE_SOURCES,
                            text(questionKey, Map.of()), entry().entryId(), null);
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
        var keys = PromptKeys.of(prompt.locale()).numbers(lessons.size(), text("start.sources.add_one", Map.of()))
                            .key(renderer.key(KEY_BACK), text(TEXT_BACK, Map.of()));
        var chosen = indexIn(prompt.askKeys(keys, KEY_STATE_SOURCES, text("start.source.lesson", Map.of()),
                            entry().entryId(), null), lessons.size());
        if (chosen > 0) {
            addSource(new SourceIntent(SourceKind.LESSON, lessons.get(chosen - 1).lessonId()));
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
        prompt.raw(Style.Role.PLACE, text("start.documents.mode.title", Map.of()));
        prompt.raw(INDENT + "1) " + text("start.documents.mode.copy", Map.of()) + " " + Glyphs.ARROW_LEFT);
        prompt.raw(INDENT + "2) " + text("start.documents.mode.move", Map.of()));
        prompt.raw(INDENT + COPY_ALWAYS + ") " + text("start.documents.mode.always", Map.of()));
        var keys = PromptKeys.of(prompt.locale()).enter(text("start.documents.mode.copy_short", Map.of())).numbers(2)
                            .shownAbove(COPY_ALWAYS);
        return switch (prompt.askKeys(keys, KEY_STATE_SOURCES, text(KEY_DOCUMENTS, Map.of()), entry().entryId(), null)) {
            case "2" -> "move";
            case COPY_ALWAYS -> "copy_always";
            default -> "copy";
        };
    }

    private void resolvePending(SourceResource source) throws IOException {
        renderer.sourceLine(source);
        var keys = PromptKeys.of(prompt.locale());
        for (var act : pendingActs(source)) {
            keys.key(renderer.key(act), text(pendingLabel(act), Map.of()));
        }
        var key = prompt.askKeys(keys, KEY_STATE_SOURCES, renderer.kindLabel(source.kind()), entry().entryId(), null);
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

    private static String pendingLabel(String act) {
        return switch (act) {
            case KEY_TRY_AGAIN -> TEXT_TRY_AGAIN;
            case KEY_USE_ANYWAY -> "start.source.use_anyway";
            case KEY_ACCEPT_UNTRUSTED -> "start.source.accept_untrusted";
            default -> "start.source.remove_option";
        };
    }

    private void removeSource() throws IOException {
        var sources = entry().sources();
        var which = text("start.sources.remove_which", Map.of());
        prompt.raw(Style.Role.PLACE, which);
        for (var index = 0; index < sources.size(); index++) {
            var source = sources.get(index);
            prompt.raw(INDENT + (index + 1) + ") " + renderer.kindLabel(source.kind()) + "  "
                                + OutputSafety.stripControlSequences(Objects.requireNonNullElse(source.title(), source.reference())));
        }
        var keys = PromptKeys.of(prompt.locale()).numbers(sources.size(), text("start.source.remove_option", Map.of()))
                            .key(renderer.key(KEY_BACK), text(TEXT_BACK, Map.of()));
        var index = indexIn(prompt.askKeys(keys, KEY_STATE_SOURCES, which, entry().entryId(), null), sources.size());
        if (index > 0) {
            state = act("remove:" + sources.get(index - 1).sourceId(), Map.of());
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
        var start = startAct(entry);
        var keys = PromptKeys.of(prompt.locale()).enter(start)
                            .key(renderer.key(KEY_EDIT), text("start.ready.edit", Map.of()));
        var answer = prompt.askKeys(keys, KEY_STATE_READY, start, entry.entryId(),
                            text("start.ready.explain", Map.of(KEY_KIND, kind.wireValue(), "edit", renderer.key(KEY_EDIT))));
        if (PromptKeys.BY_ENTER.equals(answer)) {
            return create();
        }
        editReady(entry);
        return OptionalInt.empty();
    }

    /** What Enter does at the ready step: runs the recipe by its name, or starts the plan or the epic. */
    private String startAct(EntryResource entry) {
        var recipe = entry.recipe();
        if (recipe != null) {
            return text("start.recipe.run_named", Map.of(RECIPE_PARAM, OutputSafety.stripControlSequences(recipe.key())));
        }
        return text(kind == EntryKind.PLAN ? "start.ready.start_plan" : "start.ready.start_epic", Map.of());
    }

    private void editReady(EntryResource entry) {
        // Enter alone keeps what stands there, so each of these fields says so.
        var keep = text(ENTER_KEEP, Map.of());
        var title = prompt.askField(text("start.ready.title", Map.of()), KEY_STATE_READY,
                            text("start.ready.title", Map.of()), entry.entryId(), null, keep);
        if (!title.isEmpty()) {
            titleOverride = title;
        }
        var ready = state.ready();
        if (ready != null && ready.idEditable()) {
            var typed = typedId();
            var row = typed != null ? text("start.ready.id_typed", Map.of("id", typed))
                                : text("start.ready.id_row", Map.of("id", ready.planId(),
                                KEY_ORIGIN, text("start.ready.id_origin_free", Map.of())));
            var id = prompt.askField(row, KEY_STATE_READY, row, entry.entryId(), null, keep);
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
        var id = sentId(typedId(), title);
        if (title != null) {
            body.put(KEY_TITLE, title);
        }
        if (id != null) {
            body.put(kind.epic() ? StartStateResource.ARG_EPIC_SLUG : StartStateResource.ARG_PLAN_SLUG, id);
        }
        var answer = api.act(entry().entryId(), "create", body);
        var refusal = answer.commitRefused();
        if (refusal == null) {
            freeIdProposed = null;
            freeIdTitle = null;
            return OptionalInt.of(committed(answer));
        }
        if (!prompt.asks()) {
            prompt.refusalLine("start.create.failed", Map.of("name", renderer.nameOf(answer),
                                "cause", renderer.cause(refusal)));
            return OptionalInt.of(EXIT_FAILURE);
        }
        renderer.commitRefused(refusal);
        creationRefused = true;
        rememberRefusal(answer, refusal);
        state = answer;
        return OptionalInt.empty();
    }

    /**
     * @param id    the typed id, or {@code null}
     * @param title the title the creation carries, or {@code null}
     * @return the id to send: the typed one, or the free id the ready step still shows under the
     *         title it was refused for
     */
    private @Nullable String sentId(@Nullable String id, @Nullable String title) {
        if (id != null) {
            return id;
        }
        if (freeIdProposed == null || !Objects.equals(freeIdTitle, title)) {
            return null;
        }
        var shown = state != null ? state.ready() : null;
        return shown != null && freeIdProposed.equals(shown.planId()) ? freeIdProposed : null;
    }

    /**
     * Remembers what a refused creation proposes: a taken id gives way to the free id the runtime
     * answered with while the ready step still shows it; any other refusal drops an older free id.
     *
     * @param answer  the answer that refused the creation
     * @param refusal the refusal of the answer
     */
    private void rememberRefusal(StartStateResource answer, CommitRefusal refusal) {
        var ready = answer.ready();
        if (refusal.reason().refusesId()) {
            idOverride = null;
            answers.id = null;
            freeIdProposed = ready != null ? ready.planId() : null;
            freeIdTitle = typedTitle();
        } else if (ready == null || freeIdProposed == null || !freeIdProposed.equals(ready.planId())) {
            freeIdProposed = null;
            freeIdTitle = null;
        }
    }

    /** @return the exit code of a start that is committed: an adopted epic is followed, any other is reported */
    private int afterCommit(StartStateResource current) throws IOException {
        if (adopted) {
            followAdopted();
            return EXIT_OK;
        }
        return committed(current);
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
            new EpicDecompositionDialogue(context, prompt, project, epic, EpicDecompositionDialogue.Place.START)
                                .run(answers.instruction);
        } catch (StartPrompt.InterruptException interrupt) {
            // The cut said itself that its draft is kept; an interrupt leaves with its exit code.
            throw interrupt;
        } catch (StartPrompt.StartLeftException _) {
            // The cut said itself that its draft is kept; the start is done.
        }
    }

    /**
     * Offers the two ways on after a start ({@code 18-starting.adoc}): the plan's or the epic's own
     * view, or the project's actions in the explorer. {@code Enter}, the leave key, {@code Ctrl+C} and
     * the end of the input leave without another word, because the work has started; {@code Ctrl+C} ends
     * the verb with the exit code of an interrupt all the same.
     *
     * @param name the id of the work that started
     */
    private void followOrBack(String name) throws IOException {
        var follow = renderer.key(KEY_FOLLOW);
        var keys = PromptKeys.of(prompt.locale()).key(follow, text(FOLLOW_KEY, Map.of()))
                            .key(renderer.key(KEY_BACK), text("start.started.back", Map.of())).leavingOnEnter();
        var answer = askAfterStart(keys);
        if (answer == null) {
            return;
        }
        if (follow.equals(answer)) {
            open(kind.wireValue(), name);
        } else {
            open(KEY_PROJECT, project);
        }
    }

    /** Offers an adopted epic's view on {@code Enter} ({@code 18-starting.adoc}). */
    private void followAdopted() throws IOException {
        if (askAfterStart(PromptKeys.of(prompt.locale()).enter(text(FOLLOW_KEY, Map.of()))) != null) {
            open(EntryKind.EPIC.wireValue(), Objects.requireNonNull(adoptedEpic, "adoptedEpic"));
        }
    }

    /**
     * @param keys the ways on
     * @return the answer, or {@code null} when the operator left or may not be asked: nothing is open any more
     * @throws StartPrompt.InterruptException on {@code Ctrl+C}, marked as one that has said all there is to say
     */
    private @Nullable String askAfterStart(PromptKeys keys) {
        if (!prompt.asks()) {
            return null;
        }
        try {
            return prompt.askKeys(keys, "start.committed", text(FOLLOW_KEY, Map.of()), null, null);
        } catch (StartPrompt.InterruptException _) {
            // Nothing is open any more, so no line follows; the interrupt still ends the verb with its code.
            throw new StartPrompt.InterruptException(true);
        } catch (StartPrompt.StartLeftException _) {
            return null;
        }
    }

    private void open(String target, String id) throws IOException {
        ActionSupport.open(context, prompt.out(), prompt.reader().getTerminal(), new WorkChatDialogue.OpenTarget(target, id, null));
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
                StartPrompt.missing(state.state().wireValue(), "<recipe>",
                                    entry().entryId());
            }
            renderer.recipes(recipes);
            var keys = PromptKeys.of(prompt.locale()).numbers(recipes.size(), text("start.recipe.choose", Map.of()));
            var answer = prompt.askKeys(keys, state.state().wireValue(), text("start.recipe.choose.title", Map.of()),
                                entry().entryId(), null);
            key = recipes.get(indexIn(answer, recipes.size()) - 1).key();
        }
        state = act("choose:" + key, Map.of());
        if (answers.recipeKey != null && answers.recipeKey.equals(key)) {
            answers.recipeKey = null;
        }
        recipeSelected = true;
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
        var keys = PromptKeys.of(prompt.locale()).key(renderer.key(KEY_BACK), text(TEXT_BACK, Map.of()));
        prompt.askKeys(keys, KEY_STATE_RECIPE_PARAMETERS,
                            text("start.recipe.no_module", Map.of()), entry.entryId(), null);
        recipeSelected = false;
        state = act(LINK_BACK, Map.of());
    }

    /**
     * Asks which parameter to change.
     *
     * @return {@code true} when the parameters are to be set now, {@code false} when the answer went
     *         back or named no parameter, so the state is shown again
     */
    private boolean askParameters(EntryResource entry, RecipeRef recipe, List<RecipeParameter> parameters)
                        throws IOException {
        var back = renderer.key(KEY_BACK);
        var keys = PromptKeys.of(prompt.locale()).enter(text("start.recipe.go_on", Map.of()))
                            .numbers(parameters.size(), text("start.recipe.change", Map.of()))
                            .key(back, text(TEXT_BACK, Map.of()))
                            .accepting(line -> line.contains("=")
                                                && indexIn(line.substring(0, line.indexOf('=')), parameters.size()) > 0);
        var answer = prompt.askKeys(keys, KEY_STATE_RECIPE_PARAMETERS,
                            text("start.recipe.parameters.title", Map.of(RECIPE_PARAM, recipe.key())), entry.entryId(),
                            text("start.recipe.explain", Map.of("back", renderer.key(KEY_BACK))));
        if (back.equals(answer)) {
            recipeSelected = false;
            state = act(LINK_BACK, Map.of());
            return false;
        }
        if (!PromptKeys.BY_ENTER.equals(answer)) {
            changeParameter(parameters, answer);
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

    /** Applies {@code n=value} or asks the value of parameter {@code n}. */
    private void changeParameter(List<RecipeParameter> parameters, String answer) {
        var separator = answer.indexOf('=');
        if (separator > 0) {
            var named = indexIn(answer.substring(0, separator), parameters.size());
            parameterValues.put(parameters.get(named - 1).name(), answer.substring(separator + 1).trim());
            return;
        }
        var index = indexIn(answer, parameters.size());
        var parameter = parameters.get(index - 1);
        var value = prompt.askField(text("start.recipe.param_plain", Map.of(KEY_INDEX, index,
                            "name", OutputSafety.stripControlSequences(parameter.name()), "value",
                            OutputSafety.stripControlSequences(Objects.requireNonNullElse(parameter.value(), "")))),
                            KEY_STATE_RECIPE_PARAMETERS, OutputSafety.stripControlSequences(parameter.name()),
                            entry().entryId(), null, text(ENTER_KEEP, Map.of()));
        if (!value.isEmpty()) {
            parameterValues.put(parameter.name(), value);
        }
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
        var epics = entry.adoptableEpics();
        if (prompt.asks()) {
            renderer.adoption(entry);
        }
        var keys = PromptKeys.of(prompt.locale()).numbers(epics.size(), text("start.adopt.one", Map.of()))
                            .key(renderer.key(KEY_START_NEW), text("start.adopt.new", Map.of()));
        var index = indexIn(prompt.askKeys(keys, KEY_STATE_ADOPT, "--adopt <epic_id>", entry.entryId(), null), epics.size());
        if (index > 0) {
            return adopt(epics.get(index - 1).epicId());
        }
        state = act("new", Map.of());
        return OptionalInt.empty();
    }

    private OptionalInt adopt(String epicId) throws IOException {
        var entryId = entry().entryId();
        try {
            state = api.act(entryId, "adopt:" + epicId, Map.of());
        } catch (StartApi.StartActException refused) {
            prompt.refusalRaw(OutputSafety.stripControlSequences(refused.message(prompt.locale())));
            if (!prompt.asks()) {
                return OptionalInt.of(EXIT_FAILURE);
            }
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
        var retry = renderer.key(KEY_TRY_AGAIN);
        var back = renderer.key(KEY_BACK);
        var keys = PromptKeys.of(prompt.locale()).key(retry, text(TEXT_TRY_AGAIN, Map.of()))
                            .key(back, text(TEXT_BACK, Map.of()))
                            .key(renderer.key(KEY_ABANDON), text("start.adopt.failed.abandon", Map.of()));
        var answer = prompt.askKeys(keys, KEY_STATE_ADOPT_FAILED, text(TEXT_TRY_AGAIN, Map.of()),
                            entry().entryId(), null);
        answers.adopt = null;
        if (retry.equals(answer)) {
            state = act("retry", Map.of());
        } else if (back.equals(answer)) {
            state = act(LINK_BACK, Map.of());
        } else {
            state = act("abandon", Map.of());
            prompt.line(Style.Role.DANGER, "start.entry.abandoned", Map.of());
            throw new StartPrompt.StartLeftException(true);
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Chat

    /**
     * Says why the chat is not offered. The runtime names the reason as one of the specification's
     * closed codes ({@code role_undefined}, {@code role_unqualified}, {@code no_planning_role},
     * {@code tool_set_advisory}), bare or as a key of the start's pack, or as the key of the start's
     * own guard ({@code start.chat.waits}); each has a sentence in the catalogue. A reason this client
     * does not know gets a neutral sentence: the raw code is the runtime's and is never printed.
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
        // The chat is the entry's own chat resource (Starting Work, Chatting About the Request): it is
        // opened on the entry's chat route, and a refusal is said and leaves the sources as they are.
        var entryId = entry.entryId();
        var displaySubject = text("start.chat.subject", Map.of(KEY_KIND, kind.wireValue(), KEY_PROJECT, project));
        var carrierSubject = text("start.chat.subject.dative",
                            Map.of(KEY_KIND, kind.wireValue(), KEY_PROJECT, project));
        try {
            if (WorkChatDialogue.run(context, prompt, KEY_ENTRY, entryId, displaySubject, carrierSubject,
                                false) == StartPrompt.EXIT_INTERRUPTED) {
                // Ctrl+C in the chat ends the verb, not only the chat: the chat has said that it was left.
                throw new StartPrompt.InterruptException(true);
            }
        } catch (OperatorRefusedException refused) {
            prompt.raw(OutputSafety.stripControlSequences(refused.message(prompt.locale())));
        }
        state = api.fetch(entryId);
    }

    // ---------------------------------------------------------------------------------------------
    // Answers, project, and helpers

    private void prepareAnswers() {
        if (StartAnswers.STDIN.equals(answers.description)) {
            answers.description = readStandardInput(prompt.locale());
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

    private int totalSteps() {
        return kind.epic() ? 3 : 2;
    }

    /** Names the argument that is missing, and how the entry that is kept goes on. */
    private void printMissing(StartPrompt.MissingInputException missing) {
        prompt.needsChoice(missing, text("operator.dialogue.label.start", Map.of()));
        if (missing.entryId() != null) {
            // The verb that goes on is the one that was run: `plan add` would leave the recipe's choice.
            var verb = recipeMode ? "recipe run" : kind.wireValue() + " add";
            prompt.line(Style.Role.MUTED, "start.entry.kept", Map.of("command",
                                "pm-operator " + verb + " --entry " + missing.entryId()));
        }
    }

    private static String readStandardInput(String locale) {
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
            throw new IllegalStateException(MessageCatalogue.format(locale, "start.stdin_unreadable",
                                Map.of(KEY_REASON, OperatorRefusedException.screenText(e, locale))), e);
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
