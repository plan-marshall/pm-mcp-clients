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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Pattern;
import org.jline.reader.LineReader;
import org.jline.reader.LineReaderBuilder;
import org.jline.terminal.impl.DumbTerminal;

import de.planmarshall.api.display.Display;
import de.planmarshall.api.entry.PairingVerb;
import de.planmarshall.api.onboarding.OnboardingAspect;
import de.planmarshall.api.project.BeingAddedProject;
import de.planmarshall.api.runtime.RuntimeClient;
import de.planmarshall.api.testsupport.FakeRuntimeServer;
import de.planmarshall.api.testsupport.RuntimeFixture;
import de.planmarshall.mock.MockRuntime;
import de.planmarshall.mock.StandardScenarios;
import de.planmarshall.operator.dialogue.OnboardingSource;
import de.planmarshall.operator.tui.Glyphs;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

@EnableGeneratorController
@DisplayName("EntryFlow")
class EntryFlowTest {

    @TempDir
    Path tempDir;

    private RuntimeFixture fixture;

    @BeforeEach
    void setUp() throws IOException {
        fixture = RuntimeFixture.create();
    }

    @AfterEach
    void tearDown() throws Exception {
        if (fixture != null) {
            fixture.close();
        }
    }

    @Nested
    @DisplayName("static helper methods")
    class StaticHelpers {

        @Test
        @DisplayName("isMachineOnboarded recognizes onboarded flags across shapes")
        void recognizesOnboarded() {
            assertAll(
                                () -> assertTrue(EntryFlow.isMachineOnboarded(Map.of("onboarded", true))),
                                () -> assertTrue(EntryFlow.isMachineOnboarded(Map.of("machine", Map.of("onboarded", true)))),
                                () -> assertTrue(EntryFlow.isMachineOnboarded(Map.of("onboard", Map.of("state", "onboard.completed")))),
                                () -> assertTrue(EntryFlow.isMachineOnboarded(Map.of("onboard", Map.of("completed", true)))),
                                () -> assertFalse(EntryFlow.isMachineOnboarded(Map.of())),
                                () -> assertFalse(EntryFlow.isMachineOnboarded(Map.of("onboarded", false)))
            );
        }

        @Test
        @DisplayName("getCompletedOnboardStep extracts step numbers correctly")
        void extractsCompletedSteps() {
            assertAll(
                                () -> assertEquals(3, EntryFlow.getCompletedOnboardStep(Map.of("onboard", Map.of("step", 3)))),
                                () -> assertEquals(5, EntryFlow.getCompletedOnboardStep(Map.of("onboard", Map.of("completed_steps", 5)))),
                                () -> assertEquals(0, EntryFlow.getCompletedOnboardStep(Map.of()))
            );
        }

        @Test
        @DisplayName("stepName returns the name of every step of the first run and the number beyond it")
        void stepNames() {
            var flow = new EntryFlow(new OperatorContext(fixture.environment(), tempDir, true));
            assertAll(
                                () -> assertEquals("Language", flow.stepName("en", 1)),
                                () -> assertEquals("Ecosystems", flow.stepName("en", 2)),
                                () -> assertEquals("Harnesses", flow.stepName("en", 3)),
                                () -> assertEquals("Models", flow.stepName("en", 4)),
                                () -> assertEquals("Roles", flow.stepName("en", 5)),
                                () -> assertEquals("Credentials", flow.stepName("en", 6)),
                                () -> assertEquals("Providers", flow.stepName("en", 7)),
                                () -> assertEquals("Plans", flow.stepName("en", 8)),
                                () -> assertEquals("Step 9", flow.stepName("en", 9))
            );
        }

        @Test
        @DisplayName("getWebPort extracts port or defaults to 7420")
        void webPortResolution() {
            assertAll(
                                () -> assertEquals(7420, EntryFlow.getWebPort(Map.of())),
                                () -> assertEquals(7420, EntryFlow.getWebPort(Map.of("web", Map.of()))),
                                () -> assertEquals(8080, EntryFlow.getWebPort(Map.of("web", Map.of("port", 8080))))
            );
        }

        @Test
        @DisplayName("badges keep the machine's onboarding badge until the machine is onboarded")
        void badgesKeepTheOnboardingBadge() {
            var notOnboarded = Map.<String, Object>of(
                                "onboard", Map.of("step", 2),
                                "needs_operator", Map.of("decision", 1));
            var onboarded = Map.<String, Object>of(
                                "onboarded", true,
                                "needs_operator", Map.of("decision", 1));

            assertAll(
                                () -> assertEquals(List.of("setup 3/8", "1 question"), badges("en", notOnboarded)),
                                () -> assertEquals(List.of("1 question"), badges("en", onboarded))
            );
        }

        @Test
        @DisplayName("extractWaitingBadges formats badges from needs_operator map")
        void extractsBadges() {
            var status = Map.<String, Object>of(
                                "needs_operator", Map.of(
                                "decision", 2,
                                "waiver", 1
            )
            );
            var badges = EntryFlow.extractWaitingConsoleBadges("en", status);
            assertAll(
                                () -> assertTrue(badges.stream().anyMatch(b -> "2 questions".equals(b.text())), badges.toString()),
                                () -> assertTrue(badges.stream().anyMatch(b -> "1 waiver request".equals(b.text())
                                                    && "waiver".equals(b.itemKind())), badges.toString())
            );
        }
    }

    @Nested
    @DisplayName("entry flow execution")
    class ExecutionFlow {

