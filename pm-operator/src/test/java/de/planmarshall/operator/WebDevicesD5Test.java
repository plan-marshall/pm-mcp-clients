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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Stream;
import org.jline.terminal.impl.DumbTerminal;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.testsupport.FakeRuntimeServer;
import de.planmarshall.api.testsupport.RuntimeFixture;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

import picocli.CommandLine;

@EnableGeneratorController
@DisplayName("web devices list and direct acts")
class WebDevicesD5Test {

    @TempDir
    Path tempDir;

    private RuntimeFixture fixture;
    private final List<String> deletes = new CopyOnWriteArrayList<>();
    private @Nullable FakeRuntimeServer server;

    @BeforeEach
    void setUp() throws IOException {
        fixture = RuntimeFixture.create();
        PmOperatorTest.writeLiveRecord(fixture);
    }

    @AfterEach
    void tearDown() throws Exception {
        if (fixture != null) {
            fixture.close();
        }
    }

    private OperatorContext context(String typed, String language, ByteArrayOutputStream terminalOut) {
        var input = new ByteArrayInputStream(typed.getBytes(StandardCharsets.UTF_8));
        var env = new ClientEnvironment(language, false, List.of(), Map.of());
        return new OperatorContext(fixture.environment(), tempDir, true, env,
                            () -> new DumbTerminal(input, terminalOut == null ? new ByteArrayOutputStream() : terminalOut),
                            null);
    }

    private void seed() throws IOException {
        var now = Instant.now();
        server = fixture.start((request, response) -> {
            var path = request.target();
            var method = request.method();
            if ("/api/v1/status".equals(path)) {
                response.json(200, "{\"status\":\"ready\",\"onboarded\":true,\"version\":\"0.9.0\","
                                    + "\"web\":{\"enabled\":true,\"lan\":true,\"port\":7420},"
                                    + "\"listeners\":[{\"listener\":\"loopback\",\"state\":\"open\"},"
                                    + "{\"listener\":\"lan\",\"state\":\"closed\"}]}");
            } else if ("/api/v1/web/devices".equals(path) && "GET".equals(method)) {
                response.json(200, """
                                    [
                                      {"device_id":"dev-1","label":"Firefox on mbp-oliver","paired_from":"loopback",
                                       "created_at":"2026-05-12T10:00:00Z","last_used_at":"%s"},
                                      {"device_id":"dev-2","label":"Safari on iPad","paired_from":"network",
                                       "created_at":"2026-05-20T10:00:00Z","last_used_at":"%s"},
                                      {"device_id":"dev-3","label":"Chrome on build-box","paired_from":"loopback",
                                       "created_at":"2026-06-02T10:00:00Z","last_used_at":"%s"}
                                    ]
                                    """.formatted(now, now, now));
            } else if (path.startsWith("/api/v1/web/devices/") && "DELETE".equals(method)) {
                deletes.add(path);
                var id = path.substring("/api/v1/web/devices/".length());
                var label = switch (id) {
                    case "dev-2" -> "Safari on iPad";
                    case "dev-3" -> "Chrome on build-box";
                    default -> "Firefox on mbp-oliver";
                };
                response.json(200, "{\"status\":\"revoked\",\"device_id\":\"" + id + "\",\"label\":\"" + label + "\"}");
            } else {
                response.send(404, null, "");
            }
        });
    }

    @Test
    @DisplayName("the list shows each device's id and ends with the act-on-one catalogue line (en)")
    void listShowsIdsAndActOnOneLineEn() throws Exception {
        seed();
        var writer = new StringWriter();
        var cmd = new CommandLine(new WebCommand.DevicesCommand(context("", "en", null)));
        cmd.setOut(new PrintWriter(writer));

        int code = cmd.execute();

        var lines = writer.toString().lines().filter(line -> !line.isBlank()).toList();
        assertAll(
                            () -> assertEquals(0, code),
                            () -> assertTrue(writer.toString().contains("dev-1"), writer.toString()),
                            () -> assertTrue(writer.toString().contains("dev-2"), writer.toString()),
                            () -> assertTrue(writer.toString().contains("dev-3"), writer.toString()),
                            () -> assertEquals("act on one: pm-operator web devices revoke <n>", lines.getLast(),
                                                writer.toString()),
                            () -> assertFalse(writer.toString().contains("turn the network listener off"),
                                                writer.toString()));
    }

    @Test
    @DisplayName("the list ends with the act-on-one line in German too")
    void listShowsActOnOneLineDe() throws Exception {
        seed();
        var writer = new StringWriter();
        var cmd = new CommandLine(new WebCommand.DevicesCommand(context("", "de", null)));
        cmd.setOut(new PrintWriter(writer));

        cmd.execute();

        var lines = writer.toString().lines().filter(line -> !line.isBlank()).toList();
        assertEquals(MessageCatalogue.format("de", "operator.devices.act_on_one", Map.of()),
                            lines.getLast(), writer.toString());
    }

