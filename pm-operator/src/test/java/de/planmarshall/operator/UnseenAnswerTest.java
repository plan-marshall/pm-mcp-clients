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
import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.start.CommitRefusal;
import de.planmarshall.api.start.EntryKind;
import de.planmarshall.api.start.EntryResource;
import de.planmarshall.api.start.SourceKind;
import de.planmarshall.api.start.SourceKindOffer;
import de.planmarshall.api.start.SourceResource;
import de.planmarshall.api.start.StartReadyResource;
import de.planmarshall.api.start.StartState;
import de.planmarshall.api.start.StartStateResource;
import de.planmarshall.api.testsupport.RuntimeFixture;
import de.planmarshall.operator.tui.VirtualScreenTerminal;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

/**
 * An {@code Enter} typed while the runtime still works on the last act answers no step it leads to:
 * the operator has not seen that step yet ({@code 18-starting.adoc#create-failed} and
 * {@code #decomposition}). The runtime here types the key itself, before it answers.
 */
@EnableGeneratorController
@Timeout(30)
@DisplayName("an Enter typed before a step is shown never answers it")
class UnseenAnswerTest {

    private static final String ENTRY = "ent-1";
    private static final String READY_STEP = "[2/2]";

    private final CopyOnWriteArrayList<String> requests = new CopyOnWriteArrayList<>();
    private final AtomicBoolean typedAhead = new AtomicBoolean();
    private RuntimeFixture fixture;
    private VirtualScreenTerminal term;

    @BeforeEach
    void open() throws Exception {
        fixture = RuntimeFixture.create();
        PmOperatorTest.writeLiveRecord(fixture);
        term = VirtualScreenTerminal.create(160, 60);
    }

    @AfterEach
    void close() throws Exception {
        try {
            term.close();
        } finally {
            fixture.close();
        }
    }

    @Test
    @DisplayName("after a refused creation the work is not created under the free id before the operator read it")
    void refusedCreationIsNotRepeatedUnseen() throws Exception {
        var taken = lowerLetters();
        var ready = ready(taken, null);
        var refused = ready(taken + "-2", CommitRefusal.idTaken(taken, taken + "-2"));
        fixture.start((request, response) -> {
            requests.add(request.target());
            var create = request.target().endsWith("/links/create");
            if (create) {
                typeAheadOnce();
            }
            response.json(200, (create ? refused : ready).toJson());
        });
        var code = new AtomicInteger(-1);
        var context = context();
        var runner = Thread.ofPlatform().start(() -> {
            var writer = new PrintWriter(term.terminal().writer(), true);
            code.set(TranscriptVerbRunner.run(context, writer, writer, "plan", "add", "--project", lowerLetters(),
                                "--entry", ENTRY));
        });
        assertTrue(term.awaitOutput(READY_STEP, 1, 5000), term.rawOutput());

        term.type("\n");
        assertTrue(term.awaitOutput(READY_STEP, 2, 5000), term.rawOutput());
        term.type("q\n");
        runner.join(TimeUnit.SECONDS.toMillis(10));

        assertAll(
                            () -> assertEquals(1, requests.stream().filter(target -> target.endsWith("/create")).count(),
                                                requests.toString()),
                            () -> assertEquals(3, code.get(), term.rawOutput()));
    }

    @Test
    @DisplayName("a rewritten cut is not agreed to before the operator read it")
    void rewrittenCutIsNotAgreedUnseen() throws Exception {
        var project = lowerLetters();
        var epic = lowerLetters();
        var out = new StringWriter();
        term.alsoWriteTo(out);
        fixture.start((request, response) -> {
            requests.add(request.target());
            if (request.target().endsWith("/instruct")) {
                typeAheadOnce();
            }
            response.json(200, cut(epic));
        });
        var context = context();
        var prompt = new StartPrompt(context, new PrintWriter(out, true), "en", false);
        term.typeOnceShown(out::toString, "[3/3]", "r\n" + lowerLetters() + "\n");
        term.typeOnceShown(() -> typedAhead.get() ? afterFirstCut(out.toString()) : "", "[3/3]", "q\n");

        var dialogue = new EpicDecompositionDialogue(context, prompt, project, epic,
                            EpicDecompositionDialogue.Place.START);
        assertThrows(StartPrompt.StartLeftException.class, () -> dialogue.run((String) null));

        assertAll(
                            () -> assertTrue(typedAhead.get(), out.toString()),
                            () -> assertEquals(List.of(), requests.stream()
                                                .filter(target -> target.endsWith("/check") || target.endsWith("/commit")).toList()));
    }

    /** What was printed behind the first cut. */
    private static String afterFirstCut(String printed) {
        var first = printed.indexOf("[3/3]");
        return first < 0 ? "" : printed.substring(first + "[3/3]".length());
    }

    private void typeAheadOnce() {
        if (typedAhead.compareAndSet(false, true)) {
            term.typeAhead("\n");
        }
    }

    private OperatorContext context() {
        var environment = new HashMap<>(fixture.environment());
        environment.putAll(Map.of("LANG", "en_US.UTF-8", "USER", "operator"));
        return new OperatorContext(environment, fixture.base().getParent(), true, ClientEnvironment.capture(environment),
                            term::terminal, null);
    }

    private static StartStateResource ready(String id, @Nullable CommitRefusal refusal) {
        var entry = new EntryResource(ENTRY, EntryKind.PLAN, "project", StartState.READY, null, id,
                            List.of(SourceResource.local("src-1", SourceKind.DESCRIPTION, lowerLetters())),
                            List.of(SourceKindOffer.available(SourceKind.DESCRIPTION)), true, false,
                            "start.chat.waits", null, List.of(), null);
        var ready = new StartReadyResource(null, id, true, false, null, List.of(), null, false, null, null, null, null);
        var state = StartStateResource.of(entry, ready, null, null, List.of());
        return refusal == null ? state : state.withCommitRefused(refusal);
    }

    private static String cut(String epic) {
        return """
                            {"epic_id":"%1$s","status":"review","revision":3,
                             "workstreams":[{"id":"WS-1","name":"%2$s","order":1,
                               "staged_plans":[
                                 {"plan_id":"%3$s","title":"%4$s","expected_surface":["%4$s"],"dependencies":[],"status":"staged"}]}],
                             "findings":[]}
                            """.formatted(epic, lowerLetters(), lowerLetters(), lowerLetters());
    }

    private static String lowerLetters() {
        return Generators.letterStrings(4, 12).next().toLowerCase(Locale.ROOT);
    }
}
