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
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Files;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;

import de.planmarshall.api.control.HoldResolutionResult;
import de.planmarshall.api.testsupport.FakeRuntimeServer;
import de.planmarshall.api.testsupport.RuntimeFixture;
import de.planmarshall.operator.tui.VirtualScreenTerminal;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * PLAN-24 D3: what the dialogue of a hold prints. The integrity hold names the file it asks to accept
 * and stands in the frame of {@code doc/design/terminal-client/19-actions.adoc#holds} (TE-154,
 * TE-202); the overdue hold names what it awaits and offers its two acts with texts, keys and a
 * confirmation (TE-160).
 */
@DisplayName("the frame of a hold")
@EnabledOnOs({OS.MAC, OS.LINUX})
@EnableGeneratorController
class HoldFrameTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-10-16T14:49:00Z"), ZoneOffset.UTC);
    private static final String PLAN = "fix-relay";
    private static final String RESOLVE = "/resolve";

    private RuntimeFixture fixture;
    private VirtualScreenTerminal virtual;
    private StringWriter out;

    @BeforeEach
    void setUp() throws IOException {
        fixture = RuntimeFixture.create();
        var self = ProcessHandle.current();
        Files.createDirectories(fixture.paths().stateDir());
        Files.writeString(fixture.paths().runtimeRecord(), "{\"pid\":" + self.pid() + ",\"start_instant\":\""
                            + self.info().startInstant().orElseThrow() + "\"}");
        fixture.writeToken("test-token");
        virtual = VirtualScreenTerminal.create(160, 40);
        out = new StringWriter();
    }

    @AfterEach
    void tearDown() throws Exception {
        virtual.close();
        fixture.close();
    }

    private OperatorContext context(String lang) {
        var env = new HashMap<>(fixture.environment());
        env.put("LANG", lang);
        return new OperatorContext(env, fixture.base().getParent(), true, ClientEnvironment.capture(env),
                            virtual::terminal, null, CLOCK);
    }

    private FakeRuntimeServer serve(String holds, boolean released) throws IOException {
        return fixture.start((request, response) -> {
            var path = request.target();
            if (path.endsWith("/holds")) {
                response.json(200, holds);
            } else if (path.endsWith(RESOLVE)) {
                response.json(200, new HoldResolutionResult("H-1", released, released ? null : "still waiting",
                                    PLAN).toJson());
            } else {
                response.send(404, null, "");
            }
        });
    }

    private int run(String lang, String keys) throws IOException {
        virtual.type(keys);
        virtual.endOfInput();
        return HoldDialogue.run(context(lang), new PrintWriter(out), PLAN, null, false);
    }

    @Test
    @DisplayName("at 80 columns the German acts wrap between their keys, and no row passes the width")
    void actsWrapBetweenKeysAtTheWidth() throws Exception {
        virtual.close();
        virtual = VirtualScreenTerminal.create(80, 24);
        serve(integrity("references.json", digest(), digest()), true);

        run("de_DE.UTF-8", "v\n");

        var acts = lines().stream().filter(line -> line.contains(") ")).toList();
        assertAll(
                            () -> assertTrue(acts.size() > 1, "the acts stand on more than one row: " + lines()),
                            () -> assertTrue(acts.stream().allMatch(line -> line.length() <= 80), acts.toString()),
                            () -> assertTrue(acts.stream().allMatch(line -> line.startsWith("  ")
                                                && line.strip().matches("^(\\S\\) |\\?).*")), acts.toString()),
                            () -> assertTrue(acts.getLast().endsWith("?   › "), acts.toString()));
    }

    private List<String> lines() {
        return out.toString().lines().toList();
    }

    private static List<String> resolveBodies(FakeRuntimeServer server) {
        return server.requests().stream().filter(request -> request.target().endsWith(RESOLVE))
                            .map(FakeRuntimeServer.Request::bodyText).toList();
    }

    private static String digest() {
        return Generators.letterStrings(64, 64).next().toLowerCase(Locale.ROOT);
    }

    private static String shortened(String digest) {
        return digest.substring(0, 4) + "…" + digest.substring(digest.length() - 4);
    }

    private static String integrity(String file, String recorded, String current) {
        return """
                            [{"hold_id":"H-1","subject_id":"fix-relay","subject_kind":"plan","kind":"integrity_hold",
                              "cause":"the plan's store file changed outside the runtime","attempts":0,
                              "since":"2026-10-16T10:31:00Z","file_path":"%s","recorded_size":4812,
                              "recorded_digest":"%s","current_size":5034,"current_digest":"%s",
                              "acts":["retry","accept","abort"]}]
                            """.formatted(file, recorded, current);
    }

    private static String overdue(String awaited, String pullRequest) {
        return """
                            [{"hold_id":"H-1","subject_id":"fix-relay","subject_kind":"plan","kind":"overdue",
                              "cause":"the checks of #214 have not changed for 47 min","attempts":0,
                              "since":"2026-10-16T14:49:00Z","awaited":%s,
                              "acts":["observe_now","cancel_run","end_plan"]%s}]
                            """.formatted(awaited, pullRequest);
    }

    private static final String CI_WAIT = """
                        {"kind":"wait","id":"ci-214","since":"2026-10-16T13:30:00Z","duration":900,
                         "last_change":"2026-10-16T14:02:00Z"}""";
    private static final String PULL_REQUEST =
                        ",\"pull_request_url\":\"https://github.com/plan-marshall/pm-mcp-clients/pull/214\"";

    @Nested
    @DisplayName("an integrity hold")
    class IntegrityHold {

        @Test
        @DisplayName("names the file, since when it holds, and shortens the digests in the middle (TE-154, TE-202)")
        void namesTheFileInItsFrame() throws Exception {
            var file = Generators.letterStrings(6, 12).next() + ".json";
            var recorded = digest();
            var current = digest();
            serve(integrity(file, recorded, current), true);

            assertEquals(0, run("en_US.UTF-8", "q\n"));

            assertEquals(List.of(
                                                    "fix-relay holds: an integrity hold since 10:31",
                                                    "  cause   the plan's store file changed outside the runtime",
                                                    "  file    " + file,
                                                    "  recorded  4,812 bytes   sha256 " + shortened(recorded),
                                                    "  current   5,034 bytes   sha256 " + shortened(current),
                                                    "  The earlier content is not kept: accept the change as it is, or abort.",
                                                    "  r) Retry now   i) Accept the change…   x) Abort the plan…   ?   › "),
                                lines());
        }

        @Test
        @DisplayName("names the file in German too")
        void namesTheFileInGerman() throws Exception {
            var file = Generators.letterStrings(6, 12).next() + ".json";
            var recorded = digest();
            serve(integrity(file, recorded, recorded), true);

            assertEquals(0, run("de_DE.UTF-8", "v\n"));

            var lines = lines();
            assertAll(
                                () -> assertEquals("fix-relay wird durch eine Integritätssperre aufgehalten seit 10:31",
                                                    lines.getFirst()),
                                () -> assertEquals("  Datei      " + file, lines.get(2)),
                                () -> assertEquals("  aufgezeichnet  4.812 Bytes   sha256 " + shortened(recorded),
                                                    lines.get(3)),
                                () -> assertTrue(lines.getLast().endsWith("   ?   › "), lines.getLast()));
        }

        @Test
        @DisplayName("a digest too short to shorten is printed whole, and a hold without since names none")
        void shortDigestAndNoSince() throws Exception {
            var digest = Generators.letterStrings(8, 8).next().toLowerCase(Locale.ROOT);
            serve(integrity("references.json", digest, digest).replace("\"since\":\"2026-10-16T10:31:00Z\",", ""),
                                true);

            assertEquals(0, run("en_US.UTF-8", "q\n"));

            assertAll(
                                () -> assertEquals("fix-relay holds: an integrity hold", lines().getFirst()),
                                () -> assertEquals("  recorded  4,812 bytes   sha256 " + digest, lines().get(3)));
        }

        @Test
        @DisplayName("? explains the prompt and asks again, and sends nothing")
        void helpExplains() throws Exception {
            var server = serve(integrity("references.json", digest(), digest()), true);

            assertEquals(0, run("en_US.UTF-8", "?\nq\n"));

            var text = out.toString();
            assertAll(
                                () -> assertFalse(text.contains("? is not offered here"), text),
                                () -> assertTrue(text.contains(
                                                                        "An act that cannot be undone asks before it is sent; q leaves and sends nothing."),
                                                    text),
                                () -> assertEquals(List.of(), resolveBodies(server)));
        }

        @Test
        @DisplayName("an input that is no key is answered with the keys, ? among them")
        void notOfferedNamesHelp() throws Exception {
            serve(integrity("references.json", digest(), digest()), true);
            var input = Generators.letterStrings(8, 12).next();

            assertEquals(0, run("en_US.UTF-8", input + "\nq\n"));

            assertTrue(out.toString().contains(input + " is not offered here: r, i, x, ?, q"), out.toString());
        }
    }

    @Nested
    @DisplayName("an overdue hold")
    class OverdueHold {

        @Test
        @DisplayName("names what it awaits and offers its acts with texts and keys (TE-160)")
        void namesWhatItAwaits() throws Exception {
            serve(overdue(CI_WAIT, PULL_REQUEST), true);

            assertEquals(0, run("en_US.UTF-8", "q\n"));

            assertEquals(List.of(
                                                    "fix-relay holds: its CI wait is overdue since 14:49",
                                                    "  cause   the checks of #214 have not changed for 47 min",
                                                    "  awaits  the checks of #214 · no change for 47 min · expected 15 min",
                                                    "  c) Check again now   i) Cancel the CI run…   x) End the plan…   ?   › "),
                                lines());
        }

        @Test
        @DisplayName("names what it awaits in German, with the German keys")
        void namesWhatItAwaitsInGerman() throws Exception {
            serve(overdue(CI_WAIT, PULL_REQUEST), true);

            assertEquals(0, run("de_DE.UTF-8", "v\n"));

            assertEquals(List.of(
                                                    "fix-relay wird aufgehalten: das Warten auf die CI ist überfällig seit 14:49",
                                                    "  Ursache    the checks of #214 have not changed for 47 min",
                                                    "  erwartet   die Prüfungen von #214 · keine Änderung seit 47 min · erwartet 15 min",
                                                    "  j) Prüfe jetzt erneut   l) Brich den CI-Lauf ab…   x) Beende den Plan…   ?   › "),
                                lines());
        }

        @ParameterizedTest(name = "{0}")
        @CsvSource(delimiter = '|', value = {
                            "wait    | fix-relay holds: its CI wait is overdue since 14:49 | awaits  wait w-7 · waiting for 1 h 19 min",
                            "job     | fix-relay holds: its job is overdue since 14:49     | awaits  job w-7 · waiting for 1 h 19 min",
                            "task    | fix-relay holds: its task is overdue since 14:49    | awaits  task w-7 · waiting for 1 h 19 min",
                            "lease   | fix-relay holds: its lease is overdue since 14:49   | awaits  lease w-7 · waiting for 1 h 19 min",
                            "beacon  | fix-relay holds: a wait is overdue since 14:49      | awaits  beacon w-7 · waiting for 1 h 19 min"})
        @DisplayName("the title's words follow the kind of what is awaited, and a wait without a change or a bound says so")
        void titleFollowsTheAwaitedKind(String kind, String title, String awaits) throws Exception {
            serve(overdue("{\"kind\":\"" + kind + "\",\"id\":\"w-7\",\"since\":\"2026-10-16T13:30:00Z\"}", ""), true);

            assertEquals(0, run("en_US.UTF-8", "q\n"));

            assertAll(
                                () -> assertEquals(title, lines().getFirst()),
                                () -> assertEquals("  " + awaits, lines().get(2)));
        }

        @Test
        @DisplayName("check again now is sent at once, with no confirmation")
        void observeNowIsSent() throws Exception {
            var server = serve(overdue(CI_WAIT, PULL_REQUEST), true);

            assertEquals(0, run("en_US.UTF-8", "c\n"));

            assertAll(
                                () -> assertEquals(1, resolveBodies(server).size()),
                                () -> assertTrue(resolveBodies(server).getFirst().contains("\"act\":\"observe_now\""),
                                                    resolveBodies(server).toString()),
                                () -> assertTrue(out.toString().contains("fix-relay goes on"), out.toString()));
        }

        @Test
        @DisplayName("cancelling the CI run names what follows and is sent on yes")
        void cancelRunConfirms() throws Exception {
            var server = serve(overdue(CI_WAIT, PULL_REQUEST), true);

            assertEquals(0, run("en_US.UTF-8", "i\ny\n"));

            var text = out.toString();
            assertAll(
                                () -> assertTrue(text.contains("  The runs of the head are cancelled on the provider, and the "
                                                                        + "plan takes the cancelled run as a failed one. This cannot be undone."),
                                                    text),
                                () -> assertTrue(text.contains("Cancel the CI run…?   y) yes   n) no"), text),
                                () -> assertEquals(1, resolveBodies(server).size()),
                                () -> assertTrue(resolveBodies(server).getFirst().contains("\"act\":\"cancel_run\""),
                                                    resolveBodies(server).toString()));
        }

        @Test
        @DisplayName("cancelling the CI run sends nothing on no")
        void cancelRunDeclined() throws Exception {
            var server = serve(overdue(CI_WAIT, PULL_REQUEST), true);

            assertEquals(0, run("en_US.UTF-8", "i\nn\n"));

            assertEquals(List.of(), resolveBodies(server));
        }

        @Test
        @DisplayName("the German key of cancelling the CI run confirms in German")
        void cancelRunInGerman() throws Exception {
            var server = serve(overdue(CI_WAIT, PULL_REQUEST), true);

            assertEquals(0, run("de_DE.UTF-8", "l\nj\n"));

            var text = out.toString();
            assertAll(
                                () -> assertTrue(text.contains("  Die Läufe des Heads werden beim Anbieter abgebrochen, und der "
                                                    + "Plan nimmt den abgebrochenen Lauf als fehlgeschlagenen. Das lässt sich "
                                                    + "nicht rückgängig machen."), text),
                                () -> assertTrue(resolveBodies(server).getFirst().contains("\"act\":\"cancel_run\""),
                                                    resolveBodies(server).toString()));
        }
    }
}
