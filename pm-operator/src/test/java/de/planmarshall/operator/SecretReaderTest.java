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
import java.io.FilterInputStream;
import java.io.IOError;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;
import org.jline.reader.UserInterruptException;
import org.jline.terminal.Attributes;
import org.jline.terminal.Terminal;
import org.jline.terminal.impl.DumbTerminal;
import org.jline.terminal.spi.SystemStream;
import org.jline.utils.NonBlocking;
import org.jline.utils.NonBlockingInputStreamImpl;
import org.jline.utils.NonBlockingReader;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

@EnableGeneratorController
@DisplayName("SecretReader")
class SecretReaderTest {

    private final ByteArrayOutputStream rendered = new ByteArrayOutputStream();

    private DumbTerminal terminal(String input) throws Exception {
        return new DumbTerminal(new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)), rendered);
    }

    @Test
    @DisplayName("a terminal that takes attributes has its echo off from the prompt to the last character")
    void echoIsOffBeforeThePrompt() throws Exception {
        var typed = Generators.letterStrings(8, 20).next();
        // A DumbTerminal echoes nothing itself, so its output alone proves nothing: the test records the
        // state of the echo at each character that is read and at each write of the reader.
        var whileTyped = new CopyOnWriteArrayList<Boolean>();
        var whileWritten = new ArrayList<Boolean>();
        var attributes = new AtomicReference<Supplier<Attributes>>();
        var input = new FilterInputStream(new ByteArrayInputStream((typed + "\n").getBytes(StandardCharsets.UTF_8))) {
            @Override
            public int read() throws IOException {
                whileTyped.add(attributes.get().get().getLocalFlag(Attributes.LocalFlag.ECHO));
                return super.read();
            }
        };
        try (var terminal = new DumbTerminal(input, rendered)) {
            attributes.set(terminal::getAttributes);
            var tty = terminal.getAttributes();
            tty.setLocalFlag(Attributes.LocalFlag.ECHO, true);
            terminal.setAttributes(tty);
            var written = new StringWriter() {
                @Override
                public void write(String text, int offset, int length) {
                    whileWritten.add(terminal.getAttributes().getLocalFlag(Attributes.LocalFlag.ECHO));
                    super.write(text, offset, length);
                }
            };

            var secret = SecretReader.read(terminal, new PrintWriter(written, true), "en");

            assertAll(
                                () -> assertArrayEquals(typed.toCharArray(), secret),
                                () -> assertFalse(whileWritten.getFirst(), "the prompt is written with the echo off"),
                                () -> assertEquals(Collections.nCopies(typed.length() + 1, false), whileTyped,
                                                    "the echo is off at every character"),
                                () -> assertEquals(0, rendered.size(), "the terminal itself shows nothing"),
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
                        "\u001Bx", "\u001B\uD83D\uDE00", "\u001BO\uD83D\uDE00", "\u001B[\uD83D\uDE00", "\u001B[200~"})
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

    @ParameterizedTest(name = "a delete behind Esc {index}")
    @ValueSource(strings = {"\u001B\u007F", "\u001B[\u007F", "\u001BO\u007F", "\u001B\b"})
    @DisplayName("a delete right behind Esc still removes the last character")
    void deleteBehindEscapeRemovesTheCharacter(String keys) throws Exception {
        var typed = Generators.letterStrings(8, 20).next();
        try (var terminal = terminal(typed + keys + "\n")) {
            var secret = SecretReader.read(terminal, new PrintWriter(rendered, true), "en");
            assertEquals(typed.substring(0, typed.length() - 1), String.valueOf(secret));
            SecretReader.dispose(secret);
        }
    }

    @Test
    @DisplayName("an escape sequence that a slow connection takes apart leaves nothing in the secret")
    void slowSequenceIsNotStored() throws Exception {
        var typed = Generators.letterStrings(8, 20).next();
        var buffer = new SecretReader.Buffer();

        assertTrue(SecretReader.readInto(new SlowReader("\u001B[1;5C" + typed + "\n", 200), buffer));

        assertEquals(typed, String.valueOf(buffer.take()));
    }

    @Test
    @DisplayName("after a read that timed out, only JLine's own thread reads the terminal, so the order stays")
    void oneThreadReadsTheTerminal() throws Exception {
        var typed = Generators.letterStrings(8, 20).next();
        var typing = new CountDownLatch(1);
        var readers = new CopyOnWriteArraySet<Thread>();
        var keys = new FilterInputStream(new ByteArrayInputStream((typed + "\n").getBytes(StandardCharsets.UTF_8))) {
            @Override
            public int read() throws IOException {
                readers.add(Thread.currentThread());
                return super.read();
            }
        };
        var input = NonBlocking.nonBlocking("secret", keys);
        ((NonBlockingInputStreamImpl) input).setPollFunction(millis -> hasKeys(typing, millis) ? 1 : 0);
        var buffer = new SecretReader.Buffer();
        try (var reader = NonBlocking.nonBlocking("secret", input, StandardCharsets.UTF_8)) {
            assertEquals(NonBlockingReader.READ_EXPIRED, reader.peek(1));
            typing.countDown();

            assertTrue(SecretReader.readInto(reader, buffer));
        }

        assertAll(
                            () -> assertEquals(typed, String.valueOf(buffer.take())),
                            () -> assertEquals(1, readers.size(), readers.toString()),
                            () -> assertFalse(readers.contains(Thread.currentThread()), readers.toString()));
    }

    private static boolean hasKeys(CountDownLatch typing, int millis) {
        try {
            return typing.await(millis, TimeUnit.MILLISECONDS);
        } catch (InterruptedException _) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    /** A connection on which each character arrives a fixed time after the one before it. */
    private static final class SlowReader extends NonBlockingReader {
        private final String input;
        private final long delay;
        private int position;

        SlowReader(String input, long delay) {
            this.input = input;
            this.delay = delay;
        }

        @Override
        public int read(long timeout, boolean isPeek) {
            if (timeout > 0 && timeout < delay) {
                return READ_EXPIRED;
            }
            return input.charAt(isPeek ? position : position++);
        }

        @Override
        public int readBuffered(char[] buffer, int offset, int length, long timeout) {
            return EOF;
        }

        @Override
        public void close() {
            // nothing to close
        }
    }

    @Test
    @DisplayName("a backspace removes a character outside the basic plane as a whole")
    void backspaceRemovesASurrogatePair() {
        var buffer = new SecretReader.Buffer();
        var kept = Generators.letterStrings(1, 8).next();
        var removed = Character.toString(Generators.integers(0x1F300, 0x1F5FF).next());
        (kept + removed).chars().forEach(unit -> buffer.add((char) unit));

        buffer.backspace();

        assertArrayEquals(kept.toCharArray(), buffer.take());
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
        var buffer = new SecretReader.Buffer();
        try (var terminal = terminal(Generators.letterStrings(8, 20).next() + "\u0003")) {
            var reader = terminal.reader();
            assertThrows(UserInterruptException.class, () -> SecretReader.readInto(reader, buffer));
        }

        assertAll(
                            () -> assertEquals(0, buffer.length()),
                            () -> assertArrayEquals(new char[buffer.data.length], buffer.data));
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
    @DisplayName("a terminal that is gone after the secret was typed leaves nothing of it in the buffer")
    void failedRestoreClearsBuffer() throws Exception {
        var buffer = new SecretReader.Buffer();
        var typed = Generators.letterStrings(8, 20).next() + "\n";
        var restores = new AtomicBoolean();
        try (var terminal = new DumbTerminal(new ByteArrayInputStream(typed.getBytes(StandardCharsets.UTF_8)), rendered) {
                 @Override
                 public void setAttributes(Attributes attributes) {
                     if (buffer.length() > 0) {
                         restores.set(true);
                         throw new IOError(new IOException("the terminal is gone"));
                     }
                     super.setAttributes(attributes);
                 }
             }) {
            var out = new PrintWriter(rendered, true);

            assertThrows(IOError.class, () -> SecretReader.readRaw("Token: ", terminal, out, buffer));
        }

        assertTrue(restores.get(), "the secret was read before the terminal failed");
        assertArrayEquals(new char[buffer.data.length], buffer.data);
    }

    @Test
    @DisplayName("an unchecked failure clears the buffer as well")
    void uncheckedFailureClearsBuffer() {
        var buffer = new SecretReader.Buffer();
        Generators.letterStrings(8, 20).next().chars().forEach(unit -> buffer.add((char) unit));
        var closed = new NonBlockingReader() {
            @Override
            public int read(long timeout, boolean isPeek) {
                throw new IllegalStateException("terminal closed");
            }

            @Override
            public int readBuffered(char[] b, int off, int len, long timeout) {
                return EOF;
            }

            @Override
            public void close() {
                // nothing to close
            }
        };

        assertThrows(IllegalStateException.class, () -> SecretReader.readInto(closed, buffer));

        assertArrayEquals(new char[buffer.data.length], buffer.data);
    }

    @Nested
    @DisplayName("on the process's own terminal behind a dumb one, whose attributes reach nothing")
    class ProcessTerminal {

        private final StringWriter written = new StringWriter();

        /** As JLine builds it for {@code TERM=dumb}: its input holds the token, so a read of it would show. */
        private DumbTerminal processTerminal(String token) throws IOException {
            return new DumbTerminal(null, SystemStream.Output, "pm-operator", Terminal.TYPE_DUMB,
                                new ByteArrayInputStream((token + "\n").getBytes(StandardCharsets.UTF_8)), rendered,
                                StandardCharsets.UTF_8, Terminal.SignalHandler.SIG_DFL);
        }

        @Test
        @DisplayName("the system's console reads the secret at the prompt of the caller")
        void systemReadsTheSecret() throws Exception {
            var token = Generators.letterStrings(8, 20).next();
            var prompt = Generators.letterStrings(8, 20).next();
            var asked = new ArrayList<String>();
            try (var terminal = processTerminal(Generators.letterStrings(1, 4).next())) {
                var secret = SecretReader.readAt(prompt, terminal, new PrintWriter(written, true), "en", text -> {
                    asked.add(text);
                    return token.toCharArray();
                });

                assertAll(
                                    () -> assertEquals(token, String.valueOf(secret)),
                                    () -> assertEquals(List.of(prompt), asked),
                                    () -> assertEquals("", written.toString(), "no prompt stands while the echo is on"));
            }
        }

        @ParameterizedTest
        @CsvSource({"en, this terminal cannot hide what you type", "de, dieses Terminal kann das Getippte nicht verbergen"})
        @DisplayName("without a console the secret is refused with the reason and nothing is read")
        void withoutAConsoleTheSecretIsRefused(String locale, String reason) throws Exception {
            var token = Generators.letterStrings(8, 20).next();
            try (var terminal = processTerminal(token)) {
                var out = new PrintWriter(written, true);

                var refused = assertThrows(IOException.class, () -> SecretReader.readAt("Token: ", terminal, out, locale,
                                    prompt -> SecretReader.password(null, prompt)));

                assertAll(
                                    () -> assertTrue(refused.getMessage().startsWith(reason), refused.getMessage()),
                                    () -> assertEquals("", written.toString(), "the secret is not asked for"),
                                    () -> assertEquals(token.charAt(0), terminal.reader().read(), "nothing is read"));
            }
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
