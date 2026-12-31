/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator.reports;

/**
 * The subject cell of a report's row, shared by the printed report list and the reports view so the
 * two say the same thing: the row's own cell names the plan, so the subject goes without that name
 * ({@code reports.adoc#list}).
 */
public final class ReportSubjects {

    private ReportSubjects() {
    }

    /**
     * The subject of a row without the name the row's own name cell already shows before it, and
     * beginning with a capital as the drawn row does. A subject that does not begin with the name,
     * or that is the name alone, stays as it is.
     *
     * @param subject the report's subject, safe to print
     * @param name    the name the row shows in its name cell
     * @return the subject, the name said once
     */
    public static String withoutName(String subject, String name) {
        var repeated = name + " ";
        if (!subject.startsWith(repeated) || subject.length() == repeated.length()) {
            return subject;
        }
        // What is left begins the cell, so it begins with a capital as the drawn row does.
        var rest = subject.substring(repeated.length());
        int first = rest.codePointAt(0);
        return new StringBuilder().appendCodePoint(Character.toUpperCase(first))
                            .append(rest, Character.charCount(first), rest.length()).toString();
    }
}
