/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.process;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.json.JsonFormatException;
import de.planmarshall.api.json.JsonTree;

/**
 * One entry of a worker's activity, as the runtime writes it into the task's journal and serves it
 * to the clients (PM-WORK-7, UC-PLN-1).
 *
 * <p>The entry is the journal's own: the head every entry carries ({@code seq}, {@code attempt},
 * {@code source}, {@code kind}, {@code at}) and the member of its kind, nested where the journal
 * nests it. A client adds no member of its own and reads no other form.
 *
 * <p>The reader is lenient: a member of the wrong type, and a nested member that lacks what it
 * requires, is dropped, and a kind outside {@link ActivityEntryKind} is kept as it arrived, so one
 * entry a client cannot read never costs the rest of the activity. Every text, target, path and
 * destination is untrusted and is shown as plain text only.
 *
 * @param seq           the entry's position in the task's journal, never reused; {@code 0} when absent
 * @param attempt       the attempt of the task the entry belongs to; {@code 0} when absent
 * @param source        who recorded the entry: {@code harness}, {@code runtime} or {@code server}
 * @param kind          the entry's kind as it arrived; {@link #knownKind()} says whether it is known
 * @param at            when the entry was recorded, an ISO-8601 instant; empty when absent
 * @param text          {@code text}: what the model wrote, cut to the runtime's bound
 * @param truncated     {@code text}: whether the text was cut
 * @param tool          {@code tool_call}: the tool and its target
 * @param result        {@code tool_result}: the size of the result and whether the call failed
 * @param callId        {@code tool_call} and {@code tool_result}: the harness's own id of the call, by
 *                      which a result is paired with its call; untrusted, compared only and never shown
 * @param path          {@code file_changed}: one path relative to the worktree
 * @param stopReason    {@code turn}: the turn's stop reason, where the harness profile maps one
 * @param link          {@code link}: the link of the task the worker followed
 * @param questionId    {@code question} and {@code answer_ack}: the question's id
 * @param signal        {@code signal}: the off-track signal and what the server did
 * @param egress        {@code egress}: the destination the worker's egress proxy refused
 * @param launchModel   {@code model_differs}: the model the worker was launched with
 * @param servedModel   {@code model_differs}: the model that answered
 * @param end           {@code attempt_end}: how the attempt ended
 * @param unmappedLines {@code attempt_end}: the output lines of the attempt that matched no mapping
 */
