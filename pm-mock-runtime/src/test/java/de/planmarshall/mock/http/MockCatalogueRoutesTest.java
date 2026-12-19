/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.mock.http;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;

@EnableGeneratorController
@DisplayName("the mock's catalogue routes")
class MockCatalogueRoutesTest {

    private static final String BASE = MockCatalogueRoutes.PATH;

    private static final String DOMAIN = "domains";
    private static final String JAVA = "java";

    private record Answer(int status, String body) {
    }

    private static Answer query(MockCatalogueRoutes routes, String method, String target, String body)
            throws IOException {
        var out = new ByteArrayOutputStream();
        var served = routes.handle(new MockHttpRequest(method, target, Map.of(),
                body == null ? new byte[0] : body.getBytes(StandardCharsets.UTF_8), System.nanoTime()),
                new MockHttpResponse(out));
        assertTrue(served, method + " " + target + " is one of the catalogue routes");
        var raw = out.toString(StandardCharsets.UTF_8);
        var status = Integer.parseInt(raw.substring(0, raw.indexOf('\r')).split(" ")[1]);
        return new Answer(status, raw.substring(raw.indexOf("\r\n\r\n") + 4));
    }

    private static Answer show(MockCatalogueRoutes routes) throws IOException {
        return query(routes, "GET", BASE + "/" + DOMAIN, null);
    }

    @Test
    @DisplayName("show returns the scenario catalogue with its host-deciding member")
    void showReturnsScenario() throws IOException {
        var routes = new MockCatalogueRoutes();

        var answer = show(routes);

        assertAll(
                () -> assertEquals(200, answer.status(), answer.body()),
                () -> assertTrue(answer.body().contains("\"catalogue\":\"domains\""), answer.body()),
                () -> assertTrue(answer.body().contains("\"key\":\"java\""), answer.body()),
                () -> assertTrue(answer.body().contains("\"name\":\"implementation\""), answer.body()),
                () -> assertTrue(answer.body().contains("\"host_deciding\":true"), answer.body()));
    }

    @Test
    @DisplayName("a host-deciding member without confirmation writes nothing")
    void hostDecidingNeedsConfirmation() throws IOException {
        var routes = new MockCatalogueRoutes();

        var refused = query(routes, "PUT", BASE + "/" + DOMAIN + "/records/" + JAVA
                + "/members/implementation", "{\"value\":\"gradle\",\"revision\":1,\"confirmed\":false}");
        var after = show(routes);

        assertAll(
                () -> assertEquals(400, refused.status(), refused.body()),
                () -> assertTrue(refused.body().contains("\"invalid_arguments\""), refused.body()),
                () -> assertTrue(refused.body().contains("host_deciding_confirmation_required"), refused.body()),
                () -> assertTrue(after.body().contains("\"value\":\"maven\""), after.body()),
                () -> assertTrue(after.body().contains("\"level\":\"shipped\""), after.body()));
    }

    @Test
    @DisplayName("a confirmed host-deciding member is written and the revision advances")
    void confirmedHostDecidingIsWritten() throws IOException {
        var routes = new MockCatalogueRoutes();
        var value = Generators.letterStrings(3, 8).next();

        var written = query(routes, "PUT", BASE + "/" + DOMAIN + "/records/" + JAVA
                + "/members/implementation",
                "{\"value\":\"" + value + "\",\"revision\":1,\"confirmed\":true}");
        var after = show(routes);

        assertAll(
                () -> assertEquals(200, written.status(), written.body()),
                () -> assertTrue(after.body().contains("\"value\":\"" + value + "\""), after.body()),
                () -> assertTrue(after.body().contains("\"level\":\"machine\""), after.body()),
                () -> assertTrue(after.body().contains("\"revision\":2"), after.body()));
    }

    @Test
    @DisplayName("an invalid effective record is refused invalid_arguments with its finding")
    void invalidEffectiveRecord() throws IOException {
        var routes = new MockCatalogueRoutes();

        var refused = query(routes, "PUT", BASE + "/" + DOMAIN + "/records/" + JAVA + "/members/ecosystem",
                "{\"value\":\"rust\",\"revision\":1}");

        assertAll(
                () -> assertEquals(400, refused.status(), refused.body()),
                () -> assertTrue(refused.body().contains("\"invalid_arguments\""), refused.body()),
                () -> assertTrue(refused.body().contains("unknown_ecosystem"), refused.body()));
    }

