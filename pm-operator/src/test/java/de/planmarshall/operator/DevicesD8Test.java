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

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import org.jline.terminal.impl.DumbTerminal;

import de.planmarshall.api.testsupport.RuntimeFixture;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Deliverable 8(a): the revoke by position names the device it resolved, the bulk confirmations
 * name count and consequence, and the usage text names the position form.
 */
@EnableGeneratorController
@DisplayName("web devices deliverable 8")
class DevicesD8Test {

    private static final String LABEL_SAFARI = "Safari on iPad";
    private static final String LABEL_CHROME = "Chrome on build-box";
    private static final String LABEL_FIREFOX = "Firefox on mbp-oliver";

    @TempDir
    Path tempDir;

    private RuntimeFixture fixture;
    private final List<String> deletes = new CopyOnWriteArrayList<>();
    private volatile String listedDevices = "";

    @BeforeEach
    void setUp() throws IOException {
        fixture = RuntimeFixture.create();
        PmOperatorTest.writeLiveRecord(fixture);
        fixture.start((request, response) -> {
            if ("/api/v1/status".equals(request.target())) {
                response.json(200, "{\"status\":\"ready\",\"onboarded\":true,\"version\":\"0.9.0\","
                                    + "\"web\":{\"enabled\":true,\"lan\":false,\"port\":7420},"
                                    + "\"listeners\":[{\"listener\":\"loopback\",\"state\":\"open\"},"
                                    + "{\"listener\":\"lan\",\"state\":\"closed\"}]}");
            } else if ("/api/v1/web/devices".equals(request.target()) && "GET".equals(request.method())) {
                response.json(200, listedDevices);
            } else if ((request.target().startsWith("/api/v1/web/devices/")
                                || request.target().startsWith("/api/v1/web/devices?"))
                                && "DELETE".equals(request.method())) {
                deletes.add(request.target());
                var id = request.target().startsWith("/api/v1/web/devices/")
                                    ? request.target().substring("/api/v1/web/devices/".length())
                                    : "bulk";
                response.json(200, "{\"status\":\"revoked\",\"device_id\":\"" + id + "\",\"revoked_count\":2,"
                                    + "\"label\":\""
                                    + ("dev-after-2".equals(id) ? LABEL_CHROME : LABEL_SAFARI) + "\"}");
            } else {
                response.send(404, null, "");
            }
        });
    }

    @AfterEach
    void tearDown() throws Exception {
        if (fixture != null) {
            fixture.close();
        }
    }

    private OperatorContext context(String typed, String language, ByteArrayOutputStream terminalOut) {
        var input = new ByteArrayInputStream(typed.getBytes(StandardCharsets.UTF_8));
        var environment = fixture.environment();
        var clientEnv = new ClientEnvironment(language, false, List.of(), Map.of());
        return new OperatorContext(environment, tempDir, true, clientEnv,
                            () -> new DumbTerminal(input, terminalOut), null);
    }

    private static String devices(String firstId, String firstLabel, String secondId, String secondLabel) {
        return """
                            [{"device_id":"%s","label":"%s","paired_from":"loopback",
                              "created_at":"2026-05-12T10:00:00Z","last_used_at":"2026-10-16T14:02:00Z"},
                             {"device_id":"%s","label":"%s","paired_from":"lan",
                              "created_at":"2026-05-20T10:00:00Z","last_used_at":"2026-10-13T10:00:00Z"}]
                            """.formatted(firstId, firstLabel, secondId, secondLabel);
    }

