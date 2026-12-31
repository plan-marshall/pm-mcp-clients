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
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.jspecify.annotations.Nullable;

import de.planmarshall.api.json.JsonFormatException;
import de.planmarshall.api.json.JsonTree;

/**
 * One disk the runtime works on: the disk of the machine store, the disk of enrolled projects, or
 * both at once. It is named by what lies on it, never by a mount point.
 *
 * @param machineStore whether the machine store lies on it
 * @param projects     the enrolled projects on it, empty when the runtime names none
 * @param freeBytes    its free space
 * @param shortOfSpace whether it is short of space, so that jobs wait for it
 * @param jobsWaiting  how many jobs wait for space on it
 */
public record DiskState(boolean machineStore, List<WorkLocation> projects, long freeBytes, boolean shortOfSpace,
                        int jobsWaiting) {

    private static final String KEY_FREE_BYTES = "free_bytes";
    private static final String KEY_PROJECTS = "projects";

    /**
     * @throws NullPointerException if the projects are {@code null}
     */
    public DiskState {
        projects = List.copyOf(Objects.requireNonNull(projects, KEY_PROJECTS));
    }

    /**
     * @return the map representation
     */
    public Map<String, Object> toMap() {
        var map = new LinkedHashMap<String, Object>();
        map.put("machine_store", machineStore);
        map.put(KEY_PROJECTS, projects.stream().map(WorkLocation::toMap).toList());
        map.put(KEY_FREE_BYTES, freeBytes);
        map.put("short", shortOfSpace);
        map.put("jobs_waiting", jobsWaiting);
        return map;
    }

    /**
     * Parses one disk.
     *
     * @param map the map representation
     * @return the parsed disk
     * @throws IOException if the free space is missing, or a project names no id
     */
    public static DiskState fromMap(Map<String, Object> map) throws IOException {
        var free = JsonTree.number(map, KEY_FREE_BYTES);
        if (free == null) {
            throw new JsonFormatException("Missing free_bytes in DiskState");
        }
        var projects = new ArrayList<WorkLocation>();
        if (map.get(KEY_PROJECTS) instanceof List<?> served) {
            for (var one : served) {
                var project = WorkLocation.fromValue(one);
                if (project != null) {
                    projects.add(project);
                }
            }
        }
        var waiting = JsonTree.integer(map, "jobs_waiting");
        return new DiskState(Boolean.TRUE.equals(map.get("machine_store")), projects, free.longValue(),
                Boolean.TRUE.equals(map.get("short")), waiting != null ? waiting : 0);
    }

    /**
     * Parses the disks of a list.
     *
     * @param value the parsed JSON value, or {@code null} when the runtime serves none
     * @return the disks in the order served
     * @throws IOException if one of them is no disk
     */
    public static List<DiskState> listOf(@Nullable Object value) throws IOException {
        var disks = new ArrayList<DiskState>();
        if (value instanceof List<?> served) {
            for (var one : served) {
                var map = JsonTree.asObject(one);
                if (map == null) {
                    throw new JsonFormatException("Expected JSON object for DiskState");
                }
                disks.add(fromMap(map));
            }
        }
        return List.copyOf(disks);
    }
}
