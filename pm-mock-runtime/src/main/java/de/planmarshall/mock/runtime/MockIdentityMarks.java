/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.mock.runtime;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;


import org.jspecify.annotations.Nullable;

import de.planmarshall.api.identity.IdentityMark;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.resource.ApiErrorCode;

/**
 * The identity marks of this mock run, and the two rules over them: what the mock proposes, and when
 * it refuses a pair in use.
 * <p>
 * The book holds the marks the current state's fixture declares and the ones the operator chose since
 * that state was seeded. Letters are unique among the active holders only: a released project keeps
 * its mark here, but it no longer holds the pair. An unenrolled project gives its mark up.
 */
final class MockIdentityMarks {

    /** The machine code of the refusal of a pair in use. */
    static final String ERR_IN_USE = ApiErrorCode.IDENTITY_MARK_IN_USE.wire();

    private static final List<String> HUES = List.of("indigo", "ocean", "lagoon", "pine", "moss", "ochre",
            "rust", "brick", "plum", "slate");
    private static final List<String> TONES =
            List.of("tone:1", "tone:2", "tone:3", "tone:4", "tone:5", "tone:6");
    private static final int ALTERNATIVES = 3;
    private static final String KEY_PROJECT_ID = "project_id";
    private static final String KEY_EPIC_ID = "epic_id";
    /** The members whose content is data of its own, never a record to complete. */
    private static final Set<String> OPAQUE_MEMBERS = Set.of("evidence", "params");
    private static final Set<String> GLYPHS = Set.of("feather", "wave", "mountain", "flame", "drop", "key",
            "compass", "anchor", "cup", "moon", "cloud", "rocket", "bridge", "leaf", "gem", "tree", "fish",
            "sprout", "bolt", "spark", "planet", "shell", "lantern", "kite");

    private final Map<String, IdentityMark> projects = new ConcurrentHashMap<>();
    private final Map<String, IdentityMark> epics = new ConcurrentHashMap<>();

    /**
     * One active project or epic.
     *
     * @param name what the rule derives letters from and a refusal names: a project's id, an epic's
     *             title
     * @param mark its mark, or {@code null} when none was chosen
     */
    record Holder(String name, @Nullable IdentityMark mark) {
    }

    /**
     * The marks a state's fixture declares.
     *
     * @param projects the marks by project id
     * @param epics    the marks by epic id
     */
    record Seed(Map<String, IdentityMark> projects, Map<String, IdentityMark> epics) {
    }

    /**
     * Replaces the book with a state's marks, so a chosen mark does not outlive the state it was
     * chosen in.
     *
     * @param seed the marks the state declares
     */
    void seed(Seed seed) {
        projects.clear();
        projects.putAll(seed.projects());
        epics.clear();
        epics.putAll(seed.epics());
    }

    /** Drops the mark of a project that is no longer enrolled. */
    void forgetProject(String projectId) {
        projects.remove(projectId);
    }

    /**
     * Reads the mark a request asks for. A project takes a hue and may take a glyph of the design set;
     * an epic takes a tone or a hue and no glyph.
     *
     * @param value the parsed mark of the request
     * @param epic  whether the mark is for an epic
     * @return the mark, or {@code null} when the value cannot be taken
     */
    static @Nullable IdentityMark requested(@Nullable Object value, boolean epic) {
        var mark = IdentityMark.fromValue(value);
        if (mark == null || !HUES.contains(mark.colour()) && !(epic && TONES.contains(mark.colour()))) {
            return null;
        }
        var glyph = JsonTree.asObject(value).get(IdentityMark.GLYPH_MEMBER);
        if (glyph == null) {
            return mark;
        }
        return !epic && glyph instanceof String name && GLYPHS.contains(name) ? mark : null;
    }

    @Nullable
    IdentityMark project(String projectId) {
        return projects.get(projectId);
    }

    @Nullable
    IdentityMark epic(String epicId) {
        return epics.get(epicId);
    }

    void setProject(String projectId, IdentityMark mark) {
        projects.put(Objects.requireNonNull(projectId, "projectId"), Objects.requireNonNull(mark, "mark"));
    }

    void setEpic(String epicId, IdentityMark mark) {
        epics.put(Objects.requireNonNull(epicId, "epicId"), Objects.requireNonNull(mark, "mark"));
    }

    /** @return whether the book holds no mark */
    boolean isEmpty() {
        return projects.isEmpty() && epics.isEmpty();
    }

    /**
     * Writes the marks into a read that names a project or an epic, under the member name the wire
     * contract gives that place. A choice changes none of the scenario's fixtures, and a fixture
     * names no mark on its records, so each read is completed here.
     *
     * @param tree the parsed body of the read
     * @return a copy carrying the marks
     */
    @Nullable
    Object overlaid(@Nullable Object tree) {
        return overlaid("", tree);
    }

