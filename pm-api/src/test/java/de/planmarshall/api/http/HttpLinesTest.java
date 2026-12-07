/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.http;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The line reader of the HTTP head and of the chunked framing: the line before the LF, the {@code
 * null} of an end of stream before any byte, and the refusal of an end of stream inside a line.
 */
@DisplayName("HttpLines")
class HttpLinesTest {

    @Test
    @DisplayName("reads one line without its CRLF and answers null at the end of the stream")
    void readsOneLine() throws IOException {
        try (var in = new ByteArrayInputStream("hello\r\n".getBytes(StandardCharsets.UTF_8))) {
            assertEquals("hello", HttpLines.readLine(in));
            assertNull(HttpLines.readLine(in), "the end of the stream before any byte is no line");
        }
    }

    @Test
    @DisplayName("refuses an end of stream inside a line and a required line at the end")
    void refusesAnIncompleteLine() throws IOException {
        try (var in = new ByteArrayInputStream("hel".getBytes(StandardCharsets.UTF_8))) {
            assertThrows(HttpProtocolException.class, () -> HttpLines.readLine(in));
        }
        try (var in = new ByteArrayInputStream(new byte[0])) {
            assertThrows(HttpProtocolException.class, () -> HttpLines.requireLine(in));
        }
    }
}
