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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;

import de.planmarshall.api.http.HttpResponse;
import de.planmarshall.api.resource.ApiErrorCode;
import de.planmarshall.operator.tui.Style;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("RefusalRenderer renders refusals into the three-line pattern")
@EnableGeneratorController
class RefusalRendererTest {

    @Test
    @DisplayName("renders known code in English without HTTP status, JSON, or exception class")
    void knownCodeEnglish() {
        var lines = RefusalRenderer.renderLines("en", ApiErrorCode.SCOPE_NOT_FOUND);
        assertEquals(3, lines.size());
        assertEquals("✗ This entry does not exist", lines.get(0));
        assertEquals("No plan, epic, decision, report or entry carries this id.", lines.get(1));
        assertEquals("→ Check the id or pick the entry from the list again.", lines.get(2));
        assertNoLeaks(lines);
    }

    @Test
    @DisplayName("renders known code in German without HTTP status, JSON, or exception class")
    void knownCodeGerman() {
        var lines = RefusalRenderer.renderLines("de", ApiErrorCode.SCOPE_NOT_FOUND);
        assertEquals(3, lines.size());
        assertEquals("✗ Diesen Eintrag gibt es nicht", lines.get(0));
        assertEquals("Kein Plan, kein Epic, keine Entscheidung, kein Bericht und kein Eintrag trägt diese Kennung.", lines.get(1));
        assertEquals("→ Prüfe die Kennung oder wähle den Eintrag erneut aus der Liste.", lines.get(2));
        assertNoLeaks(lines);
    }

    @Test
    @DisplayName("renders unknown code without server message in English")
    void unknownCodeWithoutMessageEnglish() {
        var lines = RefusalRenderer.renderLines("en", null);
        assertEquals(3, lines.size());
        assertEquals("✗ The runtime refused the request", lines.get(0));
        assertEquals("The refusal carries a code this client does not know.", lines.get(1));
        assertEquals("→ Update the client and try again; if the refusal stays, look at the details.", lines.get(2));
        assertNoLeaks(lines);
    }

    @Test
    @DisplayName("renders unknown code without server message in German")
    void unknownCodeWithoutMessageGerman() {
        var lines = RefusalRenderer.renderLines("de", null);
        assertEquals(3, lines.size());
        assertEquals("✗ Die Runtime hat die Anfrage abgelehnt", lines.get(0));
        assertEquals("Die Ablehnung trägt einen Code, den dieser Client nicht kennt.", lines.get(1));
        assertEquals("→ Aktualisiere den Client und versuche es erneut; bleibt die Ablehnung, sieh dir die Details an.", lines.get(2));
        assertNoLeaks(lines);
    }

    @Test
    @DisplayName("renders unknown code with server message in English")
    void unknownCodeWithMessageEnglish() {
        var msg = Generators.letterStrings(5, 15).next();
        var lines = RefusalRenderer.renderLines("en", null, msg);
        assertEquals(3, lines.size());
        assertEquals("✗ The runtime refused: " + msg, lines.get(0));
        assertEquals("The refusal carries a code this client does not know.", lines.get(1));
        assertEquals("→ Update the client and try again; if the refusal stays, look at the details.", lines.get(2));
        assertNoLeaks(lines);
    }

    @Test
    @DisplayName("renders unknown code with server message in German")
    void unknownCodeWithMessageGerman() {
        var msg = Generators.letterStrings(5, 15).next();
        var lines = RefusalRenderer.renderLines("de", null, msg);
        assertEquals(3, lines.size());
        assertEquals("✗ Die Runtime hat die Anfrage abgelehnt: " + msg, lines.get(0));
        assertEquals("Die Ablehnung trägt einen Code, den dieser Client nicht kennt.", lines.get(1));
        assertEquals("→ Aktualisiere den Client und versuche es erneut; bleibt die Ablehnung, sieh dir die Details an.", lines.get(2));
        assertNoLeaks(lines);
    }

    @Test
    @DisplayName("sanitizes server message with ANSI control sequences")
    void sanitizesServerMessage() {
        var rawMsg = "\u001B[31mcolor\u001B[0m\r\nmessage";
        var lines = RefusalRenderer.renderLines("en", null, rawMsg);
        assertEquals(3, lines.size());
        assertEquals("✗ The runtime refused: color message", lines.get(0));
    }

    @Test
    @DisplayName("formats arguments in fix line for codes that require them")
    void formatsFixArguments() {
        var project = Generators.letterStrings(4, 10).next();
        var lines = RefusalRenderer.renderLines("en", ApiErrorCode.ENROLMENT_TAMPERED, null, Map.of("project_id", project));
        assertEquals(3, lines.size());
        assertTrue(lines.get(2).contains(project), "Fix line should contain project name: " + lines.get(2));
        assertNoLeaks(lines);
    }

