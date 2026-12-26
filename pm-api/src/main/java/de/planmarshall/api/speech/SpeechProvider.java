/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.speech;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.json.JsonTree;

/**
 * The speech provider the step {@code allow} of {@code roles.speech} names (PM-WF-24), with the
 * members the machine's configuration keeps of it. The token itself is no part of it: it is stored
 * with the credentials, under the credential key.
 *
 * @param providerId    the provider's id, to which its consent is bound with the base URL
 * @param baseUrl       the address the recordings go to
 * @param modelId       the model that transcribes
 * @param credentialKey the key the provider's token is stored under
 */
public record SpeechProvider(String providerId, String baseUrl, String modelId, String credentialKey) {

    private static final Pattern PROVIDER_ID = Pattern.compile("[a-z][a-z0-9-]{0,31}");
    private static final Pattern CREDENTIAL_KEY = Pattern.compile("[a-z0-9][a-z0-9-]{1,62}[a-z0-9]");
    private static final int MODEL_ID_LENGTH = 128;

    /**
     * One member of a speech provider: its wire name, its label and the values it can have.
     */
    public enum Field {

        /** The provider's id. */
        PROVIDER_ID("provider_id", "onboard.roles.speech.provider_id"),

        /** The address the recordings go to. */
        BASE_URL("base_url", "onboard.roles.speech.base_url"),

        /** The model that transcribes. */
        MODEL_ID("model_id", "onboard.roles.speech.model_id"),

        /** The key the provider's token is stored under. */
        CREDENTIAL_KEY("credential_key", "onboard.roles.speech.credential_key");

        private final String wireValue;
        private final String labelKey;

        Field(String wireValue, String labelKey) {
            this.wireValue = wireValue;
            this.labelKey = labelKey;
        }

        /**
         * @return the member's name on the wire, e.g. {@code base_url}
         */
        public String wireValue() {
            return wireValue;
        }

        /**
         * @return the catalogue key of the member's label
         */
        public String labelKey() {
            return labelKey;
        }

        /**
         * @param value a value for the member
         * @return whether the engine records it
         */
        public boolean accepts(String value) {
            return switch (this) {
                case PROVIDER_ID -> SpeechProvider.PROVIDER_ID.matcher(value).matches();
                case BASE_URL -> isAddress(value);
                case MODEL_ID -> !value.isBlank() && value.length() <= MODEL_ID_LENGTH;
                case CREDENTIAL_KEY -> SpeechProvider.CREDENTIAL_KEY.matcher(value).matches();
            };
        }

        /**
         * The address of a provider: {@code https}, a host and nothing after it, since the engine adds the
         * path of the call itself.
         */
        private static boolean isAddress(String value) {
            URI uri;
            try {
                uri = new URI(value);
            } catch (URISyntaxException _) {
                return false;
            }
            var path = uri.getRawPath();
            return "https".equalsIgnoreCase(uri.getScheme()) && uri.getHost() != null
                    && uri.getRawUserInfo() == null && uri.getRawQuery() == null && uri.getRawFragment() == null
                    && (path == null || path.isEmpty() || "/".equals(path));
        }
    }

    public SpeechProvider {
        Objects.requireNonNull(providerId, "providerId");
        Objects.requireNonNull(baseUrl, "baseUrl");
        Objects.requireNonNull(modelId, "modelId");
        Objects.requireNonNull(credentialKey, "credentialKey");
    }

    /**
     * @param values the members of the provider
     * @return the provider
     * @throws NullPointerException if a member is missing
     */
    public static SpeechProvider of(Map<Field, String> values) {
        return new SpeechProvider(values.get(Field.PROVIDER_ID), values.get(Field.BASE_URL),
                values.get(Field.MODEL_ID), values.get(Field.CREDENTIAL_KEY));
    }

    /**
     * Reads the provider a step or a state names.
     *
     * @param map the map that holds the members beside others
     * @return the provider, or {@code null} where a member is missing or has a value the engine does
     *         not record
     */
    public static @Nullable SpeechProvider fromMap(Map<String, Object> map) {
        var values = new EnumMap<Field, String>(Field.class);
        for (var field : Field.values()) {
            var value = JsonTree.string(map, field.wireValue());
            if (value == null || !field.accepts(value)) {
                return null;
            }
            values.put(field, value);
        }
        return of(values);
    }

    /**
     * @return the members by their wire names
     */
    public Map<String, Object> toMap() {
        return Map.of(Field.PROVIDER_ID.wireValue(), providerId, Field.BASE_URL.wireValue(), baseUrl,
                Field.MODEL_ID.wireValue(), modelId, Field.CREDENTIAL_KEY.wireValue(), credentialKey);
    }
}
