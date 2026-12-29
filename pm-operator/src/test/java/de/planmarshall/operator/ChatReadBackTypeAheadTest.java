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
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.locks.LockSupport;
import java.util.function.BooleanSupplier;

import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.testsupport.RuntimeFixture;
import de.planmarshall.operator.tui.VirtualScreenTerminal;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * The read-back of a proposal takes an answer only from an operator who has seen it
 * ({@code 19-actions.adoc}, <em>A proposed change</em>): what was typed before it was printed is kept
 * for the next message and accepts nothing.
 */
@EnableGeneratorController
@Timeout(30)
@DisplayName("what is typed before a proposal is read back never answers it")
class ChatReadBackTypeAheadTest {

    private static final String ACCEPT = "accept";
    private static final String REJECT = "reject";
    private static final String KEPT_EN =
                        "Nothing accepted: what you typed before the proposal is kept for your next message."
                                            + "   y) yes   r) reject   q) leave";
    private static final String KEPT_DE =
                        "Nichts angenommen: Was du vor dem Vorschlag getippt hast, bleibt f\u00fcr deine n\u00e4chste Nachricht."
                                            + "   j) ja   l) lehne ab   v) verlassen";
    private static final String NOT_SENT_EN = "Not sent, because the chat is over:";

    private final CountDownLatch replyMayEnd = new CountDownLatch(1);
    private final CopyOnWriteArrayList<String> posted = new CopyOnWriteArrayList<>();
    private final CopyOnWriteArrayList<String> acts = new CopyOnWriteArrayList<>();
    private final AtomicBoolean typedInGap = new AtomicBoolean();
    private final StringWriter printed = new StringWriter();
    private final String subject = Generators.letterStrings(4, 12).next().toLowerCase(Locale.ROOT);
    private String proposed = """
                        ,"proposal":{"turn_id":"T-3","reply_turn_id":"T-2","kind":"revision","summary":"%s",
                         "before":"%s","after":"%s","state":"open"}""".formatted(Generators.letterStrings(4, 12).next(),
                        Generators.letterStrings(4, 12).next(), Generators.letterStrings(4, 12).next());
    /** The proposal the second message brings and what is typed before it is printed, where a test sets them. */
    private volatile String secondProposal = "";
    private volatile String secondGap = "";
    private final AtomicBoolean typedInSecondGap = new AtomicBoolean();
    private final String replied = Generators.letterStrings(4, 12).next();
    private RuntimeFixture fixture;
    private VirtualScreenTerminal term;
    private Thread runner;

    @BeforeEach
    void open() throws Exception {
        fixture = RuntimeFixture.create();
        term = VirtualScreenTerminal.create(160, 40).alsoWriteTo(printed);
    }

    @AfterEach
    void close() throws Exception {
        replyMayEnd.countDown();
        term.endOfInput();
        if (runner != null) {
            runner.join(TimeUnit.SECONDS.toMillis(10));
        }
        try {
            term.close();
        } finally {
            fixture.close();
        }
    }

    @ParameterizedTest(name = "{0}, {1}")
    @CsvSource({"a part of a line,en,0", "a part of a line,de,0", "an entered line,en,1",
                        "an entered line and the empty line that sends it,en,2"})
    @DisplayName("Enter at the read-back accepts nothing while something typed before it is held, and names the keys")
    void enterAcceptsNothingWhileALineIsHeld(String what, String locale, int enters) throws Exception {
        var german = "de".equals(locale);
        var before = Generators.letterStrings(6, 12).next();
        start(locale, "");
        term.type(before + "\n".repeat(enters));
        assertTrue(term.awaitOutput(before, 1, 5000), term.rawOutput());
        awaitWritingPrompt(locale, 1 + enters);
        replyMayEnd.countDown();
        awaitReadBack(locale);

        term.type("\n");
        var said = awaitPrinted(german ? KEPT_DE : KEPT_EN);
        var actsAfterEnter = List.copyOf(acts);
        term.type((german ? "l" : "r") + "\n");
        var kept = awaitRow(german ? "du" : "you", before);

        assertAll(what,
                            () -> assertTrue(said, "one line says that nothing was accepted, with the keys: " + printed),
                            () -> assertEquals(List.of(), actsAfterEnter, "nothing is accepted"),
                            () -> assertTrue(kept, "the next first line shows what was typed: " + term.rawOutput()),
                            () -> assertEquals(List.of(REJECT), acts),
                            () -> assertEquals(1, posted.size(), posted.toString()));
    }

