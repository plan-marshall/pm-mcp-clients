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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;

import de.planmarshall.api.testsupport.FakeRuntimeServer;
import de.planmarshall.api.testsupport.RuntimeFixture;
import de.planmarshall.operator.tui.VirtualScreenTerminal;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;

import picocli.CommandLine;
import picocli.CommandLine.Model.CommandSpec;

@DisplayName("ActionSupport")
@EnableGeneratorController
@EnabledOnOs({OS.MAC, OS.LINUX})
@Timeout(60)
class ActionSupportTest {

    /** The end of a read-back's keys: an Enter typed before they stand there accepts nothing. */
    private static final String READ_BACK_KEYS = "r) reject   q) leave   ?";

    private RuntimeFixture fixture;
    private StringWriter out;
    private StringWriter err;
    private CommandSpec spec;
    private OperatorContext context;

    @BeforeEach
    void setUp() throws IOException {
        fixture = RuntimeFixture.create();
        out = new StringWriter();
        err = new StringWriter();
        var cmd = new CommandLine(CommandSpec.create());
        cmd.setOut(new PrintWriter(out));
        cmd.setErr(new PrintWriter(err));
        spec = cmd.getCommandSpec();
        context = new OperatorContext(fixture.environment(), fixture.base().getParent());
    }

    @AfterEach
    void tearDown() throws IOException {
        fixture.close();
    }

    private FakeRuntimeServer runtime(FakeRuntimeServer.Handler handler) throws IOException {
        var self = ProcessHandle.current();
        Files.createDirectories(fixture.paths().stateDir());
        Files.writeString(fixture.paths().runtimeRecord(), "{\"pid\":" + self.pid() + ",\"start_instant\":\""
                            + self.info().startInstant().orElseThrow() + "\"}");
        return fixture.start(handler);
    }

    private ActionSupport.TerminationOptions terminationOptions(String id, String reason, boolean keepPr, boolean noInput) {
        var opts = new ActionSupport.TerminationOptions();
        opts.id = id;
        opts.reason = reason;
        opts.keepPr = keepPr;
        opts.noInput = noInput;
        return opts;
    }

    @Test
    @DisplayName("an interrupt inside a dialogue the view opened leaves back with 0, every other code stands")
    void theLeaveBackMapping() {
        var other = Generators.integers(0, 129).next();

        assertAll(
                            () -> assertEquals(0, ActionSupport.leaveBack(StartPrompt.EXIT_INTERRUPTED),
                                                "the interrupt is the view's own leave-back"),
                            () -> assertEquals(other, ActionSupport.leaveBack(other),
                                                "a code that is not an interrupt is kept")
        );
    }

    @Test
    @DisplayName("a follow-up in the console is accepted on the runtime and the start is announced")
    void chatFollowUpAcceptsOnTheRuntime() throws Exception {
        var accepted = new AtomicBoolean();
        var project = "proj-" + Generators.letterStrings(4, 6).next().toLowerCase();
        runtime((request, response) -> {
            var path = request.target();
            if ("/api/v1/plans/p-1/actions".equals(path)) {
                response.json(200, "{\"subject_id\":\"p-1\",\"subject_kind\":\"plan\",\"state\":\"archived\","
                                    + "\"actions\":[{\"action\":\"chat\",\"available\":true}]}");
            } else if ("/api/v1/plans/p-1/chat".equals(path)
                                && ("POST".equals(request.method()) || "GET".equals(request.method()))) {
                response.json(200, """
                                    {"id":"c-1","subject":{"kind":"plan","id":"p-1"},
                                     "role":{"name":"replan","model":"sonnet"},"scope":"archive",
                                     "state":"chat.read-back","context":{"knows":[],"as_of":"2026-10-16T10:00:00Z"},
                                     "turns":[],
                                     "proposal":{"turn_id":"T-3","reply_turn_id":"T-2","kind":"follow_up",
                                       "summary":"Follow-up plan","after":"Follow up","state":"open"}}
                                    """);
            } else if (path.endsWith("/proposal/accept")) {
                accepted.set(true);
                response.json(200, """
                                    {"id":"c-1","subject":{"kind":"plan","id":"p-1"},
                                     "role":{"name":"replan","model":"sonnet"},"scope":"archive",
                                     "state":"chat.turn","context":{"knows":[],"as_of":"2026-10-16T10:00:01Z"},
                                     "turns":[],
                                     "proposal":{"turn_id":"T-3","reply_turn_id":"T-2","kind":"follow_up",
                                       "summary":"Follow-up plan","after":"Follow up","state":"accepted"}}
                                    """);
            } else if ("/api/v1/projects".equals(path)) {
                response.json(200, "{\"projects\":[{\"project_id\":\"" + project
                                    + "\",\"state\":\"ready\",\"favourite\":false}],\"favourites\":[]}");
            } else if (path.equals("/api/v1/projects/" + project + "/ended?page=1")) {
                response.json(200, "{\"project_id\":\"" + project + "\",\"items\":[{\"id\":\"p-1\","
                                    + "\"kind\":\"plan\",\"title\":\"p-1\",\"outcome\":\"cancelled\","
                                    + "\"ended_at\":\"2026-10-16T09:00:00Z\"}],\"has_older\":false}");
            } else {
                response.send(404, null, "");
            }
        });

        var virtual = VirtualScreenTerminal.create(80, 24).alsoWriteTo(out);
        var env = new HashMap<>(fixture.environment());
        env.put("LANG", "en_US.UTF-8");
        var activeContext = new OperatorContext(env, fixture.base().getParent(), true,
                            ClientEnvironment.capture(env), virtual::terminal, null);
        activeContext.setConsoleActive(true);

        virtual.typeOnceShown(out::toString, READ_BACK_KEYS, "\n");
        var code = ActionSupport.chat(activeContext, spec, "plan", "p-1", false);
        assertEquals(0, code, "the chat leaves back with 0");
        assertTrue(accepted.get(), "the follow-up proposal was not accepted on the runtime");
        assertTrue(unwrapped(out.toString()).contains("A new plan is being started in " + project + " with this description; go on with its sources."),
                            out.toString());
    }

