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

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.StringJoiner;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.config.ConfigOrigin;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.start.AdoptionFailure;
import de.planmarshall.api.start.CommitRefusal;
import de.planmarshall.api.start.EntryResource;
import de.planmarshall.api.start.RecipeParameter;
import de.planmarshall.api.start.RecipeRef;
import de.planmarshall.api.start.ScreeningSpan;
import de.planmarshall.api.start.SourceFailure;
import de.planmarshall.api.start.SourceKind;
import de.planmarshall.api.start.SourceResource;
import de.planmarshall.api.start.SourceState;
import de.planmarshall.api.start.SourceTrust;
import de.planmarshall.api.start.StartReadyResource;
import de.planmarshall.api.start.StartRefusal;
import de.planmarshall.api.start.StartRefusalReason;
import de.planmarshall.api.start.StartState;
import de.planmarshall.api.start.StartStateResource;
import de.planmarshall.operator.tui.Glyphs;
import de.planmarshall.operator.tui.Style;

/**
 * Renders the starting dialogue of the terminal client (design <em>Terminal Client: Starting
 * Work</em>). Every word comes from the message catalogue; every value that came from outside the
 * machine passes through {@link TerminalSanitizer} before it reaches the terminal.
 * <p>
 * The class carried a class-wide {@code java:S2583} suppression for the key
 * {@code AaJMMrgmnXSA1tbH3ZNZ}, whose condition Sonar reported without a line (PLAN-245). The null
 * flow the declared types hid here is a failed source's failure: the line reads it once into a
 * local, so the branch that prints it no longer asserts non-null what it has just tested, and the
 * key no longer rests on a class-wide suppression.
 */
final class StartRenderer {

    private static final DateTimeFormatter RESET_FORMAT =
                        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss z").withZone(ZoneId.systemDefault());
    private static final String GLYPH_STORED = Glyphs.CHECK;
    private static final String GLYPH_WORKING = Glyphs.RUNNING;
    private static final String GLYPH_ATTENTION = "!";
    private static final String GLYPH_FAILED = Glyphs.CROSS;
    private static final String SEPARATOR = "   ";
    private static final String KEY_CREDENTIAL = "credential";
    private static final String KEY_FORGE = "forge";
    private static final String KEY_TIME = "time";
    private static final String KEY_SIZE = "size";
    private static final String KEY_CAUSE = "cause";
    static final String KEY_REMOVE_ONE = "operator.start.key.remove_one";
    private static final String KEY_ORIGIN = "origin";
    private static final String KEY_TITLE = "title";
    private static final String KEY_VALUE = "value";
    private static final String KEY_INDEX = "index";
    private static final String KEY_REASON = "reason";
    private static final String KEY_PROJECT = "project";
    private static final String MIDDLE_DOT = Glyphs.SEP;

    private final StartPrompt prompt;

    /**
     * @param prompt the dialogue's input and output surface
     */
    StartRenderer(StartPrompt prompt) {
        this.prompt = prompt;
    }

    /**
     * Renders the list of sources and the kinds that still apply.
     *
     * @param state   the entry's state
     * @param step    the step number
     * @param total   the number of steps
     * @param project the project
     * @param fromCwd whether the project came from the working directory
     */
    void sources(StartStateResource state, int step, int total, String project, boolean fromCwd) {
        var entry = requireEntry(state);
        var style = prompt.style();
        prompt.raw(style.paint(Style.Role.PLACE, step(step, total) + " " + text("start.step.sources", Map.of())
                            + MIDDLE_DOT + text("start.sources.title", Map.of("kind", entry.kind().wireValue())))
                            + SEPARATOR + text(fromCwd ? "start.sources.project" : "start.sources.project_only",
                            Map.of(KEY_PROJECT, sanitize(project))));
        for (var source : entry.sources()) {
            sourceLine(source);
        }
        if (entry.sources().isEmpty()) {
            prompt.raw("");
        }
        renderUnavailable(entry);
    }

