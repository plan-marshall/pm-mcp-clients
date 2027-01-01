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

import java.io.Console;
import java.io.IOError;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.Arrays;
import java.util.Map;
import org.jline.reader.UserInterruptException;
import org.jline.terminal.Attributes;
import org.jline.terminal.Terminal;
import org.jline.terminal.impl.DumbTerminal;
import org.jline.utils.NonBlockingReader;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.message.MessageCatalogue;

/**
 * Reads a secret from the terminal with the echo off, character by character, into a {@code char[]}
 * that the caller clears after the request (04-console.adoc#line-editor). It never goes through
 * {@code LineReader.readLine}, whose result is a {@code String} that cannot be cleared and whose
 * history must never see a secret; nothing of what is typed is echoed, no mask and no length is
 * shown, and the buffer is filled with {@code '\0'} when the secret is discarded.
 *
 * <p>JLine's dumb terminal ({@code TERM=dumb}) cannot switch the echo off: its attributes are values of the
 * object and never reach the terminal. There the system's console reads the secret, and where it cannot
 * either, the secret is refused before its prompt is written.
 *
 * <p>The clearing covers what this class holds. The request body is JSON text, so each caller converts
 * the array at one place, where it builds the value to send
 * ({@code CredentialsCommand#putSecret}, {@code ChoicePrompt#readSecretLine}); that {@code String} and
 * the body made from it cannot be cleared and live until the garbage collection.
 */
public final class SecretReader {

    private static final int CTRL_C = 3;
    private static final int BACKSPACE = 8;
    private static final int DELETE = 127;
    private static final int ESCAPE = 27;
    /**
     * How long the next character of an escape sequence may take; after it the key was {@code Esc} alone.
     * Long enough for a slow remote connection: a sequence taken apart would end up in the secret.
     */
    private static final long SEQUENCE_MILLIS = 250;
    /** How long one read waits before it is asked again; the secret itself has no time limit. */
    private static final long READ_MILLIS = 1000;

    private SecretReader() {
        // Utility class
    }

    /**
     * Reads a secret with the echo off.
     *
     * @param terminal the terminal the secret is read from
     * @param out      the writer the prompt is written to
     * @param locale   the interface locale, for the prompt
     * @return the secret in a fresh {@code char[]}; the caller must dispose of it with
     *         {@link #dispose(char[])}, or {@code null} when the input ended before a newline (a
     *         cancel, never a submit)
     * @throws IOException           if the terminal cannot be read
     * @throws UserInterruptException if the operator presses {@code Ctrl+C} while typing
     */
    public static char @Nullable [] read(Terminal terminal, PrintWriter out, String locale) throws IOException {
        return readAt(MessageCatalogue.format(locale, "operator.credentials.secret_prompt", Map.of()), terminal, out,
                            locale);
    }

    /**
     * Reads a secret with the echo off at a prompt of the caller, which names the value it asks for.
     *
     * @param prompt   the prompt, written as it stands
     * @param terminal the terminal the secret is read from
     * @param out      the writer the prompt is written to
     * @param locale   the interface locale, for the reason of a refusal
     * @return the secret as {@link #read(Terminal, PrintWriter, String)} returns it, or {@code null}
     *         when the input ended before a newline
     * @throws IOException            if the terminal cannot be read, or if nothing can switch its echo off
     * @throws UserInterruptException if the operator presses {@code Ctrl+C} while typing
     */
    public static char @Nullable [] readAt(String prompt, Terminal terminal, PrintWriter out, String locale)
                        throws IOException {
        return readAt(prompt, terminal, out, locale, SecretReader::systemPassword);
    }

    /**
     * Reads a line without echo from the system itself, for a terminal that cannot switch its echo off.
     */
    @FunctionalInterface
    interface PasswordSource {

        /**
         * @param prompt the prompt, written once the echo is off
         * @return the typed line, or {@code null} at the end of the input
         * @throws EchoStaysOnException if nothing can switch the echo off
         * @throws IOException          if the line cannot be read
         */
        char @Nullable [] readPassword(String prompt) throws IOException;
    }