    @Test
    @DisplayName("render(PrintWriter) writes all three lines")
    void renderToPrintWriter() {
        var sw = new StringWriter();
        var pw = new PrintWriter(sw);
        RefusalRenderer.render(pw, "en", ApiErrorCode.SCOPE_NOT_FOUND);
        var output = sw.toString();
        assertTrue(output.contains("✗ This entry does not exist\n") || output.contains("✗ This entry does not exist\r\n"));
        assertTrue(output.contains("No plan, epic, decision, report or entry carries this id."));
        assertTrue(output.contains("→ Check the id or pick the entry from the list again."));
    }

    @Test
    @DisplayName("render(PrintWriter, String, OperatorRefusedException) renders exception")
    void renderOperatorRefusedException() {
        var sw = new StringWriter();
        var pw = new PrintWriter(sw);
        var ore = new OperatorRefusedException(ApiErrorCode.SCOPE_NOT_FOUND);
        RefusalRenderer.render(pw, "de", ore);
        var output = sw.toString();
        assertTrue(output.contains("✗ Diesen Eintrag gibt es nicht"));
        assertTrue(output.contains("Kein Plan, kein Epic, keine Entscheidung"));
    }

    @Test
    @DisplayName("a local refusal is rendered as what it is, not as an unknown runtime code")
    void localRefusalIsNoUnknownCode() {
        var ex = new OperatorRefusedException(Generators.letterStrings(5, 12).next() + " unreachable");
        var lines = RefusalRenderer.linesOf("en", ex);
        assertEquals(1, lines.size());
        assertFalse(lines.get(0).contains("The runtime refused"), lines.get(0));
    }

    @Test
    @DisplayName("render(exception) passes the arguments the body names into the fix line")
    void renderPassesTheArgumentsOfTheBody() {
        var project = Generators.letterStrings(4, 10).next();
        var json = "{\"error\":\"enrolment_tampered\",\"message\":\"tampered\",\"project_id\":\"" + project + "\"}";
        var ex = new OperatorRefusedException("plan", new HttpResponse(409, "application/json",
                            json.getBytes(StandardCharsets.UTF_8)));
        var sw = new StringWriter();
        RefusalRenderer.render(new PrintWriter(sw), "en", ex);
        var output = sw.toString();
        assertTrue(output.contains(project), "the fix line must name the project: " + output);
        assertFalse(output.contains("{"), output);
    }

    @Test
    @DisplayName("an HTML page and a stack trace are never the message, and no body exceeds the cap")
    void bodiesAreNotTheMessage() {
        var html = new OperatorRefusedException("plan", new HttpResponse(502, "text/html",
                            "<html><body><h1>502 Bad Gateway</h1></body></html>".getBytes(StandardCharsets.UTF_8)));
        var trace = new OperatorRefusedException("plan", new HttpResponse(500, "text/plain",
                            "java.lang.IllegalStateException: boom\n\tat a.b.C.d(C.java:1)"
                                                .getBytes(StandardCharsets.UTF_8)));
        var longBody = new OperatorRefusedException("plan", new HttpResponse(500, "text/plain",
                            "x".repeat(400).getBytes(StandardCharsets.UTF_8)));

        var htmlLines = RefusalRenderer.linesOf("en", html);
        var traceLines = RefusalRenderer.linesOf("en", trace);
        var longLines = RefusalRenderer.linesOf("en", longBody);

        for (var line : htmlLines) {
            assertFalse(line.contains("<") || line.contains("html"), line);
        }
        for (var line : traceLines) {
            assertFalse(line.contains("IllegalStateException") || line.contains(" at "), line);
        }
        for (var line : longLines) {
            assertFalse(line.contains("x".repeat(300)), "the body is not printed in full");
        }
        assertTrue(longBody.serverMessage().length() <= OperatorRefusedException.MAX_MESSAGE_LENGTH + 1,
                            "capped: " + longBody.serverMessage().length());
    }

    @Test
    @DisplayName("a stack trace wrapped in a JSON message renders the three lines of an unreadable body")
    void jsonWrappedTraceRendersAsUnreadable() {
        var detail = Generators.letterStrings(4, 10).next();
        var plainTrace = new OperatorRefusedException("plan", new HttpResponse(500, "text/plain",
                            ("java.lang.IllegalStateException: " + detail + "\n\tat a.b.C.d(C.java:1)")
                                                .getBytes(StandardCharsets.UTF_8)));
        var jsonTrace = new OperatorRefusedException("plan", new HttpResponse(500, "application/json",
                            ("{\"message\":\"java.lang.IllegalStateException: " + detail + "\\n\\tat a.b.C.d(C.java:1)\"}")
                                                .getBytes(StandardCharsets.UTF_8)));

        var lines = RefusalRenderer.linesOf("en", jsonTrace);

        assertEquals(RefusalRenderer.linesOf("en", plainTrace), lines);
        for (var line : lines) {
            assertFalse(line.contains(detail) || line.contains("IllegalStateException") || line.contains("C.java"), line);
        }
    }