    @Test
    @DisplayName("revoke by position names the resolved device in the confirmation")
    void revokeByPositionNamesDeviceInConfirmation() {
        listedDevices = devices("dev-first", LABEL_FIREFOX, "dev-second", LABEL_SAFARI);
        var writer = new StringWriter();
        var terminalOut = new ByteArrayOutputStream();
        var code = PmOperator.execute(context("\n", "en", terminalOut), new PrintWriter(writer),
                            new PrintWriter(new StringWriter()), "web", "devices", "revoke", "2");

        assertAll(
                            () -> assertEquals(0, code),
                            () -> assertEquals(List.of("/api/v1/web/devices/dev-second"), deletes),
                            () -> assertTrue(writer.toString().contains("Revoke " + LABEL_SAFARI + "? (dev-second)"),
                                                writer.toString()),
                            () -> assertTrue(writer.toString().contains("Revoked: " + LABEL_SAFARI + " (dev-second)"),
                                                writer.toString())
        );
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({
                        "en,no longer dev-second",
                        "de,nicht mehr dev-second"
    })
    @DisplayName("a position whose device changed since the list is refused, deletes nothing and names what changed")
    void changedListRefusesThePositionAndNamesWhatChanged(String language, String changedPhrase) {
        listedDevices = devices("dev-first", LABEL_FIREFOX, "dev-second", LABEL_SAFARI);
        var listing = new StringWriter();
        assertEquals(0, PmOperator.execute(context("", language, new ByteArrayOutputStream()),
                            new PrintWriter(listing), new PrintWriter(new StringWriter()), "web", "devices"));
        assertTrue(listing.toString().contains("dev-second"), listing.toString());

        listedDevices = devices("dev-second", LABEL_SAFARI, "dev-after-2", LABEL_CHROME);
        var out = new StringWriter();
        var err = new StringWriter();
        var code = PmOperator.execute(context("", language, new ByteArrayOutputStream()), new PrintWriter(out),
                            new PrintWriter(err), "web", "devices", "revoke", "2", "dev-second", "--yes");

        assertAll(
                            () -> assertEquals(1, code, out + err.toString()),
                            () -> assertTrue(deletes.isEmpty(), "nothing is deleted: " + deletes),
                            () -> assertTrue(err.toString().contains(changedPhrase), err.toString()),
                            () -> assertTrue(err.toString().contains("dev-after-2"), err.toString()),
                            () -> assertTrue(err.toString().contains("web devices"), err.toString()));
    }

    @Test
    @DisplayName("a bare position under --yes is refused because the list may have changed")
    void barePositionUnderYesIsRefused() {
        listedDevices = devices("dev-first", LABEL_FIREFOX, "dev-second", LABEL_SAFARI);
        var out = new StringWriter();
        var err = new StringWriter();
        var code = PmOperator.execute(context("", "en", new ByteArrayOutputStream()), new PrintWriter(out),
                            new PrintWriter(err), "web", "devices", "revoke", "2", "--yes");

        assertAll(
                            () -> assertEquals(1, code, out + err.toString()),
                            () -> assertTrue(deletes.isEmpty(), "nothing is deleted: " + deletes),
                            () -> assertTrue(err.toString().contains("web devices"), err.toString()),
                            () -> assertTrue(err.toString().contains("device_id") || err.toString().contains("<device_id>"),
                                                err.toString()));
    }

    @Test
    @DisplayName("a revoke by id deletes that device whatever its position")
    void revokeByIdDeletesTheDeviceWhateverItsPosition() {
        listedDevices = devices("dev-second", LABEL_SAFARI, "dev-after-2", LABEL_CHROME);
        var out = new StringWriter();
        var code = PmOperator.execute(context("", "en", new ByteArrayOutputStream()), new PrintWriter(out),
                            new PrintWriter(new StringWriter()), "web", "devices", "revoke", "dev-after-2", "--yes");

        assertAll(
                            () -> assertEquals(0, code, out.toString()),
                            () -> assertEquals(List.of("/api/v1/web/devices/dev-after-2"), deletes),
                            () -> assertTrue(out.toString().contains("Revoked: " + LABEL_CHROME + " (dev-after-2)"),
                                                out.toString()));
    }

    @Test
    @DisplayName("a position with the device id the person saw deletes that device when they still match")
    void positionWithTheSeenIdDeletesWhenTheyMatch() {
        listedDevices = devices("dev-first", LABEL_FIREFOX, "dev-second", LABEL_SAFARI);
        var out = new StringWriter();
        var code = PmOperator.execute(context("", "en", new ByteArrayOutputStream()), new PrintWriter(out),
                            new PrintWriter(new StringWriter()), "web", "devices", "revoke", "2", "dev-second", "--yes");

        assertAll(
                            () -> assertEquals(0, code, out.toString()),
                            () -> assertEquals(List.of("/api/v1/web/devices/dev-second"), deletes),
                            () -> assertTrue(out.toString().contains("Revoked: " + LABEL_SAFARI + " (dev-second)"),
                                                out.toString()));
    }

    @ParameterizedTest(name = "{0} {1}")
    @CsvSource({
                        "en,others,Revoke all 2 paired devices?,every browser is signed out,/api/v1/web/devices?scope=others",
                        "de,others,Alle 2 gekoppelten Ger\u00e4te widerrufen?,jeder Browser wird abgemeldet,/api/v1/web/devices?scope=others",
                        "en,all,Revoke all 2 paired devices?,every browser is signed out,/api/v1/web/devices?scope=all",
                        "de,all,Alle 2 gekoppelten Ger\u00e4te widerrufen?,jeder Browser wird abgemeldet,/api/v1/web/devices?scope=all"
    })
    @DisplayName("the bulk confirmations name the count and the consequence in en and de for --others and --all")
    void bulkConfirmationNamesCountAndConsequence(String language, String scope, String countLine,
                        String consequence, String expectedDelete) {
        listedDevices = devices("dev-first", LABEL_FIREFOX, "dev-second", LABEL_SAFARI);
        var out = new StringWriter();
        var terminalOut = new ByteArrayOutputStream();
        var code = PmOperator.execute(context("\n", language, terminalOut), new PrintWriter(out),
                            new PrintWriter(new StringWriter()), "web", "devices", "revoke", "--" + scope);

        assertAll(
                            () -> assertEquals(0, code, out.toString()),
                            () -> assertTrue(out.toString().contains(countLine), out.toString()),
                            () -> assertTrue(out.toString().contains(consequence), out.toString()),
                            () -> assertEquals(List.of(expectedDelete), deletes)
        );
    }

    @Test
    @DisplayName("the usage text names the position form in both languages")
    void usageNamesPositionForm() {
        listedDevices = devices("dev-first", LABEL_FIREFOX, "dev-second", LABEL_SAFARI);
        var en = new StringWriter();
        var enErr = new StringWriter();
        var de = new StringWriter();
        var deErr = new StringWriter();
        PmOperator.execute(context("", "en", new ByteArrayOutputStream()), new PrintWriter(en), new PrintWriter(enErr),
                            "web", "devices", "revoke");
        PmOperator.execute(context("", "de", new ByteArrayOutputStream()), new PrintWriter(de), new PrintWriter(deErr),
                            "web", "devices", "revoke");

        assertAll(
                            () -> assertTrue(enErr.toString().contains("list position <n>"), enErr.toString()),
                            () -> assertTrue(deErr.toString().contains("Listenposition <n>"), deErr.toString())
        );
    }
}
