/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator.planview;

import java.util.List;

/**
 * One activity with an entry of each kind of the journal, and the lines both forms of the terminal
 * draw for it: the full-screen level and the scrollback of {@code plan <id> --activity <task>}.
 * The times of the entries are those of a clock in UTC.
 */
public final class ActivityKindsFixture {

    private static final String HEAD = "\"task_id\":\"TASK-003\",\"role\":\"implement\",\"harness\":\"claude\","
                        + "\"model\":\"sonnet\",\"attempt\":1,\"duration_seconds\":360,\"tokens_so_far\":48000";

    /**
     * The activity of {@code TASK-003}: a text, a call with its result, a failed call with its
     * result, a call without a result, a changed file, a turn, a link, a question and its
     * acknowledged answer, a signal, a refused connection, a differing model, the end of the
     * attempt, a kind no client knows, and a text the journal cut.
     */
    public static final String ALL_KINDS = activity("",
                        entry(1, "14:02:11", "harness", "text", "\"text\":\"Reading the relay's transport.\""),
                        entry(2, "14:02:14", "harness", "tool_call",
                                            "\"tool\":{\"name\":\"read\",\"target\":\"pm-relay/Transport.java\"}"),
                        entry(3, "14:02:15", "harness", "tool_result", "\"result\":{\"bytes\":2048,\"failed\":false}"),
                        entry(4, "14:02:20", "harness", "tool_call",
                                            "\"tool\":{\"name\":\"bash\",\"target\":\"./mvnw test\"}"),
                        entry(5, "14:02:58", "harness", "tool_result", "\"result\":{\"bytes\":4096,\"failed\":true}"),
                        entry(6, "14:02:59", "harness", "tool_call", "\"tool\":{\"name\":\"read\",\"target\":\"A.java\"}"),
                        entry(7, "14:03:02", "runtime", "file_changed", "\"path\":\"pm-relay/Transport.java\""),
                        entry(8, "14:03:05", "harness", "turn",
                                            "\"stop_reason\":\"tool_use\",\"usage\":{\"input_tokens\":1200}"),
                        entry(9, "14:03:40", "server", "link", "\"link\":{\"rel\":\"submit\",\"target\":\"TASK-003\"}"),
                        entry(10, "14:03:41", "server", "question", "\"question_id\":\"Q-014\""),
                        entry(11, "14:03:50", "server", "answer_ack", "\"question_id\":\"Q-014\""),
                        entry(12, "14:03:55", "server", "signal",
                                            "\"signal\":{\"signal\":\"repeating\",\"action\":\"nudge\"}"),
                        entry(13, "14:04:00", "server", "egress",
                                            "\"egress\":{\"destination\":\"registry.example.org:443\"}"),
                        entry(14, "14:04:05", "server", "model_differs",
                                            "\"launch_model\":\"sonnet\",\"served_model\":\"sonnet-5.5\""),
                        entry(15, "14:04:10", "server", "attempt_end", "\"end\":\"closed\",\"unmapped_lines\":0"),
                        entry(16, "14:04:15", "harness", "reasoning", "\"text\":\"hidden\""),
                        entry(17, "14:04:20", "harness", "text", "\"text\":\"cut text\",\"truncated\":true"));

    /** The lines of {@link #ALL_KINDS} in English. */
    public static final List<String> ENGLISH = List.of(
                        "  14:02:11  wrote     Reading the relay's transport.",
                        "  14:02:14  tool      read pm-relay/Transport.java  2 KB",
                        "  14:02:20  tool      bash ./mvnw test  failed \u00b7 4 KB",
                        "  14:02:59  tool      read A.java",
                        "  14:03:02  changed   pm-relay/Transport.java",
                        "  14:03:40  link      submits TASK-003",
                        "  14:03:41  asked     Q-014",
                        "  14:03:50  answer received Q-014",
                        "  14:03:55  off track repeating: nudged",
                        "  14:04:00  refused   connection to registry.example.org:443",
                        "  14:04:05  model     answered by sonnet-5.5 instead of sonnet",
                        "  14:04:10  ended     attempt 1: closed the task",
                        "  14:04:15  other     reasoning",
                        "  14:04:20  wrote     cut text \u2026");

    /** The lines of {@link #ALL_KINDS} in German. */
    public static final List<String> GERMAN = List.of(
                        "  14:02:11  schrieb   Reading the relay's transport.",
                        "  14:02:14  Werkzeug  read pm-relay/Transport.java  2 KB",
                        "  14:02:20  Werkzeug  bash ./mvnw test  fehlgeschlagen \u00b7 4 KB",
                        "  14:02:59  Werkzeug  read A.java",
                        "  14:03:02  ge\u00e4ndert  pm-relay/Transport.java",
                        "  14:03:40  Link      \u00fcbergibt TASK-003",
                        "  14:03:41  fragte    Q-014",
                        "  14:03:50  Antwort erhalten Q-014",
                        "  14:03:55  vom Weg ab wiederholend: angesto\u00dfen",
                        "  14:04:00  abgelehnt Verbindung zu registry.example.org:443",
                        "  14:04:05  Modell    beantwortet von sonnet-5.5 statt sonnet",
                        "  14:04:10  beendet   Versuch 1: Aufgabe geschlossen",
                        "  14:04:15  Sonstiges reasoning",
                        "  14:04:20  schrieb   cut text \u2026");

    private ActivityKindsFixture() {
    }

    /**
     * @param seq     the entry's position in the journal
     * @param time    the entry's time of day, in UTC
     * @param source  who recorded the entry
     * @param kind    the entry's kind
     * @param members the member of its kind as JSON members, or empty
     * @return one entry in the form of the journal's schema, of attempt 1
     */
    public static String entry(int seq, String time, String source, String kind, String members) {
        return "{\"format_version\":1,\"seq\":" + seq + ",\"attempt\":1,\"source\":\"" + source + "\",\"kind\":\""
                            + kind + "\",\"at\":\"2026-12-23T" + time + "Z\"" + (members.isEmpty() ? "" : "," + members)
                            + "}";
    }

    /**
     * @param extra   further members of the task's activity as JSON members, or empty
     * @param entries the entries of the journal
     * @return the activity of {@code TASK-003} with these entries
     */
    public static String activity(String extra, String... entries) {
        return "{" + HEAD + ",\"entries\":[" + String.join(",", entries) + "]"
                            + (extra.isEmpty() ? "" : "," + extra) + "}";
    }
}
