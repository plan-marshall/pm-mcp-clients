/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator.tui;

import java.util.Objects;
import org.jspecify.annotations.Nullable;

import de.planmarshall.operator.WebAddress;

/**
 * A word of a line that leads to a web address: the number of a pull request. The terminal shows it as a
 * hyperlink (OSC 8) where it takes one; a line never carries the sequence itself.
 *
 * @param label the word as the line shows it
 * @param url   the web address
 */
public record TuiLink(String label, String url) {

    /**
     * @param label the word as the line shows it
     * @param url   the web address
     */
    public TuiLink {
        Objects.requireNonNull(label, "label");
        Objects.requireNonNull(url, "url");
    }

    /**
     * @param label the word as the line shows it
     * @param url   the address another program sent, or {@code null}
     * @return the link, or {@code null} where the address is no web address, because a terminal opens what
     *         a link names
     */
    public static @Nullable TuiLink of(String label, @Nullable String url) {
        return WebAddress.of(url).map(address -> new TuiLink(label, address.toString())).orElse(null);
    }
}