    /**
     * The prompt of the sources step in one row: every kind of source the entry offers with its
     * key, the chat where the entry offers it, Enter once the list can continue, the removal once a
     * source exists, back where the entry's links carry it, and the explanation. A key that does nothing in the entry's state is not named.
     *
     * @param entry the entry
     * @param back  whether the entry's links carry {@code back}
     * @return the row, its segments {@link #SEPARATOR} apart
     */
    String sourcesPrompt(EntryResource entry, boolean back) {
        var keys = new StringJoiner(SEPARATOR);
        for (var offer : entry.kindOffers()) {
            if (offer.available()) {
                keys.add(text("start.source.option", Map.of("key", keyOf(offer.kind()),
                                    "source", kindLabel(offer.kind()))));
            }
        }
        if (entry.chatAvailable()) {
            keys.add(text("start.source.option", Map.of("key", key("operator.actions.key.chat"),
                                "source", text("start.sources.chat", Map.of()))));
        }
        if (entry.canContinue()) {
            keys.add(text("start.sources.enter", Map.of("label", text("start.sources.continue", Map.of()))));
        }
        if (!entry.sources().isEmpty()) {
            keys.add(text("start.sources.remove_one", Map.of("key", key(KEY_REMOVE_ONE))));
        }
        if (back) {
            keys.add(text("start.sources.back", Map.of("key", key("operator.key.back"))));
        }
        keys.add(text("start.sources.help", Map.of()));
        return keys.toString();
    }

    /**
     * @param catalogueKey the catalogue key of a mnemonic
     * @return the mnemonic of the interface language
     */
    String key(String catalogueKey) {
        return text(catalogueKey, Map.of());
    }

    /**
     * Renders the ready step.
     *
     * @param state the entry's state
     * @param step  the step number
     * @param total the number of steps
     */
    void ready(StartStateResource state, int step, int total, @Nullable String typedTitle, @Nullable String typedId) {
        var entry = requireEntry(state);
        var ready = state.ready();
        if (ready == null) {
            return;
        }
        var style = prompt.style();
        prompt.raw(style.paint(Style.Role.PLACE, step(step, total) + " " + text("start.step.ready", Map.of())
                            + MIDDLE_DOT + text("start.ready.heading", Map.of("kind", entry.kind().wireValue()))));
        for (var source : entry.sources()) {
            var label = kindLabel(source.kind());
            var value = source.title() != null ? source.title() : source.reference();
            var row = text("start.ready.row", Map.of("label", label, KEY_VALUE, sanitize(value)));
            if (source.trust() == SourceTrust.THIRD_PARTY) {
                // PLAN-240 L1-5 / PLAN-219: "written by others" carries the muted weight as a
                // provenance detail qualifier alongside the row, distinct from UNTRUSTED attention.
                row += SEPARATOR + style.paint(Style.Role.MUTED, text("start.state.by_others", Map.of()));
            }
            prompt.raw("  " + row);
        }
        renderReadyValues(ready, typedTitle, typedId);
        renderEpicValues(ready);
        prompt.raw("  " + style.paint(Style.Role.PLACE,
                            text("start.ready.prompt", Map.of("kind", entry.kind().wireValue()))));
    }

    private void renderReadyValues(StartReadyResource ready, @Nullable String typedTitle, @Nullable String typedId) {
        if (!ready.parameters().isEmpty()) {
            var params = new StringJoiner(MIDDLE_DOT);
            for (var parameter : ready.parameters()) {
                params.add(text("start.ready.param_value", Map.of("name", tenant(parameter.name()),
                                    KEY_VALUE, tenant(parameter.value()))));
            }
            prompt.raw("  " + text("start.ready.recipe_parameters", Map.of("params", params.toString())));
        }
        if (typedTitle != null) {
            prompt.raw("  " + text("start.ready.title_typed", Map.of(KEY_TITLE, sanitize(typedTitle))));
        } else if (ready.title() != null) {
            prompt.raw("  " + text("start.ready.title_row", Map.of(KEY_TITLE, sanitize(ready.title()),
                                KEY_ORIGIN, text("start.ready.title_origin", Map.of()))));
        }
        prompt.raw("  " + (typedId != null ? text("start.ready.id_typed", Map.of("id", sanitize(typedId)))
                            : text("start.ready.id_row", Map.of("id", sanitize(ready.planId()),
                            KEY_ORIGIN, idOrigin(ready)))));
    }

    private String idOrigin(StartReadyResource ready) {
        if (ready.recipe() != null) {
            return text("start.ready.id_origin_recipe", Map.of());
        }
        return text(ready.idFromTitle() ? "start.ready.id_origin_title" : "start.ready.id_origin_free", Map.of());
    }

    private void renderEpicValues(StartReadyResource ready) {
        if (ready.epicAutoStart() == null) {
            return;
        }
        var mode = Boolean.TRUE.equals(ready.epicAutoStart()) ? "on" : "off";
        var origin = ready.epicAutoStartOrigin() == ConfigOrigin.PROJECT ? KEY_PROJECT : "machine";
        prompt.raw("  " + text("start.ready.epic_auto", Map.of("mode", mode, KEY_ORIGIN, origin)));
    }

