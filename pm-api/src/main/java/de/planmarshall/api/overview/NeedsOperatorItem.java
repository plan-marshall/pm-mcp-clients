/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.overview;

import java.io.IOException;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.json.JsonFormatException;
import de.planmarshall.api.json.JsonTree;

/**
 * One item of the one list of everything that waits (UC-PLN-7).
 * <p>
 * The runtime derives it on read from the item's own place; a client keeps the order it is served
 * in and sorts nothing.
 *
 * @param kind    the closed kind of the wait
 * @param link    the path of the item itself, an absolute path of the local API, or {@code null}
 * @param project the project it belongs to, or {@code null} for the machine's own items
 * @param epic    the epic it belongs to, or {@code null}
 * @param plan    the plan it belongs to, or {@code null}
 * @param since   when it started to wait, or {@code null} when the runtime measures none
 * @param blocks  what it blocks: one value of {@code plan}, {@code epic}, {@code setup},
 *                {@code entry}, {@code task} or {@code nothing}; an absent or blank value, and a
 *                value this version does not know, read as {@link #BLOCKS_OTHER}
 * @param title   of a {@code decision} its title, plain text that may come from outside the runtime and
 *                is shown as text only; {@code null} for every other kind and for a decision without one
 * @param disk    of a {@code disk_short} the disk that is short; {@code null} for every other kind and
 *                where the runtime does not name it
 */
public record NeedsOperatorItem(
        NeedsOperatorKind kind,
        @Nullable String link,
        @Nullable WorkLocation project,
        @Nullable WorkLocation epic,
        @Nullable WorkLocation plan,
        @Nullable Instant since,
        String blocks,
        @Nullable String title,
        @Nullable DiskState disk
) {

    /**
     * The values the one vocabulary of "what it blocks" carries, the same list a decision carries.
     */
    public static final Set<String> BLOCKS_VALUES =
            Set.of("plan", "epic", "setup", "entry", "task", "nothing");

    /**
     * The word for a value this version does not know: a runtime that serves a value added after
     * this client was built still renders a row, as an unknown kind does through
     * {@link NeedsOperatorKind#OTHER}, instead of failing the whole list or claiming the item
     * blocks no work. No runtime serves this value.
     */
    public static final String BLOCKS_OTHER = "other";

    private static final String BLOCKS_KEY = "blocks";
    private static final String TITLE_KEY = "title";
    private static final String DISK_KEY = "disk";

    public NeedsOperatorItem {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(blocks, BLOCKS_KEY);
        title = kind == NeedsOperatorKind.DECISION && title != null && !title.isBlank() ? title : null;
        disk = kind == NeedsOperatorKind.DISK_SHORT ? disk : null;
    }

    /**
     * An item without a title, as every kind but a decision is.
     *
     * @param kind    see the record
     * @param link    see the record
     * @param project see the record
     * @param epic    see the record
     * @param plan    see the record
     * @param since   see the record
     * @param blocks  see the record
     */
    public NeedsOperatorItem(
            NeedsOperatorKind kind,
            @Nullable String link,
            @Nullable WorkLocation project,
            @Nullable WorkLocation epic,
            @Nullable WorkLocation plan,
            @Nullable Instant since,
            String blocks
    ) {
        this(kind, link, project, epic, plan, since, blocks, null, null);
    }

    /**
     * @return the map representation
     */
    public Map<String, Object> toMap() {
        var map = new LinkedHashMap<String, Object>();
        map.put("kind", kind.value());
        if (link != null) {
            map.put("link", link);
        }
        if (project != null) {
            map.put("project", project.toMap());
        }
        if (epic != null) {
            map.put("epic", epic.toMap());
        }
        if (plan != null) {
            map.put("plan", plan.toMap());
        }
        if (since != null) {
            map.put("since", since.toString());
        }
        map.put(BLOCKS_KEY, blocks);
        if (title != null) {
            map.put(TITLE_KEY, title);
        }
        if (disk != null) {
            map.put(DISK_KEY, disk.toMap());
        }
        return map;
    }

    /**
     * @return the JSON representation
     */
    public String toJson() {
        return JsonTree.write(toMap());
    }

    /**
     * Parses one item.
     *
     * @param map the map representation
     * @return the parsed item
     * @throws IOException on format failure
     */
    public static NeedsOperatorItem fromMap(Map<String, Object> map) throws IOException {
        Objects.requireNonNull(map, "map");
        var wire = JsonTree.string(map, "kind");
        if (wire == null || wire.isBlank()) {
            throw new JsonFormatException("Missing kind in NeedsOperatorItem");
        }
        var kind = NeedsOperatorKind.fromWireOrOther(wire);
        return new NeedsOperatorItem(
                kind,
                JsonTree.string(map, "link"),
                WorkLocation.fromValue(map.get("project")),
                WorkLocation.fromValue(map.get("epic")),
                WorkLocation.fromValue(map.get("plan")),
                instantOf(JsonTree.string(map, "since")),
                blocksOf(map),
                titleOf(map),
                kind == NeedsOperatorKind.DISK_SHORT ? diskOf(map) : null);
    }

    private static @Nullable DiskState diskOf(Map<String, Object> map) throws IOException {
        var disk = JsonTree.object(map, DISK_KEY);
        return disk != null ? DiskState.fromMap(disk) : null;
    }

    /**
     * @param map the map representation
     * @return the title the runtime names, or {@code null}; the record keeps it for a decision only
     */
    private static @Nullable String titleOf(Map<String, Object> map) {
        return JsonTree.string(map, TITLE_KEY);
    }

    /**
     * Reads what the item blocks: an absent or blank value reads as {@link #BLOCKS_OTHER}, the arm a
     * value outside the vocabulary already takes, so a runtime that omits it never fails the whole
     * list and no row claims the item blocks no work; a value added after this version was built
     * reads the same way.
     *
     * @param map the map representation
     * @return the value of the vocabulary, or {@link #BLOCKS_OTHER}
     */
    private static String blocksOf(Map<String, Object> map) {
        var wire = JsonTree.string(map, BLOCKS_KEY);
        if (wire == null || wire.isBlank()) {
            return BLOCKS_OTHER;
        }
        var value = wire.trim().toLowerCase(Locale.ROOT);
        return BLOCKS_VALUES.contains(value) ? value : BLOCKS_OTHER;
    }

    /**
     * Parses one item from a JSON object.
     *
     * @param json the JSON object
     * @return the parsed item
     * @throws IOException on format failure
     */
    public static NeedsOperatorItem fromJson(String json) throws IOException {
        var map = JsonTree.asObject(JsonTree.parse(json));
        if (map == null) {
            throw new JsonFormatException("Expected JSON object for NeedsOperatorItem");
        }
        return fromMap(map);
    }

    /**
     * @param value an RFC 3339 timestamp, or {@code null}
     * @return the instant, or {@code null} when absent or unreadable
     */
    static @Nullable Instant instantOf(@Nullable String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Instant.parse(value);
        } catch (DateTimeParseException _) {
            return null;
        }
    }
}
