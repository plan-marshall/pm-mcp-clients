/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator.transcript;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Compares a rendered terminal buffer with its recorded transcript and fails with a unified diff
 * on the smallest drift. The recorded file is never rewritten during a normal run; a test that
 * wants to record a new transcript must say so with {@code -Dpm.transcript.update=true}, and the
 * changed file then shows up in the review like any other change.
 */
public final class TranscriptAssert {

    /** The system property that switches a run from comparing to recording. */
    public static final String UPDATE_PROPERTY = "pm.transcript.update";

    private static final String EXTENSION = ".transcript";

    private TranscriptAssert() {
    }

    /**
     * @param name     the transcript name below {@code src/test/resources/transcript}
     * @param rendered the rendered terminal buffer
     */
    public static void assertMatches(String name, String rendered) {
        assertMatches(name, rendered, new TranscriptNormalizer());
    }

    /**
     * @param name       the transcript name below {@code src/test/resources/transcript}
     * @param rendered   the rendered terminal buffer
     * @param normalizer the normalizer for the transient parts of the buffer
     */
    public static void assertMatches(String name, String rendered, TranscriptNormalizer normalizer) {
        assertMatches(fixture(name), rendered, normalizer, Boolean.getBoolean(UPDATE_PROPERTY));
    }

    /**
     * Compares both sides after the same normalization: a transcript recorded with exact times is
     * also what a run on the system clock is compared with, once both are without them.
     *
     * @param fixture    the recorded file
     * @param rendered   the rendered terminal buffer
     * @param normalizer the normalizer for the transient parts of the buffer
     * @param recording  whether to record the buffer; a run that records never passes, because it
     *                   compared nothing
     */
    static void assertMatches(Path fixture, String rendered, TranscriptNormalizer normalizer, boolean recording) {
        var actual = terminated(normalizer.normalize(rendered));
        if (recording) {
            write(fixture, actual);
            throw new AssertionError("recorded " + fixture.toAbsolutePath() + " and compared nothing; review the file"
                                + " and run again without -D" + UPDATE_PROPERTY);
        }
        if (!Files.exists(fixture)) {
            throw new AssertionError("no transcript recorded at " + fixture.toAbsolutePath()
                                + "; record it with -D" + UPDATE_PROPERTY + "=true and review the file");
        }
        var expected = terminated(normalizer.normalize(read(fixture)));
        if (!expected.equals(actual)) {
            var diff = UnifiedDiff.between(fixture.getFileName().toString(),
                                TranscriptNormalizer.lines(expected),
                                "rendered", TranscriptNormalizer.lines(actual));
            throw new AssertionError("the rendered terminal no longer matches " + fixture.toAbsolutePath()
                                + "; review the change and record it with -D" + UPDATE_PROPERTY + "=true:\n" + diff);
        }
    }

    private static String terminated(String text) {
        return text.endsWith("\n") ? text : text + "\n";
    }

    /**
     * @param name the transcript name below {@code src/test/resources/transcript}
     * @return the recorded file
     */
    static Path fixture(String name) {
        return moduleDirectory().resolve("src", "test", "resources", "transcript", name + EXTENSION);
    }

    /**
     * @return the module directory, found through the compiled test classes so that recording
     *         writes into the module also when the tests run from the repository root
     */
    private static Path moduleDirectory() {
        var module = moduleOfTestClasses();
        if (module != null && Files.isDirectory(module.resolve("src").resolve("test"))) {
            return module;
        }
        var working = Path.of("").toAbsolutePath();
        if (Files.isDirectory(working.resolve("src").resolve("test"))) {
            return working;
        }
        var nested = working.resolve("pm-operator");
        return Files.isDirectory(nested.resolve("src").resolve("test")) ? nested : working;
    }

    private static Path moduleOfTestClasses() {
        var domain = TranscriptAssert.class.getProtectionDomain();
        var source = domain == null ? null : domain.getCodeSource();
        if (source == null || source.getLocation() == null) {
            return null;
        }
        try {
            var classes = Path.of(source.getLocation().toURI());
            return classes.getParent() == null ? null : classes.getParent().getParent();
        } catch (URISyntaxException _) {
            return null;
        }
    }

    private static String read(Path fixture) {
        try {
            return Files.readString(fixture, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("cannot read the transcript " + fixture, e);
        }
    }

    private static void write(Path fixture, String transcript) {
        try {
            Files.createDirectories(fixture.toAbsolutePath().getParent());
            Files.writeString(fixture, transcript, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("cannot record the transcript " + fixture, e);
        }
    }
}