    /**
     * Renders the recipes of a project.
     *
     * @param recipes the recipes
     */
    void recipes(List<RecipeRef> recipes) {
        prompt.raw(Style.Role.PLACE, text("start.recipe.choose.title", Map.of()));
        var style = prompt.style();
        var index = 1;
        for (var recipe : recipes) {
            var option = text("start.recipe.option", Map.of(
                                KEY_INDEX, index,
                                "key", sanitize(recipe.key()),
                                "description", sanitize(recipe.description()),
                                KEY_ORIGIN, style.paint(Style.Role.MUTED, origin(recipe))));
            prompt.raw("  " + option);
            index++;
        }
    }

    private String origin(RecipeRef recipe) {
        return switch (recipe.origin()) {
            case "domain" -> text("start.recipe.origin_domain", Map.of(KEY_ORIGIN, sanitize(recipe.origin())));
            case KEY_PROJECT -> text("start.recipe.origin_project", Map.of());
            default -> text("start.recipe.origin_machine", Map.of());
        };
    }

    /**
     * Renders a recipe's parameters.
     *
     * @param recipe     the recipe
     * @param parameters the resolved parameters
     */
    void parameters(RecipeRef recipe, List<RecipeParameter> parameters) {
        prompt.raw(Style.Role.PLACE, text("start.recipe.parameters.title", Map.of("recipe", sanitize(recipe.key()))));
        for (int index = 1; index <= parameters.size(); index++) {
            renderParameter(index, parameters.get(index - 1));
        }
        prompt.raw("  " + text("start.recipe.parameters_prompt", Map.of("range", "1-" + parameters.size())));
    }

    private void renderParameter(int index, RecipeParameter parameter) {
        var style = prompt.style();
        if (!parameter.available()) {
            prompt.raw("  " + style.paint(Style.Role.MUTED, text("start.recipe.param_unavailable", Map.of(
                                KEY_INDEX, index,
                                "name", sanitize(parameter.name()),
                                KEY_REASON, sanitize(parameter.reason() != null ? parameter.reason()
                                : text("start.recipe.no_module", Map.of()))))));
            return;
        }
        var options = parameter.proposed() ? text("start.recipe.param_proposed", Map.of()) : "";
        var lineKey = parameter.proposed() ? "start.recipe.param" : "start.recipe.param_plain";
        prompt.raw("  " + text(lineKey, Map.of(
                            KEY_INDEX, index,
                            "name", sanitize(parameter.name()),
                            KEY_VALUE, sanitize(parameter.value() != null ? parameter.value() : ""),
                            "options", options)));
        if (!parameter.options().isEmpty()) {
            prompt.raw("  " + style.paint(Style.Role.MUTED, text("start.recipe.param_options",
                                Map.of("options", String.join(MIDDLE_DOT,
                                                    parameter.options().stream().map(StartRenderer::sanitize).toList())))));
        }
    }

    /**
     * Renders the adoptable epics of an epic's start.
     *
     * @param entry the entry
     */
    void adoption(EntryResource entry) {
        prompt.raw(Style.Role.PLACE,
                            step(1, 3) + " " + text("start.sources.title", Map.of("kind", entry.kind().wireValue())));
        var index = 1;
        for (var epic : entry.adoptableEpics()) {
            prompt.raw("  " + text("start.adopt.line", Map.of("epic", sanitize(epic.epicId()),
                                KEY_PROJECT, sanitize(entry.projectId()))));
            prompt.raw("  " + text("start.adopt.option", Map.of("key", index, "epic", sanitize(epic.epicId()))));
            index++;
        }
        prompt.raw("  " + text("start.adopt.new", Map.of()));
        prompt.raw("  " + text("start.sources.help", Map.of()));
    }

    /**
     * Renders why an epic cannot be adopted.
     *
     * @param failure the failure
     */
    void adoptionFailure(AdoptionFailure failure) {
        var reason = text("start.epic.adopt.failed", Map.of(
                            "epic", sanitize(failure.epicId()),
                            KEY_REASON, failure.reason().wireValue(),
                            "file", sanitize(failure.file() != null ? failure.file() : ""),
                            "detail", sanitize(failure.detail() != null ? failure.detail() : "")));
        prompt.raw(Style.Role.DANGER, reason);
        prompt.raw("  " + text("start.adopt.failed.retry", Map.of()) + SEPARATOR
                            + text("start.adopt.failed.back", Map.of()) + SEPARATOR
                            + text("start.adopt.failed.abandon", Map.of()));
    }

