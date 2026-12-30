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

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.Instant;
import java.util.List;


import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;

import de.planmarshall.api.http.HttpRequest;
import de.planmarshall.api.http.UnixSocketHttpClient;
import de.planmarshall.api.resource.RoleSummaryResource;
import de.planmarshall.api.time.UsageLimit;

/**
 * The roles the mock runtime lists: the route answers the {@code pm-api} contract, with one role a
 * usage limit holds and one that none holds.
 */
@DisplayName("RolesScenarioTest")
@EnabledOnOs({OS.MAC, OS.LINUX})
class RolesScenarioTest {

    @Test
    @DisplayName("lists a role at its usage limit, with the harness, the reset time and the harness's words, and one without")
    void listsARoleAtItsUsageLimitAndOneWithout() throws Exception {
        try (var runtime = MockRuntime.start(StandardScenarios.RUNNING_WORK)) {
            var response = new UnixSocketHttpClient(runtime.socketPath())
                    .send(HttpRequest.get("/api/v1/roles").withHeader("Authorization", "Bearer " + runtime.token()));

            assertEquals(200, response.status(), response.bodyText());
            var roles = RoleSummaryResource.listFromJson(response.bodyText());
            assertAll(
                    () -> assertEquals(List.of("implementer", "reviewer"),
                            roles.stream().map(RoleSummaryResource::role).toList()),
                    () -> assertEquals(new UsageLimit("claude", Instant.parse("2026-10-16T18:00:00Z"),
                            "You've hit your usage limit \u00b7 resets 6pm (UTC)"), roles.getFirst().usageLimit()),
                    () -> assertEquals(roles.getFirst().harness(), roles.getFirst().usageLimit().harness(),
                            "the limit is that of the harness the role runs on"),
                    () -> assertNull(roles.getLast().usageLimit()));
        }
    }
}
