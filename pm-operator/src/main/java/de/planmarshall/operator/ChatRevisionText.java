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
import java.util.Map;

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
    /** The key that opens the acts in every view, the same in every language. */
    private static final String ACTIONS_KEY = "a";

    private ChatRevisionText() {
    }

    /**
     * @param locale   the interface locale
     * @param revision the revision accepted in a chat
     * @param planId   the plan it belongs to
     * @return the line, with the key of the menu that holds the chat ({@code a actions}) or the origin of the chat that proposed it
     */
    public static String line(String locale, QueuedRevision revision, String planId) {
        var args = new LinkedHashMap<String, Object>();
        revision.applies().args().forEach((name, value) -> args.put(name,
                            value instanceof String text ? OutputSafety.stripControlSequences(text) : value));
        // The runtime names the point the revision applies at
        // (pm-mcp-core/doc/specification/state-catalogue.adoc#chat, `chat.applies.after_task` or
        // `chat.applies.on_start` while the plan is paused); the client prints that word and adds
        // no rule of its own.
        var onStart = revision.applies().key().endsWith(ON_START);
        args.put("applies", onStart ? ON_START : AFTER_TASK);
        args.put("plan", OutputSafety.stripControlSequences(planId));
        var unscheduled = args.get("task_id") == null && !onStart;
        var text = unscheduled
                            ? MessageCatalogue.format(locale, "control.chat.revision_queued_unscheduled", Map.of())
                            : MessageCatalogue.format(locale, "control.chat.revision_queued", args);
        if (revision.chatOpen()) {
            // The views give the letter of the chat to a key of their own; the chat is an act of the menu.
            return text + "   " + ACTIONS_KEY + " " + MessageCatalogue.format(locale, "operator.plan.keys.actions", Map.of());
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
