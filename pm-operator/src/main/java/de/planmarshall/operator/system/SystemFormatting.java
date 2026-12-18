/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator.system;

import java.util.Locale;

/**
 * The figures of the system view, formatted once for the printed view
 * ({@code SystemCommand}) and the full-screen view ({@link SystemLevel}).
 *
 * <p>The byte and token figures are the ones {@code doc/design/terminal-client/25-system.adoc#print}
 * shows; the unit abbreviations are symbols and read the same in every language.
 */
public final class SystemFormatting {

    private SystemFormatting() {
    }

    /**
     * @param bytes a size in bytes
     * @return the size with its largest unit, in English
     */
    public static String bytes(long bytes) {
        return bytes("en", bytes);
    }

    /**
     * @param locale the interface locale, whose decimal mark the one-decimal gigabyte figure uses
     * @param bytes  a size in bytes
     * @return the size with its largest unit
     */
    public static String bytes(String locale, long bytes) {
        var language = locale != null && locale.toLowerCase(Locale.ROOT).startsWith("de")
                            ? Locale.GERMAN
                            : Locale.ROOT;
        if (bytes < 1024L) {
            return bytes + " B";
        }
        double kb = bytes / 1024.0;
        if (kb < 1024.0) {
            return Math.round(kb) + " KB";
        }
        double mb = kb / 1024.0;
        if (mb < 1024.0) {
            return Math.round(mb) + " MB";
        }
        double gb = mb / 1024.0;
        if (gb >= 10.0) {
            return Math.round(gb) + " GB";
        }
        double rounded = Math.round(gb * 10.0) / 10.0;
        if (rounded == Math.floor(rounded)) {
            return (long) rounded + " GB";
        }
        return String.format(language, "%.1f GB", rounded);
    }
}