        @Test
        @DisplayName("desktop onboarded with paired browser shows paired URL")
        void desktopOnboardedPaired() throws Exception {
            fixture.start((request, response) -> {
                if ("/api/v1/status".equals(request.target())) {
                    response.json(200, """
                                        {"status":"ready","onboarded":true,"version":"0.9.0","web":{"enabled":true,"port":7420}}
                                        """);
                } else if ("/api/v1/web/devices".equals(request.target())) {
                    response.json(200, """
                                        [{"device_id":"d1","label":"Firefox on mbp-oliver","paired_from":"loopback","paired_by":"open"}]
                                        """);
                } else {
                    response.send(404, null, "");
                }
            });
            PmOperatorTest.writeLiveRecord(fixture);

            var context = new OperatorContext(fixture.environment(), tempDir, true);
            var writer = new StringWriter();
            var out = new PrintWriter(writer);
            var reader = createReader("");

            var result = new EntryFlow(context).run(out, reader);

            var text = writer.toString();
            assertAll(
                                () -> assertTrue(TestText.plain(text).contains("✓ Web app: http://127.0.0.1:7420   (paired: Firefox on mbp-oliver)")),
                                () -> assertEquals("http://127.0.0.1:7420", result.activeUrl())
            );
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {"en_US.UTF-8", "de_DE.UTF-8"})
        @DisplayName("the reports arrival notice names the age, never the oldest unread ISO instant")
        void reportsArrivalNoticeNamesTheAge(String lang) throws Exception {
            fixture.start((request, response) -> {
                if ("/api/v1/status".equals(request.target())) {
                    response.json(200, """
                                        {"status":"ready","onboarded":true,"version":"0.9.0","web":{"enabled":true,"port":7420}}
                                        """);
                } else if ("/api/v1/web/devices".equals(request.target())) {
                    response.json(200, "[]");
                } else if ("/api/v1/reports".equals(request.target())) {
                    response.json(200, """
                                        {"items":[],"unread_count":2,"oldest_unread_time":"2026-10-14T10:00:00Z",
                                         "has_older":false,"older_count":0}
                                        """);
                } else {
                    response.send(404, null, "");
                }
            });
            PmOperatorTest.writeLiveRecord(fixture);

            var environment = new HashMap<>(fixture.environment());
            environment.put("LANG", lang);
            var clientEnvironment = ClientEnvironment.capture(environment);
            var clock = Clock.fixed(Instant.parse("2026-10-14T10:20:00Z"), ZoneOffset.UTC);
            var context = new OperatorContext(environment, tempDir, true, clientEnvironment, null, null, clock);
            var writer = new StringWriter();

            new EntryFlow(context).run(new PrintWriter(writer), createReader(""));

            var text = writer.toString();
            var moment = Display.time(clientEnvironment.locale(), Instant.parse("2026-10-14T10:00:00Z"),
                                Display.TimeStyle.SHORT, clock);
            // The arrival notice is one line: the display layer's moment, the count, and no instant.
            var arrival = text.lines()
                                .filter(line -> line.contains(moment))
                                .findFirst()
                                .orElse("");
            assertAll(
                                () -> assertFalse(moment.isBlank(), "the display layer names the moment"),
                                () -> assertFalse(arrival.isBlank(),
                                                    "the line carries the display layer's moment: " + text),
                                () -> assertTrue(arrival.contains("2 "),
                                                    "the line keeps the unread count: " + arrival),
                                () -> assertFalse(Pattern.compile("\\dT\\d").matcher(arrival).find(),
                                                    "an ISO instant reached the line: " + arrival),
                                () -> assertFalse(Pattern.compile("\\dZ").matcher(arrival).find(),
                                                    "an ISO instant reached the line: " + arrival),
                                () -> assertFalse(arrival.contains("{time}"), arrival)
            );
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {"en_US.UTF-8", "de_DE.UTF-8"})
        @DisplayName("an arrival notice without a time prints no dangling since")
        void reportsArrivalNoticeWithoutATimeHasNoDanglingSince(String lang) throws Exception {
            var count = Generators.integers(3, 9).next();
            fixture.start((request, response) -> {
                if ("/api/v1/status".equals(request.target())) {
                    response.json(200, """
                                        {"status":"ready","onboarded":true,"version":"0.9.0","web":{"enabled":true,"port":7420}}
                                        """);
                } else if ("/api/v1/web/devices".equals(request.target())) {
                    response.json(200, "[]");
                } else if ("/api/v1/reports".equals(request.target())) {
                    response.json(200, """
                                        {"items":[],"unread_count":%d,
                                         "has_older":false,"older_count":0}
                                        """.formatted(count));
                } else {
                    response.send(404, null, "");
                }
            });
            PmOperatorTest.writeLiveRecord(fixture);

            var environment = new HashMap<>(fixture.environment());
            environment.put("LANG", lang);
            var clientEnvironment = ClientEnvironment.capture(environment);
            var clock = Clock.fixed(Instant.parse("2026-10-14T10:20:00Z"), ZoneOffset.UTC);
            var context = new OperatorContext(environment, tempDir, true, clientEnvironment, null, null, clock);
            var writer = new StringWriter();

            new EntryFlow(context).run(new PrintWriter(writer), createReader(""));

            var text = writer.toString();
            var arrival = text.lines()
                                .filter(line -> line.startsWith(Glyphs.SQUARE + " "))
                                .findFirst()
                                .orElse("");
            assertAll(
                                () -> assertFalse(arrival.isBlank(), "the arrival notice is printed: " + text),
                                () -> assertTrue(arrival.contains(count + " "),
                                                    "the line keeps the unread count " + count + ": " + arrival),
                                () -> assertFalse(arrival.contains("since"),
                                                    "no dangling since: " + arrival),
                                () -> assertFalse(arrival.contains("seit"),
                                                    "no dangling seit: " + arrival),
                                () -> assertFalse(arrival.contains("{time}"), arrival)
            );
        }

        @Test
        @DisplayName("desktop onboarded without paired browser issues code and opens browser")
        void desktopOnboardedUnpairedOpensBrowser() throws Exception {
            var openedUri = new AtomicReference<URI>();
            fixture.start((request, response) -> {
                if ("/api/v1/status".equals(request.target())) {
                    response.json(200, """
                                        {"status":"ready","onboarded":true,"version":"0.9.0","web":{"enabled":false,"port":7420}}
                                        """);
                } else if ("/api/v1/web".equals(request.target()) && "PUT".equals(request.method())) {
                    response.json(200, "{\"enabled\":true,\"port\":7420,\"open\":true}");
                } else if ("/api/v1/web/devices".equals(request.target())) {
                    response.json(200, "[]");
                } else if ("/api/v1/web/pairings".equals(request.target()) && "POST".equals(request.method())) {
                    response.json(201, "{\"code\":\"KXQB-MRTN\",\"url\":\"http://127.0.0.1:7420/pair#code=KXQB-MRTN\"}");
                } else {
                    response.send(404, null, "");
                }
            });

            var context = new OperatorContext(fixture.environment(), tempDir, true,
                                ClientEnvironment.capture(fixture.environment()), null, openedUri::set);

            var writer = new StringWriter();
            var out = new PrintWriter(writer);
            var reader = createReader("");

            var result = new EntryFlow(context).run(out, reader);

            var text = writer.toString();
            assertAll(
                                () -> assertTrue(TestText.plain(text).contains("✓ Browser opened with a pairing code, valid for 10 minutes")),
                                () -> assertTrue(text.contains("URL    http://127.0.0.1:7420/pair#code=KXQB-MRTN")),
                                () -> assertTrue(text.contains("Code   KXQB-MRTN")),
                                () -> assertEquals(URI.create("http://127.0.0.1:7420/pair#code=KXQB-MRTN"), openedUri.get()),
                                () -> assertEquals("KXQB-MRTN", result.activeCode())
            );
        }

        @ParameterizedTest(name = "{0}")
        @ValueSource(strings = {"file:///%s", "-a%s", "ssh://%s.example/x"})
        @DisplayName("an address of the runtime that is no web address opens nothing; the ways in follow")
        void opensOnlyAWebAddress(String shape) throws Exception {
            var address = shape.formatted(Generators.letterStrings(4, 9).next().toLowerCase(Locale.ROOT));
            var openedUri = new AtomicReference<URI>();
            fixture.start((request, response) -> {
                if ("/api/v1/status".equals(request.target())) {
                    response.json(200, """
                                        {"status":"ready","onboarded":true,"version":"0.9.0","web":{"enabled":true,"port":7420}}
                                        """);
                } else if ("/api/v1/web/devices".equals(request.target())) {
                    response.json(200, "[]");
                } else if ("/api/v1/web/pairings".equals(request.target()) && "POST".equals(request.method())) {
                    response.json(201, "{\"code\":\"KXQB-MRTN\",\"url\":\"" + address + "\"}");
                } else {
                    response.send(404, null, "");
                }
            });
            var context = new OperatorContext(fixture.environment(), tempDir, true,
                                ClientEnvironment.capture(fixture.environment()), null, openedUri::set);
            var writer = new StringWriter();

            new EntryFlow(context).run(new PrintWriter(writer), createReader(""));

            var text = TestText.unwrapped(writer.toString());
            assertAll(
                                () -> assertNull(openedUri.get(), text),
                                () -> assertFalse(text.contains("Browser opened with"), text),
                                () -> assertTrue(text.contains("No browser opened: the runtime served an address that is no web address"), text),
                                () -> assertTrue(text.contains("http://127.0.0.1:7420/pair#code=KXQB-MRTN"), text));
        }

        @Test
        @DisplayName("desktop onboarded when browser open fails shows forwarding directions")
        void desktopOnboardedBrowserOpenFails() throws Exception {
            fixture.start((request, response) -> {
                if ("/api/v1/status".equals(request.target())) {
                    response.json(200, """
                                        {"status":"ready","onboarded":true,"version":"0.9.0","web":{"enabled":true,"port":7420}}
                                        """);
                } else if ("/api/v1/web/devices".equals(request.target())) {
                    response.json(200, "[]");
                } else if ("/api/v1/web/pairings".equals(request.target())) {
                    response.json(201, "{\"code\":\"KXQB-MRTN\",\"url\":\"http://127.0.0.1:7420/pair#code=KXQB-MRTN\"}");
                } else {
                    response.send(404, null, "");
                }
            });

            var context = new OperatorContext(fixture.environment(), tempDir, true,
                                ClientEnvironment.capture(fixture.environment()), null,
                                _ -> {
                                    throw new IOException("Display not found");
                                });

            var writer = new StringWriter();
            var out = new PrintWriter(writer);
            var reader = createReader("");

            new EntryFlow(context).run(out, reader);

            var text = writer.toString();
            assertAll(
                                () -> assertTrue(text.contains("– No browser opened: Display not found")),
                                () -> assertTrue(text.contains("Ways in, from your own computer")),
                                () -> assertTrue(text.contains("ssh -L 7420:127.0.0.1:7420"))
            );
        }