    @Test
    @DisplayName("revoke <n> revokes the position of the printed list and echoes the device and consequence")
    void revokeByPositionUsesListedDevice() throws Exception {
        seed();
        var writer = new StringWriter();
        var terminalOut = new ByteArrayOutputStream();
        var cmd = new CommandLine(new WebCommand.DevicesCommand(context("\n", "en", terminalOut)));
        cmd.setOut(new PrintWriter(writer));

        int code = cmd.execute("revoke", "2");

        var termText = terminalOut.toString(StandardCharsets.UTF_8);
        var output = writer.toString();
        assertAll(
                            () -> assertEquals(0, code, output + termText),
                            () -> assertEquals(List.of("/api/v1/web/devices/dev-2"), deletes),
                            () -> assertTrue(output.contains("Revoke Safari on iPad?"), output),
                            () -> assertTrue(output.contains("signed out at once"), output),
                            () -> assertTrue(termText.contains("Revoke?"), termText),
                            () -> assertTrue(output.contains("Revoked: Safari on iPad"), output),
                            () -> assertFalse(output.contains("web pair issues a new code"), output));
    }

    @Test
    @DisplayName("revoke accepts an id in full form")
    void revokeByFullIdAccepted() throws Exception {
        seed();
        var writer = new StringWriter();
        var cmd = new CommandLine(new WebCommand.DevicesCommand(context("", "en", null)));
        cmd.setOut(new PrintWriter(writer));

        int code = cmd.execute("revoke", "dev-3", "--yes");

        assertAll(
                            () -> assertEquals(0, code),
                            () -> assertEquals(List.of("/api/v1/web/devices/dev-3"), deletes),
                            () -> assertTrue(writer.toString().contains("Revoked: Chrome on build-box"), writer.toString()));
    }

    @ParameterizedTest(name = "revoke {0}")
    @MethodSource("positionsPastTheList")
    @DisplayName("a number past the list is refused with the size of the list, as a state and not as usage")
    void revokeByUnknownPositionNamesTheList(String position) throws Exception {
        seed();
        var writer = new StringWriter();
        var failures = new StringWriter();

        int code = PmOperator.execute(context("\n", "en", null), new PrintWriter(writer), new PrintWriter(failures),
                            "web", "devices", "revoke", position);

        var errText = failures.toString();
        assertAll(
                            () -> assertEquals(1, code, errText),
                            () -> assertTrue(errText.contains("No paired device " + position), errText),
                            () -> assertTrue(errText.contains("The list has 3 devices."), errText),
                            () -> assertTrue(errText.contains("pm-operator web devices shows the list."), errText),
                            () -> assertFalse(errText.contains("revoke requires a device id"), errText),
                            () -> assertTrue(deletes.isEmpty(), deletes.toString()));
    }

    static Stream<String> positionsPastTheList() {
        return Stream.of(String.valueOf(Generators.integers(4, 999).next()), "4294967297", "999999999999999999999");
    }

    @ParameterizedTest(name = "web devices {0}")
    @CsvSource(delimiter = '|', value = {
                        "revok 3 | revok is no action of web devices; it takes list, rename, revoke or listener-off.",
                        "list --all --yes | --others and --all go with revoke only.",
                        "rename dev-2 phone --others | --others and --all go with revoke only.",
                        "revoke --others --all --yes | --others and --all are mutually exclusive.",
                        "revoke dev-2 --all --yes | --others and --all take no device id.",
                        "revoke 2 --others --yes | --others and --all take no device id.",
                        "revoke dev-1 dev-2 --yes | web devices revoke takes one device; dev-2 is one too many.",
                        "list dev-1 | web devices list takes no further word; dev-1 is one too many.",
                        "listener-off lan --yes | web devices listener-off takes no further word; lan is one too many."})
    @DisplayName("an action outside the four, a scope without revoke or twice, and a device beside a scope is a usage"
                        + " error that sends nothing")
    void theActionIsAClosedSet(String line, String refusal) throws Exception {
        seed();
        var writer = new StringWriter();
        var failures = new StringWriter();
        var args = Stream.concat(Stream.of("web", "devices"), Stream.of(line.split(" "))).toArray(String[]::new);

        int code = PmOperator.execute(context("\n", "en", null), new PrintWriter(writer), new PrintWriter(failures),
                            args);

        assertAll(
                            () -> assertEquals(2, code, writer + failures.toString()),
                            () -> assertTrue(failures.toString().contains(refusal), failures.toString()),
                            () -> assertEquals(List.of(), Objects.requireNonNull(server).requests(), "nothing is sent"));
    }

    @Test
    @DisplayName("web devices has no -i option")
    void interactiveOptionNotOffered() throws Exception {
        seed();
        var out = new StringWriter();
        var err = new StringWriter();
        int code = PmOperator.execute(context("", "en", null), new PrintWriter(out), new PrintWriter(err),
                            "web", "devices", "-i");

        assertAll(
                            () -> assertEquals(2, code, err.toString()),
                            () -> assertTrue(err.toString().contains("-i is not an option"), err.toString()),
                            () -> assertNotEquals(0, code));
    }

    @Test
    @DisplayName("German device rows use the catalogue words, not the wire words")
    void germanDeviceRowsUseCatalogueWords() throws Exception {
        seed();
        var writer = new StringWriter();
        var cmd = new CommandLine(new WebCommand.DevicesCommand(context("", "de", null)));
        cmd.setOut(new PrintWriter(writer));

        cmd.execute();

        var output = writer.toString();
        assertAll(
                            () -> assertFalse(output.contains("von loopback"), output),
                            () -> assertFalse(output.contains("von network"), output),
                            () -> assertTrue(output.contains("von lokaler Verbindung"), output),
                            () -> assertTrue(output.contains("von einem Netzwerk"), output));
    }
}
