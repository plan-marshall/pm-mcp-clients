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

import java.util.Map;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.message.MessageCatalogue;

/**
 * The sentence of a hold's cause: the runtime serves a code of the closed cause list of each kind
 * (core's {@code Hold.Cause}), and the catalogue names it in both languages. An unknown code falls
 * back to the sentence of its kind; a legacy or test fixture's prose stays as it stands.
 */
final class HoldCauseText {

    /** The wire shape of a cause code of a closed list. */
    private static final Pattern CODE = Pattern.compile("[a-z][a-z0-9_]*");

    private static final String CAUSE_PREFIX = "control.hold.cause.";

    private HoldCauseText() {
    }

    /**
     * @param locale the interface locale
     * @param kind   the hold's kind
     * @param cause  the cause as the runtime served it
     * @return the sentence to show
     */
    static String text(String locale, @Nullable String kind, @Nullable String cause) {
        var k = kind == null ? "" : kind;
        var c = cause == null ? "" : cause;
        if (!k.isEmpty() && !c.isEmpty()) {
            var key = CAUSE_PREFIX + k + "." + c;
            if (MessageCatalogue.hasKey(locale, key)) {
                return MessageCatalogue.format(locale, key, Map.of());
            }
        }
        if (!k.isEmpty() && (c.isEmpty() || CODE.matcher(c).matches())) {
            var kindKey = CAUSE_PREFIX + k;
            if (MessageCatalogue.hasKey(locale, kindKey)) {
                return MessageCatalogue.format(locale, kindKey, Map.of());
            }
        }
        return OutputSafety.stripControlSequences(cause == null ? "" : cause);
    }
}
