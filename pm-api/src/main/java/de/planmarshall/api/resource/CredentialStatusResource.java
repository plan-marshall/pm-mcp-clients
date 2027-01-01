/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.resource;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.core.JsonParser;
import java.io.IOException;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.json.JsonFormatException;
import de.planmarshall.api.json.JsonTree;

/**
 * Resource representation of a credential entry's status
 * ({@code GET /api/v1/credentials/{credential_key}}): whether the entry exists, the store that
 * keeps its token, and when that token expires. The secret itself never leaves the runtime and is
 * never part of this representation.
 *
 * @param status    whether the credential entry is present
 * @param store     the store that keeps the token, or {@code null} when the runtime names none
 * @param expiry    when the token expires, or {@code null} when there is no known expiry
 * @param links     the links of the resource
 */
public record CredentialStatusResource(
        Availability status,
        @Nullable Store store,
        @Nullable Instant expiry,
        List<ResourceLink> links
) {
    public static final String FIELD_STATUS = "status";
    public static final String FIELD_STORE = "store";
    public static final String FIELD_EXPIRY = "expiry";

    /**
     * The closed availability of a credential entry.
     */
    public enum Availability {

        /** The entry exists in the chosen store. */
        PRESENT("present"),

        /** No entry of that key exists; this is a status, never a refusal. */
        NOT_FOUND("not_found");

        private final String wire;

        Availability(String wire) {
            this.wire = wire;
        }

        /**
         * @return the wire representation of this availability
         */
        public String wire() {
            return wire;
        }

        /**
         * Resolves a wire value to its availability.
         *
         * @param wire the wire representation
         * @return the matching availability, or {@code null} if none matches
         */
        public static @Nullable Availability fromWire(@Nullable String wire) {
            if (wire == null) {
                return null;
            }
            for (var availability : values()) {
                if (availability.wire.equalsIgnoreCase(wire)) {
                    return availability;
                }
            }
            return null;
        }

        /**
         * @param wire the wire representation
         * @return the matching availability
         * @throws IllegalArgumentException if none matches (fail-closed)
         */
        public static Availability requireWire(String wire) {
            var availability = fromWire(wire);
            if (availability == null) {
                throw new IllegalArgumentException("Unknown credential availability: " + wire);
            }
            return availability;
        }

        /**
         * @return the wire representations of every availability, in declaration order
         */
        public static List<String> wireValues() {
            return Arrays.stream(values()).map(Availability::wire).toList();
        }
    }

    /**
     * The closed set of the stores a token can lie in.
     */
    public enum Store {

        /** The keychain of macOS. */
        KEYCHAIN("keychain"),

        /** The Secret Service of a Linux desktop. */
        SECRET_SERVICE("secret-service"),

        /** Files in the machine's own directory. */
        FILE("file");

        private final String wire;

        Store(String wire) {
            this.wire = wire;
        }

        /**
         * @return the wire representation of this store
         */
        public String wire() {
            return wire;
        }

        /**
         * Resolves a wire value to its store.
         *
         * @param wire the wire representation
         * @return the matching store, or {@code null} if none matches
         */
        public static @Nullable Store fromWire(@Nullable String wire) {
            return Arrays.stream(values()).filter(store -> store.wire.equalsIgnoreCase(wire)).findFirst()
                    .orElse(null);
        }
    }

    public CredentialStatusResource {
        Objects.requireNonNull(status, FIELD_STATUS);
        links = links == null ? List.of() : List.copyOf(links);
    }

    /**
     * Converts to a JSON tree map.
     *
     * @return map representation
     */
    public Map<String, Object> toMap() {
        var map = new LinkedHashMap<String, Object>();
        map.put(FIELD_STATUS, status.wire());
        if (store != null) {
            map.put(FIELD_STORE, store.wire());
        }
        if (expiry != null) {
            map.put(FIELD_EXPIRY, expiry.toString());
        }
        map.put(ResourceLink.FIELD_LINKS, ResourceLink.toMaps(links));
        return map;
    }

    /**
     * Serializes to a JSON string.
     *
     * @return JSON string
     */
    public String toJson() {
        return JsonTree.write(toMap());
    }

    /**
     * Writes this resource to a streaming generator.
     *
     * @param generator the generator
     * @throws IOException on write failure
     */
    public void writeTo(JsonGenerator generator) throws IOException {
        JsonTree.writeValue(generator, toMap());
    }

    /**
     * Parses from a JSON tree map.
     *
     * @param map input map
     * @return parsed resource
     * @throws IOException on format failure
     */
    public static CredentialStatusResource fromMap(Map<String, Object> map) throws IOException {
        Objects.requireNonNull(map, "map");
        var wire = JsonTree.string(map, FIELD_STATUS);
        var status = Availability.fromWire(wire);
        if (status == null) {
            throw new JsonFormatException("Unknown credential availability: " + wire);
        }
        var storeWire = JsonTree.string(map, FIELD_STORE);
        var store = Store.fromWire(storeWire);
        if (storeWire != null && store == null) {
            throw new JsonFormatException("Unknown credential store: " + storeWire);
        }
        return new CredentialStatusResource(
                status,
                store,
                instantOf(map, FIELD_EXPIRY),
                ResourceLink.fromArray(map.get(ResourceLink.FIELD_LINKS)));
    }

    /**
     * Parses from a JSON string.
     *
     * @param json JSON string
     * @return parsed resource
     * @throws IOException on format failure
     */
    public static CredentialStatusResource fromJson(String json) throws IOException {
        return fromMap(ResourceLink.objectOf(json, "CredentialStatusResource"));
    }

    /**
     * Reads one resource from a streaming parser positioned at its first token.
     *
     * @param parser the parser
     * @return parsed resource
     * @throws IOException on format failure
     */
    public static CredentialStatusResource readFrom(JsonParser parser) throws IOException {
        return fromMap(ResourceLink.objectOf(parser, "CredentialStatusResource"));
    }

    private static @Nullable Instant instantOf(Map<String, Object> map, String field) throws IOException {
        var text = JsonTree.string(map, field);
        if (text == null) {
            return null;
        }
        try {
            return Instant.parse(text);
        } catch (DateTimeParseException _) {
            throw new JsonFormatException("Invalid " + field + " in CredentialStatusResource: " + text);
        }
    }
}