    @Test
    @DisplayName("a plain body that starts with Error: renders as the runtime's sentence")
    void plainErrorSentenceRendersAsTheMessage() {
        var sentence = "Error: select a configured " + Generators.letterStrings(4, 10).next() + ".";
        var ex = new OperatorRefusedException("plan", new HttpResponse(500, "text/plain",
                            sentence.getBytes(StandardCharsets.UTF_8)));

        var lines = RefusalRenderer.linesOf("en", ex);

        assertEquals(List.of(
                            "✗ The runtime refused: " + sentence,
                            "The answer has the status 500 and names no code.",
                            "→ pm-operator --version and pm-operator status show both versions; update the older one."), lines);
    }

    @Test
    @DisplayName("a 404 that names no code on a route the runtime does not know is no missing entry")
    void codeLess404IsNoMissingEntry() {
        var ex = new OperatorRefusedException("runtime upgrade --notes",
                            new HttpResponse(404, "text/plain", new byte[0]));
        var lines = RefusalRenderer.linesOf("en", ex);
        assertFalse(lines.get(0).contains("This entry does not exist"), lines.get(0));
        assertFalse(lines.get(1).contains("No plan, epic, decision, report or entry"), lines.get(1));
        assertTrue(lines.get(0).contains("does not know the request"), lines.get(0));
    }

    @Test
    @DisplayName("a control sequence in a body argument never reaches the fix line")
    void bodyArgumentsAreSanitized() {
        var json = "{\"error\":\"enrolment_tampered\",\"project_id\":\"p\\u001b[2Jx\"}";
        var ex = new OperatorRefusedException("plan", new HttpResponse(409, "application/json",
                            json.getBytes(StandardCharsets.UTF_8)));

        for (var line : RefusalRenderer.linesOf("en", ex)) {
            assertFalse(line.contains("\u001b"), line);
        }
    }

    @Test
    @DisplayName("the internal_fault texts name no audit id the operator is told to look up")
    void internalFaultNamesNoAuditId() {
        for (var locale : List.of("en", "de")) {
            var lines = RefusalRenderer.renderLines(locale, ApiErrorCode.INTERNAL_FAULT);
            for (var line : lines) {
                assertFalse(line.toLowerCase(Locale.ROOT).contains("audit"), line);
            }
        }
    }

    @Test
    @DisplayName("internal_fault prints its three lines alone, whatever the body says beside the code (03-dialogues, Refusals)")
    void internalFaultPrintsNoDetail() {
        var detail = Generators.letterStrings(8, 20).next();

        assertEquals(RefusalRenderer.renderLines("en", ApiErrorCode.INTERNAL_FAULT),
                            RefusalRenderer.linesOf("en", refusalWithDetail(ApiErrorCode.INTERNAL_FAULT, detail)));
    }

    @Test
    @DisplayName("another known code keeps the detail the runtime sent, between its cause and its fix")
    void otherCodesKeepTheirDetail() {
        var detail = Generators.letterStrings(8, 20).next();

        var lines = RefusalRenderer.linesOf("en", refusalWithDetail(ApiErrorCode.SCOPE_NOT_FOUND, detail));

        assertEquals(4, lines.size(), lines.toString());
        assertEquals(detail, lines.get(2));
    }

