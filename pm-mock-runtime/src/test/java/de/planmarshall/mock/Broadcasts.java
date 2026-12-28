/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.mock;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import de.planmarshall.api.event.EventName;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.mock.runtime.MockRuntimeEngine;

/**
 * What a test tells the mock of an event. The mock sends only the members the catalogue gives an
 * event; what the mock is to know beside them (the plan a task belongs to, the device that paused)
 * travels as its own facts and never reaches a client. A test states the facts in one map, and this
 * class sorts them the way the body of {@code POST /mock/broadcast} wants them: the catalogue's
 * members and the envelope's own as {@code data}, every other fact as {@code mock}.
 */
public final class Broadcasts {

    private static final Set<String> ENVELOPE_MEMBERS = Set.of("event", "at", "scope");

    private Broadcasts() {
    }

    /**
     * @param event the event's name
     * @param facts what the mock is to know of the event
     * @return the body of {@code POST /mock/broadcast}
     */
    public static String body(String event, Map<String, Object> facts) {
        var body = new LinkedHashMap<String, Object>();
        body.put("event", event);
        body.put("data", data(event, facts));
        var own = own(event, facts);
        if (!own.isEmpty()) {
            body.put("mock", own);
        }
        return JsonTree.write(body);
    }

    /**
     * Announces the event in the mock's own process.
     *
     * @param engine the mock's engine
     * @param event  the event's name
     * @param facts  what the mock is to know of the event
     */
    public static void announce(MockRuntimeEngine engine, String event, Map<String, Object> facts) {
        engine.broadcast(event, data(event, facts), own(event, facts));
    }

    /**
     * @param body a body of {@code POST /mock/broadcast} that states every fact as {@code data}
     * @return the body with the facts sorted; a body that is no object with an event, or that sorts
     *         its facts itself, is returned as it is, so the mock answers it
     */
    public static String sorted(String body) {
        Map<String, Object> said;
        try {
            said = JsonTree.asObject(JsonTree.parse(body));
        } catch (IOException _) {
            return body;
        }
        var event = said == null ? null : JsonTree.string(said, "event");
        var facts = said == null ? null : JsonTree.object(said, "data");
        if (event == null || facts == null || said.containsKey("mock")) {
            return body;
        }
        return body(event, facts);
    }

    /**
     * @param body a body of {@code POST /mock/broadcast} that states every fact as {@code data}
     * @return the body with the facts sorted
     */
    public static Map<String, Object> sorted(Map<String, Object> body) {
        var event = JsonTree.string(body, "event");
        var facts = JsonTree.object(body, "data");
        if (event == null || facts == null || body.containsKey("mock")) {
            return body;
        }
        var sorted = new LinkedHashMap<String, Object>();
        sorted.put("event", event);
        sorted.put("data", data(event, facts));
        sorted.put("mock", own(event, facts));
        return sorted;
    }

    private static Map<String, Object> data(String event, Map<String, Object> facts) {
        var data = new LinkedHashMap<String, Object>();
        facts.forEach((name, value) -> {
            if (isSent(event, name)) {
                data.put(name, value);
            }
        });
        return data;
    }

    private static Map<String, Object> own(String event, Map<String, Object> facts) {
        var own = new LinkedHashMap<String, Object>();
        facts.forEach((name, value) -> {
            if (!isSent(event, name)) {
                own.put(name, value);
            }
        });
        return own;
    }

    private static boolean isSent(String event, String member) {
        // A chat event plays another device: the chat's own records read its payload whole.
        var name = EventName.fromWireOrNull(event);
        return name == null || event.startsWith("chat.") || ENVELOPE_MEMBERS.contains(member)
                || name.allowsMember(member);
    }
}
