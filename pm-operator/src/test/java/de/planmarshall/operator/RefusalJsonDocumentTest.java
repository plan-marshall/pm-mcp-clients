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

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import de.planmarshall.api.http.HttpResponse;
import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.resource.ApiErrorCode;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The machine-readable error document {@code {"error":"<code>","message":"…"}}: the code every
 * refusal kind names, and the codes the client raises itself
 * ({@code doc/design/terminal-client/01-commands.adoc}, Machine-Readable Output).
 */
@DisplayName("RefusalJsonDocumentTest (the error document)")
class RefusalJsonDocumentTest {

    @Test
    @DisplayName("a known code names its wire code")
    void knownCodeNamesItsWireCode() {
        var exception = new OperatorRefusedException("status", ApiErrorCode.CONFLICT);

        assertEquals("conflict", RefusalRenderer.errorCode(exception));
    }

    @Test
    @DisplayName("a code this client does not know keeps its own wire word")
    void unknownCodeKeepsItsWireWord() {
        var exception = refusal(404, "{\"error\":\"some_new_code\",\"message\":\"new\"}");

        assertEquals("some_new_code", RefusalRenderer.errorCode(exception));
    }

    @Test
    @DisplayName("a legacy body that puts a sentence where a code belongs is refused, not echoed")
    void legacySentenceIsNoCode() {
        var exception = refusal(404, "{\"error\":\"No route matched for GET /api/v1/projects\"}");

        assertAll(
                            () -> assertEquals("refused", RefusalRenderer.errorCode(exception)),
                            () -> assertEquals("The runtime refused: No route matched for GET /api/v1/projects",
                                                exception.message("en")));
    }

    @Test
    @DisplayName("a known code in another spelling is still that code")
    void knownCodeInAnotherSpellingKeepsItsWireWord() {
        var exception = refusal(409, "{\"error\":\"PROJECT_NOT_ENROLLED\"}");

        assertEquals("project_not_enrolled", RefusalRenderer.errorCode(exception));
    }

    @Test
    @DisplayName("a 404 that names no code is route_missing")
    void routeMissingNamesItsKind() {
        assertEquals("route_missing", RefusalRenderer.errorCode(refusal(404, "")));
    }

    @Test
    @DisplayName("a body this client cannot read is unreadable")
    void unreadableNamesItsKind() {
        assertEquals("unreadable", RefusalRenderer.errorCode(refusal(500, "<html>upstream</html>")));
    }

    @Test
    @DisplayName("a condition the client finds itself is refused")
    void localConditionIsRefused() {
        assertEquals("refused", RefusalRenderer.errorCode(new OperatorRefusedException("The condition holds.")));
    }

    @Test
    @DisplayName("the refusal is one document on the error stream")
    void refusalRendersOneDocument() throws Exception {
        var out = new StringWriter();
        var exception = new OperatorRefusedException("status", ApiErrorCode.CONFLICT);

        RefusalRenderer.renderJson(new PrintWriter(out, true), "en", exception);

        var document = parse(out.toString());
        assertAll(
                            () -> assertEquals("conflict", JsonTree.string(document, "error")),
                            () -> assertEquals(exception.message("en"), JsonTree.string(document, "message")));
    }

    @Test
    @DisplayName("a fault and a refused operator act carry their own codes")
    void clientRaisedCodes() throws Exception {
        var fault = new StringWriter();
        var gate = new StringWriter();

        RefusalRenderer.renderJsonFault(new PrintWriter(fault, true), "the file is gone");
        RefusalRenderer.renderJsonOperatorChecks(new PrintWriter(gate, true), "no terminal");

        assertAll(
                            () -> assertEquals("internal_fault", JsonTree.string(parse(fault.toString()), "error")),
                            () -> assertEquals("the file is gone", JsonTree.string(parse(fault.toString()), "message")),
                            () -> assertEquals("operator_checks", JsonTree.string(parse(gate.toString()), "error")),
                            () -> assertEquals("no terminal", JsonTree.string(parse(gate.toString()), "message")));
    }

    private static Map<String, Object> parse(String document) throws IOException {
        var parsed = JsonTree.asObject(JsonTree.parse(document.strip()));
        assertNotNull(parsed, "the error is one JSON document: " + document);
        return parsed;
    }

    private static OperatorRefusedException refusal(int status, String body) {
        return new OperatorRefusedException("test", new HttpResponse(status, "application/json",
                            body.getBytes(StandardCharsets.UTF_8)));
    }
}