    /**
     * Renders why the runtime created nothing; the ready step follows it.
     *
     * @param refusal the refused creation
     */
    void commitRefused(CommitRefusal refusal) {
        prompt.raw(Style.Role.DANGER, "    " + GLYPH_FAILED + "  " + cause(refusal));
    }

    /**
     * @param refusal the refused creation
     * @return the cause: the runtime's detail, or the reason's own sentence where the detail names no
     *         text this client can complete, never a key or a gap
     */
    String cause(CommitRefusal refusal) {
        var args = new LinkedHashMap<String, Object>();
        refusal.detail().args().forEach((name, value) -> args.put(name, sanitize(String.valueOf(value))));
        var locale = prompt.locale();
        return MessageCatalogue.formatIfComplete(locale, refusal.detail().key(), args)
                            .or(() -> MessageCatalogue.formatIfComplete(locale,
                                                CommitRefusal.KEY_PREFIX + refusal.reason().wireValue(), args))
                            .orElseGet(() -> text(CommitRefusal.KEY_PREFIX + "other", Map.of()));
    }

    /**
     * @param state an entry at its ready step
     * @return the title of the work, or its id where it has none; what the entry names, or the entry's
     *         own id, where the runtime sent no ready step
     */
    String nameOf(StartStateResource state) {
        var ready = state.ready();
        var entry = requireEntry(state);
        return sanitize(Stream.of(ready != null ? ready.title() : null, ready != null ? ready.planId() : null,
                            entry.title(), entry.planId())
                            .filter(name -> name != null && !name.isBlank())
                            .findFirst().orElseGet(entry::entryId));
    }

    /**
     * Renders a refusal of the setup gate. It ends the dialogue, so both its lines go to the
     * prompt's error writer ({@code 03-dialogues.adoc#refusals}).
     *
     * @param refusal the refusal
     */
    void refused(StartRefusal refusal) {
        var message = refusal.reason() == StartRefusalReason.MACHINE_NOT_ONBOARDED
                            ? text("start.gate.machine", Map.of("need", tenant(refusal.need())))
                            : text("start.gate.project", Map.of(KEY_PROJECT, tenant(refusal.projectId()),
                            "need", tenant(refusal.need())));
        prompt.refusalRaw(text("start.refused.message", Map.of("message", message)));
        prompt.refusalRaw(text("start.refused.action", Map.of("action", text(refusal.actionKey(), Map.of()))));
    }

    /**
     * Renders one source line and its cause, spans, or changed files.
     *
     * @param source the source
     */
    void sourceLine(SourceResource source) {
        var style = prompt.style();
        var role = roleOf(source.state());
        var glyph = glyph(source.state());
        var label = kindLabel(source.kind());
        var line = source.title() != null
                            ? text("start.source.line_title", Map.of("glyph", glyph,
                            "kind", label, KEY_TITLE, sanitize(source.title())))
                            : text("start.source.line", Map.of("glyph", glyph,
                            "kind", label, "reference", sanitize(source.reference())));
        var stateText = stateLabel(source.state());
        line += text("start.source.suffix", Map.of("state", stateText));
        line = OperatorStyle.highlight(line, glyph, role, style, 0);
        line = OperatorStyle.highlight(line, stateText, role, style, line.lastIndexOf(stateText));
        if (source.trust() == SourceTrust.THIRD_PARTY) {
            // PLAN-240 L1-5 / PLAN-219: "written by others" carries the muted weight as a
            // provenance detail qualifier alongside the source line, distinct from UNTRUSTED attention.
            line += SEPARATOR + style.paint(Style.Role.MUTED, text("start.state.by_others", Map.of()));
        } else if (source.trust() == SourceTrust.UNTRUSTED) {
            line += SEPARATOR + style.paint(Style.Role.ATTENTION, text("start.state.untrusted", Map.of()));
        }
        if (source.dispositionReason() != null) {
            line += SEPARATOR + style.paint(Style.Role.MUTED, sanitize(source.dispositionReason()));
        }
        prompt.raw(line);
        if (!source.changedFiles().isEmpty()) {
            prompt.raw(Style.Role.MUTED, text("start.source.changed", Map.of("count", source.changedFiles().size())));
        }
        if (source.state() == SourceState.FLAGGED) {
            prompt.raw("  " + style.paint(Style.Role.ATTENTION, text("start.source.flagged_title", Map.of())));
            for (var span : source.spans()) {
                prompt.raw(Style.Role.ATTENTION, text("start.source.span", Map.of("text", spanText(span),
                                    KEY_REASON, sanitize(span.reason()))));
            }
        }
        var failure = source.failure();
        if (failure != null) {
            prompt.raw(Style.Role.DANGER, text("start.source.failure",
                                Map.of(KEY_CAUSE, cause(failure))));
        }
    }

