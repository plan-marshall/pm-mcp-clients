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
import static org.junit.jupiter.api.Assertions.assertNotNull;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;

import de.planmarshall.api.http.HttpResponse;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.resource.ApiErrorCode;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The machine-readable error document {@code {"error":"<code>","message":"…"}}: the code every
 * refusal kind names, and the codes the client raises itself
 * ({@code doc/design/terminal-client/01-commands.adoc}, Machine-Readable Output). The input — the
 * words, the bodies and the code — comes from {@link Generators}; the wire words of the contract,
 * the field names and the catalogue's prefix stay literal.
 */
@DisplayName("RefusalJsonDocumentTest (the error document)")
@EnableGeneratorController
class RefusalJsonDocumentTest {

    @Test
    @DisplayName("a known code names its wire code")
    void knownCodeNamesItsWireCode() {
        var code = someCode();
        var exception = new OperatorRefusedException(verb(), code);

        assertEquals(code.wire(), RefusalRenderer.errorCode(exception));
    }

    @Test
    @DisplayName("a code this client does not know keeps its own wire word")
    void unknownCodeKeepsItsWireWord() {
        var code = word();
        var exception = refusal(404, "{\"error\":\"" + code + "\",\"message\":\"" + word() + "\"}");

        assertEquals(code, RefusalRenderer.errorCode(exception));
    }

    @Test
    @DisplayName("a legacy body that puts a sentence where a code belongs is refused, not echoed")
    void legacySentenceIsNoCode() {
        var sentence = "No route matched for GET " + path();
        var exception = refusal(404, "{\"error\":\"" + sentence + "\"}");

        assertAll(
                            () -> assertEquals("refused", RefusalRenderer.errorCode(exception)),
                            () -> assertEquals("The runtime refused: " + sentence, exception.message("en")));
    }

    @Test
    @DisplayName("a known code in another spelling is still that code")
    void knownCodeInAnotherSpellingKeepsItsWireWord() {
        var code = someCode();
        var exception = refusal(code.status(), "{\"error\":\"" + code.wire().toUpperCase(Locale.ROOT) + "\"}");

        assertEquals(code.wire(), RefusalRenderer.errorCode(exception));
    }

    @Test
    @DisplayName("a 404 that names no code is route_missing")
    void routeMissingNamesItsKind() {
        assertEquals("route_missing", RefusalRenderer.errorCode(refusal(404, "")));
    }

    @Test
    @DisplayName("a body this client cannot read is unreadable")
    void unreadableNamesItsKind() {
        assertEquals("unreadable", RefusalRenderer.errorCode(refusal(500, "<html>" + word() + "</html>")));
    }

    @Test
    @DisplayName("a condition the client finds itself is refused")
    void localConditionIsRefused() {
        assertEquals("refused", RefusalRenderer.errorCode(new OperatorRefusedException(sentence())));
    }

    @Test
    @DisplayName("the refusal is one document on the error stream")
    void refusalRendersOneDocument() throws Exception {
        var out = new StringWriter();
        var code = someCode();
        var exception = new OperatorRefusedException(verb(), code);

        RefusalRenderer.renderJson(new PrintWriter(out, true), "en", exception);

        var document = parse(out.toString());
        assertAll(
                            () -> assertEquals(code.wire(), JsonTree.string(document, "error")),
                            () -> assertEquals(exception.message("en"), JsonTree.string(document, "message")));
    }

    @Test
    @DisplayName("a fault and a refused operator act carry their own codes")
    void clientRaisedCodes() {
        var fault = new StringWriter();
        var gate = new StringWriter();
        var faultMessage = sentence();
        var gateMessage = sentence();

        RefusalRenderer.renderJsonFault(new PrintWriter(fault, true), faultMessage);
        RefusalRenderer.renderJsonOperatorChecks(new PrintWriter(gate, true), gateMessage);

        assertAll(
                            () -> assertEquals("internal_fault", JsonTree.string(parse(fault.toString()), "error")),
                            () -> assertEquals(faultMessage, JsonTree.string(parse(fault.toString()), "message")),
                            () -> assertEquals("operator_checks", JsonTree.string(parse(gate.toString()), "error")),
                            () -> assertEquals(gateMessage, JsonTree.string(parse(gate.toString()), "message")));
    }

    private static Map<String, Object> parse(String document) throws IOException {
        var parsed = JsonTree.asObject(JsonTree.parse(document.strip()));
        assertNotNull(parsed, "the error is one JSON document: " + document);
        return parsed;
    }

    private static OperatorRefusedException refusal(int status, String body) {
        return new OperatorRefusedException(verb(), new HttpResponse(status, "application/json",
                            body.getBytes(StandardCharsets.UTF_8)));
    }

    /** A closed-set code, drawn from the enum the client holds. */
    private static ApiErrorCode someCode() {
        var values = ApiErrorCode.values();
        return values[Generators.integers(0, values.length - 1).next()];
    }

    /** A lower-case token of the shape a wire code has. */
    private static String word() {
        return Generators.letterStrings(4, 8).next().toLowerCase(Locale.ROOT);
    }

    private static String verb() {
        return Generators.letterStrings(4, 10).next().toLowerCase(Locale.ROOT);
    }

    private static String path() {
        return "/api/v1/" + Generators.letterStrings(4, 8).next().toLowerCase(Locale.ROOT);
    }

    private static String sentence() {
        return Generators.letterStrings(8, 16).next() + " " + Generators.letterStrings(4, 10).next();
    }
}
