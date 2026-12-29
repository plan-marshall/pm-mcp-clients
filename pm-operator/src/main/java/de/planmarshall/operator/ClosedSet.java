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

import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;

import de.planmarshall.api.decomposition.InstructAction;
import de.planmarshall.api.onboarding.ConsentKind;
import de.planmarshall.api.onboarding.DocumentsMode;

import picocli.CommandLine.ITypeConverter;
import picocli.CommandLine.TypeConversionException;

/**
 * The values of an option or a parameter that takes one of a fixed list. One class is the converter
 * and the completion candidates of its option, so the parser refuses any other word as a usage error
 * when it reads the line, and the completion script offers the list
 * ({@code 01-cli-and-installer.adoc}: the script "completes verbs, options and fixed values"). The
 * values are words of the command line, the same in every language; a value is taken in any case and
 * handed on in lower case.
 */
abstract class ClosedSet implements ITypeConverter<String>, Iterable<String> {

    private final List<String> values;

    ClosedSet(String... values) {
        this.values = List.of(values);
    }

    @Override
    public String convert(String value) {
        var word = value.trim().toLowerCase(Locale.ROOT);
        if (!values.contains(word)) {
            // The handler words the refusal from the candidates; this text is never printed.
            throw new TypeConversionException(String.join(", ", values));
        }
        return word;
    }

    @Override
    public Iterator<String> iterator() {
        return values.iterator();
    }

    /** {@code --by} of {@code status} and {@code plans}. */
    static final class Grouping extends ClosedSet {
        Grouping() {
            super("plan", "epic");
        }
    }

    /** {@code --window} of {@code system}. */
    static final class Window extends ClosedSet {
        Window() {
            super("hour", "today", "7d");
        }
    }

    /** {@code --by} of {@code system}. */
    static final class Breakdown extends ClosedSet {
        Breakdown() {
            super("model", "role");
        }
    }

    /** {@code --mode} of {@code config documents}. */
    static final class DocumentsModes extends ClosedSet {
        DocumentsModes() {
            super(Arrays.stream(DocumentsMode.values()).map(DocumentsMode::wireValue).toArray(String[]::new));
        }
    }

    /** The store of {@code credentials migrate} and of {@code config credentials --store}. */
    static final class Stores extends ClosedSet {
        Stores() {
            super("os", "file");
        }
    }

    /** {@code --action} of {@code epic instruct}. */
    static final class InstructActions extends ClosedSet {
        InstructActions() {
            super(Arrays.stream(InstructAction.values()).map(InstructAction::wireValue).toArray(String[]::new));
        }
    }

    /** {@code --action} of {@code answer}: what a decision and a waiver offer between them. */
    static final class AnswerActions extends ClosedSet {
        AnswerActions() {
            super("answer", "later", "withdraw", "waive", "decline");
        }
    }

    /** The shell of {@code completion}. */
    static final class Shells extends ClosedSet {
        Shells() {
            super("bash", "zsh");
        }
    }

    /** The action of {@code catalogue}. */
    static final class CatalogueActions extends ClosedSet {
        CatalogueActions() {
            super("show", "set", "unset", "enable", "disable");
        }
    }

    /** The switch of {@code epic auto}. */
    static final class OnOff extends ClosedSet {
        OnOff() {
            super("on", "off");
        }
    }

    /** {@code --withdraw} of {@code config consents}. */
    static final class ConsentKinds extends ClosedSet {
        ConsentKinds() {
            super(Arrays.stream(ConsentKind.values()).map(ConsentKind::wireValue).toArray(String[]::new));
        }
    }
}
