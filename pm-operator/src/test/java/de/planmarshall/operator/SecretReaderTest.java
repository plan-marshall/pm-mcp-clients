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
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import org.jline.reader.UserInterruptException;
import org.jline.terminal.Attributes;
import org.jline.terminal.impl.DumbTerminal;
import org.jline.utils.NonBlockingReader;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@EnableGeneratorController
@DisplayName("SecretReader")
class SecretReaderTest {

    private final ByteArrayOutputStream rendered = new ByteArrayOutputStream();

    private DumbTerminal terminal(String input) throws Exception {
        return new DumbTerminal(new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)), rendered);
    }

    @Test
    @DisplayName("the echo is off before the prompt asks for the secret, so nothing typed at once is shown")
    void echoIsOffBeforeThePrompt() throws Exception {
        var typed = Generators.letterStrings(8, 20).next();
        try (var terminal = terminal(typed + "\n")) {
            var tty = terminal.getAttributes();
            tty.setLocalFlag(Attributes.LocalFlag.ECHO, true);
            terminal.setAttributes(tty);
            // A DumbTerminal echoes nothing itself, so its output proves nothing: the test records
            // the state of the echo at each write of the reader.
            var echoes = new ArrayList<Boolean>();
            var written = new StringWriter() {
                @Override
                public void write(String text, int offset, int length) {
                    echoes.add(terminal.getAttributes().getLocalFlag(Attributes.LocalFlag.ECHO));
                    super.write(text, offset, length);
                }
            };

            var secret = SecretReader.read(terminal, new PrintWriter(written, true), "en");

            assertAll(
                                () -> assertArrayEquals(typed.toCharArray(), secret),
                                () -> assertFalse(echoes.getFirst(), "the prompt is written with the echo off"),
                                () -> assertEquals("Token (not shown while you type): \u203a ",
                                                    written.toString().stripTrailing() + " ", "no value, mask or length"));
            SecretReader.dispose(secret);
        }
    }

    @Test
    @DisplayName("a backspace removes the last character of the buffer without echoing anything")
    void backspace() throws Exception {
        try (var terminal = terminal("ab\u007Fc\n")) {
            var secret = SecretReader.read(terminal, new PrintWriter(rendered, true), "en");
            assertArrayEquals("ac".toCharArray(), secret);
            SecretReader.dispose(secret);
        }
    }

    @ParameterizedTest(name = "keys {index}")
    @ValueSource(strings = {"\u007F", "\b", "\u007F\b\u007F", "\u001B[A", "\u001B[3~", "\u001B[1;5C", "\u001BOP", "\u001B[[A",
                        "\u001Bx", "\u001B[200~"})
    @DisplayName("a delete on an empty entry and an escape sequence leave nothing in the secret")
    void editingKeysAreNotStored(String keys) throws Exception {
        var typed = Generators.letterStrings(8, 20).next();
        try (var terminal = terminal(keys + typed + "\n")) {
            var secret = SecretReader.read(terminal, new PrintWriter(rendered, true), "en");
            assertEquals(typed, String.valueOf(secret));
            SecretReader.dispose(secret);
        }
    }

    @ParameterizedTest(name = "an unfinished sequence {index}")
    @ValueSource(strings = {"\u001B", "\u001B[", "\u001B[1", "\u001BO"})
    @DisplayName("an escape sequence cut off by Enter does not swallow the Enter")
    void unfinishedSequenceKeepsTheEnter(String keys) throws Exception {
        var typed = Generators.letterStrings(8, 20).next();
        try (var terminal = terminal(typed + keys + "\n")) {
            var secret = SecretReader.read(terminal, new PrintWriter(rendered, true), "en");
            assertEquals(typed, String.valueOf(secret));
            SecretReader.dispose(secret);
        }
    }

    @Test
    @DisplayName("a backspace removes a character outside the basic plane as a whole")
    void backspaceRemovesASurrogatePair() {
        var buffer = new SecretReader.Buffer();
        buffer.add('a');
        "\uD83D\uDD11".chars().forEach(unit -> buffer.add((char) unit));

        buffer.backspace();

        assertArrayEquals(new char[]{'a'}, buffer.take());
    }

    @Test
    @DisplayName("a buffer that grows clears the array it leaves behind")
    void growingClearsTheArrayLeftBehind() {
        var buffer = new SecretReader.Buffer();
        var first = buffer.data;
        var typed = Generators.letterStrings(first.length + 1, first.length + 1).next();

        typed.chars().forEach(unit -> buffer.add((char) unit));

        assertAll(
                            () -> assertArrayEquals(new char[first.length], first),
                            () -> assertArrayEquals(typed.toCharArray(), buffer.take()));
    }

    @Test
    @DisplayName("ends a half-typed secret on end of input as a cancel, never as a submit")
    void endOfInput() throws Exception {
        try (var terminal = terminal("only")) {
            var secret = SecretReader.read(terminal, new PrintWriter(rendered, true), "en");
            assertNull(secret, "end of input is a cancel, not a submit");
            SecretReader.dispose(secret);
        }
    }

    @Test
    @DisplayName("end of input before any character is a cancel too")
    void emptyEndOfInput() throws Exception {
        try (var terminal = terminal("")) {
            var secret = SecretReader.read(terminal, new PrintWriter(rendered, true), "en");
            assertNull(secret);
            SecretReader.dispose(secret);
        }
    }

    @Test
    @DisplayName("clears its buffer on the I/O error path")
    void ioErrorClearsBuffer() {
        var buffer = new SecretReader.Buffer();
        buffer.add('a');
        buffer.add('b');
        var failing = new NonBlockingReader() {
            private int calls;

            @Override
            public int read(long timeout, boolean isPeek) throws IOException {
                if (calls++ > 0) {
                    throw new IOException("terminal gone");
                }
                return 'x';
            }

            @Override
            public int readBuffered(char[] b, int off, int len, long timeout) throws IOException {
                return -1;
            }

            @Override
            public void close() {
                // nothing to close
            }
        };

        assertThrows(IOException.class, () -> SecretReader.readInto(failing, buffer));
        assertEquals(0, buffer.length(), "the half-read secret is cleared on the error path");
    }

    @Test
    @DisplayName("Ctrl+C cancels the entry and clears the buffer")
    void ctrlC() throws Exception {
        try (var terminal = terminal("abc\u0003")) {
            var writer = new PrintWriter(rendered, true);
            assertThrows(UserInterruptException.class, () -> SecretReader.read(terminal, writer, "en"));
        }
    }

    @Test
    @DisplayName("Ctrl+C on a terminal that turns it into a signal is read as a key and the echo comes back")
    void ctrlCWithSignalsRestoresTheAttributes() throws Exception {
        // Every set of attributes the reader gives the terminal, in order.
        var applied = new ArrayList<Attributes>();
        var input = new ByteArrayInputStream("abc\u0003".getBytes(StandardCharsets.UTF_8));
        try (var terminal = new DumbTerminal(input, rendered) {
                 @Override
                 public void setAttributes(Attributes attributes) {
                     applied.add(new Attributes(attributes));
                     super.setAttributes(attributes);
                 }
             }) {
            // A real tty: the echo is on and Ctrl+C is the interrupt character that ISIG turns
            // into a signal, which would end the JVM before the attributes are restored.
            var tty = terminal.getAttributes();
            tty.setLocalFlag(Attributes.LocalFlag.ISIG, true);
            tty.setLocalFlag(Attributes.LocalFlag.ECHO, true);
            tty.setLocalFlag(Attributes.LocalFlag.ICANON, true);
            tty.setControlChar(Attributes.ControlChar.VINTR, 3);
            terminal.setAttributes(tty);
            var before = new Attributes(terminal.getAttributes());
            applied.clear();
            var writer = new PrintWriter(rendered, true);

            assertThrows(UserInterruptException.class, () -> SecretReader.read(terminal, writer, "en"));

            var after = terminal.getAttributes();
            assertAll(
                                () -> assertTrue(applied.stream().anyMatch(set -> !set.getLocalFlag(Attributes.LocalFlag.ECHO)
                                                                        && !set.getLocalFlag(Attributes.LocalFlag.ISIG)),
                                                    "the secret is read with the echo and the signals off, so Ctrl+C is a key"),
                                () -> assertEquals(before.getLocalFlags(), after.getLocalFlags(),
                                                    "the echo and the signals are restored"),
                                () -> assertEquals(before.getInputFlags(), after.getInputFlags()),
                                () -> assertTrue(after.getLocalFlag(Attributes.LocalFlag.ECHO), "the echo is back")
            );
        }
    }

    @Test
    @DisplayName("dispose clears the buffer and tolerates null")
    void dispose() {
        var secret = "secret".toCharArray();
        SecretReader.dispose(secret);
        assertEquals(6, secret.length);
        for (var c : secret) {
            assertEquals('\0', c);
        }
        SecretReader.dispose(null);
    }
}
