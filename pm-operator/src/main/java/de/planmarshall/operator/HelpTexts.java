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

/**
 * The descriptions several verbs share in their help, so that the same option reads the same in
 * every verb ({@code 01-commands.adoc}): each says what the value is and where its allowed values
 * are listed, never an internal code and never only the option's name.
 */
final class HelpTexts {

    /** The catalogue key of {@link #NO_INPUT}. */
    static final String NO_INPUT_KEY = "operator.option.no_input";

    /** The catalogue key of {@link #NO_INPUT_CONFLICT}. */
    static final String NO_INPUT_CONFLICT_KEY = "operator.option.no_input_conflict";

    /** The catalogue key of {@link #NO_INPUT_CHAT}. */
    static final String NO_INPUT_CHAT_KEY = "operator.option.no_input_chat";

    /** The catalogue key of {@link #PLAN_ID}. */
    static final String PLAN_ID_KEY = "plan.parameter.plan_id";

    /** The catalogue key of {@link #EPIC_ID}. */
    static final String EPIC_ID_KEY = "epic.parameter.epic_id";

    /** The catalogue key of {@link #NO_INPUT_DRAFT}. */
    static final String NO_INPUT_DRAFT_KEY = "operator.option.no_input_draft";

    /** The catalogue key of {@link #PROJECT_OPTION}. */
    static final String PROJECT_OPTION_KEY = "operator.option.project";

    /** The catalogue key of {@link #WATCH_VIEW}. */
    static final String WATCH_VIEW_KEY = "operator.option.watch";

    /** {@code --no-input} of a verb that stops where it would ask. */
    static final String NO_INPUT = "Never ask; stop at the first choice not given (exit code 3)";

    /** {@code --no-input} of a write that can meet a newer value. */
    static final String NO_INPUT_CONFLICT = "Never ask; stop at a conflict (exit code 3)";

    /** {@code --no-input} of a verb that prints a draft where it would ask. */
    static final String NO_INPUT_DRAFT = "Never ask; print the draft and the commands that change it";

    /** {@code --no-input} of a verb whose only question is its confirmation. */
    static final String NO_INPUT_CONFIRMATION = "Never ask; stop at the confirmation";

    /** {@code --no-input} of a chat, which cannot go on without the operator. */
    static final String NO_INPUT_CHAT = "Never ask; the chat needs you at every turn, so it is refused";

    /** A plan named by its id. */
    static final String PLAN_ID = "Id of the plan, as `plans` shows it";

    /** {@code --watch} of the printed plan, which is read and printed once. */
    static final String WATCH_PLAN = "Print the plan once into the scrollback; it is not followed yet";

    /** {@code --document} of a start. */
    static final String ADD_DOCUMENT = "A document the work starts from; repeat the option for several";

    /** {@code --by-others} of a start. */
    static final String ADD_BY_OTHERS = "The documents are written by others";

    /** {@code --issue} of a start. */
    static final String ADD_ISSUE = "An issue the work starts from, as URL or number; repeat the option for several";

    /** {@code --copy} of a start. */
    static final String ADD_COPY = "Copy the documents; the originals stay where they are. Excludes --move";

    /** {@code --move} of a start. */
    static final String ADD_MOVE = "Move the documents instead of copying them. Excludes --copy";

    /** {@code --entry} of a start. */
    static final String ADD_ENTRY = "Id of an open entry to go on with, instead of starting a new one";

    /** A project named by its id. */
    static final String PROJECT_ID = "Id of the project, as `projects` shows it";

    /** {@code --project} of a verb the selector serves ({@link ProjectSelector}). */
    static final String PROJECT_OPTION = PROJECT_ID + "; . for the one of this folder, ? to choose";

    /** {@code --project} of a verb that knows the epic's own project. */
    static final String EPIC_PROJECT = PROJECT_OPTION + "; without it the epic's own";

    /** {@code --watch} of a printed view. */
    static final String WATCH_VIEW = "Follow the view: print it again when it changes, until Ctrl+C";

    /** An epic named by its id. */
    static final String EPIC_ID = "Id of the epic, as the overview shows it";

    /** A role named by its id. */
    static final String ROLE = "Id of the role, as `roles list` shows it";

    /** A lesson named by its id. */
    static final String LESSON_ID = "Id of the lesson to read";

    /** A configuration key. */
    static final String CONFIG_KEY = "Key of the value, as `config show` lists it";

    /** The key of a credential entry. */
    static final String CREDENTIAL_KEY = "Key of the entry, as `config` lists it";

    /** The project level of a credential entry. */
    static final String CREDENTIAL_PROJECT = "The entry of this project, by its id as `projects` shows it";

    private HelpTexts() {
    }
}
