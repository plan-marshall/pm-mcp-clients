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

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Optional;
import lombok.experimental.UtilityClass;
import org.jspecify.annotations.Nullable;

/**
 * Reads an address another program served as a web address. Such an address is handed to the
 * browser's opener and written into a terminal hyperlink, so only what a browser is meant to open
 * passes: an {@code http} or {@code https} address with a host and without a blank or a control
 * character. A file, another scheme, an option of the opener's program and a relative address
 * are no web address.
 */
@UtilityClass
public class WebAddress {

    /**
     * @param address the served address, or {@code null}
     * @return the address where it is a web address, otherwise empty
     */
    public static Optional<URI> of(@Nullable String address) {
        if (address == null || address.isEmpty() || address.chars().anyMatch(WebAddress::blankOrControl)) {
            return Optional.empty();
        }
        try {
            var uri = new URI(address);
            var scheme = uri.getScheme();
            var web = "http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme);
            var host = uri.getHost();
            return web && host != null && !host.isEmpty() ? Optional.of(uri) : Optional.empty();
        } catch (URISyntaxException _) {
            return Optional.empty();
        }
    }

    private static boolean blankOrControl(int character) {
        return Character.isWhitespace(character) || Character.isSpaceChar(character)
                            || Character.isISOControl(character);
    }
}