    @Test
    @DisplayName("an unknown catalogue, record or member answers target_not_found")
    void unknownTargets() throws IOException {
        var routes = new MockCatalogueRoutes();

        var unknownCatalogue = query(routes, "GET", BASE + "/no-such", null);
        var unknownRecord = query(routes, "PUT", BASE + "/" + DOMAIN + "/records/no-such/members/ecosystem",
                "{\"value\":\"java\",\"revision\":1}");
        var unknownMember = query(routes, "PUT", BASE + "/" + DOMAIN + "/records/" + JAVA + "/members/no-such",
                "{\"value\":\"x\",\"revision\":1}");

        assertAll(
                () -> assertEquals(404, unknownCatalogue.status(), unknownCatalogue.body()),
                () -> assertTrue(unknownCatalogue.body().contains("target_not_found"), unknownCatalogue.body()),
                () -> assertEquals(404, unknownRecord.status(), unknownRecord.body()),
                () -> assertTrue(unknownRecord.body().contains("target_not_found"), unknownRecord.body()),
                () -> assertEquals(404, unknownMember.status(), unknownMember.body()),
                () -> assertTrue(unknownMember.body().contains("target_not_found"), unknownMember.body()));
    }

    @Test
    @DisplayName("a stale write answers conflict and a fresh one succeeds")
    void staleWriteConflict() throws IOException {
        var routes = new MockCatalogueRoutes();
        query(routes, "PUT", BASE + "/" + DOMAIN + "/records/" + JAVA + "/members/ecosystem",
                "{\"value\":\"python\",\"revision\":1}");
        var stale = query(routes, "PUT", BASE + "/" + DOMAIN + "/records/" + JAVA + "/members/ecosystem",
                "{\"value\":\"node\",\"revision\":1}");
        var fresh = query(routes, "PUT", BASE + "/" + DOMAIN + "/records/" + JAVA + "/members/ecosystem",
                "{\"value\":\"node\",\"revision\":2}");

        assertAll(
                () -> assertEquals(409, stale.status(), stale.body()),
                () -> assertTrue(stale.body().contains("\"error\":\"conflict\""), stale.body()),
                () -> assertEquals(200, fresh.status(), fresh.body()));
    }

    @Nested
    @DisplayName("unset and switch")
    class UnsetAndSwitch {

        @Test
        @DisplayName("unset removes the level's override and restores the shipped value")
        void unsetRestoresShipped() throws IOException {
            var routes = new MockCatalogueRoutes();
            query(routes, "PUT", BASE + "/" + DOMAIN + "/records/" + JAVA + "/members/ecosystem",
                    "{\"value\":\"python\",\"revision\":1}");
            var unset = query(routes, "DELETE", BASE + "/" + DOMAIN + "/records/" + JAVA + "/members/ecosystem",
                    "{\"revision\":2}");
            var again = query(routes, "DELETE", BASE + "/" + DOMAIN + "/records/" + JAVA + "/members/ecosystem",
                    "{\"revision\":3}");
            var after = show(routes);

            assertAll(
                    () -> assertEquals(200, unset.status(), unset.body()),
                    () -> assertTrue(after.body().contains("\"value\":\"java\""), after.body()),
                    () -> assertTrue(after.body().contains("\"level\":\"shipped\""), after.body()),
                    () -> assertEquals(404, again.status(), again.body()),
                    () -> assertTrue(again.body().contains("target_not_found"), again.body()));
        }

        @Test
        @DisplayName("disable and enable switch the record")
        void enableAndDisable() throws IOException {
            var routes = new MockCatalogueRoutes();
            var disabled = query(routes, "POST", BASE + "/" + DOMAIN + "/records/" + JAVA + "/actions/disable",
                    "{\"revision\":1}");
            var afterDisable = show(routes);
            var enabled = query(routes, "POST", BASE + "/" + DOMAIN + "/records/" + JAVA + "/actions/enable",
                    "{\"revision\":2}");
            var afterEnable = show(routes);

            assertAll(
                    () -> assertEquals(200, disabled.status(), disabled.body()),
                    () -> assertTrue(afterDisable.body().contains("\"enabled\":false"), afterDisable.body()),
                    () -> assertEquals(200, enabled.status(), enabled.body()),
                    () -> assertTrue(afterEnable.body().contains("\"enabled\":true"), afterEnable.body()));
        }

        @Test
        @DisplayName("a project-scoped write stays in the project scope")
        void projectScope() throws IOException {
            var routes = new MockCatalogueRoutes();
            var written = query(routes, "PUT",
                    BASE + "/" + DOMAIN + "/records/" + JAVA + "/members/ecosystem?project=pm",
                    "{\"value\":\"node\",\"revision\":1}");
            var projectShow = query(routes, "GET", BASE + "/" + DOMAIN + "?project=pm", null);
            var machineShow = show(routes);

            assertAll(
                    () -> assertEquals(200, written.status(), written.body()),
                    () -> assertTrue(projectShow.body().contains("\"value\":\"node\""), projectShow.body()),
                    () -> assertTrue(projectShow.body().contains("\"level\":\"project\""), projectShow.body()),
                    () -> assertTrue(machineShow.body().contains("\"value\":\"java\""), machineShow.body()));
        }
    }
}
