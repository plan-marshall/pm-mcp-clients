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
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.chat.ChatOrigin;
import de.planmarshall.api.chat.QueuedRevision;
import de.planmarshall.api.json.JsonFormatException;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.overview.ChangeSize;

/**
 * Full process tree representation of a plan (UC-PLN-1). It is the plan's head both clients read, so it
 * carries the plan's {@code queued_revision} as well.
 *
 * @param planId              unique plan identifier
 * @param title               plan title
 * @param project             parent project reference
 * @param epic                parent epic reference, or {@code null}
 * @param currentPhase        current phase name (e.g. "execute", "refine")
 * @param phaseState          current state (e.g. "running", "waiting_for_you")
 * @param activity            active summary string, or {@code null}
 * @param needsOperator       whether operator attention is required
 * @param instanceVersion     workflow composition instance version
 * @param tokensSoFar         tokens consumed so far
 * @param nodes               top-level nodes (phases and pruned phase groups)
 * @param currentPositionPath path of node IDs from root to the active execution cursor
 * @param pullRequestNumber   associated pull request number, or {@code null}
 * @param pullRequestUrl      associated pull request URL, or {@code null}
 * @param durationSeconds     total running duration in seconds
 * @param change              the size of the plan's change at its last capture, or {@code null}
 * @param queuedRevision      the revision accepted in a chat that waits for the plan's next task boundary
 *                            ({@code queued_revision}), or {@code null} when none is queued
 * @param origin              the origin of the current version where a chat's revision made it
 *                            ({@code origin}, {@link ChatOrigin}), or {@code null}
 * @param ended               how the plan ended ({@code ended}), or {@code null} while it runs
 */