    /**
     * @param member the name the enclosing record holds this value under; the items of a list keep the
     *               list's name
     */
    private @Nullable Object overlaid(String member, @Nullable Object tree) {
        if (tree instanceof List<?> list) {
            return list.stream().map(item -> overlaid(member, item)).toList();
        }
        if (!(tree instanceof Map<?, ?> map) || OPAQUE_MEMBERS.contains(member)) {
            return tree;
        }
        var copy = new LinkedHashMap<String, Object>();
        map.forEach((key, value) -> copy.put(String.valueOf(key), overlaid(String.valueOf(key), value)));
        markOwnId(member, copy);
        markNamedIds(member, copy);
        return copy;
    }

    /** The mark of a record that is itself the project or the epic and carries its id as {@code id}. */
    private void markOwnId(String member, Map<String, Object> entry) {
        if (!(entry.get("id") instanceof String id)) {
            return;
        }
        if ("project".equals(member)) {
            IdentityMark.write(entry, IdentityMark.MEMBER, projects.get(id));
        } else if ("epic".equals(member) || "epics".equals(member)
                || "epic".equals(entry.get("kind")) && entry.containsKey("ended_at")) {
            IdentityMark.write(entry, IdentityMark.MEMBER, epics.get(id));
        }
    }

    /**
     * The marks of the project and the epic a record names. A plan and the origin of a report name
     * both without being either; a record with {@code epic_id} and no {@code plan_id} is the epic's
     * own, one with only a {@code project_id} the project's own.
     */
    private void markNamedIds(String member, Map<String, Object> entry) {
        var namesOnly = entry.containsKey("plan_id") || "from".equals(member);
        if (entry.get(KEY_PROJECT_ID) instanceof String id) {
            var projectMember = namesOnly || entry.containsKey(KEY_EPIC_ID) ? IdentityMark.PROJECT_MEMBER
                    : IdentityMark.MEMBER;
            IdentityMark.write(entry, projectMember, projects.get(id));
        }
        if (entry.get(KEY_EPIC_ID) instanceof String id) {
            IdentityMark.write(entry, namesOnly ? IdentityMark.EPIC_MEMBER : IdentityMark.MEMBER, epics.get(id));
        }
        // A decision, an epic's process and a row of the epic list name their project as "project".
        if (entry.get("project") instanceof String id
                && (entry.containsKey("revision") || entry.containsKey(KEY_EPIC_ID) || "epics".equals(member))) {
            IdentityMark.write(entry, IdentityMark.PROJECT_MEMBER, projects.get(id));
        }
    }

    /**
     * @param target    the id or title of the one the mark is for
     * @param requested the mark asked for
     * @param others    the other active holders
     * @return the refusal's body when another holder uses the letters, else {@code null}
     */
    static @Nullable Map<String, Object> refusal(String target, IdentityMark requested, List<Holder> others) {
        var holder = others.stream()
                .filter(other -> other.mark() != null && requested.letters().equals(other.mark().letters()))
                .findFirst()
                .orElse(null);
        if (holder == null) {
            return null;
        }
        var free = IdentityLettersRule.freePairs(target, names(others), taken(others), ALTERNATIVES);
        var body = new LinkedHashMap<String, Object>();
        body.put("error", ERR_IN_USE);
        body.put("message", "%s uses %s. Free pairs: %s.".formatted(holder.name(), requested.letters(),
                String.join(", ", free)));
        body.put("holder", holder.name());
        body.put("pair", requested.letters());
        body.put("free_pairs", free);
        return body;
    }

    /**
     * @param target the id or title of the one a mark is proposed for
     * @param others the other active holders
     * @return the proposal for a project: free letters by rule and the least used colour
     */
    static IdentityMark proposeProject(String target, List<Holder> others) {
        return propose(target, others, HUES);
    }

    /**
     * @param title  the epic's title
     * @param others the other active epics of the project
     * @return the proposal for an epic: free letters by rule and the least used tone
     */
    static IdentityMark proposeEpic(String title, List<Holder> others) {
        return propose(title, others, TONES);
    }

    private static IdentityMark propose(String target, List<Holder> others, List<String> colours) {
        var letters = IdentityLettersRule.propose(target, names(others), taken(others));
        var used = others.stream()
                .map(Holder::mark)
                .filter(Objects::nonNull)
                .map(IdentityMark::colour)
                .collect(Collectors.groupingBy(colour -> colour, Collectors.counting()));
        var leastUsed = colours.getFirst();
        for (var colour : colours) {
            if (used.getOrDefault(colour, 0L) < used.getOrDefault(leastUsed, 0L)) {
                leastUsed = colour;
            }
        }
        return new IdentityMark(letters, leastUsed, null);
    }

    private static Collection<String> names(List<Holder> holders) {
        return holders.stream().map(Holder::name).toList();
    }

    private static Set<String> taken(List<Holder> holders) {
        return holders.stream()
                .map(Holder::mark)
                .filter(Objects::nonNull)
                .map(IdentityMark::letters)
                .collect(Collectors.toSet());
    }
}
