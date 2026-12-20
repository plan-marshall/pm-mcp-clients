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

import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.jline.reader.Candidate;
import org.jline.reader.CompletingParsedLine;
import org.jline.reader.LineReader;
import org.jline.reader.impl.CompletionMatcherImpl;

/**
 * The console's completion matcher: JLine's own typo matching, with the typed word itself left out
 * of the menu, so a mistyped verb offers only the verbs the catalogue holds.
 */
final class ConsoleCompletionMatcher extends CompletionMatcherImpl {

    private String word = "";

    @Override
    public void compile(Map<LineReader.Option, Boolean> options, boolean prefix, CompletingParsedLine line,
                        boolean caseInsensitive, int errors, String originalGroupName) {
        this.word = line != null && line.word() != null ? line.word() : "";
        super.compile(options, prefix, line, caseInsensitive, errors, originalGroupName);
    }

    @Override
    public List<Candidate> matches(List<Candidate> candidates) {
        Objects.requireNonNull(candidates, "candidates");
        return super.matches(candidates).stream()
                            .filter(candidate -> candidate.complete() || !word.equals(candidate.value()))
                            .toList();
    }
}
