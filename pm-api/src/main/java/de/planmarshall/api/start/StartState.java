/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.start;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * The closed list of the operator states of a start (State Catalogue, Starting from the Clients,
 * Recipe Choice, and Source Units; design <em>Starting Work</em>).
 * <p>
 * The state ids follow the operator-interaction scheme: the id is the wire value, and the
 * representation's {@code state.state_id} is that id. The list is closed and fails closed: a state
 * read from the wire that is not a member is refused by {@link #fromWire(String)}.
 */
public enum StartState {

    /** A plan's entry chooses between the sources and a recipe ({@code start.choose}). */
    CHOOSE("start.choose"),

    /** A plan's entry gathers its sources ({@code start.sources}). */
    SOURCES("start.sources"),

    /** A plan's entry is ready to create the plan ({@code start.ready}). */
    READY("start.ready"),

    /** A plan's entry chooses a recipe ({@code start.recipe}). */
    RECIPE("start.recipe"),

    /** A recipe's plan is being created ({@code start.recipe-create}). */
    RECIPE_CREATE("start.recipe-create"),

    /** The setup gate refused the start of a plan ({@code start.refused}). */
    REFUSED("start.refused"),

    /** The plan was created and the entry is done; the state names the plan ({@code start.committed}). */
    COMMITTED("start.committed"),

    /** An epic's entry gathers its sources ({@code start-epic.sources}). */
    EPIC_SOURCES("start-epic.sources"),

    /** An epic's entry is ready to create the epic ({@code start-epic.ready}). */
    EPIC_READY("start-epic.ready"),

    /** The setup gate refused the start of an epic ({@code start-epic.refused}). */
    EPIC_REFUSED("start-epic.refused"),

    /** An epic's entry offers an adoptable ledger ({@code start-epic.adopt}). */
    EPIC_ADOPT("start-epic.adopt"),

    /** An epic's ledger cannot be adopted ({@code start-epic.adopt-failed}). */
    EPIC_ADOPT_FAILED("start-epic.adopt-failed"),

    /**
     * The epic was created or adopted and the entry is done; the state names the epic
     * ({@code start-epic.committed}).
     */
    EPIC_COMMITTED("start-epic.committed"),

    /** A recipe is chosen from the offered ones ({@code recipe.choose}). */
    RECIPE_CHOOSE("recipe.choose"),

    /** A recipe's parameters are resolved and proposed ({@code recipe.parameters}). */
    RECIPE_PARAMETERS("recipe.parameters"),

    /** A recipe's plan is created ({@code recipe.create}). */
    RECIPE_STEP_CREATE("recipe.create");

    private final String wireValue;

    StartState(String wireValue) {
        this.wireValue = wireValue;
    }

    /**
     * @return the state id and wire value
     */
    public String wireValue() {
        return wireValue;
    }

    /**
     * @return the state id the operator representation carries
     */
    public String stateId() {
        return wireValue;
    }

    /**
     * @param kind the kind of work an entry starts
     * @return the terminal state in which a creation of that kind succeeded
     */
    public static StartState committedOf(EntryKind kind) {
        return kind.epic() ? EPIC_COMMITTED : COMMITTED;
    }

    /**
     * The state as the catalogue names it for the kind of work: the sources, the ready step and the
     * refusal of the gate have a name of their own in an epic's start.
     *
     * @param kind the kind of work an entry starts
     * @return this state, or its counterpart in an epic's start
     */
    public StartState in(EntryKind kind) {
        if (!kind.epic()) {
            return this;
        }
        return switch (this) {
            case SOURCES -> EPIC_SOURCES;
            case READY -> EPIC_READY;
            case REFUSED -> EPIC_REFUSED;
            case COMMITTED -> EPIC_COMMITTED;
            default -> this;
        };
    }

    /**
     * @return {@code true} at the ready step of a plan or an epic, the one step that creates the work
     */
    public boolean ready() {
        return this == READY || this == EPIC_READY;
    }

    /**
     * @return {@code true} if the setup gate refused the start of a plan or an epic
     */
    public boolean refused() {
        return this == REFUSED || this == EPIC_REFUSED;
    }

    /**
     * @return {@code true} if the entry's work was created, so the entry is done and offers no act
     */
    public boolean committed() {
        return this == COMMITTED || this == EPIC_COMMITTED;
    }

    /**
     * Resolves a state from its wire value or state id, ignoring case.
     *
     * @param value the wire value
     * @return the matching state, or {@code null} if none matches
     */
    public static @Nullable StartState fromWireOrNull(@Nullable String value) {
        if (value == null) {
            return null;
        }
        var clean = value.trim();
        return Arrays.stream(values())
                .filter(state -> state.wireValue.equalsIgnoreCase(clean))
                .findFirst()
                .orElse(null);
    }

    /**
     * Resolves a state from its wire value or state id, ignoring case.
     *
     * @param value the wire value
     * @return the matching state
     * @throws IllegalArgumentException if no state carries that value (fail-closed)
     */
    public static StartState fromWire(String value) {
        var state = fromWireOrNull(value);
        if (state == null) {
            throw new IllegalArgumentException("Unknown start state: " + value);
        }
        return state;
    }

    /**
     * @return the wire values of every state, in catalogue order
     */
    public static List<String> wireValues() {
        return new ArrayList<>(Arrays.stream(values()).map(StartState::wireValue).toList());
    }
}