    /** Nothing can switch the echo of the terminal off, so the secret is not asked for. */
    static final class EchoStaysOnException extends IOException {
        private static final long serialVersionUID = 1L;
    }

    /**
     * Tells whether the terminal is the process's own one behind JLine's dumb terminal, which stays in
     * line mode with its echo on whatever its attributes say. A dumb terminal over given streams, as a
     * test scripts one, is none: nothing behind it echoes.
     *
     * @param terminal the terminal
     * @return whether its attributes do not reach the terminal
     */
    public static boolean staysInLineMode(Terminal terminal) {
        return terminal instanceof DumbTerminal dumb && dumb.getSystemStream() != null;
    }

    static char @Nullable [] readAt(String prompt, Terminal terminal, PrintWriter out, String locale,
                        PasswordSource password) throws IOException {
        if (!staysInLineMode(terminal)) {
            return readRaw(prompt, terminal, out, new Buffer());
        }
        out.flush();
        try {
            return password.readPassword(AsciiOutput.written(out, prompt));
        } catch (EchoStaysOnException e) {
            throw new IOException(MessageCatalogue.format(locale, "operator.credentials.echo_stays_on", Map.of()), e);
        }
    }

    private static char @Nullable [] systemPassword(String prompt) throws IOException {
        return password(System.console(), prompt);
    }

    static char @Nullable [] password(@Nullable Console console, String prompt) throws IOException {
        if (console == null || !console.isTerminal()) {
            throw new EchoStaysOnException();
        }
        try {
            // The console switches the echo off before it writes the prompt.
            return console.readPassword("%s", prompt);
        } catch (IOError e) {
            throw new IOException(e.getMessage(), e);
        }
    }

    /** Reads in raw mode; whatever ends the read, a terminal that is gone among it, the buffer is cleared. */
    static char @Nullable [] readRaw(String prompt, Terminal terminal, PrintWriter out, Buffer buffer)
                        throws IOException {
        try {
            var completed = readRawInto(prompt, terminal, out, buffer);
            out.println();
            out.flush();
            return completed ? buffer.take() : null;
        } finally {
            buffer.clear();
        }
    }

    private static boolean readRawInto(String prompt, Terminal terminal, PrintWriter out, Buffer buffer)
                        throws IOException {
        var originalAttributes = terminal.enterRawMode();
        try {
            // A terminal that keeps ISIG turns Ctrl+C into a signal that ends the JVM before this
            // finally restores the echo: the interrupt is read as a key here, as
            // FindCommand.readField does. The current attributes are the raw ones, so the flag
            // changes what the raw mode left.
            var raw = terminal.getAttributes();
            raw.setLocalFlag(Attributes.LocalFlag.ISIG, false);
            // Raw mode leaves ECHO as it was; the secret must never stand on the screen.
            raw.setLocalFlag(Attributes.LocalFlag.ECHO, false);
            terminal.setAttributes(raw);
            // Only now: what is typed or pasted as soon as the prompt stands must not be echoed.
            out.print(prompt);
            out.flush();
            return readInto(terminal.reader(), buffer);
        } finally {
            terminal.setAttributes(originalAttributes);
        }
    }

    /**
     * Fills the buffer from the reader and clears the buffer on every failure, an interrupt and an
     * unchecked one among them.
     *
     * @param reader the reader
     * @param buffer the buffer to fill
     * @return {@code true} when a newline ended the secret, {@code false} when the input ended first
     * @throws IOException            on transport failure
     * @throws UserInterruptException if the operator presses {@code Ctrl+C} while typing
     */
    static boolean readInto(NonBlockingReader reader, Buffer buffer) throws IOException {
        var read = false;
        try {
            var completed = fill(reader, buffer);
            read = true;
            return completed;
        } finally {
            if (!read) {
                buffer.clear();
            }
        }
    }

