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

import java.util.Map;

import de.planmarshall.api.message.MessageCatalogue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The German dative of the start chat's subject in the six prepositional carrier messages
 * ({@code doc/design/terminal-client/14-transcripts-decisions.adoc#t-decision-chat},
 * {@code PLAN-244}'s landing residue): the nominative subject heads the chat, the dative one carries
 * it into the lines that say where the chat stays.
 */
@DisplayName("the start chat's German subject takes the dative in its carrier messages")
class StartChatDativeTest {

    private static final String PROJECT = "pm-mcp-clients";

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
