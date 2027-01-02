/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.runtime.RuntimeClient;

/**
 * What the runtime says of its two web listeners. A member it does not name is unknown, never closed:
 * an act is a success only where the runtime names the state the act asked for.
 *
 * @param open whether web access on this machine is open, or {@code null} where the runtime does not say
 * @param lan  whether the network listener is open, or {@code null} where the runtime does not say
 */
record WebAccess(@Nullable Boolean open, @Nullable Boolean lan) {

    /** The runtime says nothing of either listener. */
    static final WebAccess UNKNOWN = new WebAccess(null, null);

    private static final String PATH = "/api/v1/web";
    private static final String FIELD_OPEN = "open";
    private static final String FIELD_LAN = "lan";
    private static final String FIELD_ENABLED = "enabled";
    private static final String FIELD_LISTENER = "listener";
    private static final String FIELD_PORT = "port";

    /**
     * Reads the listeners from a status: the {@code listeners} array where the runtime sends one,
     * otherwise the {@code web} object, whose {@code enabled} says it where {@code open} is missing.
     *
     * @param status the runtime's status
     * @return what it says of the listeners
     */
    static WebAccess of(Map<String, Object> status) {
        if (status.get("listeners") instanceof List<?> listeners) {
            return new WebAccess(stateOf(listeners, "loopback"), stateOf(listeners, FIELD_LAN));
        }
        var web = JsonTree.object(status, "web");
        if (web == null) {
            return UNKNOWN;
        }
        var enabled = JsonTree.bool(web, FIELD_ENABLED);
        var named = JsonTree.bool(web, FIELD_OPEN);
        var open = Boolean.FALSE.equals(enabled) || named == null ? enabled : named;
        // A network listener that is set but not open must not be opened by an act that does not name it.
        var lan = Boolean.FALSE.equals(open) ? Boolean.FALSE : JsonTree.bool(web, FIELD_LAN);
        return new WebAccess(open, lan);
    }

    /**
     * @param runtime the runtime client
     * @return what the status says of the listeners, {@link #UNKNOWN} where it cannot be read
     */
    static WebAccess read(RuntimeClient runtime) {
        try {
            return of(StatusCommand.fetch(runtime));
        } catch (IOException _) {
            return UNKNOWN;
        }
    }

    /**
     * @param answer the answer of a change of the {@code web} object, or {@code null}
     * @return what the answer itself proves: {@code open} and {@code lan} as it names them
     */
    static WebAccess answered(@Nullable Map<String, Object> answer) {
        return answer == null ? UNKNOWN
                            : new WebAccess(JsonTree.bool(answer, FIELD_OPEN), JsonTree.bool(answer, FIELD_LAN));
    }

    /**
     * Opens the listener of this machine and leaves the one for the network as it stands: the runtime
     * takes both in one object, so the one that is not meant is sent as the status names it.
     *
     * @param runtime the runtime client
     * @param before  what the status said of the listeners
     * @param port    the port of the listener
     * @return whether web access is open now: as the answer says, or as the status does where the
     *         answer does not; {@code null} where neither says it
     * @throws IOException on transport failure, and the runtime's refusal as an
     *                     {@link OperatorRefusedException}
     */
    static @Nullable Boolean openLoopback(RuntimeClient runtime, WebAccess before, int port) throws IOException {
        var response = runtime.send(request(true, Boolean.TRUE.equals(before.lan()), port));
        if (response.status() != 200) {
            throw new OperatorRefusedException("web", response);
        }
        return answered(JsonTree.asObject(JsonTree.parse(response.body()))).openOrRead(runtime);
    }

    /**
     * @param runtime the runtime client
     * @return whether web access is open, read from the status where this does not say it
     */
    @Nullable
    Boolean openOrRead(RuntimeClient runtime) {
        return open != null ? open : read(runtime).open();
    }

    /**
     * @param runtime the runtime client
     * @return whether the network listener is open, read from the status where this does not say it
     */
    @Nullable
    Boolean networkOpenOrRead(RuntimeClient runtime) {
        if (Boolean.FALSE.equals(open) || Boolean.FALSE.equals(lan)) {
            return Boolean.FALSE;
        }
        return open != null && lan != null ? Boolean.TRUE : read(runtime).lan();
    }

    /**
     * @param enabled whether web access is to be open
     * @param lan     whether the network listener is to be open
     * @param port    the port of the listener of this machine
     * @return the request that sets the {@code web} object
     */
    static HttpRequest request(boolean enabled, boolean lan, int port) {
        var body = new LinkedHashMap<String, Object>();
        body.put(FIELD_ENABLED, enabled);
        body.put(FIELD_LAN, lan);
        body.put(FIELD_PORT, port);
        return HttpRequest.json("PUT", PATH, JsonTree.write(body));
    }

    private static @Nullable Boolean stateOf(List<?> listeners, String name) {
        for (var item : listeners) {
            if (item instanceof Map<?, ?> listener && name.equals(listener.get(FIELD_LISTENER))
                                && listener.get("state") instanceof String state) {
                return FIELD_OPEN.equals(state);
            }
        }
        return null;
    }
}