    private static OperatorRefusedException refusalWithDetail(ApiErrorCode code, String detail) {
        var json = "{\"error\":\"" + code.wire() + "\",\"message\":\"" + detail + "\"}";
        return new OperatorRefusedException("plan",
                            new HttpResponse(500, "application/json", json.getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    @DisplayName("the arrow before a fix carries no colour, in the three-text form too (CR2-398)")
    void fixLineIsNotPainted() {
        var id = Generators.letterStrings(4, 10).next();
        var written = new StringWriter();

        RefusalRenderer.renderParts(new PrintWriter(written), "en", Style.enabled(),
                            "operator.plan.not_found", Map.of("id", id));

        var lines = written.toString().lines().toList();
        assertEquals(3, lines.size(), written.toString());
        assertTrue(lines.get(0).contains("\u001b["), lines.get(0));
        assertTrue(lines.get(2).startsWith("\u2192 "), lines.get(2));
        assertFalse(lines.get(2).contains("\u001b["), lines.get(2));
    }

    @Test
    @DisplayName("a local refusal is its own line and nothing below it (CR2-216)")
    void localRefusalIsOneLine() {
        var text = Generators.letterStrings(5, 15).next();

        var lines = RefusalRenderer.linesOf("en", new OperatorRefusedException(text));

        assertEquals(List.of("\u2717 " + text), lines);
    }

    @Test
    @DisplayName("a code this client does not know is printed as it is, with the status (CR2-272)")
    void unknownCodeIsPrintedWithItsStatus() {
        var code = "x_" + Generators.letterStrings(5, 15).next().toLowerCase(Locale.ROOT);
        var refusal = new OperatorRefusedException("sweep", new HttpResponse(409, "application/json",
                            ("{\"error\":\"" + code + "\"}").getBytes(StandardCharsets.UTF_8)));

        assertEquals(List.of("\u2717 The runtime refused the request",
                                                "Its code is " + code + " (status 409); this client does not know it.",
                                                "\u2192 pm-operator --version and pm-operator status show both versions; update the older one."),
                            RefusalRenderer.linesOf("en", refusal));
        assertEquals(List.of("\u2717 Die Runtime hat die Anfrage abgelehnt",
                                                "Ihr Code ist " + code + " (Status 409); dieser Client kennt ihn nicht.",
                                                "\u2192 pm-operator --version und pm-operator status zeigen beide Versionen; aktualisiere die ältere."),
                            RefusalRenderer.linesOf("de", refusal));
    }

    @Test
    @DisplayName("a refusal without a code says so with the status (CR2-272)")
    void uncodedRefusalNamesTheStatus() {
        var refusal = new OperatorRefusedException("sweep", new HttpResponse(409, "application/json",
                            "{}".getBytes(StandardCharsets.UTF_8)));

        var lines = RefusalRenderer.linesOf("en", refusal);

        assertEquals("The answer has the status 409 and names no code.", lines.get(1));
    }

    private static void assertNoLeaks(List<String> lines) {
        for (var line : lines) {
            assertFalse(line.contains("HTTP "), "Should not leak HTTP status: " + line);
            assertFalse(line.contains("404"), "Should not leak 404: " + line);
            assertFalse(line.contains("500"), "Should not leak 500: " + line);
            assertFalse(line.contains("{"), "Should not leak JSON: " + line);
            assertFalse(line.contains("}"), "Should not leak JSON: " + line);
            assertFalse(line.contains("OperatorRefusedException"), "Should not leak exception class: " + line);
            assertFalse(line.contains("Exception"), "Should not leak exception name: " + line);
        }
    }

    @Test
    @DisplayName("a known code prints the detail the runtime sent between the cause and the fix (CC-022)")
    void knownCodeCarriesTheRuntimesDetail() {
        var detail = Generators.letterStrings(8, 20).next();

        var lines = RefusalRenderer.renderLines("en", ApiErrorCode.INVALID_ARGUMENTS, detail, Map.of());

        assertEquals(List.of("✗ The request was not accepted",
                            "A value or a field of the request does not fit what this act accepts.",
                            detail,
                            "→ Check the values you entered and start the act again."), lines);
    }

    @Test
    @DisplayName("the detail of a refused request reaches stderr through the one handler (CC-022)")
    void detailOfARefusedRequestIsPrinted() {
        var detail = Generators.letterStrings(8, 20).next();
        var err = new StringWriter();
        var refusal = new OperatorRefusedException("config set", new HttpResponse(400, "application/json",
                            ("{\"error\":\"invalid_arguments\",\"message\":\"" + detail + "\"}")
                                                .getBytes(StandardCharsets.UTF_8)));

        RefusalRenderer.render(new PrintWriter(err), "en", refusal);

        assertTrue(err.toString().contains(detail), err.toString());
    }

    @Test
    @DisplayName("an error document is one line on the console's writer, which breaks printed lines at its width")
    void errorDocumentsAreNeverBroken() {
        var message = String.join(" ", Stream.generate(Generators.letterStrings(4, 9)::next).limit(12).toList());
        var err = new StringWriter();
        var console = AsciiOutput.of(new PrintWriter(err), Map.of("LANG", "en_US.UTF-8"), () -> 30);

        RefusalRenderer.renderJson(console, "en", new OperatorRefusedException(message));
        RefusalRenderer.renderJsonFault(console, message);
        RefusalRenderer.renderJsonOperatorChecks(console, message);

        var documents = err.toString().lines().toList();
        assertEquals(3, documents.size(), err.toString());
        documents.forEach(document -> assertTrue(document.endsWith("\"message\":\"" + message + "\"}"), document));
    }
}
