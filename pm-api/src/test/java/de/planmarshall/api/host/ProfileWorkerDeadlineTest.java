/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.host;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import de.planmarshall.api.json.JsonNumber;
import de.planmarshall.api.json.JsonTree;

/**
 * The acknowledgement deadline of the shipped harness profiles: {@code claude} 15,
 * {@code opencode} 270, the others {@code null}.
 */
@DisplayName("Shipped profiles: worker.ack_deadline_seconds")
class ProfileWorkerDeadlineTest {

    @SuppressWarnings("unchecked")
    private static Object ackDeadline(String clientId) throws IOException {
        var resource = "profiles/" + clientId + ".json";
        try (var input = ProfileWorkerDeadlineTest.class.getClassLoader().getResourceAsStream(resource)) {
            assertNotNull(input, "shipped profile " + resource);
            var document = (Map<String, Object>) JsonTree.parse(input.readAllBytes());
            var worker = (Map<String, Object>) document.get("worker");
            assertNotNull(worker, resource + " worker");
            return worker.get("ack_deadline_seconds");
        }
    }

    @Test
    @DisplayName("claude 15, opencode 270, every other shipped profile null")
    void deadlines() throws Exception {
        var ids = ProfileDocumentReader.readShippedProfiles().stream()
                .map(ProfileDocumentReader.Profile::clientId).toList();
        assertTrue(ids.containsAll(List.of("claude", "opencode", "antigravity", "codex")), ids.toString());
        for (var id : ids) {
            if ("claude".equals(id)) {
                assertInstanceOf(JsonNumber.class, ackDeadline(id));
                assertEquals(15L, ((JsonNumber) ackDeadline(id)).longValue());
            } else if ("opencode".equals(id)) {
                assertInstanceOf(JsonNumber.class, ackDeadline(id));
                assertEquals(270L, ((JsonNumber) ackDeadline(id)).longValue());
            } else {
                assertNull(ackDeadline(id), id);
            }
        }
    }
}
