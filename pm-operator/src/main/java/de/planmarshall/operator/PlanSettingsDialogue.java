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
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.control.PlanSettingsRecord;
import de.planmarshall.api.control.PlanSettingsValue;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.resource.ErrorTexts;
import de.planmarshall.operator.actions.WorkActionsClient;
import de.planmarshall.operator.dialogue.PromptKeys;
import de.planmarshall.operator.tui.Style;

/**
 * A plan's own settings ({@code plan-settings.open}, {@code plan-settings.value},
 * {@code plan-settings.apply}, UC-CTL-5): the aspects grouped as the settings group them, the
 * value of one aspect with its origin, a refused value asked again, a change that is too late, and
 * a change another client made first.
 *
 * <p>A refusal that names a code the catalogue knows is shown with that code's title, never with
 * the runtime's own words, and a refusal of the act itself (a coded {@code 409}: the plan has
 * ended, the team owns the value) ends the dialogue instead of asking the value again.
 *
 * <p>The revision travels with the change: the dialogue keeps the revision it opened the settings
 * with, and on a conflict it offers to apply the operator's choice again against the current one or
 * to keep the current value. The client never compares values itself.
 */
final class PlanSettingsDialogue {

    private static final String STATE_ID = "control.settings";
    private static final String VALUE_PARAM = "value";
    private static final String EXPLAIN_KEY = "operator.actions.settings.explain";
    private static final String GROUP_PLAN_DEFAULTS = "plan-defaults";
    private static final String GROUP_ROLES = "roles";
    static final String GROUP_INTEGRATIONS = "integrations";
    private static final String GROUP_PROVIDERS = "providers";
    static final List<String> GROUPS = List.of(GROUP_PLAN_DEFAULTS, GROUP_ROLES,
                        GROUP_INTEGRATIONS, GROUP_PROVIDERS);
    static final String PREFIX = "operator.actions.settings.aspect.";
    private static final String ASPECT_FIELD = "aspect";
    private static final String PLAN = "plan";
    private static final String INHERITED = "0";

    private final StartPrompt prompt;
    private final WorkActionsClient client;
    private final String planId;

    private PlanSettingsDialogue(OperatorContext context, StartPrompt prompt, String planId) {
        this.planId = planId;
        this.prompt = prompt;
        this.client = new WorkActionsClient(context);
    }

    /**
     * Runs a plan's settings dialogue with one output, as a view does.
     *
     * @param context the operator context
     * @param out     the output
     * @param planId  the plan
     * @param group   the aspect group, or {@code null} to ask it
     * @param noInput whether the dialogue may ask nothing
     * @return the exit code
     * @throws IOException on transport failure
     */
    static int run(OperatorContext context, PrintWriter out, String planId, @Nullable String group,
                        boolean noInput) throws IOException {
        return run(context, new StartPrompt(context, out, context.clientEnvironment().locale(), noInput), planId, group);
    }

    /**
     * Runs a plan's settings dialogue.
     *
     * @param context the operator context
     * @param prompt  the verb's prompt
     * @param planId  the plan
     * @param group   the aspect group, or {@code null} to ask it
     * @return the exit code
     * @throws IOException on transport failure
     */
    static int run(OperatorContext context, StartPrompt prompt, String planId, @Nullable String group)
                        throws IOException {
        var dialogue = new PlanSettingsDialogue(context, prompt, planId);
        try {
            return dialogue.execute(group);
        } catch (StartPrompt.MissingInputException _) {
            prompt.line("operator.actions.settings.stopped", Map.of(PLAN, OutputSafety.stripControlSequences(planId)));
            return StartDialogue.EXIT_MISSING_INPUT;
        } catch (StartPrompt.StartLeftException left) {
            return left.leave(prompt.out(), prompt.locale(), MessageCatalogue.format(prompt.locale(),
                                "operator.dialogue.label.settings", Map.of(PLAN, OutputSafety.stripControlSequences(planId))));
        }
    }

    private int execute(@Nullable String group) throws IOException {
        var settings = client.settings(planId);
        var chosenGroup = group != null && !group.isBlank() ? normalizeGroup(group) : askGroup();
        var values = valuesOf(settings, chosenGroup);
        if (values.isEmpty()) {
            prompt.refusalLine("operator.actions.settings.no_group", Map.of(PLAN, clean(planId), "group",
                                GROUPS.contains(chosenGroup) ? groupLabel(chosenGroup) : clean(chosenGroup),
                                "groups", String.join(", ", GROUPS)));
            return PmOperator.EXIT_FAILURE;
        }
        showGroup(chosenGroup, values);
        return change(settings, askAspect(values));
    }

