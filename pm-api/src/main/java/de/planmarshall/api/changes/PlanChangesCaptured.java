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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import de.planmarshall.api.json.JsonFormatException;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.overview.ChangeSize;

/**
 * The answer of a plan whose change was captured: the list of the capture, with the plan it belongs
 * to. A list the runtime cut carries {@code truncated} with the count of the files it left out; a
 * cut list's {@link #totals()} cover the listed files only, and the plan's whole size is the process
 * {@code change}.
 *
 * @param planId       the plan the capture belongs to
 * @param head         the commit the capture measured
 * @param baseRef      the base the capture measured against
 * @param files        the changed files, in path order
 * @param truncated    whether the runtime left files out of the answer
 * @param filesOmitted the count of the files left out, {@code 0} when nothing was cut
 * @param commits      the plan's own commits up to the head, newest first; empty where the runtime names none
 */
public record PlanChangesCaptured(
        String planId,
        String head,
        String baseRef,
        List<PlanChangedFile> files,
        boolean truncated,
        int filesOmitted,
        List<PlanCommit> commits
) implements PlanChangesAnswer {

    public PlanChangesCaptured {
        Objects.requireNonNull(planId, "planId");
        Objects.requireNonNull(head, "head");
        Objects.requireNonNull(baseRef, "baseRef");
        files = files != null ? List.copyOf(files) : List.of();
        commits = commits != null ? List.copyOf(commits) : List.of();
        PlanChanges.requireCoherentCut(truncated, filesOmitted);
    }

    @Override
    public String state() {
        return CAPTURED;
    }

    /**
     * @return the size of the listed files only; a cut list's totals do not cover the files the
     *         runtime left out, and the plan's whole size is the process {@code change}
     */
    public ChangeSize totals() {
        return PlanChanges.totalsOf(files);
    }

    @Override
    public Map<String, Object> toMap() {
        var map = new LinkedHashMap<String, Object>();
        map.put(FIELD_PLAN_ID, planId);
        map.put(FIELD_STATE, state());
        map.putAll(new PlanChanges(head, baseRef, files, truncated, filesOmitted, commits).toMap());
        return map;
    }

    /**
     * @param map the map representation
     * @return the parsed answer
     * @throws IOException if a required member is missing or a file does not parse
     */
    public static PlanChangesCaptured fromMap(Map<String, Object> map) throws IOException {
        var planId = JsonTree.string(map, FIELD_PLAN_ID);
        if (planId == null) {
            throw new JsonFormatException("Missing " + FIELD_PLAN_ID + " in a plan's changes");
        }
        var changes = PlanChanges.fromMap(map);
        return new PlanChangesCaptured(planId, changes.head(), changes.baseRef(), changes.files(),
                changes.truncated(), changes.filesOmitted(), changes.commits());
    }
}
