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
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.testsupport.RuntimeFixture;
import de.planmarshall.operator.tui.VirtualScreenTerminal;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;

/**
 * The German dative of the start chat's subject in the six prepositional carrier messages
 * ({@code doc/design/terminal-client/14-transcripts-decisions.adoc#t-decision-chat},
 * {@code PLAN-244}'s landing residue): the nominative subject heads the chat, the dative one carries
 * it into the lines that say where the chat stays.
 */
@EnableGeneratorController
@EnabledOnOs({OS.MAC, OS.LINUX})
@DisplayName("the start chat's German subject takes the dative in its carrier messages")
class StartChatDativeTest {

    private static final String PROJECT = "pm-mcp-clients";

    @TempDir
    Path tempDir;

    private RuntimeFixture fixture;

    @BeforeEach
    void setUp() throws IOException {
        fixture = RuntimeFixture.create();
    }

    @AfterEach
    void tearDown() throws IOException {
        if (fixture != null) {
            fixture.close();
        }
    }

    @Test
    @DisplayName("plan: the six carrier messages read right for a new plan")
    void dativeForAPlan() {
        assertSix("plan", "einem neuen Plan");
    }

    @Test
    @DisplayName("epic: the six carrier messages read right for a new epic")
    void dativeForAnEpic() {
        assertSix("epic", "einem neuen Epic");
    }

    @Test
    @DisplayName("the chat itself carries the dative into the line it leaves the subject with")
    void dialogueCarriesTheDative() throws Exception {
        var subject = "plan-" + Generators.letterStrings(4, 8).next().toLowerCase();
        fixture.start((request, response) -> {
            if (("/api/v1/plans/" + subject + "/chat").equals(request.target())) {
                response.json(200, """
                                    {"id":"C-1","subject":{"kind":"plan","id":"%s"},
                                     "role":{"name":"replan","model":"sonnet"},"scope":"plan",
                                     "state":"chat.turn","context":{"knows":[],"as_of":"2026-10-19T10:00:00Z"},
                                     "turns":[]}
                                    """.formatted(subject));
            } else {
                response.send(404, null, "");
            }
        });
        var environment = new HashMap<>(fixture.environment());
        environment.put("LANG", "de_DE.UTF-8");
        var out = new StringWriter();
        try (var terminal = VirtualScreenTerminal.create(120, 30)) {
            var context = new OperatorContext(environment, tempDir, true,
                                ClientEnvironment.capture(environment), terminal::terminal, null);
            var prompt = new StartPrompt(context, new PrintWriter(out), context.clientEnvironment().locale(), false);
            terminal.type("v\n");
            terminal.endOfInput();

            WorkChatDialogue.runOutcome(context, prompt, "plan", subject,
                                "ein neuer Plan in " + PROJECT, "einem neuen Plan in " + PROJECT);
        }

        var text = out.toString();
        assertAll(
                            () -> assertTrue(text.contains("Chat verlassen; er bleibt bei einem neuen Plan in "
                                                + PROJECT + "."), text),
                            () -> assertFalse(text.contains("er bleibt bei ein neuer Plan"), text));
    }

    private static void assertSix(String kind, String dative) {
        var subject = MessageCatalogue.format("de", "start.chat.subject.dative",
                            Map.of("kind", kind, "project", PROJECT));
        var inProject = dative + " in " + PROJECT;
        assertAll(
                            () -> assertEquals(inProject, subject),
                            () -> assertEquals("Chat verlassen; er bleibt bei " + inProject + ".",
                                                MessageCatalogue.format("de", "operator.actions.chat.left",
                                                                    Map.of("subject", subject))),
                            () -> assertEquals("Der fr\u00fchere Chat bleibt bei " + inProject + " gespeichert.",
                                                MessageCatalogue.format("de", "control.chat.ended",
                                                                    Map.of("subject", subject))),
                            () -> assertEquals("Der offene Vorschlag (revision) wird verworfen; der fr\u00fchere"
                                                + " Chat bleibt bei " + inProject + ".",
                                                MessageCatalogue.format("de", "control.chat.new_confirm.body",
                                                                    Map.of("subject", subject, "kind", "revision"))),
                            () -> assertEquals("Beendet in web (iPad); der fr\u00fchere Chat bleibt bei "
                                                + inProject + " gespeichert.",
                                                MessageCatalogue.format("de", "control.chat.ended_elsewhere",
                                                                    Map.of("subject", subject, "channel", "web",
                                                                                        "device", "iPad"))),
                            () -> assertEquals("Der Vorschlag wurde \u00fcbernommen; der Chat ist beendet und"
                                                + " bleibt bei " + inProject + " gespeichert.",
                                                MessageCatalogue.format("de", "control.chat.carried",
                                                                    Map.of("subject", subject))),
                            () -> assertEquals("3 \u00c4nderungen an " + inProject
                                                + " \u00b7 \u00e4nderungen zeigt sie",
                                                MessageCatalogue.format("de", "operator.actions.chat.lines_folded",
                                                                    Map.of("subject", subject, "count", 3))));
    }
}