    private String askGroup() {
        prompt.raw(Style.Role.PLACE, MessageCatalogue.format(prompt.locale(), "operator.actions.settings.which",
                            Map.of(PLAN, clean(planId))));
        for (int index = 0; index < GROUPS.size(); index++) {
            option(index + 1, groupLabel(GROUPS.get(index)));
        }
        var answer = ask(PromptKeys.of(prompt.locale()).numbers(GROUPS.size(), text("operator.actions.settings.pick_group")),
                            text(EXPLAIN_KEY));
        return GROUPS.get(Integer.parseInt(answer) - 1);
    }

    private void option(int number, String label) {
        prompt.raw("  " + number + ") " + label);
    }

    private String ask(PromptKeys keys, String explanation) {
        return prompt.askKeys(keys, STATE_ID, MessageCatalogue.format(prompt.locale(), "control.settings.title",
                            Map.of(PLAN, planId)), planId, explanation);
    }

    private void showGroup(String group, List<PlanSettingsValue> values) {
        prompt.raw(Style.Role.PLACE, MessageCatalogue.format(prompt.locale(), "operator.actions.settings.header",
                            Map.of(ASPECT_FIELD, groupLabel(group), "plan", planId)));
        var number = 0;
        for (var value : values) {
            number++;
            option(number, SettingNames.aspect(prompt.locale(), value.aspect()) + "  " + shown(value.aspect(), value.value())
                                + "   " + MessageCatalogue.format(prompt.locale(), "control.settings.origin",
                                Map.of("origin", clean(value.origin()))));
        }
    }

    private String shown(String aspect, @Nullable String value) {
        return value == null ? text("common.none") : clean(SettingNames.value(prompt.locale(), aspect, value));
    }

    private String askAspect(List<PlanSettingsValue> values) {
        var answer = ask(PromptKeys.of(prompt.locale()).numbers(values.size(), text("operator.actions.settings.pick_value")),
                            text(EXPLAIN_KEY));
        return values.get(Integer.parseInt(answer) - 1).aspect();
    }

    private int change(PlanSettingsRecord settings, String aspect) throws IOException {
        var value = settings.value(aspect);
        var choices = value != null ? value.choices() : List.<String>of();
        // What the plan has now: a conflict tells what another client made of it.
        var before = value != null ? value.value() : null;
        var revision = settings.revision();
        while (true) {
            var chosen = askValue(aspect, choices);
            var answer = client.updateSettings(planId, revision, aspect, chosen.value());
            while (answer.result().conflict()) {
                before = answer.result().currentValue();
                prompt.line(Style.Role.ATTENTION, "common.conflict.changed", Map.of(VALUE_PARAM, shown(aspect, before)));
                if (!applyAgain()) {
                    prompt.line("operator.actions.settings.kept", Map.of(ASPECT_FIELD,
                                        SettingNames.aspect(prompt.locale(), aspect), PLAN, clean(planId),
                                        VALUE_PARAM, shown(aspect, before)));
                    return 0;
                }
                revision = answer.result().revision();
                answer = client.updateSettings(planId, revision, aspect, chosen.value());
            }
            var result = answer.result();
            if (result.applied()) {
                prompt.raw(changed(prompt.locale(), planId, aspect, before, chosen.value(), result.revision()));
                return 0;
            }
            var restoreState = result.restoreState();
            if (restoreState != null) {
                prompt.refusalLine("control.settings.too_late",
                                    Map.of(PLAN, clean(planId), "position", clean(restoreState)));
                return PmOperator.EXIT_FAILURE;
            }
            refused(chosen, aspect, answer);
        }
    }

    /**
     * The line of a change that was taken: the setting, its new and its old value, and from when it holds.
     *
     * @param locale   the interface locale
     * @param planId   the plan
     * @param aspect   the aspect
     * @param before   the value before, or {@code null} where none was set
     * @param after    the value set, or {@code null} where the plan's own was removed
     * @param revision the plan's version with the change
     * @return the line
     */
    static String changed(String locale, String planId, String aspect, @Nullable String before,
                        @Nullable String after, int revision) {
        var none = MessageCatalogue.format(locale, "common.none", Map.of());
        var plan = clean(planId);
        return MessageCatalogue.format(locale, after == null ? "operator.actions.settings.removed"
                            : "operator.actions.settings.applied", Map.of(PLAN, plan, "version", revision,
                            ASPECT_FIELD, clean(SettingNames.aspect(locale, aspect)),
                            VALUE_PARAM, after == null ? none : clean(SettingNames.value(locale, aspect, after)),
                            "before", before == null ? none : clean(SettingNames.value(locale, aspect, before))));
    }