        @Test
        @DisplayName("the forwarding command stays one line where the terminal is narrower than it (CRB-3)")
        void theForwardingCommandIsNeverBroken() throws Exception {
            fixture.start((request, response) -> {
                if ("/api/v1/status".equals(request.target())) {
                    response.json(200, """
                                        {"status":"ready","onboarded":true,"version":"0.9.0","web":{"enabled":true,"port":7420}}
                                        """);
                } else if ("/api/v1/web/devices".equals(request.target())) {
                    response.json(200, "[]");
                } else if ("/api/v1/web/pairings".equals(request.target())) {
                    response.json(201, "{\"code\":\"KXQB-MRTN\",\"url\":\"http://127.0.0.1:7420/pair#code=KXQB-MRTN\"}");
                } else {
                    response.send(404, null, "");
                }
            });
            var context = new OperatorContext(fixture.environment(), tempDir, true,
                                ClientEnvironment.capture(fixture.environment()), null,
                                _ -> {
                                    throw new IOException("Display not found");
                                });
            var writer = new StringWriter();
            var out = AsciiOutput.of(new PrintWriter(writer), Map.of("COLUMNS", "30", "LANG", "en_US.UTF-8"));

            new EntryFlow(context).run(out, createReader(""));
            out.flush();

            var text = writer.toString();
            var command = text.lines().map(String::strip).filter(line -> line.startsWith("ssh -L ")).findFirst().orElse("");
            var words = List.of(command.split(" "));
            assertEquals(4, words.size(), text);
            assertEquals("7420:127.0.0.1:7420", words.get(2), text);
            assertTrue(words.get(3).contains("@"), text);
        }

        @Test
        @DisplayName("desktop onboarded when pairing url is invalid shows forwarding directions")
        void desktopOnboardedInvalidPairingUrlFailsGracefully() throws Exception {
            fixture.start((request, response) -> {
                if ("/api/v1/status".equals(request.target())) {
                    response.json(200, """
                                        {"status":"ready","onboarded":true,"version":"0.9.0","web":{"enabled":true,"port":7420}}
                                        """);
                } else if ("/api/v1/web/devices".equals(request.target())) {
                    response.json(200, "[]");
                } else if ("/api/v1/web/pairings".equals(request.target())) {
                    response.json(201, "{\"code\":\"KXQB-MRTN\",\"url\":\"http://127.0.0.1:7420/pair?invalid=^code\"}");
                } else {
                    response.send(404, null, "");
                }
            });

            var context = new OperatorContext(fixture.environment(), tempDir, true,
                                ClientEnvironment.capture(fixture.environment()), null, null);

            var writer = new StringWriter();
            var out = new PrintWriter(writer);
            var reader = createReader("");

            new EntryFlow(context).run(out, reader);

            var text = writer.toString();
            assertAll(
                                () -> assertTrue(text.contains("– No browser opened:"), text),
                                () -> assertTrue(text.contains("Ways in, from your own computer"), text),
                                () -> assertTrue(text.contains("ssh -L 7420:127.0.0.1:7420"), text)
            );
        }

        @Test
        @DisplayName("SSH session onboarded shows SSH forwarding instructions")
        void sshOnboardedForwarding() throws Exception {
            var env = new HashMap<>(fixture.environment());
            env.put("SSH_CONNECTION", "192.168.1.1 50000 192.168.1.2 22");

            fixture.start((request, response) -> {
                if ("/api/v1/status".equals(request.target())) {
                    response.json(200, """
                                        {"status":"ready","onboarded":true,"version":"0.9.0","web":{"enabled":true,"port":7420}}
                                        """);
                } else if ("/api/v1/web/pairings".equals(request.target())) {
                    response.json(201, "{\"code\":\"SSH-CODE1\",\"url\":\"http://127.0.0.1:7420/pair#code=SSH-CODE1\"}");
                } else {
                    response.send(404, null, "");
                }
            });

            var context = new OperatorContext(env, tempDir, true);
            var writer = new StringWriter();
            var out = new PrintWriter(writer);
            var reader = createReader("");

            var result = new EntryFlow(context).run(out, reader);

            var text = writer.toString();
            assertAll(
                                () -> assertTrue(text.contains("– SSH session: no browser opened here")),
                                () -> assertTrue(text.contains("ssh -L 7420:127.0.0.1:7420")),
                                () -> assertTrue(text.contains("Code SSH-CODE1")),
                                () -> assertEquals("SSH-CODE1", result.activeCode())
            );
        }

        @Test
        @DisplayName("unonboarded step 0 with choice 'w' sets up web app pairing")
        void unonboardedChoiceWeb() throws Exception {
            fixture.start((request, response) -> {
                if ("/api/v1/status".equals(request.target())) {
                    response.json(200, """
                                        {"status":"onboarding","onboarded":false,"version":"0.9.0","onboard":{"step":0},"web":{"enabled":true,"port":7420}}
                                        """);
                } else if ("/api/v1/web/pairings".equals(request.target())) {
                    response.json(201, "{\"code\":\"ONB-CODE1\",\"url\":\"http://127.0.0.1:7420/pair#code=ONB-CODE1\"}");
                } else if ("/api/v1/web".equals(request.target())) {
                    response.json(200, "{\"enabled\":true,\"open\":true}");
                } else {
                    response.send(404, null, "");
                }
            });

            var openedUri = new AtomicReference<URI>();
            var context = new OperatorContext(fixture.environment(), tempDir, true,
                                ClientEnvironment.capture(fixture.environment()), null, openedUri::set);

            var writer = new StringWriter();
            var out = new PrintWriter(writer);
            var reader = createReader("w\n");

            var result = new EntryFlow(context).run(out, reader);

            var text = writer.toString();
            assertAll(
                                () -> assertTrue(text.contains("8 steps.")),
                                // One row for every step of the count, the ecosystems among them.
                                () -> assertEquals(8,
                                                    text.lines().filter(line -> line.trim().matches("\\d  .*")).count(), text),
                                () -> assertTrue(text.contains(
                                                    "    2  Ecosystems   the toolchain families this machine works in"), text),
                                () -> assertTrue(text.contains("The web app opens at the setup of this machine.")),
                                () -> assertEquals(List.of("setup 1/8"), result.initialBadges()),
                                () -> assertEquals("ONB-CODE1", result.activeCode())
            );
        }

        @Test
        @DisplayName("unonboarded step 0 with choice 'h' hands over to the dialogue, and 'q' leaves it")
        void unonboardedChoiceHereAndQuit() throws Exception {
            fixture.start((request, response) -> {
                if ("/api/v1/status".equals(request.target())) {
                    response.json(200, """
                                        {"status":"onboarding","onboarded":false,"version":"0.9.0","onboard":{"step":0},"web":{"enabled":true,"port":7420}}
                                        """);
                } else if (OnboardingSource.STATE_PATH.equals(request.target())) {
                    response.json(200, """
                                        {"state":"onboard.mode","summary":"Set up this machine for plan-marshall",
                                         "completed_steps":0,
                                         "links":{"begin":{"href":"/api/v1/onboarding/language","method":"POST","next":"language.choose","preselected":true}}}
                                        """);
                } else {
                    response.send(404, null, "");
                }
            });

            var context = new OperatorContext(fixture.environment(), tempDir, true);
            var writer = new StringWriter();
            var out = new PrintWriter(writer);
            var reader = createReader("h\nq\n");

            var result = new EntryFlow(context).run(out, reader);

            var text = writer.toString();
            assertAll(
                                () -> assertTrue(text.contains("Set up this machine for plan-marshall")),
                                () -> assertTrue(text.contains("Nothing was sent.")),
                                () -> assertEquals(1, countOf(text, "8 steps."),
                                                    "the intro is printed once: " + text),
                                () -> assertEquals(1, countOf(text, "1  Language"),
                                                    "the step list is printed once: " + text),
                                () -> assertEquals(List.of("setup 1/8"), result.initialBadges())
            );
        }

