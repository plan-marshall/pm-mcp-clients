/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.mock.scenario;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;


import lombok.experimental.UtilityClass;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.event.EventName;
import de.planmarshall.api.event.EventPayloads;
import de.planmarshall.api.identity.IdentityMark;

/**
 * The members the catalogue gives an event, the event's own and those of the objects inside it the
 * contract names: a plan's {@code wait}, a report's {@code from} and a {@code needs_operator} summary
 * with its items. The mock holds a scenario's events and every event it sends to them. Another object
 * inside an event ({@code coverage}, {@code counts}, {@code metrics}, {@code queued_revision}, a check's
 * {@code cause} and {@code fix}) is passed on unread.
 */
@UtilityClass
public class CatalogueMembers {

    /** Why data that is no object is refused: an event is the members it holds. */
    public static final String DATA_IS_NO_OBJECT = "the data of an event is an object that holds the event's members";

    /** The members of the objects inside an event, by the path of the object. */
    private static final Map<EventName, Map<String, Set<String>>> INSIDE = Map.of(
            EventName.PLAN_WAIT_CHANGED, Map.of(
                    "wait", Set.of("group", "reason", "since")),
            EventName.REPORT_SENT, Map.of(
                    "from", Set.of("project_id", "epic_id", "plan_id", "project_title", "epic_title", "plan_title",
                            IdentityMark.PROJECT_MEMBER, IdentityMark.EPIC_MEMBER)),
            EventName.NEEDS_OPERATOR_CHANGED, Map.of(
                    "needs_operator", Set.of("count", "items"),
                    "needs_operator.items", Set.of("kind", "link", "since")));

    /**
     * @param event   the event the payload belongs to
     * @param payload the payload, without the envelope's own members
     * @return the members the catalogue does not give the event, one inside an object by its path
     *         ({@code from.x}), the event's own first
     */
    public static List<String> outside(EventName event, Map<String, ?> payload) {
        var outside = new ArrayList<>(EventPayloads.membersOutsideCatalogue(event, payload));
        var inside = INSIDE.getOrDefault(event, Map.of());
        payload.forEach((member, value) -> collectInside(member, value, inside, outside));
        return outside;
    }

    private static void collectInside(String path, @Nullable Object value, Map<String, Set<String>> inside,
            List<String> outside) {
        if (value instanceof List<?> elements) {
            elements.forEach(element -> collectInside(path, element, inside, outside));
            return;
        }
        var members = inside.get(path);
        if (members == null || !(value instanceof Map<?, ?> object)) {
            return;
        }
        object.forEach((key, held) -> {
            var member = path + "." + key;
            if (members.contains(String.valueOf(key))) {
                collectInside(member, held, inside, outside);
            } else {
                outside.add(member);
            }
        });
    }
}