    private void refused(ChosenValue chosen, String aspect, WorkActionsClient.SettingsAnswer answer) {
        // Only an asking dialogue reaches a change it may repeat: the group, the aspect and the value
        // are asked first, so a refused value is asked again.
        var value = chosen.value();
        prompt.line("control.settings.refused",
                            Map.of(VALUE_PARAM, value == null ? SettingNames.aspect(prompt.locale(), aspect)
                                                                    : SettingNames.value(prompt.locale(), aspect, value),
                                                "reason", refusalReason(answer)));
    }

    /**
     * Why a refused value is refused: a code the catalogue knows names its text in the operator's
     * language, a code it does not know keeps the reason the body carried, and a body without either
     * names none.
     *
     * @param answer the runtime's answer
     * @return the reason, never {@code null}
     */
    private String refusalReason(WorkActionsClient.SettingsAnswer answer) {
        var code = answer.refusalCode();
        if (code != null) {
            return ErrorTexts.title(prompt.locale(), code);
        }
        var reason = answer.refusalReason();
        return reason != null ? clean(reason) : "";
    }

    private ChosenValue askValue(String aspect, List<String> choices) {
        prompt.raw(Style.Role.PLACE, MessageCatalogue.format(prompt.locale(), "operator.actions.settings.value",
                            Map.of(ASPECT_FIELD, SettingNames.aspect(prompt.locale(), aspect), PLAN, clean(planId))));
        for (int index = 0; index < choices.size(); index++) {
            option(index + 1, clean(SettingNames.value(prompt.locale(), aspect, choices.get(index))));
        }
        var keys = PromptKeys.of(prompt.locale());
        if (choices.isEmpty()) {
            // A value is typed only where the runtime names no choices; a value outside them is never sent.
            keys.lead(text("operator.actions.settings.type_value")).accepting(line -> true);
        } else {
            keys.numbers(choices.size(), text("operator.actions.settings.pick_choice"));
        }
        keys.key(INHERITED, text("operator.actions.settings.use_inherited"));
        var answer = ask(keys, text(EXPLAIN_KEY));
        if (INHERITED.equals(answer)) {
            return new ChosenValue(null);
        }
        return new ChosenValue(choices.isEmpty() ? answer : choices.get(Integer.parseInt(answer) - 1));
    }

    /**
     * Asks how a conflict goes on: {@code Enter} applies the operator's value again, the keep key of
     * the catalogue keeps the current value, and leaving sends nothing.
     *
     * @return whether the value is applied again
     */
    private boolean applyAgain() {
        return PromptKeys.BY_ENTER.equals(ask(PromptKeys.of(prompt.locale()).enter(text("common.conflict.apply_again"))
                                                .key(text("operator.actions.key.keep_current"), text("common.conflict.keep")),
                            text("operator.actions.settings.explain_conflict")));
    }

    private String text(String key) {
        return MessageCatalogue.format(prompt.locale(), key, Map.of());
    }

    private static String clean(String value) {
        return OutputSafety.stripControlSequences(value);
    }

    private String groupLabel(String group) {
        return MessageCatalogue.format(prompt.locale(), PREFIX + group, Map.of());
    }

    private static String normalizeGroup(String group) {
        var clean = group.trim().toLowerCase(Locale.ROOT).replace('_', '-');
        for (var known : GROUPS) {
            if (known.equals(clean)) {
                return known;
            }
        }
        return clean;
    }

    private static List<PlanSettingsValue> valuesOf(PlanSettingsRecord settings, String group) {
        var values = new ArrayList<PlanSettingsValue>();
        for (var value : settings.values()) {
            if (group.equals(groupOf(value.aspect()))) {
                values.add(value);
            }
        }
        return values;
    }

    /**
     * @param aspect an aspect's wire id
     * @return the group its value is changed in: the {@code config} verb of that name
     */
    static String groupOf(String aspect) {
        if (aspect.startsWith("role.")) {
            return GROUP_ROLES;
        }
        if (aspect.startsWith("integration.")) {
            return GROUP_INTEGRATIONS;
        }
        if (aspect.startsWith("provider.")) {
            return GROUP_PROVIDERS;
        }
        return GROUP_PLAN_DEFAULTS;
    }

    private record ChosenValue(@Nullable String value) {
    }
}
