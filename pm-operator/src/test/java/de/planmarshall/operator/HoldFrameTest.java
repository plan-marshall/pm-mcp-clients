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
import java.util.Set;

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
    private static final String RESOLVE = "/resolve";
    private static final String ENGLISH = "en_US.UTF-8";
    private static final String GERMAN = "de_DE.UTF-8";
    private static final String JSON_SUFFIX = ".json";

    private RuntimeFixture fixture;
    private VirtualScreenTerminal virtual;
    private StringWriter out;
    /** The plan that holds; as long as the design's example, so the frame keeps its width. */
    private String plan;
    private String cause;
    /** The file of the integrity hold, as long as the design's example. */
    private String file;
    private String awaitedId;
    private int pullRequestNumber;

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
        virtual.alsoWriteTo(out);
        plan = Generators.letterStrings(9, 9).next();
        cause = Generators.letterStrings(46, 46).next();
        file = Generators.letterStrings(10, 10).next() + JSON_SUFFIX;
        awaitedId = Generators.letterStrings(3, 8).next();
        pullRequestNumber = Generators.integers(100, 999).next();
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
        var stillHeld = Generators.letterStrings(8, 16).next();
        return fixture.start((request, response) -> {
            var path = request.target();
            if (path.endsWith("/holds")) {
                response.json(200, holds);
            } else if (path.endsWith(RESOLVE)) {
                response.json(200, new HoldResolutionResult("H-1", released, released ? null : stillHeld,
                                    plan).toJson());
            } else {
                response.send(404, null, "");
            }
        });
    }

    private int run(String lang, String keys) throws IOException {
        virtual.type(keys);
        virtual.endOfInput();
        return HoldDialogue.run(context(lang), new PrintWriter(out), plan, null, false);
    }

    @Test
    @DisplayName("at 80 columns the German acts wrap between their keys, and no row passes the width")
    void actsWrapBetweenKeysAtTheWidth() throws Exception {
        virtual.close();
        virtual = VirtualScreenTerminal.create(80, 24);
        virtual.alsoWriteTo(out);
        serve(integrity(file, digest(), digest()), true);

        run(GERMAN, "v\n");

        var acts = lines().stream().filter(line -> line.contains(") ")).toList();
        assertAll(
                            () -> assertTrue(acts.size() > 1, "the acts stand on more than one row: " + lines()),
                            () -> assertTrue(acts.stream().allMatch(line -> line.length() <= 80), acts.toString()),
                            () -> assertTrue(acts.stream().allMatch(line -> line.matches("^(\\S\\) |\\?).*")),
                                                acts.toString()),
                            () -> assertTrue(acts.getLast().contains("?   › "), acts.toString()));
    }

    private List<String> lines() {
        return out.toString().lines().toList();
    }

    /** Asserts the frame the hold is shown in, and the rows of the prompt below it. */
    private void assertFrame(List<String> frame, String... prompt) {
        var lines = lines();
        assertEquals(frame, lines.subList(0, frame.size()));
        var first = lines.indexOf(prompt[0]);
        assertTrue(first >= frame.size(), lines.toString());
        for (var row = 1; row < prompt.length; row++) {
            assertTrue(lines.get(first + row).startsWith(prompt[row]), lines.toString());
        }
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

    private String integrity(String path, String recorded, String current) {
        return """
                            [{"hold_id":"H-1","subject_id":"%s","subject_kind":"plan","kind":"integrity_hold",
                              "cause":"%s","attempts":0,
                              "since":"2026-10-16T10:31:00Z","file_path":"%s","recorded_size":4812,
                              "recorded_digest":"%s","current_size":5034,"current_digest":"%s",
                              "acts":["retry","accept","abort"]}]
                            """.formatted(plan, cause, path, recorded, current);
    }

    private String overdue(String awaited, String pullRequest) {
        return """
                            [{"hold_id":"H-1","subject_id":"%s","subject_kind":"plan","kind":"overdue",
                              "cause":"%s","attempts":0,
                              "since":"2026-10-16T14:49:00Z","awaited":%s,
                              "acts":["observe_now","cancel_run","end_plan"]%s}]
                            """.formatted(plan, cause, awaited, pullRequest);
    }

    /** A wait on the CI: its last change 47 min before the clock, its bound 15 min. */
    private String ciWait() {
        return """
                            {"kind":"wait","id":"%s","since":"2026-10-16T13:30:00Z","duration":900,
                             "last_change":"2026-10-16T14:02:00Z"}""".formatted(awaitedId);
    }

    private String pullRequest() {
        return ",\"pull_request_url\":\"https://github.com/" + Generators.letterStrings(4, 12).next() + "/"
                            + Generators.letterStrings(4, 12).next() + "/pull/" + pullRequestNumber + "\"";
    }

    @Nested
    @DisplayName("an integrity hold")
    class IntegrityHold {

        @Test
        @DisplayName("names the file, since when it holds, and shortens the digests in the middle (TE-154, TE-202)")
        void namesTheFileInItsFrame() throws Exception {
            var path = Generators.letterStrings(6, 12).next() + JSON_SUFFIX;
            var recorded = digest();
            var current = digest();
            serve(integrity(path, recorded, current), true);

            assertEquals(3, run(ENGLISH, "q\n"));

            assertFrame(List.of(
                                                    plan + " holds: an integrity hold since 10:31",
                                                    "  cause   " + cause,
                                                    "  file    " + path,
                                                    "  recorded  4,812 bytes   sha256 " + shortened(recorded),
                                                    "  current   5,034 bytes   sha256 " + shortened(current),
                                                    "  The earlier content is not kept: accept the change as it is, or abort."),
                                "r) Retry now   i) Accept the change…   x) Abort the plan…   q) leave", "?   › ");
        }

        @Test
        @DisplayName("names the file in German too")
        void namesTheFileInGerman() throws Exception {
            var path = Generators.letterStrings(6, 12).next() + JSON_SUFFIX;
            var recorded = digest();
            serve(integrity(path, recorded, recorded), true);

            assertEquals(3, run(GERMAN, "v\n"));

            var lines = lines();
            assertAll(
                                () -> assertEquals(plan + " wird durch eine Integritätssperre aufgehalten seit 10:31",
                                                    lines.getFirst()),
                                () -> assertEquals("  Datei      " + path, lines.get(2)),
                                () -> assertEquals("  aufgezeichnet  4.812 Bytes   sha256 " + shortened(recorded),
                                                    lines.get(3)),
                                () -> assertTrue(lines.stream().anyMatch(line -> line.contains("?   › ")),
                                                    lines.toString()),
                                () -> assertEquals("Verlassen: Was " + plan + " hält. Es wurde nichts gesendet.",
                                                    lines.getLast()));
        }

        @Test
        @DisplayName("a digest too short to shorten is printed whole, and a hold without since names none")
        void shortDigestAndNoSince() throws Exception {
            var digest = Generators.letterStrings(8, 8).next().toLowerCase(Locale.ROOT);
            serve(integrity(file, digest, digest).replace("\"since\":\"2026-10-16T10:31:00Z\",", ""),
                                true);

            assertEquals(3, run(ENGLISH, "q\n"));

            assertAll(
                                () -> assertEquals(plan + " holds: an integrity hold", lines().getFirst()),
                                () -> assertEquals("  recorded  4,812 bytes   sha256 " + digest, lines().get(3)));
        }

        @Test
        @DisplayName("? explains the prompt and asks again, and sends nothing")
        void helpExplains() throws Exception {
            var server = serve(integrity(file, digest(), digest()), true);

            assertEquals(3, run(ENGLISH, "?\nq\n"));

            var text = out.toString();
            assertAll(
                                () -> assertFalse(text.contains("? is not offered here"), text),
                                () -> assertTrue(unwrapped(text).contains(
                                                                        "An act that cannot be undone asks before it is sent; q leaves and sends nothing."),
                                                    text),
                                () -> assertEquals(List.of(), resolveBodies(server)));
        }

        @Test
        @DisplayName("an input that is no key is answered with the keys, ? among them")
        void notOfferedNamesHelp() throws Exception {
            serve(integrity(file, digest(), digest()), true);
            var input = Generators.letterStrings(8, 12).next();

            assertEquals(3, run(ENGLISH, input + "\nq\n"));

            assertTrue(out.toString().contains(input + " is not offered here: r, i, x, q, ?"), out.toString());
        }
    }

    @Test
    @DisplayName("CC-130: two acts whose own key is the same get two keys, and the second can be chosen")
    void twoActsWithOneKey() throws Exception {
        var server = serve(integrity(file, digest(), digest()).replaceFirst("\"acts\":\\s*\\[[^]]*]",
                            "\"acts\":[\"end_plan\",\"abort\"]"), true);

        var input = Generators.letterStrings(8, 12).next();

        assertEquals(3, run(ENGLISH, input + "\nq\n"));

        var offered = out.toString().lines().filter(line -> line.contains(input + " is not offered here: ")).findFirst().orElseThrow();
        var keys = List.of(offered.substring(offered.indexOf(": ") + 2).strip().split(", "));
        assertAll(
                            () -> assertEquals(4, keys.size(), offered),
                            () -> assertEquals(4, Set.copyOf(keys).size(), offered),
                            () -> assertEquals(List.of(), resolveBodies(server)));
    }

    @Nested
    @DisplayName("an overdue hold")
    class OverdueHold {

        @Test
        @DisplayName("names what it awaits and offers its acts with texts and keys (TE-160)")
        void namesWhatItAwaits() throws Exception {
            serve(overdue(ciWait(), pullRequest()), true);

            assertEquals(3, run(ENGLISH, "q\n"));

            assertFrame(List.of(
                                                    plan + " holds: its CI wait is overdue since 14:49",
                                                    "  cause   " + cause,
                                                    "  awaits  the checks of #" + pullRequestNumber
                                                                        + " · no change for 47 min · expected 15 min"),
                                "c) Check again now   i) Cancel the CI run…   x) End the plan…   q) leave", "?   › ");
        }

        @Test
        @DisplayName("names what it awaits in German, with the German keys")
        void namesWhatItAwaitsInGerman() throws Exception {
            serve(overdue(ciWait(), pullRequest()), true);

            assertEquals(3, run(GERMAN, "v\n"));

            assertFrame(List.of(
                                                    plan + " wird aufgehalten: das Warten auf die CI ist überfällig seit 14:49",
                                                    "  Ursache    " + cause,
                                                    "  erwartet   die Prüfungen von #" + pullRequestNumber
                                                                        + " · keine Änderung seit 47 min · erwartet 15 min"),
                                "j) Prüfe jetzt erneut   l) Brich den CI-Lauf ab…   x) Beende den Plan…",
                                "v) verlassen   ?   › ");
        }

        @ParameterizedTest(name = "{0}")
        @CsvSource(delimiter = '|', value = {
                            "wait    | holds: its CI wait is overdue since 14:49 | awaits  wait %s · waiting for 1 h 19 min",
                            "job     | holds: its job is overdue since 14:49     | awaits  job %s · waiting for 1 h 19 min",
                            "task    | holds: its task is overdue since 14:49    | awaits  task %s · waiting for 1 h 19 min",
                            "lease   | holds: its lease is overdue since 14:49   | awaits  lease %s · waiting for 1 h 19 min",
                            "beacon  | holds: a wait is overdue since 14:49      | awaits  beacon %s · waiting for 1 h 19 min"})
        @DisplayName("the title's words follow the kind of what is awaited, and a wait without a change or a bound says so")
        void titleFollowsTheAwaitedKind(String kind, String title, String awaits) throws Exception {
            serve(overdue("{\"kind\":\"" + kind + "\",\"id\":\"" + awaitedId
                                + "\",\"since\":\"2026-10-16T13:30:00Z\"}", ""), true);

            assertEquals(3, run(ENGLISH, "q\n"));

            assertAll(
                                () -> assertEquals(plan + " " + title, lines().getFirst()),
                                () -> assertEquals("  " + awaits.formatted(awaitedId), lines().get(2)));
        }

        @Test
        @DisplayName("check again now is sent at once, with no confirmation")
        void observeNowIsSent() throws Exception {
            var server = serve(overdue(ciWait(), pullRequest()), true);

            assertEquals(0, run(ENGLISH, "c\n"));

            assertAll(
                                () -> assertEquals(1, resolveBodies(server).size()),
                                () -> assertTrue(resolveBodies(server).getFirst().contains("\"act\":\"observe_now\""),
                                                    resolveBodies(server).toString()),
                                () -> assertTrue(out.toString().contains(plan + " goes on"), out.toString()));
        }

        @Test
        @DisplayName("cancelling the CI run names what follows and is sent on yes")
        void cancelRunConfirms() throws Exception {
            var server = serve(overdue(ciWait(), pullRequest()), true);

            assertEquals(0, run(ENGLISH, "i\ny\n"));

            var text = out.toString();
            assertAll(
                                () -> assertTrue(unwrapped(text).contains("Cancel the CI run?   The runs of the head are cancelled on the provider, and the "
                                                                        + "plan takes the cancelled run as a failed one. This cannot be undone."),
                                                    text),
                                () -> assertTrue(text.contains("y) yes   n) no   q) leave   ?   › "), text),
                                () -> assertEquals(1, resolveBodies(server).size()),
                                () -> assertTrue(resolveBodies(server).getFirst().contains("\"act\":\"cancel_run\""),
                                                    resolveBodies(server).toString()));
        }

        @Test
        @DisplayName("cancelling the CI run sends nothing on no")
        void cancelRunDeclined() throws Exception {
            var server = serve(overdue(ciWait(), pullRequest()), true);

            assertEquals(0, run(ENGLISH, "i\nn\n"));

            assertEquals(List.of(), resolveBodies(server));
        }

        @Test
        @DisplayName("the German key of cancelling the CI run confirms in German")
        void cancelRunInGerman() throws Exception {
            var server = serve(overdue(ciWait(), pullRequest()), true);

            assertEquals(0, run(GERMAN, "l\nj\n"));

            var text = out.toString();
            assertAll(
                                () -> assertTrue(unwrapped(text).contains("Die Läufe des Heads werden beim Anbieter abgebrochen, und der "
                                                    + "Plan nimmt den abgebrochenen Lauf als fehlgeschlagenen. Das lässt sich "
                                                    + "nicht rückgängig machen."), text),
                                () -> assertTrue(resolveBodies(server).getFirst().contains("\"act\":\"cancel_run\""),
                                                    resolveBodies(server).toString()));
        }
    }

    /** The printed text with the breaks between its words taken back, so a sentence matches at any width. */
    private static String unwrapped(String text) {
        return text.replaceAll("\\u001B\\[[0-9;]*m", "").replaceAll("\\R\\s*", " ");
    }
}
