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

import java.io.IOException;
import java.io.PrintWriter;
import java.util.Arrays;
import java.util.Map;
import org.jline.reader.UserInterruptException;
import org.jline.terminal.Attributes;
import org.jline.terminal.Terminal;
import org.jline.utils.NonBlockingReader;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.message.MessageCatalogue;

/**
 * Reads a secret from the terminal with the echo off, character by character, into a {@code char[]}
 * that the caller clears after the request (04-console.adoc#line-editor). It never goes through
 * {@code LineReader.readLine}, whose result is a {@code String} that cannot be cleared and whose
 * history must never see a secret; nothing of what is typed is echoed, no mask and no length is
 * shown, and the buffer is filled with {@code '\0'} when the secret is discarded.
 */
public final class SecretReader {

    private static final int CTRL_C = 3;
    private static final int BACKSPACE = 8;
    private static final int DELETE = 127;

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
        return readAt(MessageCatalogue.format(locale, "operator.credentials.secret_prompt", Map.of()), terminal, out);
    }

    /**
     * Reads a secret with the echo off at a prompt of the caller, which names the value it asks for.
     *
     * @param prompt   the prompt, written as it stands
     * @param terminal the terminal the secret is read from
     * @param out      the writer the prompt is written to
     * @return the secret as {@link #read(Terminal, PrintWriter, String)} returns it, or {@code null}
     *         when the input ended before a newline
     * @throws IOException            if the terminal cannot be read
     * @throws UserInterruptException if the operator presses {@code Ctrl+C} while typing
     */
    public static char @Nullable [] readAt(String prompt, Terminal terminal, PrintWriter out) throws IOException {
        var buffer = new Buffer();
        var originalAttributes = terminal.enterRawMode();
        boolean completed;
        try {
            // A terminal that keeps ISIG turns Ctrl+C into a signal that ends the JVM before this
            // finally restores the echo: the interrupt is read as a key here, as
            // FindCommand.readField does. The current attributes are the raw ones, so the flag
            // changes what the raw mode left.
            var raw = terminal.getAttributes();
            raw.setLocalFlag(Attributes.LocalFlag.ISIG, false);
            terminal.setAttributes(raw);
            // Only now: what is typed or pasted as soon as the prompt stands must not be echoed.
            out.print(prompt);
            out.flush();
            completed = readInto(terminal.reader(), buffer);
        } catch (UserInterruptException | IOException e) {
            buffer.clear();
            throw e;
        } finally {
            terminal.setAttributes(originalAttributes);
        }
        out.println();
        out.flush();
        return completed ? buffer.take() : null;
    }

    /**
     * Fills the buffer from the reader and clears the buffer when the read fails.
     *
     * @param reader the reader
     * @param buffer the buffer to fill
     * @return {@code true} when a newline ended the secret, {@code false} when the input ended first
     * @throws IOException on transport failure
     */
    static boolean readInto(NonBlockingReader reader, Buffer buffer) throws IOException {
        try {
            return fill(reader, buffer);
        } catch (IOException e) {
            buffer.clear();
            throw e;
        }
    }

    private static boolean fill(NonBlockingReader reader, Buffer buffer)
                        throws IOException {
        while (true) {
            int c = reader.read();
            if (c < 0) {
                // The end of input before a newline is a cancel: a half-typed secret is not submitted.
                buffer.clear();
                return false;
            }
            if (c == '\r' || c == '\n') {
                return true;
            } else if (c == CTRL_C) {
                throw new UserInterruptException("secret entry cancelled");
            } else if ((c == BACKSPACE || c == DELETE) && buffer.length() > 0) {
                buffer.backspace();
            } else if (c >= 32) {
                buffer.add((char) c);
            }
        }
    }

    /** A growable secret buffer that is cleared after the request. */
    static final class Buffer {

        private char[] data = new char[64];
        private int length;

        void add(char c) {
            if (length == data.length) {
                data = Arrays.copyOf(data, data.length * 2);
            }
            data[length++] = c;
        }

        void backspace() {
            data[--length] = '\0';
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
