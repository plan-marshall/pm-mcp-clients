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
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.control.EpicResource;

/**
 * The action dialogues as the full-screen views call them.
 *
 * <p>The views live in their own packages and know nothing of the dialogues' inputs and outputs;
 * this facade is the one seam between them. It runs the action's dialogue, the hold's acts, and the
 * read-only chat about ended work.
 */
public final class OperatorActions {

    private OperatorActions() {
    }

    /**
     * Runs one action of a plan or an epic.
     *
     * @param context the operator context
     * @param out     the console's output, where the dialogue writes its lines
     * @param kind    {@code plan} or {@code epic}
     * @param id      the subject
     * @param action  the action the runtime offered
     * @param epic    the epic as the view holds it, or {@code null}
     * @param holdId  the hold an act belongs to, or {@code null}
     * @return the dialogue's exit code
     * @throws IOException on transport failure
     */
    public static int run(OperatorContext context, PrintWriter out, String kind, String id, String action,
                        @Nullable EpicResource epic, @Nullable String holdId) throws IOException {
        return WorkActionDialogue.run(context, out, kind, id, action, false,
                            new WorkActionDialogue.ActContext(epic, holdId));
    }

    /**
     * Runs a findings or watches review.
     *
     * @param context  the operator context
     * @param out      the console's output
     * @param epicId   the epic
     * @param register {@code findings} or {@code watches}
     * @return the exit code
     * @throws IOException on transport failure
     */
    public static int runReview(OperatorContext context, PrintWriter out, String epicId, String register)
                        throws IOException {
        return ReviewDialogue.run(context, out, epicId, register, false);
    }

    /**
     * Runs the dialogue of what holds a plan or an epic.
     *
     * @param context the operator context
     * @param out     the console's output
     * @param kind    {@code plan} or {@code epic}
     * @param id      the subject
     * @param holdId  the hold, or {@code null} for the first
     * @return the exit code
     * @throws IOException on transport failure
     */
    public static int runHold(OperatorContext context, PrintWriter out, String kind, String id,
                        @Nullable String holdId) throws IOException {
        return HoldDialogue.run(context, out, kind, id, holdId, null, false);
    }

    /**
     * Sends one act of an alongside landing; an act that cannot be taken back asks first.
     *
     * @param context   the operator context
     * @param out       the console's output
     * @param projectId the landing's project
     * @param unit      the landing's unit
     * @param action    the act the menu offered
     * @return the exit code
     * @throws IOException on transport failure
     */
    public static int landing(OperatorContext context, PrintWriter out, String projectId, String unit, String action)
                        throws IOException {
        return WorkActionDialogue.landing(context, out, projectId, unit, action);
    }

    /**
     * @param epic the epic
     * @return the plan the epic's next-work action starts: its first staged plan that waits for
     *         nothing, or {@code null}
     */
    public static @Nullable String nextLaunchable(EpicResource epic) {
        return WorkActionDialogue.nextLaunchable(epic);
    }

    /**
     * Runs the read-only chat about ended work.
     *
     * @param context the operator context
     * @param out     the console's output
     * @param kind    {@code plan} or {@code epic}
     * @param id      the ended subject
     * @return the exit code
     * @throws IOException on transport failure
     */
    public static int chatAboutEnded(OperatorContext context, PrintWriter out, String kind, String id)
                        throws IOException {
        // The dialogue accepts the follow-up on the runtime, which opens the start and names no way
        // to the entry: it says so and nothing is started a second time here (PLAN-161, D2).
        // A Ctrl+C in it leads back to the view that opened it, as the leave key does.
        return ActionSupport.leaveBack(WorkChatDialogue.run(context, out, kind, id, true, false));
    }
}