    /** The printed text with the breaks between its words taken back, so a sentence matches at any width. */
    private static String unwrapped(String text) {
        return text.replaceAll("\\u001B\\[[0-9;]*m", "").replaceAll("\\R\\s*", " ");
    }

    @Test
    @DisplayName("leaveBack preserves non-interrupt exit codes and maps interrupted to 0")
    void leaveBackPreservesNonInterruptExitCodes() {
        assertAll(
                            () -> assertEquals(0, ActionSupport.leaveBack(0)),
                            () -> assertEquals(1, ActionSupport.leaveBack(1)),
                            () -> assertEquals(2, ActionSupport.leaveBack(2)),
                            () -> assertEquals(PmOperator.EXIT_FAILURE, ActionSupport.leaveBack(PmOperator.EXIT_FAILURE)),
                            () -> assertEquals(0, ActionSupport.leaveBack(StartPrompt.EXIT_INTERRUPTED))
        );
    }

    @Test
    @DisplayName("chatAboutEnded accepts the follow-up on the runtime and announces the start")
    void chatAboutEndedAcceptsTheFollowUp() throws Exception {
        var accepted = new AtomicBoolean();
        var project = "proj-" + Generators.letterStrings(4, 6).next().toLowerCase();
        runtime((request, response) -> {
            var path = request.target();
            if ("/api/v1/plans/p-1/chat".equals(path)
                                && ("POST".equals(request.method()) || "GET".equals(request.method()))) {
                response.json(200, """
                                    {"id":"c-1","subject":{"kind":"plan","id":"p-1"},
                                     "role":{"name":"replan","model":"sonnet"},"scope":"archive",
                                     "state":"chat.read-back","context":{"knows":[],"as_of":"2026-10-16T10:00:00Z"},
                                     "turns":[],
                                     "proposal":{"turn_id":"T-3","reply_turn_id":"T-2","kind":"follow_up",
                                       "summary":"Follow-up plan","after":"Follow up","state":"open"}}
                                    """);
            } else if (path.endsWith("/proposal/accept")) {
                accepted.set(true);
                response.json(200, """
                                    {"id":"c-1","subject":{"kind":"plan","id":"p-1"},
                                     "role":{"name":"replan","model":"sonnet"},"scope":"archive",
                                     "state":"chat.turn","context":{"knows":[],"as_of":"2026-10-16T10:00:01Z"},
                                     "turns":[],
                                     "proposal":{"turn_id":"T-3","reply_turn_id":"T-2","kind":"follow_up",
                                       "summary":"Follow-up plan","after":"Follow up","state":"accepted"}}
                                    """);
            } else if ("/api/v1/projects".equals(path)) {
                response.json(200, "{\"projects\":[{\"project_id\":\"" + project
                                    + "\",\"state\":\"ready\",\"favourite\":false}],\"favourites\":[]}");
            } else if (path.equals("/api/v1/projects/" + project + "/ended?page=1")) {
                response.json(200, "{\"project_id\":\"" + project + "\",\"items\":[{\"id\":\"p-1\","
                                    + "\"kind\":\"plan\",\"title\":\"p-1\",\"outcome\":\"cancelled\","
                                    + "\"ended_at\":\"2026-10-16T09:00:00Z\"}],\"has_older\":false}");
            } else {
                response.send(404, null, "");
            }
        });

        var virtual = VirtualScreenTerminal.create(80, 24).alsoWriteTo(out);
        var env = new HashMap<>(fixture.environment());
        env.put("LANG", "en_US.UTF-8");
        var activeContext = new OperatorContext(env, fixture.base().getParent(), true,
                            ClientEnvironment.capture(env), virtual::terminal, null);

        virtual.typeOnceShown(out::toString, READ_BACK_KEYS, "\n");
        var code = OperatorActions.chatAboutEnded(activeContext, new PrintWriter(out, true), "plan", "p-1");
        assertEquals(0, code, "the ended work chat leaves back with 0");
        assertTrue(accepted.get(), "the follow-up proposal was not accepted on the runtime");
        assertTrue(unwrapped(out.toString()).contains("A new plan is being started in " + project + " with this description; go on with its sources."),
                            out.toString());
    }

