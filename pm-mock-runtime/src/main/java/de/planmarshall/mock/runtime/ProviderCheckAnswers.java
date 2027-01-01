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

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;


import org.jspecify.annotations.Nullable;

import de.planmarshall.api.json.JsonTree;

/**
 * What a check of the providers answers: of one credential the provider that uses it, otherwise of every
 * provider the scenario checks, each with the expiry its token has now.
 */
final class ProviderCheckAnswers {

    private static final String PROVIDERS = "providers";
    private static final String PROVIDER = "provider";
    private static final String CHECKS = "checks";
    private static final String CHECK = "check";
    private static final String TOKEN = "token";
    private static final String EXPIRES = "expires_in_days";

    private ProviderCheckAnswers() {
    }

    /**
     * @param facts       the facts the scenario declares for the state
     * @param key         the credential the check was asked for, or {@code null} for every provider
     * @param credentials the machine's credentials as they stand
     * @return the provider rows to serve; the declared ones where none belongs to the key
     */
    static List<Map<String, Object>> providers(@Nullable Map<String, Object> facts, @Nullable String key,
            List<Map<String, Object>> credentials) {
        var rows = new ArrayList<Map<String, Object>>();
        for (var row : rows(facts == null ? null : facts.get(PROVIDERS))) {
            if (key == null || key.equals(row.get(PROVIDER))) {
                rows.add(withExpiry(row, credentials));
            }
        }
        return rows;
    }

    private static Map<String, Object> withExpiry(Map<String, Object> row, List<Map<String, Object>> credentials) {
        var days = credentials.stream().filter(entry -> String.valueOf(row.get(PROVIDER)).equals(entry.get("key")))
                .map(entry -> JsonTree.integer(entry, EXPIRES)).filter(value -> value != null).findFirst();
        if (days.isEmpty() || !row.containsKey(CHECKS)) {
            return row;
        }
        var served = new LinkedHashMap<>(row);
        served.put(EXPIRES, days.get());
        served.put(CHECKS, rows(row.get(CHECKS)).stream().map(check -> {
            if (!TOKEN.equals(check.get(CHECK))) {
                return check;
            }
            var dated = new LinkedHashMap<>(check);
            dated.put(EXPIRES, days.get());
            return dated;
        }).toList());
        return served;
    }

    private static List<Map<String, Object>> rows(@Nullable Object value) {
        var rows = new ArrayList<Map<String, Object>>();
        if (value instanceof List<?> items) {
            for (var item : items) {
                var row = JsonTree.asObject(item);
                if (row != null) {
                    rows.add(row);
                }
            }
        }
        return rows;
    }
}