    private static Style.Role roleOf(SourceState state) {
        return switch (state) {
            case STORED, COPIED, MOVED -> Style.Role.DONE;
            case CHECKING, FETCHING, SCREENING -> Style.Role.RUNNING;
            case FLAGGED, UNSCREENED -> Style.Role.ATTENTION;
            case FAILED -> Style.Role.DANGER;
        };
    }

    private static String spanText(ScreeningSpan span) {
        return TerminalSanitizer.sanitizeLine(span.text());
    }

    /**
     * @param failure the failure
     * @return the catalogue text of its cause
     */
    String cause(SourceFailure failure) {
        var args = new LinkedHashMap<String, Object>();
        if (failure.detail() != null) {
            args.put(KEY_FORGE, sanitize(failure.detail()));
            args.put(KEY_SIZE, sanitize(failure.detail()));
            args.put(KEY_CAUSE, sanitize(failure.detail()));
        }
        if (failure.resetsAt() != null) {
            args.put(KEY_TIME, RESET_FORMAT.format(failure.resetsAt()));
            args.put(KEY_CREDENTIAL, "some");
            return text("start.cause." + failure.cause().wireValue(), args)
                                + " (" + text("start.cause.rate_limited_epoch",
                                Map.of("epoch", failure.resetsAtEpochSecond())) + ")";
        }
        return text("start.cause." + failure.cause().wireValue(), args);
    }

    /**
     * Renders the reason of each kind of source that does not combine with the list; the kinds that
     * do are named by the prompt ({@link #sourcesPrompt(EntryResource, boolean)}).
     *
     * @param entry the entry
     */
    void renderUnavailable(EntryResource entry) {
        var seenReasons = new LinkedHashSet<String>();
        for (var offer : entry.kindOffers()) {
            var reasonKey = offer.reasonKey();
            if (!offer.available() && reasonKey != null) {
                var reason = text(reasonKey, offer.reasonArgs());
                if (seenReasons.add(reason)) {
                    prompt.raw("  " + reason);
                }
            }
        }
    }

    /**
     * @param kind the source kind
     * @return the key of its option in the list, the mnemonic of the interface language
     */
    String keyOf(SourceKind kind) {
        return key("operator.start.key." + kind.wireValue());
    }

    /**
     * @param kind the source kind
     * @return its label
     */
    String kindLabel(SourceKind kind) {
        return text("start.source." + kind.wireValue(), Map.of());
    }

    private String stateLabel(SourceState state) {
        return text("start.state." + state.wireValue(), Map.of());
    }

    private static String glyph(SourceState state) {
        return switch (state) {
            case STORED, COPIED, MOVED -> GLYPH_STORED;
            case CHECKING, FETCHING, SCREENING -> GLYPH_WORKING;
            case FLAGGED, UNSCREENED -> GLYPH_ATTENTION;
            case FAILED -> GLYPH_FAILED;
        };
    }

    private String step(int step, int total) {
        return text("start.step.counter", Map.of("step", step, "total", total));
    }

    private String text(String key, Map<String, ?> args) {
        return MessageCatalogue.format(prompt.locale(), Objects.requireNonNull(key, "key"),
                            Objects.requireNonNull(args, "args"));
    }

    private static String sanitize(@Nullable String value) {
        return TerminalSanitizer.sanitizeLine(value != null ? value : "");
    }

    private static String tenant(@Nullable String value) {
        return sanitize(value);
    }

    private static EntryResource requireEntry(StartStateResource state) {
        var entry = state.entry();
        if (entry == null) {
            throw new IllegalStateException("the state " + state.state().wireValue() + " carries no entry");
        }
        return entry;
    }

    /**
     * @param state the state
     * @return {@code true} if the state is a source-gathering state
     */
    static boolean gathersSources(StartState state) {
        return state == StartState.SOURCES || state == StartState.EPIC_SOURCES || state == StartState.CHOOSE
                            || state == StartState.EPIC_ADOPT;
    }
}