        @Test
        @DisplayName("after the last onboarding step the entry asks one y/n consent, connects only on y and prints its line after the step")
        void entryConnectsWebAppOnlyOnYesAfterOnboarding() throws Exception {
            var completed = new AtomicBoolean(false);
            var pairings = new AtomicInteger();
            fixture.start((request, response) -> {
                var path = request.target();
                if ("/api/v1/status".equals(path)) {
                    response.json(200, completed.get()
                                        ? "{\"status\":\"ready\",\"onboarded\":true,\"version\":\"0.9.0\",\"web\":{\"enabled\":true,\"port\":7420}}"
                                        : "{\"status\":\"onboarding\",\"onboarded\":false,\"version\":\"0.9.0\",\"onboard\":{\"step\":0},\"web\":{\"enabled\":true,\"port\":7420}}");
                } else if (OnboardingSource.STATE_PATH.equals(path)) {
                    response.json(200, """
                                        {"state":"onboard.mode","summary":"Set up this machine for plan-marshall",
                                         "completed_steps":0,
                                         "links":{"begin":{"href":"/api/v1/onboarding/language","method":"POST",
                                                           "next":"language.choose","preselected":true}}}
                                        """);
                } else if (OnboardingSource.STEP_PATH.equals(path)) {
                    completed.set(true);
                    response.json(200, "{\"state\":\"onboard.completed\",\"summary\":\"This machine is ready\"}");
                } else if ("/api/v1/web".equals(path)) {
                    response.json(200, "{\"enabled\":true,\"open\":true}");
                } else if ("/api/v1/web/devices".equals(path)) {
                    response.json(200, "[]");
                } else if ("/api/v1/web/pairings".equals(path)) {
                    pairings.incrementAndGet();
                    response.json(201, "{\"code\":\"WEB-CODE1\",\"url\":\"http://127.0.0.1:7420/pair#code=WEB-CODE1\"}");
                } else {
                    response.send(404, null, "");
                }
            });
            var context = new OperatorContext(fixture.environment(), tempDir, true);
            var writer = new StringWriter();
            var terminalOut = new ByteArrayOutputStream();
            var terminal = new DumbTerminal(
                                new ByteArrayInputStream("h\n\n\nbad\ny\n".getBytes(StandardCharsets.UTF_8)), terminalOut);
            var reader = LineReaderBuilder.builder().terminal(terminal).build();

            new EntryFlow(context).run(new PrintWriter(writer), reader);

            var text = writer.toString();
            var completedAt = text.indexOf("This machine is ready");
            var lineAt = TestText.plain(text).indexOf("\u2713 Web access on");
            assertAll(
                                () -> assertTrue(completedAt >= 0, "the Done frame was drawn: " + text),
                                () -> assertTrue(terminalOut.toString(StandardCharsets.UTF_8)
                                                                        .contains("Connect the web app?"),
                                                    "the entry asks one y/n consent: "
                                                                        + terminalOut.toString(StandardCharsets.UTF_8)),
                                () -> assertTrue(text.contains("bad is not offered here: y, n, q"),
                                                    "the offered keys match what the consent accepts: " + text),
                                () -> assertTrue(lineAt > completedAt, "the web line follows the last step: " + text),
                                () -> assertEquals(1, pairings.get(), "connected only on y"));

            var noCompleted = new AtomicBoolean(false);
            var noPairings = new AtomicInteger();
            fixture.close();
            fixture = RuntimeFixture.create();
            fixture.start((request, response) -> {
                var path = request.target();
                if ("/api/v1/status".equals(path)) {
                    response.json(200, noCompleted.get()
                                        ? "{\"status\":\"ready\",\"onboarded\":true,\"version\":\"0.9.0\",\"web\":{\"enabled\":true,\"port\":7420}}"
                                        : "{\"status\":\"onboarding\",\"onboarded\":false,\"version\":\"0.9.0\",\"onboard\":{\"step\":0},\"web\":{\"enabled\":true,\"port\":7420}}");
                } else if (OnboardingSource.STATE_PATH.equals(path)) {
                    response.json(200, """
                                        {"state":"onboard.mode","summary":"Set up this machine for plan-marshall",
                                         "completed_steps":0,
                                         "links":{"begin":{"href":"/api/v1/onboarding/language","method":"POST",
                                                           "next":"language.choose","preselected":true}}}
                                        """);
                } else if (OnboardingSource.STEP_PATH.equals(path)) {
                    noCompleted.set(true);
                    response.json(200, "{\"state\":\"onboard.completed\",\"summary\":\"This machine is ready\"}");
                } else if ("/api/v1/web/pairings".equals(path)) {
                    noPairings.incrementAndGet();
                    response.json(201, "{}");
                } else if ("/api/v1/web".equals(path)) {
                    response.json(200, "{\"enabled\":true,\"open\":true}");
                } else if ("/api/v1/web/devices".equals(path)) {
                    response.json(200, "[]");
                } else {
                    response.send(404, null, "");
                }
            });
            var noContext = new OperatorContext(fixture.environment(), tempDir, true);
            var noWriter = new StringWriter();
            new EntryFlow(noContext).run(new PrintWriter(noWriter), createReader("h\n\nn\n"));
            assertEquals(0, noPairings.get(), "n never connects the web app");
            assertFalse(TestText.plain(noWriter.toString()).contains("\u2713 Web access on"), noWriter.toString());
        }

        @Test
        @DisplayName("the bare pm-operator runs the onboarding from where it stands, as the dialogue's first frame")
        void bareOnboardingShowsTheCurrentState() throws Exception {
            seedHarnessOnboarding();

            var outcome = runBare("h\nq\nexit\n");

            assertAll(
                                () -> assertEquals(0, outcome.code()),
                                () -> assertTrue(outcome.screen().contains("Look for harnesses on this machine?"),
                                                    outcome.screen()),
                                () -> assertTrue(outcome.screen().contains("Nothing was sent."), outcome.screen()));
        }

        @Test
        @DisplayName("the bare pm-operator follows the link the operator chooses to the next state")
        void bareOnboardingFollowsAStep() throws Exception {
            var server = seedHarnessOnboarding();

            var outcome = runBare("h\ny\nq\nexit\n");

            assertAll(
                                () -> assertEquals(0, outcome.code()),
                                () -> assertTrue(outcome.screen().contains("Choose the harnesses to enrol"),
                                                    outcome.screen()),
                                () -> assertTrue(server.requests().stream().anyMatch(recorded ->
                                                                        OnboardingSource.STEP_PATH.equals(recorded.target())
                                                                                            && recorded.bodyText().contains("yes")),
                                                    "the chosen link was sent"));
        }

        @Test
        @DisplayName("the bare pm-operator sends no step while the operator leaves the dialogue at once")
        void bareOnboardingLeavingSendsNothing() throws Exception {
            var server = seedHarnessOnboarding();

            var outcome = runBare("h\nq\nexit\n");

            assertAll(
                                () -> assertEquals(0, outcome.code()),
                                () -> assertFalse(server.requests().stream().anyMatch(recorded ->
                                                                        OnboardingSource.STEP_PATH.equals(recorded.target())),
                                                    "no step was sent"));
        }

        private static final String UNONBOARDED_FOR_ONBOARDING = """
                            {"status":"onboarding","onboarded":false,"version":"0.9.0","onboard":{"step":1},
                             "web":{"enabled":true,"port":7420}}
                            """;

        private static final String HARNESS_CONSENT = """
                            {"scope":"machine","state":"harness.consent","summary":"Look for harnesses on this machine?",
                             "completed_steps":1,"auto":false,
                             "links":{"yes":{"href":"/api/v1/onboarding/harness/scan","method":"POST","next":"harness.choose","preselected":true},
                                      "no":{"href":"/api/v1/onboarding/harness/decline","method":"POST","next":"harness.consent"}}}
                            """;

        private static final String HARNESS_CHOOSE = """
                            {"scope":"machine","state":"harness.choose","summary":"Choose the harnesses to enrol",
                             "completed_steps":1,"auto":false,
                             "links":{"choose":{"href":"/api/v1/onboarding/harness/choose","method":"POST","next":"harness.probe-consent"}}}
                            """;

