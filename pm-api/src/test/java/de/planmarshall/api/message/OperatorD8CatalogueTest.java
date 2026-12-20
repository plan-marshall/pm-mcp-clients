/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.message;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Deliverable 8's catalogue pins: the German expiry line with its hold count known and unknown,
 * the device revoke texts naming the id and the position form, and the German keys their prompts
 * print.
 */
@DisplayName("PLAN-23 deliverable 8 catalogue")
class OperatorD8CatalogueTest {

    private static String fullExpired(String locale, int count) {
        var expired = MessageCatalogue.format(locale, "operator.settings.tokens.expired", Map.of("count", count));
        return MessageCatalogue.format(locale, "operator.settings.tokens.warned", Map.of("text", expired));
    }

    private static String fullExpiredUnknown(String locale) {
        var expired = MessageCatalogue.format(locale, "operator.settings.tokens.expired_unknown", Map.of());
        return MessageCatalogue.format(locale, "operator.settings.tokens.warned", Map.of("text", expired));
    }

    @Test
    @DisplayName("the German expiry line is a sentence with the count known and unknown")
    void germanExpiryLine() {
        assertAll(
                            () -> assertEquals("\u26a0 abgelaufen: h\u00e4lt 1 Plan an", fullExpired("de", 1)),
                            () -> assertEquals("\u26a0 abgelaufen: h\u00e4lt 2 Pl\u00e4ne an", fullExpired("de", 2)),
                            () -> assertEquals("\u26a0 abgelaufen", fullExpiredUnknown("de")),
                            () -> assertEquals("\u26a0 expired: holds 1 plan", fullExpired("en", 1)),
                            () -> assertEquals("\u26a0 expired", fullExpiredUnknown("en"))
        );
    }

    @Test
    @DisplayName("the revoke texts name the device id, the bulk count and the position form in en and de")
    void revokeTexts() {
        assertAll(
                            () -> assertEquals("Revoke Safari on iPad? (dev-2) It is signed out at once; its open pages close with the reason.",
                                                MessageCatalogue.format("en", "operator.devices.revoke_confirm",
                                                                    Map.of("label", "Safari on iPad", "id", "dev-2"))),
                            () -> assertEquals("Revoked: Safari on iPad (dev-2)",
                                                MessageCatalogue.format("en", "operator.devices.revoked",
                                                                    Map.of("label", "Safari on iPad", "id", "dev-2"))),
                            () -> assertTrue(MessageCatalogue.get("en", "operator.devices.revoke_usage")
                                                .contains("list position <n>")),
                            () -> assertTrue(MessageCatalogue.get("de", "operator.devices.revoke_usage")
                                                .contains("Listenposition <n>")),
                            () -> assertTrue(MessageCatalogue.get("en", "operator.devices.revoke_others_title")
                                                .contains("every browser is signed out")),
                            () -> assertTrue(MessageCatalogue.get("de", "operator.devices.revoke_others_title")
                                                .contains("jeder Browser wird abgemeldet"))
        );
    }

    @Test
    @DisplayName("the German answer prompts print the keys the German catalogue defines")
    void germanPromptKeys() {
        assertAll(
                            () -> assertTrue(MessageCatalogue.get("de", "operator.plan.select.prompt")
                                                .contains("v) verlassen")),
                            () -> assertTrue(MessageCatalogue.get("en", "operator.plan.select.prompt")
                                                .contains("q) leave")),
                            () -> assertTrue(MessageCatalogue.get("de", "operator.credentials.store_confirm")
                                                .contains("j) speichern")),
                            () -> assertTrue(MessageCatalogue.get("en", "operator.credentials.store_confirm")
                                                .contains("y) store")),
                            () -> assertEquals("j", MessageCatalogue.get("de", "operator.key.yes")),
                            () -> assertEquals("y", MessageCatalogue.get("en", "operator.key.yes"))
        );
    }
}