public record ActivityEntry(
        long seq,
        int attempt,
        String source,
        String kind,
        String at,
        @Nullable String text,
        boolean truncated,
        @Nullable Tool tool,
        @Nullable Result result,
        @Nullable String callId,
        @Nullable String path,
        @Nullable String stopReason,
        @Nullable Link link,
        @Nullable String questionId,
        @Nullable Signal signal,
        @Nullable Egress egress,
        @Nullable String launchModel,
        @Nullable String servedModel,
        @Nullable String end,
        @Nullable Long unmappedLines
) {
    /** The version of the entry's format, the only one the journal writes. */
    public static final int FORMAT_VERSION = 1;

    /** The longest {@code call_id} the journal writes. */
    private static final int MAX_CALL_ID_LENGTH = 128;

    private static final String KEY_KIND = "kind";
    private static final String KEY_CALL_ID = "call_id";
    private static final String KEY_TARGET = "target";
    private static final String KEY_SIGNAL = "signal";
    private static final String KEY_SOURCE = "source";
    private static final String KEY_ACTION = "action";
    private static final String KEY_DESTINATION = "destination";
    private static final String KEY_FAILED = "failed";

    public ActivityEntry {
        Objects.requireNonNull(source, KEY_SOURCE);
        Objects.requireNonNull(kind, KEY_KIND);
        Objects.requireNonNull(at, "at");
    }

    /**
     * The tool of a {@code tool_call} entry.
     *
     * @param name   the tool's name
     * @param target a path, a command line or a server link with its id, or {@code null}
     */
    public record Tool(String name, @Nullable String target) {

        public Tool {
            Objects.requireNonNull(name, "name");
        }

        private Map<String, @Nullable Object> toMap() {
            var map = new LinkedHashMap<String, @Nullable Object>();
            map.put("name", name);
            map.put(KEY_TARGET, target);
            return map;
        }

        private static @Nullable Tool read(@Nullable Object value) {
            var map = JsonTree.asObject(value);
            var name = JsonTree.string(map, "name");
            return name != null ? new Tool(name, JsonTree.string(map, KEY_TARGET)) : null;
        }
    }

    /**
     * The result of a {@code tool_result} entry: its size and its failure, never its content.
     *
     * @param bytes  the size of the result in bytes
     * @param failed whether the call failed
     */
    public record Result(long bytes, boolean failed) {

        private Map<String, Object> toMap() {
            var map = new LinkedHashMap<String, Object>();
            map.put("bytes", bytes);
            map.put(KEY_FAILED, failed);
            return map;
        }

        private static @Nullable Result read(@Nullable Object value) {
            var map = JsonTree.asObject(value);
            if (map == null) {
                return null;
            }
            var bytes = number(map, "bytes");
            return bytes != null && map.get(KEY_FAILED) instanceof Boolean failed
                    ? new Result(bytes.longValue(), failed)
                    : null;
        }
    }

    /**
     * The link of a {@code link} entry.
     *
     * @param rel    the relation the worker followed ({@code ack}, {@code submit}, {@code ask},
     *               {@code consult}, {@code yield}, {@code infeasible})
     * @param target the entity or the role the link names, or {@code null}
     */
    public record Link(String rel, @Nullable String target) {

        public Link {
            Objects.requireNonNull(rel, "rel");
        }

        private Map<String, @Nullable Object> toMap() {
            var map = new LinkedHashMap<String, @Nullable Object>();
            map.put("rel", rel);
            map.put(KEY_TARGET, target);
            return map;
        }

        private static @Nullable Link read(@Nullable Object value) {
            var map = JsonTree.asObject(value);
            var rel = JsonTree.string(map, "rel");
            return rel != null ? new Link(rel, JsonTree.string(map, KEY_TARGET)) : null;
        }
    }

    /**
     * The off-track signal of a {@code signal} entry.
     *
     * @param signal the signal, a value of {@link OffTrackSignal}
     * @param action what the server did, a value of {@link OffTrackAction}
     */
    public record Signal(String signal, String action) {

        public Signal {
            Objects.requireNonNull(signal, KEY_SIGNAL);
            Objects.requireNonNull(action, KEY_ACTION);
        }

        private Map<String, Object> toMap() {
            var map = new LinkedHashMap<String, Object>();
            map.put(KEY_SIGNAL, signal);
            map.put(KEY_ACTION, action);
            return map;
        }

        private static @Nullable Signal read(@Nullable Object value) {
            var map = JsonTree.asObject(value);
            var signal = JsonTree.string(map, KEY_SIGNAL);
            var action = JsonTree.string(map, KEY_ACTION);
            return signal != null && action != null ? new Signal(signal, action) : null;
        }
    }

    /**
     * The refused connection of an {@code egress} entry.
     *
     * @param destination the {@code host:port} the worker's egress proxy refused
     */
    public record Egress(String destination) {

        public Egress {
            Objects.requireNonNull(destination, KEY_DESTINATION);
        }

        private static @Nullable Egress read(@Nullable Object value) {
            var destination = JsonTree.string(JsonTree.asObject(value), KEY_DESTINATION);
            return destination != null ? new Egress(destination) : null;
        }
    }

    /**
     * @return the entry's kind, or {@code null} for a kind outside the closed list, which a client
     *         shows as an entry it does not know and never as text the model wrote
     */
    public @Nullable ActivityEntryKind knownKind() {
        return ActivityEntryKind.fromValue(kind);
    }

    /**
     * @return the entry in the form of the journal's schema: its head, and each member it carries
     */
    public Map<String, Object> toMap() {
        var map = new LinkedHashMap<String, Object>();
        map.put("format_version", FORMAT_VERSION);
        map.put("seq", seq);
        map.put("attempt", attempt);
        map.put(KEY_SOURCE, source);
        map.put(KEY_KIND, kind);
        map.put("at", at);
        putIfPresent(map, "text", text);
        if (truncated) {
            map.put("truncated", true);
        }
        putIfPresent(map, "tool", tool != null ? tool.toMap() : null);
        putIfPresent(map, "result", result != null ? result.toMap() : null);
        putIfPresent(map, KEY_CALL_ID, callId);
        putIfPresent(map, "path", path);
        putIfPresent(map, "stop_reason", stopReason);
        putIfPresent(map, "link", link != null ? link.toMap() : null);
        putIfPresent(map, "question_id", questionId);
        putIfPresent(map, KEY_SIGNAL, signal != null ? signal.toMap() : null);
        putIfPresent(map, "egress", egress != null ? Map.of(KEY_DESTINATION, egress.destination()) : null);
        putIfPresent(map, "launch_model", launchModel);
        putIfPresent(map, "served_model", servedModel);
        putIfPresent(map, "end", end);
        putIfPresent(map, "unmapped_lines", unmappedLines);
        return map;
    }

    private static void putIfPresent(Map<String, Object> map, String name, @Nullable Object value) {
        if (value != null) {
            map.put(name, value);
        }
    }

    /**
     * @return the entry as JSON, in the form of the journal's schema
     */
    public String toJson() {
        return JsonTree.write(toMap());
    }

    /**
     * Reads an entry. The turn's {@code usage} is read past: no client shows it.
     *
     * @param map the JSON object of the entry
     * @return the entry, with every member the object carries in its own type
     */
    public static ActivityEntry fromMap(Map<String, Object> map) {
        Objects.requireNonNull(map, "map");
        var seq = number(map, "seq");
        var attempt = number(map, "attempt");
        var unmappedLines = number(map, "unmapped_lines");
        return new ActivityEntry(
                seq != null ? seq.longValue() : 0L,
                attempt != null ? attempt.intValue() : 0,
                orEmpty(JsonTree.string(map, KEY_SOURCE)),
                orEmpty(JsonTree.string(map, KEY_KIND)),
                orEmpty(JsonTree.string(map, "at")),
                JsonTree.string(map, "text"),
                isTrue(map, "truncated"),
                Tool.read(map.get("tool")),
                Result.read(map.get("result")),
                readCallId(map),
                JsonTree.string(map, "path"),
                JsonTree.string(map, "stop_reason"),
                Link.read(map.get("link")),
                JsonTree.string(map, "question_id"),
                Signal.read(map.get(KEY_SIGNAL)),
                Egress.read(map.get("egress")),
                JsonTree.string(map, "launch_model"),
                JsonTree.string(map, "served_model"),
                JsonTree.string(map, "end"),
                unmappedLines != null ? unmappedLines.longValue() : null
        );
    }

    /**
     * @return the harness's id of the call on a call and on a result, or {@code null} for every other
     *         kind and for a value the journal's schema does not allow, which pairs nothing
     */
    private static @Nullable String readCallId(Map<String, Object> map) {
        var kind = ActivityEntryKind.fromValue(JsonTree.string(map, KEY_KIND));
        if (kind != ActivityEntryKind.TOOL_CALL && kind != ActivityEntryKind.TOOL_RESULT) {
            return null;
        }
        return map.get(KEY_CALL_ID) instanceof String callId && !callId.isEmpty()
                && callId.codePointCount(0, callId.length()) <= MAX_CALL_ID_LENGTH ? callId : null;
    }

    /**
     * @return the member as a number, or {@code null} for any other value: a string that spells a
     *         number is a member of the wrong type, as it is to the web app's reader
     */
    private static @Nullable Number number(Map<String, Object> map, String name) {
        return map.get(name) instanceof String ? null : JsonTree.number(map, name);
    }

    private static String orEmpty(@Nullable String value) {
        return value != null ? value : "";
    }

    private static boolean isTrue(@Nullable Map<String, Object> map, String name) {
        return map != null && Boolean.TRUE.equals(map.get(name));
    }

    /**
     * @param json the JSON of one entry
     * @return the entry
     * @throws IOException if the JSON is malformed or is not an object
     */
    public static ActivityEntry fromJson(String json) throws IOException {
        var obj = JsonTree.asObject(JsonTree.parse(json));
        if (obj == null) {
            throw new JsonFormatException("Expected JSON object for ActivityEntry");
        }
        return fromMap(obj);
    }
}