    @Test
    @DisplayName("endWork requires reason when noInput is true")
    void endWorkRequiresReason() throws Exception {
        var opts1 = terminationOptions("p-1", null, false, true);
        var code = ActionSupport.endWork(context, spec, "plan", opts1, ActionSupport.CANCEL);
        assertEquals(3, code);
        assertTrue(out.toString().contains("Cancellation reason required (--reason)"), out.toString());

        out.getBuffer().setLength(0);
        var opts2 = terminationOptions("e-1", "", false, true);
        var abandonCode = ActionSupport.endWork(context, spec, "epic", opts2, "abandon");
        assertEquals(3, abandonCode);
        assertTrue(out.toString().contains("Abandon reason required (--reason)"));
    }

    @Test
    @DisplayName("endWork sends the operator's reason and close_pr=true on success")
    void endWorkDefaultReasonSuccess() throws Exception {
        runtime((request, response) -> {
            if ("/api/v1/plans/p-1/cancel".equals(request.target()) && "POST".equals(request.method())) {
                assertTrue(request.bodyText().contains("\"reason\":\"the approach is replaced\""));
                assertTrue(request.bodyText().contains("\"close_pr\":true"));
                response.send(200, null, "");
            } else {
                response.send(404, null, "");
            }
        });

        var opts = terminationOptions("p-1", "the approach is replaced", false, false);
        var code = ActionSupport.endWork(context, spec, "plan", opts, ActionSupport.CANCEL);
        assertEquals(0, code);
        assertTrue(TestText.plain(out.toString()).contains("✓ p-1 cancelled and archived"), out.toString());
    }

    @Test
    @DisplayName("endWork sends custom reason and keepPr")
    void endWorkCustomReasonAndKeepPr() throws Exception {
        runtime((request, response) -> {
            if ("/api/v1/epics/e-1/abandon".equals(request.target()) && "POST".equals(request.method())) {
                assertTrue(request.bodyText().contains("\"close_pr\":false"));
                assertTrue(request.bodyText().contains("\"reason\":\"no longer relevant\""));
                response.send(202, null, "");
            } else {
                response.send(404, null, "");
            }
        });

        var opts = terminationOptions("e-1", "no longer relevant", true, false);
        var code = ActionSupport.endWork(context, spec, "epic", opts, "abandon");
        assertEquals(0, code);
        assertTrue(TestText.plain(out.toString()).contains("✓ e-1 abandoned and archived"), out.toString());
    }

    @Test
    @DisplayName("endWork throws OperatorRefusedException on HTTP error")
    void endWorkRefused() throws Exception {
        runtime((request, response) -> response.json(500, "{\"code\":\"server_error\"}"));

        var opts = terminationOptions("p-1", "test", false, false);
        assertThrows(OperatorRefusedException.class, () ->
                            ActionSupport.endWork(context, spec, "plan", opts, ActionSupport.CANCEL));
    }

    @Test
    @DisplayName("chat with --no-input refuses before contacting the runtime")
    void chatNoInputRefuses() throws Exception {
        var server = runtime((request, response) -> response.send(500, null, ""));

        var code = ActionSupport.chat(context, spec, "plan", "p-1", true);
        assertEquals(StartDialogue.EXIT_MISSING_INPUT, code);
        assertTrue(out.toString().contains("--no-input"), out.toString());
        assertTrue(server.requests().isEmpty(), server.requests().toString());
    }