public record ProcessTree(
        String planId,
        String title,
        ProcessProjectRef project,
        @Nullable ProcessEpicRef epic,
        String currentPhase,
        String phaseState,
        @Nullable String activity,
        boolean needsOperator,
        int instanceVersion,
        ProcessTokens tokensSoFar,
        List<ProcessNode> nodes,
        List<String> currentPositionPath,
        @Nullable Integer pullRequestNumber,
        @Nullable String pullRequestUrl,
        long durationSeconds,
        @Nullable ChangeSize change,
        @Nullable QueuedRevision queuedRevision,
        @Nullable ChatOrigin origin,
        @Nullable ProcessEnded ended
) {
    private static final String QUEUED_REVISION = "queued_revision";
    private static final String OWNER = "ProcessTree";
    private static final String ORIGIN_KEY = "origin";
    private static final String PROJECT_KEY = "project";
    private static final String DEFAULT_PROJECT_ID = "project";

    /**
     * The tree of a running plan whose version no chat made.
     *
     * @param planId              unique plan identifier
     * @param title               plan title
     * @param project             parent project reference
     * @param epic                parent epic reference, or {@code null}
     * @param currentPhase        current phase name
     * @param phaseState          current state
     * @param activity            active summary string, or {@code null}
     * @param needsOperator       whether operator attention is required
     * @param instanceVersion     workflow composition instance version
     * @param tokensSoFar         tokens consumed so far, or {@code null} for none
     * @param nodes               top-level nodes
     * @param currentPositionPath path of node IDs from root to the active execution cursor
     * @param pullRequestNumber   associated pull request number, or {@code null}
     * @param pullRequestUrl      associated pull request URL, or {@code null}
     * @param durationSeconds     total running duration in seconds
     * @param change              the size of the plan's change at its last capture, or {@code null}
     * @param queuedRevision      the queued chat revision, or {@code null}
     */
    public ProcessTree(
            String planId,
            String title,
            ProcessProjectRef project,
            @Nullable ProcessEpicRef epic,
            String currentPhase,
            String phaseState,
            @Nullable String activity,
            boolean needsOperator,
            int instanceVersion,
            @Nullable ProcessTokens tokensSoFar,
            List<ProcessNode> nodes,
            List<String> currentPositionPath,
            @Nullable Integer pullRequestNumber,
            @Nullable String pullRequestUrl,
            long durationSeconds,
            @Nullable ChangeSize change,
            @Nullable QueuedRevision queuedRevision
    ) {
        this(planId, title, project, epic, currentPhase, phaseState, activity, needsOperator,
                instanceVersion, tokensOrDefault(tokensSoFar), nodes, currentPositionPath, pullRequestNumber,
                pullRequestUrl, durationSeconds, change, queuedRevision, null, null);
    }

    public ProcessTree {
        Objects.requireNonNull(planId, "planId");
        title = title != null ? title : planId;
        Objects.requireNonNull(project, PROJECT_KEY);
        currentPhase = currentPhase != null ? currentPhase : "execute";
        phaseState = phaseState != null ? phaseState : "running";
        tokensSoFar = tokensOrDefault(tokensSoFar);
        nodes = nodes != null ? List.copyOf(nodes) : List.of();
        currentPositionPath = currentPositionPath != null ? List.copyOf(currentPositionPath) : List.of();
    }

    /** The token counters a document that carries none is read as. */
    private static ProcessTokens tokensOrDefault(@Nullable ProcessTokens tokens) {
        return tokens != null
                ? tokens
                : new ProcessTokens(0L, 0L, 0L, false, 0, 0, true, false);
    }

    public Map<String, Object> toMap() {
        var map = new LinkedHashMap<String, Object>();
        map.put("plan_id", planId);
        map.put("title", title);
        map.put(PROJECT_KEY, project.toMap());
        if (epic != null) {
            map.put("epic", epic.toMap());
        }
        map.put("current_phase", currentPhase);
        map.put("phase_state", phaseState);
        if (activity != null) {
            map.put("activity", activity);
        }
        if (needsOperator) {
            map.put("needs_operator", true);
        }
        map.put("instance_version", instanceVersion);
        map.put("tokens_so_far", tokensSoFar.toMap());

        var nodesList = new ArrayList<Map<String, Object>>();
        for (var n : nodes) {
            nodesList.add(n.toMap());
        }
        map.put("nodes", nodesList);
        map.put("current_position_path", currentPositionPath);

        if (pullRequestNumber != null) {
            map.put("pull_request_number", pullRequestNumber);
        }
        if (pullRequestUrl != null) {
            map.put("pull_request_url", pullRequestUrl);
        }
        map.put("duration_seconds", durationSeconds);
        if (change != null) {
            map.put("change", change.toMap());
        }
        if (queuedRevision != null) {
            map.put(QUEUED_REVISION, queuedRevision.toMap());
        }
        if (origin != null) {
            map.put(ORIGIN_KEY, origin.toMap());
        }
        if (ended != null) {
            map.put(ProcessEnded.MEMBER, ended.toMap());
        }
        return map;
    }

    public String toJson() {
        return JsonTree.write(toMap());
    }

    /**
     * Reads a process tree from a JSON object.
     * <p>
     * The reader is lenient by design: an entry of {@code nodes} that is not an object, and a
     * {@code null} entry of {@code current_position_path}, are skipped, not refused. This is deliberate
     * tolerance of shapes the reader does not know, so a newer runtime that adds a kind of entry still
     * shows the rest of the tree; it is not an oversight to be closed. A missing {@code plan_id} is
     * still refused.
     *
     * @param map the JSON object
     * @return the process tree
     * @throws IOException if the object carries no plan id or a nested record is malformed
     */
    public static ProcessTree fromMap(Map<String, Object> map) throws IOException {
        Objects.requireNonNull(map, "map");
        var planId = JsonTree.string(map, "plan_id");
        if (planId == null) {
            planId = JsonTree.string(map, "id");
        }
        if (planId == null) {
            throw new JsonFormatException("Missing plan_id in ProcessTree");
        }

        var title = JsonTree.string(map, "title");

        var project = readProject(map);
        var epic = readEpic(map);

        var currentPhase = JsonTree.string(map, "current_phase");
        var phaseState = JsonTree.string(map, "phase_state");
        var activity = JsonTree.string(map, "activity");
        var needsOperator = Boolean.TRUE.equals(map.get("needs_operator"));

        var verNum = JsonTree.number(map, "instance_version");
        int instanceVersion = verNum != null ? verNum.intValue() : 1;

        // an absent member stays null here: the canonical constructor supplies the defaults
        var tokensObj = JsonTree.asObject(map.get("tokens_so_far"));
        var tokensSoFar = tokensObj != null ? ProcessTokens.fromMap(tokensObj) : null;

        var nodes = readNodes(map.get("nodes"));
        var currentPositionPath = EpicProcess.readStrings(map.get("current_position_path"));

        var prNum = JsonTree.number(map, "pull_request_number");
        Integer pullRequestNumber = prNum != null ? prNum.intValue() : null;
        var prUrl = JsonTree.string(map, "pull_request_url");

        var durNum = JsonTree.number(map, "duration_seconds");
        long durationSeconds = durNum != null ? durNum.longValue() : 0L;

        var change = ChangeSize.fromMap(JsonTree.asObject(map.get("change")));
        var queuedRevisionMap = JsonTree.optionalObject(map, QUEUED_REVISION, OWNER);
        var queuedRevision = queuedRevisionMap.isPresent() ? QueuedRevision.fromMap(queuedRevisionMap.get()) : null;
        var originMap = JsonTree.optionalObject(map, ORIGIN_KEY, OWNER);
        var origin = originMap.isPresent() ? ChatOrigin.fromMap(originMap.get()) : null;
        var endedMap = JsonTree.optionalObject(map, ProcessEnded.MEMBER, OWNER);
        var ended = endedMap.isPresent() ? ProcessEnded.fromMap(endedMap.get()) : null;

        return new ProcessTree(
                planId,
                title,
                project,
                epic,
                currentPhase,
                phaseState,
                activity,
                needsOperator,
                instanceVersion,
                tokensOrDefault(tokensSoFar),
                nodes,
                currentPositionPath,
                pullRequestNumber,
                prUrl,
                durationSeconds,
                change,
                queuedRevision,
                origin,
                ended
        );
    }

    /** The {@code project} object, else the flat members, following the reference's own rule. */
    private static ProcessProjectRef readProject(Map<String, Object> map) throws IOException {
        var projObj = JsonTree.asObject(map.get(PROJECT_KEY));
        if (projObj != null) {
            return ProcessProjectRef.fromMap(projObj);
        }
        // the flat members follow the reference's own rule: an absent name is the project id
        var projId = JsonTree.string(map, "project_id");
        var effectiveId = projId != null ? projId : DEFAULT_PROJECT_ID;
        var displayName = JsonTree.string(map, "project_name");
        return new ProcessProjectRef(effectiveId,
                displayName != null ? displayName : effectiveId, null, null);
    }

    /** The {@code epic} object, else the flat members, or {@code null} when the plan has no epic. */
    private static @Nullable ProcessEpicRef readEpic(Map<String, Object> map) throws IOException {
        var epicObj = JsonTree.asObject(map.get("epic"));
        if (epicObj != null) {
            return ProcessEpicRef.fromMap(epicObj);
        }
        var epicId = JsonTree.string(map, "epic_id");
        if (epicId == null) {
            return null;
        }
        var epicTitle = JsonTree.string(map, "epic_title");
        return new ProcessEpicRef(epicId, epicTitle != null ? epicTitle : epicId, null, null);
    }

    /** Reads the object entries of {@code nodes}; an entry that is not an object is skipped. */
    private static List<ProcessNode> readNodes(@Nullable Object raw) throws IOException {
        var nodes = new ArrayList<ProcessNode>();
        if (raw instanceof List<?> list) {
            for (var item : list) {
                var nodeMap = JsonTree.asObject(item);
                if (nodeMap != null) {
                    nodes.add(ProcessNode.fromMap(nodeMap));
                }
            }
        }
        return nodes;
    }

    public static ProcessTree fromJson(String json) throws IOException {
        var obj = JsonTree.asObject(JsonTree.parse(json));
        if (obj == null) {
            throw new JsonFormatException("Expected JSON object for ProcessTree");
        }
        return fromMap(obj);
    }
}
