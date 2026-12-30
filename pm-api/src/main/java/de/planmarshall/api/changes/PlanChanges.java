/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.changes;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import de.planmarshall.api.json.JsonFormatException;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.overview.ChangeSize;

/**
 * The list of the files a plan changed, at the plan's last capture
 * ({@code 01-processes-and-transport.adoc#plan-changes}).
 * <p>
 * The list names the capture's {@code head} and {@code base_ref} and the files in path order. A
 * runtime that cuts the list answers its files up to the bound and {@code truncated} with the count
 * of the files it left out; a cut list therefore answers the files it carries, and its totals cover
 * the listed files only. The plan's whole size is the process {@code change}, never the list's
 * totals. The answer as a whole, refusals included, is a {@link PlanChangesAnswer}.
 *
 * @param head         the commit the capture measured
 * @param baseRef      the base the capture measured against
 * @param files        the changed files, in path order
 * @param truncated    whether the runtime left files out of the answer
 * @param filesOmitted the count of the files left out, {@code 0} when nothing was cut
 * @param commits      the plan's own commits up to the head, newest first; empty where the runtime names none
 */
public record PlanChanges(
        String head,
        String baseRef,
        List<PlanChangedFile> files,
        boolean truncated,
        int filesOmitted,
        List<PlanCommit> commits
) {

    private static final String FIELD_HEAD = "head";
    private static final String FIELD_BASE_REF = "base_ref";
    private static final String FIELD_FILES = "files";
    private static final String FIELD_TRUNCATED = "truncated";
    private static final String FIELD_FILES_OMITTED = "files_omitted";
    private static final String FIELD_COMMITS = "commits";

    public PlanChanges {
        Objects.requireNonNull(head, "head");
        Objects.requireNonNull(baseRef, "baseRef");
        files = files != null ? List.copyOf(files) : List.of();
        commits = commits != null ? List.copyOf(commits) : List.of();
        requireCoherentCut(truncated, filesOmitted);
    }

    /**
     * Holds a list's cut, and its count of files left out, to the one coherence a client can rely
     * on: a cut list names a count above {@code 0}, and a list cut by nothing names no count.
     *
     * @param truncated    whether the runtime left files out of the answer
     * @param filesOmitted the count of the files left out
     */
    static void requireCoherentCut(boolean truncated, int filesOmitted) {
        if (filesOmitted < 0) {
            throw new IllegalArgumentException("A count of omitted files is never negative");
        }
        if (truncated && filesOmitted == 0) {
            throw new IllegalArgumentException("A cut list names the files it left out");
        }
        if (!truncated && filesOmitted > 0) {
            throw new IllegalArgumentException("A list that left nothing out names no omitted file");
        }
    }

    /**
     * Adds up the files into the size of the change the plan carries. The figures cover the files
     * the list carries: a cut list's totals are the listed files only, and the plan's whole size is
     * the process {@code change}, never these totals.
     *
     * @param files the changed files
     * @return the size, with the files beyond the declared footprint counted as unplanned
     */
    public static ChangeSize totalsOf(List<PlanChangedFile> files) {
        long added = 0;
        long removed = 0;
        var unplanned = 0;
        for (var file : files) {
            added += file.added();
            removed += file.removed();
            if (file.unplanned()) {
                unplanned++;
            }
        }
        if (added > Integer.MAX_VALUE || removed > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("A size of change overflows");
        }
        return new ChangeSize(files.size(), (int) added, (int) removed, unplanned);
    }

    /**
     * @return the size of the listed files only; a cut list's totals do not cover the files the
     *         runtime left out, and the plan's whole size is the process {@code change}
     */
    public ChangeSize totals() {
        return totalsOf(files);
    }

    /**
     * @return the map representation, in the order of the wire contract
     */
    public Map<String, Object> toMap() {
        var map = new LinkedHashMap<String, Object>();
        map.put(FIELD_HEAD, head);
        map.put(FIELD_BASE_REF, baseRef);
        var rows = new ArrayList<Map<String, Object>>(files.size());
        for (var file : files) {
            rows.add(file.toMap());
        }
        map.put(FIELD_FILES, rows);
        map.put(FIELD_TRUNCATED, truncated);
        if (truncated) {
            map.put(FIELD_FILES_OMITTED, filesOmitted);
        }
        if (!commits.isEmpty()) {
            var list = new ArrayList<Map<String, Object>>(commits.size());
            for (var commit : commits) {
                list.add(commit.toMap());
            }
            map.put(FIELD_COMMITS, list);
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
     * @param map the map representation
     * @return the parsed list
     * @throws IOException if a required member is missing or a file does not parse
     */
    public static PlanChanges fromMap(Map<String, Object> map) throws IOException {
        Objects.requireNonNull(map, "map");
        var head = JsonTree.string(map, FIELD_HEAD);
        var baseRef = JsonTree.string(map, FIELD_BASE_REF);
        if (head == null || baseRef == null) {
            throw new JsonFormatException("A plan's changes name their head and base_ref");
        }
        var files = readFiles(map);
        var truncated = readTruncated(map);
        var filesOmitted = readFilesOmitted(map);
        try {
            return new PlanChanges(head, baseRef, files, truncated, filesOmitted, readCommits(map));
        } catch (IllegalArgumentException incoherent) {
            // A wire answer that contradicts itself is no answer: it is refused like a malformed one.
            throw new JsonFormatException(incoherent.getMessage(), incoherent);
        }
    }

    /**
     * @param map the map representation
     * @return the files, each path once
     * @throws IOException if the files are no array or a file does not parse
     */
    private static List<PlanChangedFile> readFiles(Map<String, Object> map) throws IOException {
        var rows = JsonTree.asArray(map.get(FIELD_FILES));
        var files = new ArrayList<PlanChangedFile>();
        if (rows == null) {
            if (map.containsKey(FIELD_FILES)) {
                throw new JsonFormatException(FIELD_FILES + " must be an array");
            }
            return files;
        }
        var paths = new HashSet<String>();
        for (var row : rows) {
            var file = JsonTree.asObject(row);
            if (file == null) {
                throw new JsonFormatException("A changed file is a JSON object");
            }
            var changed = PlanChangedFile.fromMap(file);
            if (!paths.add(changed.path())) {
                throw new JsonFormatException("The list names " + changed.path() + " twice");
            }
            files.add(changed);
        }
        return files;
    }

    /**
     * @param map the map representation
     * @return the plan's commits, each once; none when the member is absent
     * @throws IOException if the commits are no array, a commit does not parse or is named twice
     */
    private static List<PlanCommit> readCommits(Map<String, Object> map) throws IOException {
        var commits = new ArrayList<PlanCommit>();
        if (!map.containsKey(FIELD_COMMITS)) {
            return commits;
        }
        var rows = JsonTree.asArray(map.get(FIELD_COMMITS));
        if (rows == null) {
            throw new JsonFormatException(FIELD_COMMITS + " must be an array");
        }
        var seen = new HashSet<String>();
        for (var row : rows) {
            var commit = JsonTree.asObject(row);
            if (commit == null) {
                throw new JsonFormatException("A commit is a JSON object");
            }
            var parsed = PlanCommit.fromMap(commit);
            if (!seen.add(parsed.sha())) {
                throw new JsonFormatException("The list names the commit " + parsed.sha() + " twice");
            }
            commits.add(parsed);
        }
        return commits;
    }

    /**
     * @param map the map representation
     * @return the list's cut, whole when the member is absent
     * @throws IOException if the member is present and no boolean
     */
    private static boolean readTruncated(Map<String, Object> map) throws IOException {
        if (!map.containsKey(FIELD_TRUNCATED)) {
            return false;
        }
        if (map.get(FIELD_TRUNCATED) instanceof Boolean mark) {
            return mark;
        }
        throw new JsonFormatException(FIELD_TRUNCATED + " must be a boolean");
    }

    /**
     * @param map the map representation
     * @return the count of the files left out, {@code 0} when the member is absent
     * @throws IOException if the member is present and no in-range integral number
     */
    private static int readFilesOmitted(Map<String, Object> map) throws IOException {
        return map.containsKey(FIELD_FILES_OMITTED)
                ? (int) JsonTree.integralNumber(map, FIELD_FILES_OMITTED, 0, Integer.MAX_VALUE)
                : 0;
    }

    /**
     * @param json the JSON object
     * @return the parsed list
     * @throws IOException if the value is no object, a required member is missing, or a file does
     *                     not parse
     */
    public static PlanChanges fromJson(String json) throws IOException {
        var parsed = JsonTree.asObject(JsonTree.parse(json));
        if (parsed == null) {
            throw new JsonFormatException("Expected a JSON object for a plan's changes");
        }
        return fromMap(parsed);
    }
}
