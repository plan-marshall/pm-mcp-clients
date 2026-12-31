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
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.testsupport.FakeRuntimeServer;
import de.planmarshall.api.testsupport.RuntimeFixture;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * What the runtime verbs print when the runtime accepted an act ({@code 25-system.adoc}): a
 * sentence in place of a status word, the ways on that still apply, each with what it does, and the
 * steps of an upgrade; and the forms of the verbs that exclude each other.
 */
@EnableGeneratorController
@EnabledOnOs({OS.MAC, OS.LINUX})
@Timeout(value = 60, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
@DisplayName("What the runtime verbs print")
class RuntimeVerbsResultTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-10-14T14:20:00Z"), ZoneOffset.UTC);
    private static final String STOP_NOW_WAY = "runtime stop --now";
    private static final String WITHDRAW_WAY = "runtime stop --withdraw";

    /** A process id no process of the machine has: its record names a runtime that does not run. */
    private static final long NO_PROCESS = Integer.MAX_VALUE;

    @TempDir
    Path home;

    private RuntimeFixture fixture;
    private @Nullable FakeRuntimeServer server;
    private StringWriter out;
    private StringWriter err;
    private String version;
    private String status;
    private String item;
    private boolean statusUnread;
    private String item;

    @BeforeEach
    void setUp() throws IOException {
        fixture = RuntimeFixture.create();
        PmOperatorTest.writeLiveRecord(fixture);
        out = new StringWriter();
        err = new StringWriter();
        version = "0.%d.%d".formatted(Generators.integers(1, 99).next(), Generators.integers(0, 99).next());
        status = "{\"version\":\"" + version + "\"}";
        item = Generators.letterStrings(4, 9).next() + " of " + Generators.letterStrings(4, 9).next();
    }

    @AfterEach
    void tearDown() throws IOException {
        fixture.close();
    }

    private int run(String locale, String... args) {
        var environment = new HashMap<>(fixture.environment());
        environment.put("LANG", "de".equals(locale) ? "de_DE.UTF-8" : "en_US.UTF-8");
        environment.put("PM_MCP_HOME", home.toString());
        var context = new OperatorContext(environment, home, true,
                            new ClientEnvironment(locale, false, List.of(), environment), null, null, CLOCK);
        return PmOperator.execute(context, new PrintWriter(out), new PrintWriter(err), args);
    }

    private String printed() {
        return TestText.plain(out.toString());
    }

    private List<String> requests() {
        return Objects.requireNonNull(server).requests().stream()
                            .map(request -> request.method() + " " + request.target())
                            .toList();
    }

    /** Serves a runtime that accepts every act and answers the status of this test. */
    private void serve() throws IOException {
        server = fixture.start((request, response) -> {
            if ("/api/v1/status".equals(request.target()) && statusUnread) {
                response.send(503, null, "");
            } else if ("/api/v1/status".equals(request.target())) {
                response.json(200, status);
            } else if ("GET".equals(request.method())) {
                response.send(404, null, "");
            } else {
                response.json(200, "{}");
            }
        });
    }

    @Test
    @DisplayName("runtime start says which runtime runs and since when, where one ran already")
    void startSaysWhichRuntimeRuns() throws Exception {
        status = "{\"version\":\"" + version + "\",\"pid\":42,\"started_at\":\"2026-10-14T14:13:00Z\"}";
        serve();

        var exit = run("en", "runtime", "start");

        assertAll(
                            () -> assertEquals(0, exit, err.toString()),
                            () -> assertEquals("\u2713 Runtime pm-mcpd " + version + " already running since 14:13.",
                                                printed().strip()),
                            () -> assertFalse(printed().contains("runtime   running"), printed())
        );
    }

    @ParameterizedTest(name = "started {0}")
    @CsvSource(delimiter = '|', value = {
                        "2026-10-13T10:00:00Z | yesterday 10:00",
                        "2026-10-05T10:00:00Z | 5 Oct, 10:00"})
    @DisplayName("runtime start names the day of a runtime that runs since an earlier day, as the views do")
    void startNamesTheDayOfAnEarlierStart(String startedAt, String moment) throws Exception {
        status = "{\"version\":\"" + version + "\",\"pid\":42,\"started_at\":\"" + startedAt + "\"}";
        serve();

        var exit = run("en", "runtime", "start");

        assertAll(
                            () -> assertEquals(0, exit, err.toString()),
                            () -> assertEquals("\u2713 Runtime pm-mcpd " + version + " already running since " + moment + ".",
                                                printed().strip())
        );
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', value = {
                        "en | Starting the runtime \u2026 | running since 14:13.",
                        "de | Starte die Runtime \u2026 | l\u00e4uft seit 14:13."})
    @DisplayName("runtime start says since when the runtime it started runs, also where the plans cannot be read")
    void aStartedRuntimeNamesItsMomentWithoutThePlans(String language, String starting, String running)
                        throws Exception {
        Files.writeString(fixture.paths().runtimeRecord(), "{\"pid\":" + NO_PROCESS + "}");
        status = "{\"version\":\"" + version + "\",\"started_at\":\"2026-10-14T14:13:00Z\"}";
        serve();

        var exit = run(language, "runtime", "start");

        assertAll(
                            () -> assertEquals(0, exit, err.toString()),
                            () -> assertEquals(List.of(starting, "\u2713 Runtime pm-mcpd " + version + " " + running),
                                                printed().lines().toList())
        );
    }

    @Test
    @DisplayName("runtime upgrade --withdraw says which version keeps running")
    void withdrawnUpgradeSaysWhatKeepsRunning() throws Exception {
        serve();

        var exit = run("en", "runtime", "upgrade", "--withdraw");

        assertAll(
                            () -> assertEquals(0, exit, err.toString()),
                            () -> assertEquals("\u2713 The upgrade was withdrawn; " + version + " keeps running.",
                                                printed().strip())
        );
    }

    @Test
    @DisplayName("a drain without a count is a sentence, and each way on says what it does")
    void aDrainWithoutACountIsASentence() throws Exception {
        status = "{\"version\":\"" + version + "\",\"state\":\"draining\",\"drain_withdrawable\":true}";
        serve();

        var exit = run("en", "runtime", "stop", "--when-done");

        var lines = printed().lines().toList();
        assertAll(
                            () -> assertEquals(0, exit, err.toString()),
                            () -> assertEquals("\u25d0 Stopping when what runs is done.", lines.getFirst()),
                            () -> assertTrue(lines.contains("  pm-operator runtime stop --now        stops the running work now"),
                                                lines.toString()),
                            () -> assertTrue(lines.contains("  pm-operator runtime stop --withdraw   keeps it running"), lines.toString()),
                            () -> assertFalse(printed().contains("runtime   draining"), printed())
        );
    }

    @ParameterizedTest(name = "runtime {0}")
    @CsvSource(delimiter = '|', value = {
                        "stop | \u25d0 Stopping when what runs is done.",
                        "restart | \u25d0 Restarting \u2026 the clients connect again by themselves."})
    @DisplayName("where the status cannot be read after the act, no way on is offered: nothing says that one applies")
    void anUnreadStatusOffersNoWayOn(String verb, String line) throws Exception {
        statusUnread = true;
        serve();

        var exit = run("en", "runtime", verb, "--when-done");

        assertAll(
                            () -> assertEquals(0, exit, err.toString()),
                            () -> assertEquals(line, printed().strip())
        );
    }

    @ParameterizedTest(name = "state {0}")
    @CsvSource({"running, false", "stopping, false", "draining, true"})
    @DisplayName("a restart when done names the restart now only while the runtime drains: once it runs again,"
                        + " the same command would start another restart")
    void aRestartNamesTheRestartNowOnlyWhileItDrains(String state, boolean offered) throws Exception {
        status = "{\"version\":\"" + version + "\",\"state\":\"" + state + "\"}";
        serve();

        var exit = run("en", "runtime", "restart", "--when-done");

        var lines = printed().lines().toList();
        assertAll(
                            () -> assertEquals(0, exit, err.toString()),
                            () -> assertEquals("\u25d0 Restarting \u2026 the clients connect again by themselves.",
                                                lines.getFirst()),
                            () -> assertEquals(offered, lines.contains("  pm-operator runtime restart --now     restarts now"),
                                                lines.toString())
        );
    }

    @Test
    @DisplayName("a drain a signal started offers the stop now and not the withdrawal")
    void aDrainOfASignalOffersNoWithdrawal() throws Exception {
        status = "{\"version\":\"" + version + "\",\"state\":\"draining\",\"drain_withdrawable\":false,"
                            + "\"drain_remaining_count\":1,\"drain_remaining_items\":[\"" + item + "\"]}";
        serve();

        run("en", "runtime", "stop", "--when-done");

        assertAll(
                            () -> assertTrue(printed().contains(STOP_NOW_WAY), printed()),
                            () -> assertFalse(printed().contains(WITHDRAW_WAY), printed())
        );
    }

    @Test
    @DisplayName("after a stop now neither way is offered, and the line says how to start again")
    void afterAStopNowNeitherWayIsOffered() throws Exception {
        status = "{\"version\":\"" + version + "\",\"state\":\"stopping\"}";
        serve();

        var exit = run("en", "runtime", "stop", "--now");

        assertAll(
                            () -> assertEquals(0, exit, err.toString()),
                            () -> assertEquals("\u25d0 Stopping now. Start it again on this machine: pm-operator runtime start.",
                                                printed().strip()),
                            () -> assertFalse(printed().contains(STOP_NOW_WAY), printed()),
                            () -> assertFalse(printed().contains(WITHDRAW_WAY), printed())
        );
    }

    @Test
    @DisplayName("the German lines use one word for stopping, and the way on says what it does")
    void theGermanLinesUseOneWord() throws Exception {
        status = "{\"version\":\"" + version + "\",\"state\":\"draining\",\"drain_withdrawable\":true}";
        serve();

        run("de", "runtime", "stop", "--when-done");
        var drain = printed();
        out.getBuffer().setLength(0);
        status = "{\"version\":\"" + version + "\",\"state\":\"stopping\"}";
        run("de", "runtime", "stop", "--now");
        var now = printed();

        assertAll(
                            () -> assertTrue(drain.contains("Stoppt, wenn fertig ist, was l\u00e4uft."), drain),
                            () -> assertTrue(drain.contains("  pm-operator runtime stop --withdraw   l\u00e4sst sie weiterlaufen"), drain),
                            () -> assertTrue(now.contains("Stoppt jetzt. Starte sie auf dieser Maschine wieder:"
                                                + " pm-operator runtime start."), now),
                            () -> assertFalse(drain.contains("angehalten") || now.contains("angehalten"), drain + now)
        );
    }

    @Test
    @DisplayName("after a restart now no way to restart now is offered")
    void afterARestartNowNoWayIsOffered() throws Exception {
        status = "{\"version\":\"" + version + "\",\"state\":\"stopping\"}";
        serve();

        var exit = run("en", "runtime", "restart", "--now");

        assertAll(
                            () -> assertEquals(0, exit, err.toString()),
                            () -> assertTrue(printed().contains("Restarting"), printed()),
                            () -> assertFalse(printed().contains("runtime restart --now"), printed())
        );
    }

    @Test
    @DisplayName("an upgrade that waits says what is done, what it waits for, and how to shorten the wait")
    void anUpgradeThatWaitsSaysWhatItWaitsFor() throws Exception {
        var target = "1.%d.0".formatted(Generators.integers(0, 99).next());
        status = "{\"version\":\"" + version + "\",\"state\":\"upgrading\",\"upgrade_step\":\"draining\","
                            + "\"upgrade_withdrawable\":false,\"drain_remaining_count\":1,"
                            + "\"drain_remaining_items\":[\"" + item + "\"]}";
        serve();

        var exit = run("en", "runtime", "upgrade", target, "--when-done");

        var lines = printed().lines().toList();
        assertAll(
                            () -> assertEquals(0, exit, err.toString()),
                            () -> assertEquals("\u25d0 Upgrading to " + target, lines.getFirst()),
                            () -> assertTrue(lines.contains("  \u2713 fetched   \u2713 verified   \u2713 installed beside " + version
                                                + ", links switched"), lines.toString()),
                            () -> assertTrue(lines.contains("  \u25d0 waiting for what runs \u00b7 1 left: " + item),
                                                lines.toString()),
                            () -> assertTrue(lines.contains("  pm-operator runtime upgrade --now        shortens the wait"), lines.toString()),
                            () -> assertFalse(printed().contains("--withdraw"), printed())
        );
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"en", "de"})
    @DisplayName("the two ways on of an upgrade that names no step say what they do in one column (R3-m9)")
    void theWaysOnOfAnUpgradeStandInOneColumn(String language) throws Exception {
        var target = "1.%d.0".formatted(Generators.integers(0, 99).next());
        status = "{\"version\":\"" + version + "\",\"state\":\"upgrading\"}";
        serve();

        run(language, "runtime", "upgrade", target, "--when-done");

        var now = wayColumn("runtime upgrade --now");
        var withdraw = wayColumn("runtime upgrade --withdraw");
        assertAll(
                            () -> assertTrue(now > 0, printed()),
                            () -> assertEquals(withdraw, now, printed())
        );
    }

    /** @return the column at which the row of a way on says what the way does, or -1 without the row */
    private int wayColumn(String command) {
        var row = printed().lines().filter(line -> line.contains(command + " ")).findFirst().orElse("");
        var start = row.indexOf(command);
        if (start < 0) {
            return -1;
        }
        var behind = row.substring(start + command.length());
        return start + command.length() + behind.length() - behind.stripLeading().length();
    }

    @Test
    @DisplayName("an upgrade that waits and names no count says that it waits, without a count")
    void anUpgradeThatWaitsWithoutACountNamesNone() throws Exception {
        var target = "1.%d.0".formatted(Generators.integers(0, 99).next());
        status = "{\"version\":\"" + version + "\",\"state\":\"upgrading\",\"upgrade_step\":\"draining\"}";
        serve();

        run("en", "runtime", "upgrade", target, "--when-done");

        var lines = printed().lines().toList();
        assertAll(
                            () -> assertTrue(lines.contains("  \u25d0 waiting for what runs"), lines.toString()),
                            () -> assertFalse(printed().contains(" left"), printed())
        );
    }

    @Test
    @DisplayName("an upgrade that still fetches offers the withdrawal and not the upgrade now")
    void anUpgradeThatFetchesOffersTheWithdrawal() throws Exception {
        var target = "1.%d.0".formatted(Generators.integers(0, 99).next());
        status = "{\"version\":\"" + version + "\",\"state\":\"upgrading\",\"upgrade_step\":\"fetching\","
                            + "\"upgrade_withdrawable\":true}";
        serve();

        run("en", "runtime", "upgrade", target, "--when-done");

        var lines = printed().lines().toList();
        assertAll(
                            () -> assertTrue(lines.contains("  pm-operator runtime upgrade --withdraw   keeps " + version + " running"),
                                                lines.toString()),
                            () -> assertFalse(printed().contains("runtime upgrade --now"), printed())
        );
    }

    @ParameterizedTest(name = "withdrawable {0}")
    @ValueSource(booleans = {true, false})
    @DisplayName("the withdrawal of an upgrade follows what the runtime says, also in a step this client has no word for")
    void theWithdrawalFollowsTheRuntimeInAnyStep(boolean withdrawable) throws Exception {
        var target = "1.%d.0".formatted(Generators.integers(0, 99).next());
        var step = Generators.letterStrings(6, 12).next().toLowerCase(Locale.ROOT);
        status = "{\"version\":\"" + version + "\",\"state\":\"upgrading\",\"upgrade_step\":\"" + step + "\","
                            + "\"upgrade_withdrawable\":" + withdrawable + "}";
        serve();

        run("en", "runtime", "upgrade", target, "--when-done");

        var lines = printed().lines().toList();
        assertAll(
                            () -> assertEquals(withdrawable, lines.contains("  pm-operator runtime upgrade --withdraw   keeps "
                                                + version + " running"), lines.toString()),
                            () -> assertFalse(printed().contains("runtime upgrade --now"), printed())
        );
    }

    @ParameterizedTest(name = "runtime {0}")
    @CsvSource(delimiter = '|', value = {
                        "stop --withdraw --now | --withdraw takes no --when-done, --drain or --now.",
                        "upgrade --check --withdraw | Give one of <version>, --check, --withdraw or --notes.",
                        "upgrade --withdraw 1.2.3 | Give one of <version>, --check, --withdraw or --notes.",
                        "upgrade --notes 1.2.3 --now | --notes takes no --when-done, --drain or --now.",
                        "stop --now --when-done | --now cannot be combined with --drain or --when-done."})
    @DisplayName("forms that exclude each other are a usage error that sends nothing")
    void formsThatExcludeEachOtherAreRefused(String line, String refusal) throws Exception {
        serve();
        var args = Stream.concat(Stream.of("runtime"), Stream.of(line.split(" "))).toArray(String[]::new);

        var exit = run("en", args);

        assertAll(
                            () -> assertEquals(2, exit, printed() + err),
                            () -> assertTrue(err.toString().contains(refusal), err.toString()),
                            () -> assertEquals(List.of(), requests(), "nothing is sent")
        );
    }

    @ParameterizedTest(name = "runtime upgrade {0}")
    @ValueSource(strings = {"--notes", "--withdraw"})
    @DisplayName("without a runtime the verb starts one on demand, as every verb outside the closed list does")
    void withoutARuntimeTheVerbStartsOne(String option) throws Exception {
        Files.delete(fixture.paths().runtimeRecord());

        var exit = run("en", "runtime", "upgrade", option);

        assertAll(
                            () -> assertEquals(PmOperator.EXIT_FAILURE, exit, printed()),
                            () -> assertEquals("upgrade: The runtime executable does not exist or is not executable: "
                                                + home.resolve("bin").resolve("pm-mcpd"), TestText.plain(err.toString()).strip(),
                                                "the verb tried to start the runtime")
        );
    }
}