        private FakeRuntimeServer seedHarnessOnboarding() throws Exception {
            PmOperatorTest.writeLiveRecord(fixture);
            return fixture.start((request, response) -> {
                var path = request.target();
                if ("/api/v1/status".equals(path)) {
                    response.json(200, UNONBOARDED_FOR_ONBOARDING);
                } else if (OnboardingSource.STATE_PATH.equals(path)) {
                    response.json(200, HARNESS_CONSENT);
                } else if (OnboardingSource.STEP_PATH.equals(path) && "POST".equals(request.method())) {
                    response.json(200, HARNESS_CHOOSE);
                } else {
                    response.send(404, null, "");
                }
            });
        }

        private BareOutcome runBare(String input) {
            var inStream = new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8));
            var screen = new ByteArrayOutputStream();
            var context = new OperatorContext(fixture.environment(), tempDir, true,
                                ClientEnvironment.capture(fixture.environment()),
                                () -> new DumbTerminal(inStream, screen), null);
            var code = PmOperator.execute(context, new PrintWriter(new StringWriter()),
                                new PrintWriter(new StringWriter()));
            return new BareOutcome(code, screen.toString(StandardCharsets.UTF_8));
        }

        /** One run of the bare {@code pm-operator}: its exit code and what the terminal showed. */
        private record BareOutcome(int code, String screen) {
        }

        @Test
        @DisplayName("the entry prompt answers an input it does not offer, and q leaves without setting up")
        void unonboardedPromptKeys() throws Exception {
            var onboardingRead = new AtomicInteger();
            fixture.start((request, response) -> {
                if ("/api/v1/status".equals(request.target())) {
                    response.json(200, """
                                        {"status":"onboarding","onboarded":false,"version":"0.9.0","onboard":{"step":0},"web":{"enabled":true,"port":7420}}
                                        """);
                } else if (request.target().startsWith("/api/v1/onboarding")
                                    || request.target().startsWith("/api/v1/web")) {
                    onboardingRead.incrementAndGet();
                    response.send(404, null, "");
                } else {
                    response.send(404, null, "");
                }
            });
            var input = Generators.letterStrings(8, 12).next();
            var context = new OperatorContext(fixture.environment(), tempDir, true);
            var writer = new StringWriter();

            var result = new EntryFlow(context).run(new PrintWriter(writer), createReader(input + "\nhere\n?\nq\n"));

            var text = writer.toString();
            assertAll(
                                () -> assertTrue(text.contains(input + " is not offered here: Enter, h, w, q, ?"), text),
                                () -> assertTrue(text.contains("here is not offered here: Enter, h, w, q, ?"), text),
                                () -> assertTrue(text.contains("w  the setup opens in a browser"), text),
                                () -> assertTrue(text.contains("Left the machine setup. Nothing was sent. Enter continues the setup."), text),
                                () -> assertEquals(0, onboardingRead.get(), "nothing is set up and no web access opened"),
                                () -> assertEquals(List.of("setup 1/8"), result.initialBadges())
            );
        }

        @Test
        @DisplayName("on TERM=dumb the entry prompt reads the line through the terminal reader and q leaves")
        void unonboardedPromptKeysOnDumbTerminal() throws Exception {
            var onboardingRead = new AtomicInteger();
            fixture.start((request, response) -> {
                if ("/api/v1/status".equals(request.target())) {
                    response.json(200, """
                                        {"status":"onboarding","onboarded":false,"version":"0.9.0","onboard":{"step":0},"web":{"enabled":true,"port":7420}}
                                        """);
                } else if (request.target().startsWith("/api/v1/onboarding")
                                    || request.target().startsWith("/api/v1/web")) {
                    onboardingRead.incrementAndGet();
                    response.send(404, null, "");
                } else {
                    response.send(404, null, "");
                }
            });
            var input = Generators.letterStrings(8, 12).next();
            var env = new HashMap<>(fixture.environment());
            env.put("TERM", "dumb");
            var context = new OperatorContext(env, tempDir, true);
            var writer = new StringWriter();

            var result = new EntryFlow(context).run(new PrintWriter(writer), createReader(input + "\n?\nq\n"));

            var text = writer.toString();
            assertAll(
                                () -> assertTrue(text.contains(input + " is not offered here: Enter, h, w, q, ?"), text),
                                () -> assertTrue(text.contains("w  the setup opens in a browser"), text),
                                () -> assertTrue(text.contains("Left the machine setup. Nothing was sent. Enter continues the setup."), text),
                                () -> assertEquals(0, onboardingRead.get(), "nothing is set up and no web access opened"),
                                () -> assertEquals(List.of("setup 1/8"), result.initialBadges())
            );
        }

        @Test
        @DisplayName("over SSH the entry prompt names here first, and w shows the ways in with this host")
        void unonboardedSshPromptAndWaysIn() throws Exception {
            var host = Generators.letterStrings(4, 12).next();
            var user = Generators.letterStrings(4, 12).next();
            var env = new HashMap<>(fixture.environment());
            env.put("SSH_CONNECTION", "192.168.1.1 50000 192.168.1.2 22");
            env.put("HOSTNAME", host);
            env.put("USER", user);
            fixture.start((request, response) -> {
                if ("/api/v1/status".equals(request.target())) {
                    response.json(200, """
                                        {"status":"onboarding","onboarded":false,"version":"0.9.0","onboard":{"step":0},"web":{"enabled":true,"port":7420}}
                                        """);
                } else if ("/api/v1/web/pairings".equals(request.target())) {
                    response.json(201, "{\"code\":\"SSH-CODE2\",\"url\":\"http://127.0.0.1:7420/pair#code=SSH-CODE2\"}");
                } else {
                    response.send(404, null, "");
                }
            });
            var input = Generators.letterStrings(8, 12).next();
            var context = new OperatorContext(env, tempDir, true);
            var writer = new StringWriter();

            var result = new EntryFlow(context).run(new PrintWriter(writer), createReader(input + "\nw\n"));

            var text = writer.toString();
            assertAll(
                                () -> assertTrue(text.contains(input + " is not offered here: Enter, h, w, q, ?"), text),
                                () -> assertTrue(text.contains("ssh -L 7420:127.0.0.1:7420 " + user + "@" + host), text),
                                () -> assertTrue(text.contains("The web app opens at the setup of this machine."), text),
                                () -> assertEquals("SSH-CODE2", result.activeCode())
            );
        }

        @Test
        @DisplayName("partially onboarded step 2 prints stopped step notice")
        void partiallyOnboardedStep2() throws Exception {
            fixture.start((request, response) -> {
                if ("/api/v1/status".equals(request.target())) {
                    response.json(200, """
                                        {"status":"onboarding","onboarded":false,"version":"0.9.0","onboard":{"step":2},"web":{"enabled":true,"port":7420}}
                                        """);
                } else {
                    response.send(404, null, "");
                }
            });
            PmOperatorTest.writeLiveRecord(fixture);

            var context = new OperatorContext(fixture.environment(), tempDir, true);
            var writer = new StringWriter();
            var out = new PrintWriter(writer);
            var reader = createReader("h\nq\n");

            var result = new EntryFlow(context).run(out, reader);

            var text = writer.toString();
            assertAll(
                                () -> assertTrue(text.contains("This machine is set up up to step 2 of 8; it")),
                                () -> assertTrue(text.contains("stopped at [3/8] Harnesses.")),
                                () -> assertEquals(List.of("setup 3/8"), result.initialBadges())
            );
        }

        @Test
        @DisplayName("a machine that answered the language only stopped at the harnesses: the ecosystems were asked of nobody")
        void languageOnlyStoppedAtTheHarnesses() throws Exception {
            fixture.start((request, response) -> {
                if ("/api/v1/status".equals(request.target())) {
                    response.json(200, """
                                        {"status":"onboarding","onboarded":false,"version":"0.9.0","onboard":{"step":1},"web":{"enabled":true,"port":7420}}
                                        """);
                } else {
                    response.send(404, null, "");
                }
            });
            PmOperatorTest.writeLiveRecord(fixture);
            var context = new OperatorContext(fixture.environment(), tempDir, true);
            var writer = new StringWriter();

            var result = new EntryFlow(context).run(new PrintWriter(writer), createReader("h\nq\n"));

            var text = writer.toString();
            assertAll(
                                () -> assertTrue(text.contains("This machine is set up up to step 1 of 8; it"), text),
                                () -> assertTrue(text.contains("stopped at [3/8] Harnesses."), text),
                                () -> assertFalse(text.contains("Ecosystems"), text),
                                () -> assertEquals(List.of("setup 3/8"), result.initialBadges())
            );
        }

        @Test
        @DisplayName("a stopped dialogue does not go on to the web consent without a word")
        void dialogueStopDoesNotGoOnToWebConsent() throws Exception {
            var pairings = new AtomicInteger();
            var statusReads = new AtomicInteger();
            fixture.start((request, response) -> {
                if ("/api/v1/status".equals(request.target())) {
                    if (statusReads.getAndIncrement() == 0) {
                        response.json(200, """
                                            {"status":"onboarding","onboarded":false,"version":"0.9.0",
                                             "onboard":{"step":1},"web":{"enabled":true,"port":7420}}
                                            """);
                    } else {
                        response.json(200, """
                                            {"status":"ready","onboarded":true,"version":"0.9.0",
                                             "web":{"enabled":true,"port":7420}}
                                            """);
                    }
                } else if ("/api/v1/onboarding/state".equals(request.target())) {
                    response.json(200, """
                                        {"state":"onboard.mode","summary":"Set up this machine for plan-marshall",
                                         "completed_steps":1,
                                         "links":{"begin":{"href":"/api/v1/onboarding/language","method":"POST",
                                                           "next":"language.choose","preselected":true}}}
                                        """);
                } else if ("/api/v1/web/pairings".equals(request.target()) && "POST".equals(request.method())) {
                    pairings.incrementAndGet();
                    response.json(201, "{\"code\":\"WEB-CODE1\",\"url\":\"http://127.0.0.1:7420/pair#code=WEB-CODE1\"}");
                } else if ("/api/v1/web/devices".equals(request.target())) {
                    response.json(200, "[]");
                } else {
                    response.send(404, null, "");
                }
            });
            var context = new OperatorContext(fixture.environment(), tempDir, true);
            var writer = new StringWriter();

            new EntryFlow(context).run(new PrintWriter(writer), createReader("h\nq\ny\n"));

            var text = writer.toString();
            assertAll(
                                () -> assertEquals(0, pairings.get(),
                                                    "no web consent or pairing after a stopped dialogue: " + text),
                                () -> assertTrue(text.contains("Nothing was sent") || text.contains("Left"), text));
        }

        @Test
        @DisplayName("after the dialogue the badges speak the language that was chosen in it (CC-120)")
        void theBadgesFollowTheChosenLanguage() throws Exception {
            try (var runtime = MockRuntime.start(StandardScenarios.ONBOARDING)) {
                var writer = new StringWriter();

                // Here, step 1, the marked languages (German), and leaving at the next question.
                var result = new EntryFlow(new OperatorContext(runtime.environment(), runtime.base(), true))
                                    .run(new PrintWriter(writer), createReader("h\n\n\nv\n"));

                var badges = result.initialBadges();
                assertTrue(!badges.isEmpty() && badges.getFirst().startsWith("Einrichtung "), badges + writer.toString());
            }
        }

        @Test
        @DisplayName("a refresh that cannot be read keeps the entry result the dialogue started with")
        void aFailedRefreshKeepsTheEntryResult() throws Exception {
            var statusReads = new AtomicInteger();
            fixture.start((request, response) -> {
                if ("/api/v1/status".equals(request.target())) {
                    if (statusReads.getAndIncrement() == 0) {
                        response.json(200, """
                                            {"status":"onboarding","onboarded":false,"version":"0.9.0","onboard":{"step":0},"web":{"enabled":true,"port":7420}}
                                            """);
                    } else {
                        response.send(500, null, "{}");
                    }
                } else if (OnboardingSource.STATE_PATH.equals(request.target())) {
                    response.json(200, """
                                        {"state":"onboard.mode","summary":"Set up this machine for plan-marshall",
                                         "completed_steps":0,
                                         "links":{"begin":{"href":"/api/v1/onboarding/language","method":"POST","next":"language.choose","preselected":true}}}
                                        """);
                } else {
                    response.send(404, null, "");
                }
            });

            var context = new OperatorContext(fixture.environment(), tempDir, true);
            var writer = new StringWriter();

            var result = new EntryFlow(context).run(new PrintWriter(writer), createReader("h\nq\n"));

            assertEquals(2, statusReads.get(), "the second status read was attempted");
            assertEquals(List.of("setup 1/8"), result.initialBadges(), writer.toString());
        }

        @Test
        @DisplayName("an open project onboarding is a badge of its own")
        void anOpenProjectOnboardingIsABadge() throws Exception {
            fixture.start((request, response) -> {
                if ("/api/v1/project-onboardings".equals(request.target())) {
                    response.json(200, """
                                        {"onboardings":[{"checkout_path":"/work/cui-http","current_step":"Identity",
                                         "step_number":5,"total_steps":10}]}
                                        """);
                } else {
                    response.send(404, null, "");
                }
            });
            var context = new OperatorContext(fixture.environment(), tempDir, true);

            var projectBadges = projectSetupBadges("en", context.runtime(true));

            assertAll(
                                () -> assertEquals(List.of("setup cui-http 5/10"), projectBadges),
                                () -> assertEquals(List.of("setup cui-http 5/10"),
                                                    badges("en", Map.of("onboarded", true), projectBadges))
            );
        }

        @Test
        @DisplayName("a malformed entry leaves the others")
        void aMalformedEntryLeavesTheOthers() throws Exception {
            fixture.start((request, response) -> {
                if ("/api/v1/project-onboardings".equals(request.target())) {
                    response.json(200, """
                                        {"onboardings":[
                                          {"checkout_path":"/tmp/alpha","current_step":"build","step_number":1,"total_steps":5},
                                          {"broken":"missing checkout path"},
                                          {"checkout_path":"/tmp/beta","current_step":"test","step_number":2,"total_steps":5}
                                        ]}
                                        """);
                } else {
                    response.send(404, null, "");
                }
            });
            var context = new OperatorContext(fixture.environment(), tempDir, true);
            var projectBadges = projectSetupBadges("en", context.runtime(true));

            assertEquals(List.of("setup alpha 1/5", "setup beta 2/5"), projectBadges);
        }

        @Test
        @DisplayName("EntryFlow exposes its aspects and addresses project badges by the entry their continue link names")
        void entryFlowAspectsAndEntryAddress() throws Exception {
            var context = new OperatorContext(fixture.environment(), tempDir, true);
            var flow = new EntryFlow(context);
            assertEquals(List.of(OnboardingAspect.values()), flow.aspects());

            var entryId = Generators.letterStrings(4, 10).next();
            var otherDir = Generators.letterStrings(4, 10).next();
            var withLink = new BeingAddedProject("/tmp/" + otherDir, "build", 1, 5,
                                "/api/v1/entries/" + entryId + "/continue", "/api/v1/entries/" + entryId + "/abandon",
                                null);
            var withoutLink = new BeingAddedProject("/tmp/beta", "test", 2, 5, null, null, null);
            fixture.start((request, response) -> {
                if ("/api/v1/project-onboardings".equals(request.target())) {
                    response.json(200, "{\"onboardings\":[" + withLink.toJson() + "," + withoutLink.toJson() + "]}");
                } else {
                    response.send(404, null, "");
                }
            });

            var badges = EntryFlow.readProjectSetupConsoleBadges("en", context.runtime(true));
            assertEquals(2, badges.size());
            assertEquals(entryId, badges.get(0).projectId());
            assertEquals("setup " + otherDir + " 1/5", badges.get(0).text());
            // A run whose contract carries no continue link still shows, but offers no continuation:
            // the checkout directory name is not an entry id.
            assertNull(badges.get(1).projectId());
            assertEquals("setup beta 2/5", badges.get(1).text());

            var status = Map.<String, Object>of(
                                "needs_operator", Map.of("questions", 2, "decisions", 1));
            var waitingBadges = EntryFlow.extractWaitingBadges("en", status);
            assertEquals(2, waitingBadges.size());
        }

        @Test
        @DisplayName("a machine badge keeps its place in front of the project badges")
        void theMachineBadgeStaysInFront() {
            var badges = badges("en", Map.of("onboard", Map.of("step", 3)),
                                List.of("setup cui-http 5/10"));

            assertAll(
                                () -> assertEquals("setup 4/8", badges.getFirst()),
                                () -> assertEquals("setup cui-http 5/10", badges.get(1))
            );
        }

        @Test
        @DisplayName("an injected shorter list of aspects changes neither the count nor the overview of the first run")
        void aShorterListOfAspectsKeepsTheFirstRunsCountAndOverview() throws Exception {
            var aspects = new ArrayList<>(List.of(OnboardingAspect.values()));
            aspects.remove(OnboardingAspect.PLANS);
            assertEquals(6, aspects.size());

            fixture.start((request, response) -> {
                if ("/api/v1/status".equals(request.target())) {
                    response.json(200, """
                                        {"status":"ready","onboarded":false,"version":"0.9.0"}
                                        """);
                } else if ("/api/v1/project-onboardings".equals(request.target())) {
                    response.json(200, "{\"onboardings\":[]}");
                } else {
                    response.send(404, null, "");
                }
            });
            PmOperatorTest.writeLiveRecord(fixture);

            var context = new OperatorContext(fixture.environment(), tempDir, true);

            var writerIntro = new StringWriter();
            var outIntro = new PrintWriter(writerIntro);
            var resultIntro = new EntryFlow(context, aspects).run(outIntro, createReader("q\n"));
            var textIntro = writerIntro.toString();
            // The count has one source, the first run's own: the list a caller injects is not it.
            assertEquals(List.of("setup 1/8"), resultIntro.initialBadges());
            assertEquals(List.of(ConsoleBadge.machineSetup("setup 1/8")), resultIntro.consoleBadges());
            assertTrue(textIntro.contains("8 steps."), "the intro counts the steps of the first run");
            assertTrue(textIntro.contains("   8  Plans"), "the overview names every step of the first run");
            assertEquals(8,
                                textIntro.lines().filter(line -> line.trim().matches("\\d+  .*")).count(),
                                "the overview lists one row for every step of the count");

            fixture.close();
            fixture = RuntimeFixture.create();
            fixture.start((request, response) -> {
                if ("/api/v1/status".equals(request.target())) {
                    response.json(200, """
                                        {"status":"ready","onboarded":false,"onboard":{"step":3},"version":"0.9.0"}
                                        """);
                } else if ("/api/v1/project-onboardings".equals(request.target())) {
                    response.json(200, "{\"onboardings\":[]}");
                } else {
                    response.send(404, null, "");
                }
            });
            PmOperatorTest.writeLiveRecord(fixture);
            var contextResume = new OperatorContext(fixture.environment(), tempDir, true);
            var writerResume = new StringWriter();
            var outResume = new PrintWriter(writerResume);
            var resultResume = new EntryFlow(contextResume, aspects).run(outResume, createReader("q\n"));
            var textResume = writerResume.toString();
            assertEquals(List.of("setup 4/8"), resultResume.initialBadges());
            assertEquals(List.of(ConsoleBadge.machineSetup("setup 4/8")), resultResume.consoleBadges());
            assertAll(
                                () -> assertTrue(textResume.contains("step 3 of 8"), "stopped_at must show 3 of 8"),
                                () -> assertTrue(textResume.contains("[4/8] Models"), "resume line must show [4/8] next step")
            );
        }
    }

    /**
     * The pairing code is the runtime's alone: an answer without one opens the console without a
     * code and says so, and an answer with one is taken in whatever shape the runtime sends it.
     */
    @Nested
    @DisplayName("pairing codes and the paired browser")
    class PairingCodes {

        private static final String ONBOARDED = """
                            {"status":"ready","onboarded":true,"version":"0.9.0","web":{"enabled":true,"port":7420}}
                            """;
        private static final String UNONBOARDED = """
                            {"status":"onboarding","onboarded":false,"version":"0.9.0","onboard":{"step":0},"web":{"enabled":true,"port":7420}}
                            """;

        private void serve(String status, String devices, int pairingStatus, String pairingBody) throws IOException {
            fixture.start((request, response) -> {
                if ("/api/v1/status".equals(request.target())) {
                    response.json(200, status);
                } else if ("/api/v1/web/devices".equals(request.target())) {
                    response.json(200, devices);
                } else if ("/api/v1/web/pairings".equals(request.target())) {
                    response.json(pairingStatus, pairingBody);
                } else {
                    response.send(404, null, "");
                }
            });
        }

        @Test
        @DisplayName("on a desktop a refused code opens no browser and the console opens without a code")
        void desktopRefusedCode() throws Exception {
            serve(ONBOARDED, "[]", 500, "{}");
            var openedUri = new AtomicReference<URI>();
            var context = new OperatorContext(fixture.environment(), tempDir, true,
                                ClientEnvironment.capture(fixture.environment()), null, openedUri::set);
            var writer = new StringWriter();

            var result = new EntryFlow(context).run(new PrintWriter(writer), createReader(""));

            var text = writer.toString();
            assertAll(
                                () -> assertTrue(TestText.plain(text).contains("✓ Web access on http://127.0.0.1:7420"), text),
                                () -> assertTrue(text.contains(
                                                    "✗ Failed to issue a new pairing code: the runtime issued no code"), text),
                                () -> assertFalse(text.contains("HTTP "), text),
                                () -> assertFalse(text.contains("Browser opened"), text),
                                () -> assertNull(openedUri.get(), "no browser is opened without a code"),
                                () -> assertNull(result.activeCode()),
                                () -> assertNull(result.activeUrl())
            );
        }

        @Test
        @DisplayName("over SSH a code answered without one shows no ways in that would carry a made-up code")
        void sshAnswerWithoutCode() throws Exception {
            var env = new HashMap<>(fixture.environment());
            env.put("SSH_CONNECTION", "192.168.1.1 50000 192.168.1.2 22");
            serve(ONBOARDED, "[]", 201, "{\"url\":\"http://127.0.0.1:7420/pair\"}");
            var writer = new StringWriter();

            var result = new EntryFlow(new OperatorContext(env, tempDir, true))
                                .run(new PrintWriter(writer), createReader(""));

            var text = writer.toString();
            assertAll(
                                () -> assertTrue(text.contains(
                                                    "✗ Failed to issue a new pairing code: the runtime issued no code"), text),
                                () -> assertFalse(text.contains("HTTP "), text),
                                () -> assertFalse(text.contains("Ways in, from your own computer"), text),
                                () -> assertNull(result.activeCode())
            );
        }

        @Test
        @DisplayName("choosing the web app for the setup with a refused code says so instead of opening it")
        void setupInTheWebWithRefusedCode() throws Exception {
            serve(UNONBOARDED, "[]", 503, "{}");
            var writer = new StringWriter();

            var result = new EntryFlow(new OperatorContext(fixture.environment(), tempDir, true))
                                .run(new PrintWriter(writer), createReader("w\n"));

            var text = writer.toString();
            assertAll(
                                () -> assertTrue(text.contains(
                                                    "✗ Failed to issue a new pairing code: the runtime issued no code"), text),
                                () -> assertFalse(text.contains("HTTP "), text),
                                () -> assertFalse(text.contains("The web app opens at the setup of this machine."), text),
                                () -> assertEquals(List.of("setup 1/8"), result.initialBadges()),
                                () -> assertNull(result.activeCode())
            );
        }

        @Test
        @DisplayName("a code without a usable url is addressed on the loopback port")
        void codeWithoutUsableUrl() throws Exception {
            var code = Generators.letterStrings(4, 8).next().toUpperCase(Locale.ROOT);
            serve(ONBOARDED, "[]", 200, "{\"code\":\"" + code + "\",\"url\":17}");
            var context = new OperatorContext(fixture.environment(), tempDir, true);

            var pairing = new EntryFlow(context).issuePairingCode(context.runtime(true), 7421, PairingVerb.OPEN);

            assertAll(
                                () -> assertEquals(code, pairing.code()),
                                () -> assertEquals("http://127.0.0.1:7421/pair#code=" + code, pairing.url())
            );
        }

        @ParameterizedTest(name = "listener answers {0}")
        @ValueSource(strings = {"409", "200 not open", "200 silent"})
        @DisplayName("a listener that did not open is no web access: no mark of success, no code, and the reason (CC-035)")
        void aListenerThatDidNotOpenIsSaid(String answer) throws Exception {
            var reason = Generators.letterStrings(8, 16).next();
            var server = fixture.start((request, response) -> {
                if ("/api/v1/status".equals(request.target())) {
                    response.json(200, "{\"onboarded\":true,\"version\":\"0.9.0\"}");
                } else if ("/api/v1/web".equals(request.target())) {
                    if ("409".equals(answer)) {
                        response.json(409, "{\"error\":\"web_listener_conflict\",\"message\":\"%s\"}".formatted(reason));
                    } else {
                        response.json(200, answer.endsWith("silent") ? "{}" : "{\"enabled\":true,\"open\":false}");
                    }
                } else {
                    response.send(404, null, "");
                }
            });
            var writer = new StringWriter();

            var result = new EntryFlow(new OperatorContext(fixture.environment(), tempDir, true))
                                .run(new PrintWriter(writer), createReader(""));

            var text = TestText.plain(writer.toString());
            assertAll(
                                () -> assertFalse(text.contains("Web access on"), text),
                                () -> assertTrue(text.contains(switch (answer) {
                                    case "409" -> reason;
                                    case "200 silent" -> "not confirmed";
                                    default -> "The runtime reports web access as not open.";
                                }), text),
                                () -> assertFalse(server.requests().stream().anyMatch(request ->
                                                                        "/api/v1/web/pairings".equals(request.target())),
                                                    "no code for a listener that is closed"),
                                () -> assertNull(result.activeUrl())
            );
        }

        @Test
        @DisplayName("a start of the console leaves an open listener alone, the one for the network too")
        void anOpenListenerIsLeftAlone() throws Exception {
            var server = fixture.start((request, response) -> {
                if ("/api/v1/status".equals(request.target())) {
                    response.json(200, """
                                        {"onboarded":true,"version":"0.9.0",
                                         "web":{"enabled":true,"open":true,"lan":true,"port":7420}}""");
                } else if ("/api/v1/web/devices".equals(request.target())) {
                    response.json(200, "[{\"label\":\"Firefox\",\"paired_by\":\"open\"}]");
                } else {
                    response.json(409, "{\"error\":\"web_listener_conflict\"}");
                }
            });

            new EntryFlow(new OperatorContext(fixture.environment(), tempDir, true))
                                .run(new PrintWriter(new StringWriter()), createReader(""));

            assertEquals(List.of(), server.requests().stream().filter(request -> "PUT".equals(request.method())).toList());
        }

        @ParameterizedTest(name = "a browser can open: {0}")
        @ValueSource(booleans = {true, false})
        @DisplayName("the web app is preselected only where a browser can open (CR2-248)")
        void thePreselectionFollowsTheBrowser(boolean browser) throws Exception {
            serve(UNONBOARDED, "[]", 500, "{}");
            System.setProperty("pm.test.no.browser", "true");
            try {
                OperatorContext.BrowserOpener opener = browser ? _ -> { } : null;
                var context = new OperatorContext(fixture.environment(), tempDir, true,
                                    ClientEnvironment.capture(fixture.environment()), null, opener);
                var terminalOut = new ByteArrayOutputStream();
                var reader = LineReaderBuilder.builder().terminal(new DumbTerminal(
                                    new ByteArrayInputStream("q\n".getBytes(StandardCharsets.UTF_8)), terminalOut)).build();
                var writer = new StringWriter();

                new EntryFlow(context).run(new PrintWriter(writer), reader);

                var text = writer + terminalOut.toString(StandardCharsets.UTF_8);
                assertEquals(browser, TestText.plain(text).contains("w) in the web app [Enter]"), text);
                assertEquals(!browser, TestText.plain(text).contains("h) here, in the terminal [Enter]"), text);
            } finally {
                System.clearProperty("pm.test.no.browser");
            }
        }

        @ParameterizedTest(name = "{0}")
        @CsvSource(delimiter = '|', value = {
                            "en_US.UTF-8 | w  the setup opens in a browser | h  the same steps are asked here",
                            "de_DE.UTF-8 | w  die Einrichtung öffnet sich in einem Browser | h  dieselben Schritte fragt dieses Terminal"})
        @DisplayName("? at the entry question says what each choice does (CR2-307)")
        void theQuestionExplainsItsChoices(String language, String web, String here) throws Exception {
            serve(UNONBOARDED, "[]", 500, "{}");
            var environment = new HashMap<>(fixture.environment());
            environment.put("LANG", language);
            var writer = new StringWriter();

            new EntryFlow(new OperatorContext(environment, tempDir, true))
                                .run(new PrintWriter(writer), createReader("?\nq\n"));

            var text = writer.toString();
            assertAll(
                                () -> assertTrue(text.contains(web), text),
                                () -> assertTrue(text.contains(here), text));
        }

        @Test
        @DisplayName("a runtime that names no version is not given one")
        void anUnknownVersionIsLeftOut() throws Exception {
            serve("{\"onboarded\":false}", "[]", 500, "{}");
            var writer = new StringWriter();

            new EntryFlow(new OperatorContext(fixture.environment(), tempDir, true))
                                .run(new PrintWriter(writer), createReader("q\n"));

            assertTrue(TestText.plain(writer.toString()).lines().anyMatch("\u2713 Runtime started"::equals), writer.toString());
        }

        @Test
        @DisplayName("a paired browser the runtime names without a label is called a browser on this machine")
        void pairedBrowserWithoutLabel() throws Exception {
            serve(ONBOARDED, "[{\"device_id\":\"d1\",\"paired_by\":7},"
                                + "{\"device_id\":\"d2\",\"paired_from\":\"loopback\",\"paired_by\":\"open\"}]",
                                500, "{}");
            var writer = new StringWriter();

            var result = new EntryFlow(new OperatorContext(fixture.environment(), tempDir, true))
                                .run(new PrintWriter(writer), createReader(""));

            var text = writer.toString();
            assertAll(
                                () -> assertTrue(text.contains("(paired: a browser on this machine)"), text),
                                () -> assertEquals("http://127.0.0.1:7420", result.activeUrl())
            );
        }

        @Test
        @DisplayName("the label of a browser paired without one follows the interface language")
        void pairedBrowserLabelInGerman() throws Exception {
            serve(ONBOARDED, "[{\"device_id\":\"d1\",\"paired_by\":\"open\",\"label\":\" \"}]", 500, "{}");
            var env = new HashMap<>(fixture.environment());
            env.put("LC_ALL", "de_DE.UTF-8");
            var context = new OperatorContext(env, tempDir, true);

            var label = new EntryFlow(context).findPairedBrowser(context.runtime(true));

            assertEquals("ein Browser auf dieser Maschine", label);
        }
    }

    static List<String> badges(String locale, Map<String, Object> status) {
        return badges(locale, status, List.of());
    }

    static List<String> badges(String locale, Map<String, Object> status, List<String> projectBadges) {
        var pBadges = projectBadges.stream()
                            .map(p -> ConsoleBadge.projectSetup("", p))
                            .toList();
        return EntryFlow.consoleBadges(locale, status, pBadges).stream()
                            .map(ConsoleBadge::text)
                            .toList();
    }

    static List<String> projectSetupBadges(String locale, RuntimeClient runtime) {
        try {
            return EntryFlow.readProjectSetupConsoleBadges(locale, runtime).stream()
                                .map(ConsoleBadge::text)
                                .toList();
        } catch (IOException _) {
            return List.of();
        }
    }

    private static int countOf(String text, String needle) {
        var count = 0;
        var index = 0;
        while ((index = text.indexOf(needle, index)) >= 0) {
            count++;
            index += needle.length();
        }
        return count;
    }

    private LineReader createReader(String input) throws IOException {
        var inStream = new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8));
        var outStream = new ByteArrayOutputStream();
        var terminal = new DumbTerminal(inStream, outStream);
        return LineReaderBuilder.builder().terminal(terminal).build();
    }
}