    private static boolean fill(NonBlockingReader reader, Buffer buffer)
                        throws IOException {
        while (true) {
            int c = next(reader);
            if (c < 0) {
                // The end of input before a newline is a cancel: a half-typed secret is not submitted.
                buffer.clear();
                return false;
            }
            if (c == '\r' || c == '\n') {
                return true;
            } else if (c == CTRL_C) {
                throw new UserInterruptException("secret entry cancelled");
            } else if (c == BACKSPACE || c == DELETE) {
                buffer.backspace();
            } else if (c == ESCAPE) {
                skipSequence(reader);
            } else if (c >= ' ') {
                buffer.add((char) c);
            }
        }
    }

    /**
     * Waits for the next character, always with a time limit. A read without one reads the terminal on
     * this thread, while the thread JLine reads in the background can still be polling after a read that
     * timed out, as the unanswered query does with which JLine opens a terminal. Both then take
     * characters, and the secret is stored in another order than it was typed.
     *
     * @param reader the reader
     * @return the character, or a negative value at the end of the input
     * @throws IOException on transport failure
     */
    private static int next(NonBlockingReader reader) throws IOException {
        int c;
        do {
            c = reader.read(READ_MILLIS);
        } while (c == NonBlockingReader.READ_EXPIRED);
        return c;
    }

    /**
     * Reads what a key sent after its {@code ESC}, so that an arrow key or an Alt combination
     * leaves nothing in the secret. A control character, such as the Enter, is never part of a
     * sequence and stays for the caller.
     *
     * @param reader the reader, behind the {@code ESC}
     * @throws IOException on transport failure
     */
    private static void skipSequence(NonBlockingReader reader) throws IOException {
        var introducer = skipPrintable(reader);
        if (introducer == 'O') {
            skipPrintable(reader);
        } else if (introducer == '[') {
            var next = skipPrintable(reader);
            if (next == '[') {
                // The function keys of the Linux console: ESC [ [ A.
                skipPrintable(reader);
                return;
            }
            // Parameter and intermediate characters lie below the final one, which starts at '@'.
            while (next >= ' ' && next < '@') {
                next = skipPrintable(reader);
            }
        }
    }

    /**
     * Reads the next character of a sequence, both units of one that has two, such as an emoji, or
     * returns a negative value and leaves what is none.
     */
    private static int skipPrintable(NonBlockingReader reader) throws IOException {
        var next = reader.peek(SEQUENCE_MILLIS);
        if (next < ' ' || next == DELETE) {
            return -1;
        }
        var read = next(reader);
        if (read > 0 && Character.isHighSurrogate((char) read)) {
            var second = reader.peek(SEQUENCE_MILLIS);
            if (second > 0 && Character.isLowSurrogate((char) second)) {
                return next(reader);
            }
        }
        return read;
    }

    /** A growable secret buffer that is cleared after the request. */
    static final class Buffer {

        char[] data = new char[64];
        private int length;

        void add(char c) {
            if (length == data.length) {
                var grown = Arrays.copyOf(data, data.length * 2);
                Arrays.fill(data, '\0');
                data = grown;
            }
            data[length++] = c;
        }

        /** Removes the last character, both units of a surrogate pair; an empty buffer stays as it is. */
        void backspace() {
            if (length == 0) {
                return;
            }
            var pair = length > 1 && Character.isSurrogatePair(data[length - 2], data[length - 1]);
            data[--length] = '\0';
            if (pair) {
                data[--length] = '\0';
            }
        }

        int length() {
            return length;
        }

        char[] take() {
            var secret = Arrays.copyOf(data, length);
            clear();
            return secret;
        }

        void clear() {
            Arrays.fill(data, '\0');
            length = 0;
        }
    }

    /**
     * Clears a secret read by {@link #read}.
     *
     * @param secret the buffer to clear, may be {@code null}
     */
    public static void dispose(char @Nullable [] secret) {
        if (secret != null) {
            Arrays.fill(secret, '\0');
        }
    }
}