    @ParameterizedTest(name = "{0}: {1}")
    @CsvSource({"en,y", "de,j"})
    @DisplayName("the key of yes accepts, also while a typed line is held, and the line is kept")
    void yesAcceptsAlways(String locale, String yes) throws Exception {
        var before = Generators.letterStrings(6, 12).next();
        start(locale, "");
        term.type(before);
        assertTrue(term.awaitOutput(before, 1, 5000), term.rawOutput());
        replyMayEnd.countDown();
        awaitReadBack(locale);

        term.type(yes + "\n");
        var kept = awaitRow("de".equals(locale) ? "du" : "you", before);

        assertAll(
                            () -> assertTrue(kept, term.rawOutput()),
                            () -> assertEquals(List.of(ACCEPT), acts));
    }

    @ParameterizedTest(name = "{0}: {1}")
    @CsvSource(delimiter = '|', textBlock = """
                        en | y | Not sent, because the chat is over:
                        en | q | Not sent, because the chat is over:
                        de | j | Nicht gesendet, weil der Chat zu Ende ist:
                        """)
    @DisplayName("an answer that ends the chat, and leaving it, print the held line that is not sent any more")
    void heldLineIsPrintedWhenTheChatEnds(String locale, String answer, String notSent) throws Exception {
        proposed = proposed.replace("\"revision\"", "\"answer\"");
        var before = Generators.letterStrings(6, 12).next();
        start(locale, "");
        term.type(before);
        assertTrue(term.awaitOutput(before, 1, 5000), term.rawOutput());
        replyMayEnd.countDown();
        assertTrue(awaitPrinted("de".equals(locale) ? "l) lehne ab" : "r) reject"), printed.toString());

        term.type(answer + "\n");

        assertTrue(awaitPrinted(notSent + " " + before), printed.toString());
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({"Ctrl+D,'\u0004',open", "Ctrl+C,'\u0003',open", "q,'q\n',open", "Ctrl+D,'\u0004',refused",
                        "q,'q\n',refused"})
    @DisplayName("each way to leave the chat at the read-back prints the held line, at a proposal that can only be rejected too")
    void heldLineIsPrintedHoweverTheReadBackIsLeft(String what, String keys, String state) throws Exception {
        if ("refused".equals(state)) {
            proposed = proposed.replace("\"open\"", "\"refused\",\"finding\":{\"key\":\"chat.finding.check_failed\","
                                + "\"args\":{\"reason\":\"" + Generators.letterStrings(4, 12).next() + "\"}}");
        }
        var before = Generators.letterStrings(6, 12).next();
        start("en", "");
        term.type(before);
        assertTrue(term.awaitOutput(before, 1, 5000), term.rawOutput());
        replyMayEnd.countDown();
        assertTrue(awaitPrinted("r) reject"), printed.toString());

        term.type(keys);

        assertTrue(awaitPrinted(NOT_SENT_EN + " " + before), what + ": " + printed);
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({"q,'q\n'", "Ctrl+D,'\u0004'", "Ctrl+C,'\u0003'"})
    @DisplayName("leaving while the role still writes prints the line entered meanwhile")
    void heldLineIsPrintedWhenLeftWhileTheRoleWrites(String what, String keys) throws Exception {
        var before = Generators.letterStrings(6, 12).next();
        start("en", "");
        term.type(before + "\n");
        awaitWritingPrompt("en", 2);

        term.type(keys);

        assertTrue(awaitPrinted(NOT_SENT_EN + " " + before), what + ": " + printed);
    }

    @Test
    @DisplayName("a new chat takes over no line held for the old one: it is printed as not sent")
    void heldLineDoesNotReachANewChat() throws Exception {
        var before = Generators.letterStrings(6, 12).next();
        var message = Generators.letterStrings(13, 16).next();
        start("en", "");
        term.type(before);
        assertTrue(term.awaitOutput(before, 1, 5000), term.rawOutput());
        replyMayEnd.countDown();
        awaitReadBack("en");

        term.type("new\ny\n");
        assertTrue(await(() -> acts.contains("end")), printed.toString());
        var told = awaitPrinted(NOT_SENT_EN + " " + before);
        term.type(message + "\n\n");

        assertTrue(await(() -> posted.size() == 2), printed + term.rawOutput());
        assertAll(
                            () -> assertTrue(told, printed.toString()),
                            () -> assertTrue(posted.getLast().contains(message), posted.getLast()),
                            () -> assertFalse(posted.getLast().contains(before), posted.getLast()));
    }

    @Test
    @DisplayName("leaving at the first line prints the lines still held behind the one it offers")
    void linesBehindTheOfferedOneArePrinted() throws Exception {
        var offered = Generators.letterStrings(6, 12).next();
        var behind = Generators.letterStrings(6, 12).next();
        start("en", offered + "\n" + behind);
        replyMayEnd.countDown();
        awaitReadBack("en");
        term.type("r\n");
        assertTrue(awaitRow("you", offered), term.rawOutput());

        // Ctrl+U empties the offered line, so that q stands alone in it.
        term.type("\u0015q\n");

        assertAll(
                            () -> assertTrue(awaitPrinted(NOT_SENT_EN + " " + behind), printed.toString()),
                            () -> assertEquals(1, posted.size(), posted.toString()));
    }

    @Test
    @DisplayName("a line begun while the role writes is corrected behind the reply: Backspace reaches into it")
    void backspaceReachesTheLineBegunBefore() throws Exception {
        var begun = Generators.letterStrings(6, 12).next();
        var rest = Generators.letterStrings(6, 12).next();
        start("en", "\u007f\u007f" + rest);
        term.type(begun);
        assertTrue(term.awaitOutput(begun, 1, 5000), term.rawOutput());
        replyMayEnd.countDown();
        awaitReadBack("en");

        term.type("r\n");

        assertTrue(awaitRow("you", begun.substring(0, begun.length() - 2) + rest), term.rawOutput());
    }

    @ParameterizedTest(name = "\"{0}\"")
    @ValueSource(strings = {"", "y"})
    @DisplayName("without typed input Enter accepts as before, and so does y")
    void enterAcceptsWithoutTypedInput(String answer) throws Exception {
        start("en", "");
        replyMayEnd.countDown();
        awaitReadBack("en");

        term.type(answer + "\n");
        awaitFirstAct();

        assertEquals(List.of(ACCEPT), acts);
    }

    @Test
    @DisplayName("an empty line typed between the end of the reply and the read-back accepts nothing")
    void emptyLineTypedBeforeTheReadBackAcceptsNothing() throws Exception {
        start("en", "\n");
        replyMayEnd.countDown();
        awaitReadBack("en");

        term.type("r\n");
        awaitFirstAct();

        assertEquals(List.of(REJECT), acts);
    }

    @Test
    @DisplayName("a line begun while the role writes and finished before the read-back is kept as one line")
    void lineFinishedBeforeTheReadBackIsOneLine() throws Exception {
        var begun = Generators.letterStrings(6, 12).next();
        var rest = Generators.letterStrings(6, 12).next();
        var second = Generators.letterStrings(6, 12).next();
        start("en", rest + "\n" + second);
        term.type(begun);
        assertTrue(term.awaitOutput(begun, 1, 5000), term.rawOutput());
        replyMayEnd.countDown();
        awaitReadBack("en");

        term.type("\nr\n");
        var first = awaitRow("you", begun + rest);
        term.type("\n\n");
        var next = awaitRow("you", second);

        assertAll(
                            () -> assertTrue(first, "the finished line: " + term.rawOutput()),
                            () -> assertTrue(next, "the line after it: " + term.rawOutput()),
                            () -> assertEquals(List.of(REJECT), acts),
                            () -> assertEquals(2, posted.size(), posted.toString()),
                            () -> assertTrue(posted.getLast().contains(begun + rest), posted.getLast()));
    }

    @ParameterizedTest(name = "case {index}")
    @ValueSource(strings = {"\u001b[D", "\u001b[1;5C", "\u001bOP", "x\u007f"})
    @DisplayName("an arrow key, a function key and a corrected letter leave no trace in the line that is kept")
    void keyThatIsNoTextLeavesNoTrace(String key) throws Exception {
        var before = Generators.letterStrings(6, 12).next();
        var after = Generators.letterStrings(6, 12).next();
        start("en", before + key + after);
        replyMayEnd.countDown();
        awaitReadBack("en");

        term.type("r\n");

        assertTrue(awaitRow("you", before + after), term.rawOutput());
    }

    @Test
    @DisplayName("a tab in what was typed or pasted is kept as a tab")
    void tabIsKept() throws Exception {
        var left = Generators.letterStrings(6, 12).next();
        var right = Generators.letterStrings(6, 12).next();
        start("en", left + "\t" + right);
        replyMayEnd.countDown();
        awaitReadBack("en");
        term.type("r\n");
        assertTrue(awaitRow("you", right), term.rawOutput());

        term.type("\n\n");

        assertTrue(await(() -> posted.size() == 2), posted.toString());
        assertTrue(posted.getLast().contains(left + "\\t" + right), posted.getLast());
    }

    @Test
    @DisplayName("a half-typed line still held after the message before it was sent goes on with what is typed next")
    void heldPartGoesOnAfterTheMessageBeforeIt() throws Exception {
        var entered = Generators.letterStrings(6, 12).next();
        var begun = Generators.letterStrings(6, 12).next();
        var rest = Generators.letterStrings(6, 12).next();
        var second = Generators.letterStrings(13, 16).next();
        secondProposal = proposed.replace("\"T-3\"", "\"T-6\"").replace("\"T-2\"", "\"T-4\"")
                            .replaceAll("\"after\":\"[^\"]*\"", "\"after\":\"" + second + "\"");
        secondGap = rest;
        start("en", entered + "\n" + begun);
        replyMayEnd.countDown();
        awaitReadBack("en");
        term.type("r\n");
        assertTrue(awaitRow("you", entered), term.rawOutput());
        term.type("\n\n");
        assertTrue(await(() -> {
            var shown = printed.toString();
            return shown.contains(second) && shown.lastIndexOf("Accept?") > shown.indexOf(second);
        }), printed.toString());

        term.type("r\n");

        assertTrue(awaitRow("you", begun + rest), printed + term.rawOutput());
    }

    /**
     * Opens the chat, sends one message and waits until the role writes. The reply ends with an open
     * proposal once {@link #replyMayEnd} opens.
     *
     * @param locale   the interface locale
     * @param inTheGap what the operator types after the reply has ended and before its proposal is
     *                 printed: the read of the chat is the request that lies between the two
     */
    private void start(String locale, String inTheGap) throws Exception {
        fixture.start((request, response) -> {
            var path = request.target();
            if (path.endsWith("/events")) {
                try (var stream = response.events(200)) {
                    assertTrue(replyMayEnd.await(10, TimeUnit.SECONDS));
                    stream.send("chat.turn.completed", completed());
                } catch (InterruptedException _) {
                    Thread.currentThread().interrupt();
                }
            } else if (path.endsWith("/chat/turns")) {
                posted.add(request.bodyText());
                response.json(202, "{\"turn_id\":\"T-1\"}");
            } else if (path.endsWith("/proposal/accept") || path.endsWith("/proposal/reject")
                                || path.endsWith("/chat/end")) {
                acts.add(path.substring(path.lastIndexOf('/') + 1));
                response.json(200, chat(""));
            } else if (path.endsWith("/chat")) {
                var open = posted.size() == 1 && replyMayEnd.getCount() == 0 && acts.isEmpty();
                if (open && typedInGap.compareAndSet(false, true)) {
                    term.typeAhead(inTheGap);
                }
                var proposal = open ? proposed : "";
                if (posted.size() == 2 && acts.size() == 1) {
                    proposal = secondProposal;
                    if (!secondGap.isEmpty() && typedInSecondGap.compareAndSet(false, true)) {
                        term.typeAhead(secondGap);
                    }
                }
                response.json(200, posted.size() > 1 ? answered(proposal) : chat(proposal));
            } else {
                response.send(404, null, "");
            }
        });
        var environment = new HashMap<>(fixture.environment());
        environment.put("LANG", "de".equals(locale) ? "de_DE.UTF-8" : "en_US.UTF-8");
        environment.put("TERM", "dumb");
        var context = new OperatorContext(environment, fixture.base().getParent(), true,
                            ClientEnvironment.capture(environment), term::terminal, null);
        runner = Thread.ofPlatform().start(() -> {
            try (var writer = new PrintWriter(printed)) {
                WorkChatDialogue.run(context, writer, "plan", subject, false, false);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        });
        term.type(Generators.letterStrings(6, 12).next() + "\n\n");
        awaitWritingPrompt(locale, 1);
    }

    private String chat(String proposal) {
        return """
                            {"id":"C-1","subject":{"kind":"plan","id":"%s"},"role":{"name":"replan","model":"sonnet"},
                             "scope":"plan","state":"chat.turn","context":{"knows":[{"key":"chat.knows.phase",
                             "args":{"phase":"execute"}}],"as_of":"2026-10-16T10:00:00Z"},"turns":[]%s}"""
                            .formatted(subject, proposal);
    }

    /** The chat once the second message has its reply: the stream has ended, so the chat is read. */
    private String answered(String proposal) {
        return chat(proposal).replace("\"turns\":[]", """
                            "turns":[%s,%s]""".formatted(turn("T-1", "operator"), turn("T-4", "replan")));
    }

    private static String turn(String id, String author) {
        return """
                            {"turn_id":"%s","kind":"message","author":"%s","status":"complete","format":"plain","untrusted":false,
                             "text":"%s","steps":[],"refs":[],"at":"2026-10-16T10:00:01Z"}""".formatted(id, author, Generators.letterStrings(4, 12).next());
    }

    /** The end of the reply as the stream carries it: the envelope's members beside those of the turn. */
    private String completed() {
        var event = new LinkedHashMap<String, Object>(Map.of("chat_id", "C-1", "turn_id", "T-2", "kind", "message",
                            "status", "complete", "untrusted", false, "text", replied, "refs", List.of(), "lines", List.of()));
        event.put("event", "chat.turn.completed");
        event.put("at", "2026-10-16T10:00:20Z");
        event.put("scope", Map.of("kind", "plan", "id", subject));
        return JsonTree.write(event);
    }

    private void awaitWritingPrompt(String locale, int expected) throws InterruptedException {
        assertTrue(term.awaitOutput("de".equals(locale) ? "die Antwort l\u00e4uft weiter" : "the reply goes on",
                            expected, 5000), term.rawOutput());
    }

    /** The question below the read-back: from here on the operator has seen the proposal. */
    private void awaitReadBack(String locale) throws InterruptedException {
        assertTrue(awaitPrinted("de".equals(locale) ? "Annehmen?" : "Accept?"), printed.toString());
    }

    private boolean awaitPrinted(String text) throws InterruptedException {
        return await(() -> printed.toString().contains(text));
    }

    private void awaitFirstAct() throws InterruptedException {
        assertTrue(await(() -> !acts.isEmpty()), term.rawOutput());
    }

    private boolean awaitRow(String word, String text) throws InterruptedException {
        return await(() -> term.screen().lines().stream().map(String::strip)
                            .anyMatch(row -> row.startsWith(word) && row.endsWith(text)));
    }

    private static boolean await(BooleanSupplier condition) throws InterruptedException {
        var deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (!condition.getAsBoolean()) {
            if (System.nanoTime() > deadline) {
                return false;
            }
            LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(20));
            if (Thread.interrupted()) {
                throw new InterruptedException();
            }
        }
        return true;
    }
}