    @Test
    @DisplayName("chat runs interactive dialogue even outside the console")
    void chatRunsDialogueOutsideConsole() throws Exception {
        runtime((request, response) -> {
            if ("/api/v1/epics/e-1/chat".equals(request.target()) && "POST".equals(request.method())) {
                response.json(200, """
                                    {"id":"C-1","subject":{"kind":"epic","id":"e-1"},
                                     "role":{"name":"decompose","model":"sonnet"},"scope":"epic",
                                     "state":"chat.turn","context":{"knows":[],"as_of":"2026-10-16T10:00:00Z"},
                                     "turns":[
                                       {"turn_id":"T-1","kind":"message","author":"operator","status":"complete",
                                        "format":"plain","untrusted":false,"text":"hi","steps":[],"refs":[],
                                        "at":"2026-10-16T10:00:00Z"},
                                       {"turn_id":"T-2","kind":"message","author":"decompose","status":"complete",
                                        "format":"markdown","untrusted":false,"model":"sonnet",
                                        "text":"hello from the epic","steps":[],"refs":[],
                                        "at":"2026-10-16T10:00:01Z"}]}
                                    """);
            } else {
                response.send(404, null, "");
            }
        });
        var virtual = VirtualScreenTerminal.create(80, 24);
        var env = new HashMap<>(fixture.environment());
        env.put("LANG", "en_US.UTF-8");
        var shellContext = new OperatorContext(env, fixture.base().getParent(), true,
                            ClientEnvironment.capture(env), virtual::terminal, null);
        virtual.type("\n");

        var code = ActionSupport.chat(shellContext, spec, "epic", "e-1", false);
        assertEquals(0, code);
        assertTrue(out.toString().contains("hello from the epic"), out.toString());
    }

    @Test
    @DisplayName("the row's chat opens the chat of the row's own subject")
    void chatOpensTheRowsSubject() throws Exception {
        var planId = "pln-" + Generators.letterStrings(4, 8).next();
        var requests = new CopyOnWriteArrayList<String>();
        runtime((request, response) -> {
            requests.add(request.method() + " " + request.target());
            if (("/api/v1/plans/" + planId + "/chat").equals(request.target())
                                && "POST".equals(request.method())) {
                response.json(200, """
                                    {"id":"C-1","subject":{"kind":"plan","id":"%s"},
                                     "role":{"name":"implement","model":"sonnet"},"scope":"plan",
                                     "state":"chat.turn","context":{"knows":[],"as_of":"2026-10-16T10:00:00Z"},
                                     "turns":[
                                       {"turn_id":"T-2","kind":"message","author":"implement","status":"complete",
                                        "format":"markdown","untrusted":false,"model":"sonnet",
                                        "text":"the plan's own chat","steps":[],"refs":[],
                                        "at":"2026-10-16T10:00:01Z"}]}
                                    """.formatted(planId));
            } else {
                response.send(404, null, "");
            }
        });
        var virtual = VirtualScreenTerminal.create(80, 24);
        var env = new HashMap<>(fixture.environment());
        env.put("LANG", "en_US.UTF-8");
        var shellContext = new OperatorContext(env, fixture.base().getParent(), true,
                            ClientEnvironment.capture(env), virtual::terminal, null);
        virtual.type("\n");

        var code = ActionSupport.chat(shellContext, spec, "plan", planId, false);

        assertAll(
                            () -> assertEquals(0, code, err.toString()),
                            () -> assertTrue(requests.contains("POST /api/v1/plans/" + planId + "/chat"),
                                                requests.toString()),
                            () -> assertTrue(out.toString().contains("the plan's own chat"), out.toString()));
    }

    @Test
    @DisplayName("chat throws on failure")
    void chatThrowsOnFailure() throws Exception {
        runtime((request, response) -> response.json(404, "{\"code\":\"not_found\"}"));

        assertThrows(OperatorRefusedException.class, () ->
                            ActionSupport.chat(context, spec, "plan", "p-1", false));
    }

    @Test
    @DisplayName("printWorkList prints the heading it is given and every item")
    void printWorkList() {
        var pw = new PrintWriter(out);
        ActionSupport.printWorkList(pw, "Epics", "state", List.of(
                            Map.of("id", "epic-1", "state", "RUNNING", "title", "Refactor Auth"),
                            Map.of("id", "epic-2", "state", "PAUSED"),
                            "simple-string-item"
        ));
        pw.flush();
        var result = out.toString();
        assertTrue(result.contains("Epics"));
        assertTrue(result.contains("epic-1"));
        assertTrue(result.contains("Refactor Auth"));
        assertTrue(result.contains("epic-2"));
        assertTrue(result.contains("simple-string-item"));
    }
}
