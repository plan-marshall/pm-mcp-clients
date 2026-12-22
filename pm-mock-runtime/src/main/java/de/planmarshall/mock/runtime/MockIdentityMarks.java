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

/**
 * The identity marks the operator chose in this mock run, and the two rules over them: what the mock
 * proposes, and when it refuses a pair in use.
 * <p>
 * No scenario declares a mark, so the book is empty until one is chosen. Letters are unique among the
 * active holders only: a released project keeps its mark here, but it no longer holds the pair.
 */
final class MockIdentityMarks {

    /** The machine code of the refusal of a pair in use. */
    static final String ERR_IN_USE = "identity_mark_in_use";

    private static final List<String> HUES = List.of("indigo", "ocean", "lagoon", "pine", "moss", "ochre",
            "rust", "brick", "plum", "slate");
    private static final List<String> TONES =
            List.of("tone:1", "tone:2", "tone:3", "tone:4", "tone:5", "tone:6");
    private static final int ALTERNATIVES = 3;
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
        var glyph = JsonTree.asObject(value).get("glyph");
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
