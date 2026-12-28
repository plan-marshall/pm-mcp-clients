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

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;


import lombok.experimental.UtilityClass;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.event.EventEnvelope;
import de.planmarshall.api.event.EventName;
import de.planmarshall.mock.scenario.CatalogueMembers;
import de.planmarshall.mock.scenario.EventDefinition;

/**
 * Holds every event the mock sends to the catalogue
 * ({@code doc/specification/runtime-model/06-event-catalogue.adoc}) and keeps what the mock needs of an
 * event for itself off the wire.
 *
 * <p>An event travels through the mock as one map. Beside the catalogue's members it may carry the
 * envelope's own ({@code event}, {@code at}, {@code scope}) and two members of the mock: the marker
 * {@value #INTERNAL_KEY} of an event a registry announces on its own, and {@value #OWN_KEY}, an object
 * of facts the mock needs to route the event or to tell its story (the plan a decision belongs to, the
 * drain a step belongs to, the device that paused a plan). The mock reads an event with those facts
 * ({@link #viewOf}); a client is sent the event without them ({@link #wireOf}), and only where the
 * catalogue has its name and every member ({@link #require}).
 */
@UtilityClass
class CatalogueEvents {

    /** Marks an event a registry of the mock announces on its own; never sent. */
    static final String INTERNAL_KEY = "$internal";

    /** Carries the facts the mock needs of an event for itself; never sent. */
    static final String OWN_KEY = EventDefinition.OWN_MEMBER;

    private static final List<String> ENVELOPE_MEMBERS = List.of(
            EventEnvelope.FIELD_EVENT, EventEnvelope.FIELD_AT, EventEnvelope.FIELD_SCOPE);

    /**
     * @param namesAndValues the members of an event, each name followed by its value
     * @return the members whose value is not {@code null}, in the order given
     */
    static Map<String, Object> members(@Nullable Object... namesAndValues) {
        var members = new LinkedHashMap<String, Object>();
        for (var index = 0; index + 1 < namesAndValues.length; index += 2) {
            var value = namesAndValues[index + 1];
            if (value != null) {
                members.put(String.valueOf(namesAndValues[index]), value);
            }
        }
        return members;
    }

    /**
     * @param kind      the kind of the started scope, {@code plan} or {@code epic}
     * @param id        its id
     * @param projectId its project
     * @param title     its title
     * @param entryId   the start entry it was created from, or {@code null}
     * @return a {@code scope.started} as it travels through the mock
     */
    static Map<String, Object> scopeStarted(String kind, String id, @Nullable String projectId,
            @Nullable String title, @Nullable String entryId) {
        return withOwn(members("kind", kind, "id", id, "project_id", projectId, "title", title),
                members("epic".equals(kind) ? "epic_id" : "plan_id", id, "entry_id", entryId));
    }

    /**
     * @param payload the event as it travels through the mock
     * @param own     the facts the mock needs of the event for itself
     * @return the event with those facts, which never reach a client
     */
    static Map<String, Object> withOwn(Map<String, Object> payload, Map<String, Object> own) {
        var event = new LinkedHashMap<>(payload);
        if (!own.isEmpty()) {
            event.put(OWN_KEY, own);
        }
        return event;
    }

    /**
     * Sorts what the mock knows of an event into what the catalogue gives the event and what stays the
     * mock's own.
     *
     * @param event the event's name
     * @param facts the facts, the envelope's {@code scope} among them where the sender names one
     * @return the event as it travels through the mock: the facts the catalogue gives it as members,
     *         every other one as the mock's own
     */
    static Map<String, Object> sorted(String event, Map<String, Object> facts) {
        var name = EventName.fromWireOrNull(event);
        var members = new LinkedHashMap<String, Object>();
        var own = new LinkedHashMap<String, Object>();
        facts.forEach((key, value) -> {
            var member = ENVELOPE_MEMBERS.contains(key) || INTERNAL_KEY.equals(key)
                    || name != null && name.allowsMember(key);
            (member ? members : own).put(key, value);
        });
        return withOwn(members, own);
    }

    /**
     * @param payload the event as it travels through the mock
     * @return the event as the mock reads it: its members, and the mock's own facts beside them where
     *         the event has no member of that name
     */
    static Map<String, Object> viewOf(Map<String, Object> payload) {
        var view = new LinkedHashMap<>(payload);
        if (view.remove(OWN_KEY) instanceof Map<?, ?> own) {
            own.forEach((key, value) -> view.putIfAbsent(String.valueOf(key), value));
        }
        return view;
    }

    /**
     * @param payload the event as it travels through the mock
     * @return the event as a client is sent it: without the mock's own members
     */
    static Map<String, Object> wireOf(Map<String, Object> payload) {
        var wire = new LinkedHashMap<>(payload);
        wire.remove(INTERNAL_KEY);
        wire.remove(OWN_KEY);
        return wire;
    }

    /**
     * @param wire the event as a client is sent it
     * @return its payload: the members beside the envelope's own
     */
    static Map<String, Object> membersOf(Map<String, Object> wire) {
        var members = new LinkedHashMap<>(wire);
        ENVELOPE_MEMBERS.forEach(members::remove);
        return members;
    }

    /**
     * @param event the event's name
     * @param wire  the event as a client is sent it
     * @return why the catalogue does not have the event, or {@code null} where it has the name and
     *         every member
     */
    static @Nullable String refusalOf(String event, Map<String, Object> wire) {
        var name = EventName.fromWireOrNull(event);
        if (name == null) {
            return "the catalogue has no event " + event;
        }
        var outside = CatalogueMembers.outside(name, membersOf(wire));
        return outside.isEmpty() ? null
                : "the catalogue gives " + event + " no member " + String.join(", ", outside);
    }

    /**
     * Holds the facts a request names as the mock's own to what no client is sent: a member of the
     * event, of the envelope or of the mock's own markers among them would reach the wire or steer it.
     *
     * @param event the event's name
     * @param own   the facts the request says are the mock's own
     * @return why the facts are refused, or {@code null} where none of them is a client's
     */
    static @Nullable String refusalOfOwn(String event, Map<String, Object> own) {
        var name = EventName.fromWireOrNull(event);
        var sent = own.keySet().stream().filter(member -> member.startsWith("$")
                || ENVELOPE_MEMBERS.contains(member) || name != null && name.allowsMember(member)).toList();
        return sent.isEmpty() ? null
                : "mock holds only what no client is sent of " + event + ", never " + String.join(", ", sent);
    }

    /**
     * @param event the event's name
     * @param wire  the event as a client is sent it
     * @return the event's name in the catalogue
     * @throws EventOutsideCatalogueException if the catalogue does not have the name or a member
     */
    static EventName require(String event, Map<String, Object> wire) {
        var refusal = refusalOf(event, wire);
        if (refusal != null) {
            throw new EventOutsideCatalogueException(refusal);
        }
        return EventName.fromWire(event);
    }
}
