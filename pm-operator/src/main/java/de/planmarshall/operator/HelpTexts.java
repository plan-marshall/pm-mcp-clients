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

    /** {@code --no-input} of a verb that stops where it would ask. */
    static final String NO_INPUT = "Never ask; stop at the first choice not given (exit code 3)";

    /** {@code --no-input} of a write that can meet a newer value. */
    static final String NO_INPUT_CONFLICT = "Never ask; stop at a conflict (exit code 3)";

    /** {@code --no-input} of a verb that prints a draft where it would ask. */
    static final String NO_INPUT_DRAFT = "Never ask; print the draft and the commands that change it";

    /** {@code --no-input} of a verb whose only question is its confirmation. */
    static final String NO_INPUT_CONFIRMATION = "Never ask; stop at the confirmation";

    /** A project named by its id. */
    static final String PROJECT_ID = "Id of the project, as `projects` shows it";

    /** An epic named by its id. */
    static final String EPIC_ID = "Id of the epic, as the overview shows it";

    /** A role named by its id. */
    static final String ROLE = "Id of the role, as `roles list` shows it";

    /** A lesson named by its id. */
    static final String LESSON_ID = "Id of the lesson to read";

    /** A configuration key. */
    static final String CONFIG_KEY = "Key of the value, as `config show` lists it";

    /** The key of a credential entry. */
    static final String CREDENTIAL_KEY = "Key of the entry, as `config credentials` lists it";

    /** The project level of a credential entry. */
    static final String CREDENTIAL_PROJECT = "The entry of this project, by its id as `projects` shows it";

    private HelpTexts() {
    }
}
