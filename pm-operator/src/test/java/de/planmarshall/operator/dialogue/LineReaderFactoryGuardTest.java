/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The guard of the one factory of line readers: a test that fails when a main source other than
 * {@link LineReaders} names JLine's builder, because a reader built beside the factory drops every
 * backslash and expands {@code !!} (PLAN-UI3-15, deliverable 8).
 */
@DisplayName("line reader factory guard")
class LineReaderFactoryGuardTest {

    /** The classes of JLine only the factory may name. */
    private static final String BUILDER = "LineReader" + "Builder";
    private static final String EDITOR = "LineReader" + "Impl";

    /** The factory, where the builder is called. */
    private static final String FACTORY = "LineReaders.java";

    @Test
    @DisplayName("no main source but the factory builds a line reader")
    void onlyTheFactoryBuildsAReader() throws Exception {
        var violations = new ArrayList<String>();
        for (var source : sources()) {
            violations.addAll(scan(Files.readString(source, StandardCharsets.UTF_8),
                                source.getFileName().toString()));
        }

        assertTrue(violations.isEmpty(),
                            () -> "line readers are built by LineReaders only:\n" + String.join("\n", violations));
    }

    @Test
    @DisplayName("the guard fails on a planted builder call and passes on the factory")
    void failsOnAPlantedCall() {
        var planted = "class S {\n  Object r = " + BUILDER + ".builder().build();\n}";

        assertEquals(List.of("Sample.java:2"), scan(planted, "Sample.java"));
        assertEquals(List.of("Sample.java:1"), scan("Object r = new " + EDITOR + "(terminal);", "Sample.java"));
        assertEquals(List.of(), scan(planted, FACTORY));
    }

    private static List<String> scan(String text, String name) {
        if (FACTORY.equals(name)) {
            return List.of();
        }
        var violations = new ArrayList<String>();
        var lines = text.split("\n", -1);
        for (int index = 0; index < lines.length; index++) {
            if (lines[index].contains(BUILDER) || lines[index].contains(EDITOR)) {
                violations.add(name + ":" + (index + 1));
            }
        }
        return violations;
    }

    private static List<Path> sources() throws IOException {
        var directory = Path.of("src", "main", "java", "de", "planmarshall", "operator");
        if (!Files.isDirectory(directory)) {
            directory = Path.of("pm-operator", "src", "main", "java", "de", "planmarshall", "operator");
        }
        assertTrue(Files.isDirectory(directory), "the operator sources must be found from " + Path.of("").toAbsolutePath());
        try (Stream<Path> files = Files.walk(directory)) {
            return files.filter(Files::isRegularFile)
                                .filter(path -> path.getFileName().toString().endsWith(".java"))
                                .sorted()
                                .toList();
        }
    }
}
