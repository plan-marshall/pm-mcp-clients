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
import lombok.experimental.UtilityClass;

import de.planmarshall.api.message.MessageCatalogue;

/**
 * Names the aspects and the values of a plan's settings in the interface language, with the
 * catalogue texts the web app shows them with ({@code control.aspect.*}, {@code unit.*}). A name
 * the catalogue does not know is shown as the runtime sent it, without control sequences.
 */
@UtilityClass
class SettingNames {

    private static final String ASPECT = "control.aspect.";
    private static final String UNIT = "unit.";
    /** The aspect whose value is the name of a branch. */
    private static final String BASE = "base";

    /**
     * @param locale the interface locale
     * @param aspect the aspect's wire id, such as {@code landing} or {@code role.implement}
     * @return the aspect's name
     */
    static String aspect(String locale, String aspect) {
        int dot = aspect.indexOf('.');
        var key = ASPECT + (dot < 0 ? aspect : aspect.substring(0, dot));
        if (!MessageCatalogue.hasKey(locale, key)) {
            return OutputSafety.stripControlSequences(aspect);
        }
        return dot < 0 ? MessageCatalogue.format(locale, key, Map.of())
                            : MessageCatalogue.format(locale, key, Map.of("name",
                            OutputSafety.stripControlSequences(aspect.substring(dot + 1))));
    }

    /**
     * Names a value the settings offer. Such a value carries its group before a dot; anything else, the
     * base branch above all, is what someone typed, and it stays as it is.
     *
     * @param locale the interface locale
     * @param aspect the aspect's wire id
     * @param value  the value's wire form, such as {@code landing.pull-request}
     * @return the value's name
     */
    static String value(String locale, String aspect, String value) {
        var key = UNIT + value;
        return !BASE.equals(aspect) && value.indexOf('.') > 0 && MessageCatalogue.hasKey(locale, key)
                            ? MessageCatalogue.format(locale, key, Map.of())
                            : OutputSafety.stripControlSequences(value);
    }
}
