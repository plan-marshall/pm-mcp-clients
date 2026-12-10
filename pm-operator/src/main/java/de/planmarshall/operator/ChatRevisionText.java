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

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.chat.ChatSubjectKind;
import de.planmarshall.api.chat.QueuedRevision;
import de.planmarshall.api.message.MessageCatalogue;

/**
 * The one wording of a plan's queued revision, shared by the plan view and the overview row
 * ({@code doc/design/shared/plan-view.adoc#chat-revision}): {@code Revision from the chat queued ·
 * applies after TASK-4}, with the way to the chat that proposed it while that chat is open, and
 * where it came from once that chat has ended.
 */
public final class ChatRevisionText {

    private static final String ON_START = "on_start";
    private static final String AFTER_TASK = "after_task";
    private static final String PAUSED = "paused";

    private ChatRevisionText() {
    }

    /**
     * @param locale     the interface locale
     * @param revision   the revision accepted in a chat
     * @param planId     the plan it belongs to
     * @param phaseState the plan's phase state as the runtime sends it ({@code running}, {@code pausing},
     *                   {@code paused}, {@code waiting}/{@code waiting_for_you}, {@code held}), or
     *                   {@code null} for a plan whose state was not read
     * @return the line, with {@code h) chat} or the origin of the chat that proposed it
     */
    public static String line(String locale, QueuedRevision revision, String planId, @Nullable String phaseState) {
        var args = new LinkedHashMap<String, Object>();
        revision.applies().args().forEach((name, value) -> args.put(name,
                            value instanceof String text ? OutputSafety.stripControlSequences(text) : value));
        // A paused plan shows the revision applying when it starts again, never at a task boundary it
        // does not reach while paused (doc/design/shared/plan-view.adoc#chat-revision). The other
        // states keep the point the revision itself names, because the client cannot know when such a
        // plan reaches the boundary: `pausing` reaches it before the pause, `waiting` once the answer
        // comes, `held` once the hold is released, and `running` has it ahead.
        var state = phaseState == null ? null : phaseState.trim().toLowerCase(Locale.ROOT);
        var paused = PAUSED.equals(state);
        var onStart = paused || revision.applies().key().endsWith(ON_START);
        args.put("applies", onStart ? ON_START : AFTER_TASK);
        args.put("plan", OutputSafety.stripControlSequences(planId));
        var unscheduled = args.get("task_id") == null && !onStart;
        var text = unscheduled
                            ? MessageCatalogue.format(locale, "control.chat.revision_queued_unscheduled", Map.of())
                            : MessageCatalogue.format(locale, "control.chat.revision_queued", args);
        if (revision.chatOpen()) {
            return text + "   " + MessageCatalogue.format(locale, "operator.actions.key.chat", Map.of())
                                + ") " + MessageCatalogue.format(locale, "operator.actions.chat.label", Map.of());
        }
        return text + "   " + origin(locale, revision);
    }

    private static String origin(String locale, QueuedRevision revision) {
        var subject = revision.subject();
        if (subject.kind() == ChatSubjectKind.DECISION) {
            var id = subject.id();
            var decisionId = id.substring(id.lastIndexOf('/') + 1);
            return MessageCatalogue.format(locale, "control.chat.revision_origin", Map.of(
                                "origin", "decision",
                                "id", OutputSafety.stripControlSequences(decisionId)));
        }
        return MessageCatalogue.format(locale, "control.chat.revision_origin", Map.of("origin", "other"));
    }
}
