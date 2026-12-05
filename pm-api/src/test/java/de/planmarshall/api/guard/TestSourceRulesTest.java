/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.guard;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystemNotFoundException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;
import java.util.regex.Pattern;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * Guards the hygiene rules of the test tree that no compiler enforces, so a regression is a red
 * build instead of a review note:
 * <ul>
 * <li>No test source imports {@code org.hamcrest}. The root POM keeps the artefact in
 * {@code bannedDependencies} because Awaitility brings it transitively; the guard bans the import,
 * not the jar.</li>
 * <li>No test reads a documentation file. ADR {@code 002-tests-read-no-documentation} states that a
 * test reads the {@code src/} of a module and never a file below {@code doc/} or an {@code *.adoc}
 * file. The rule keys on a file-API call whose argument names {@code doc/} or ends {@code .adoc},
 * because a bare mention of a {@code doc/} path is contract data in many tests.</li>
 * <li>Every class carrying {@code @EnableTestLogger} also carries {@code @ResourceLock}. The logger
 * installs a JUL handler and the modules run test classes concurrently, so two logging classes need
 * a shared lock on the JUL root logger.</li>
 * </ul>
 * <p>
 * The scan reads {@code src/test/java} text, which ADR 002 allows. It finds the repository root from
 * the code source of this class, so it needs no system property and no copy of a sibling tree: a full
 * checkout holds the test sources of every module and a conforming build scans them all from this one
 * test. Each rule names the offending file and line. The fixtures below
 * {@code pm-api/src/test/resources/guard} prove that a rule trips on a positive control and stays
 * silent on a mention in a comment and on a string that is not a file-API argument.
 */
@DisplayName("test-source rules of the repository")
class TestSourceRulesTest {

    /** The aggregator checkout, resolved from the compiled location of this class. */
    private static final Path REPOSITORY = repositoryRoot();

    /** Where the positive and negative controls of the rules live, relative to the module. */
    private static final String FIXTURES = "pm-api/src/test/resources/guard";

    @Test
    @DisplayName("the scan reaches the test sources of every Java module")
    void scanReachesEveryModule() throws IOException {
        var names = testSources().stream().map(path -> path.getFileName().toString()).toList();

        assertTrue(names.contains("HarnessIsolationArchTest.java"),
                "the scan reaches the test sources of pm-api itself: " + names.size() + " files");
        assertTrue(names.contains("ChatProposalsTest.java"),
                "the scan reaches the test sources of a sibling module: " + names.size() + " files");
        assertTrue(names.contains("NeedsOneCountTest.java"),
                "the scan reaches the test sources of a second sibling module: " + names.size() + " files");
    }

    @Nested
    @DisplayName("no test source imports org.hamcrest")
    class HamcrestImports {

        @Test
        @DisplayName("the tree is clean")
        void treeIsClean() throws IOException {
            assertEquals(List.of(), violationsInTree(TestSourceRulesTest::hamcrestImports),
                    "a test source imports org.hamcrest");
        }

        @Test
        @DisplayName("the control import is found at its line")
        void controlImportIsFound() throws IOException {
            var violations = violationsInFixture(TestSourceRulesTest::hamcrestImports, "hamcrest-import.txt");

            assertEquals(1, violations.size(), () -> "the control's import must trip the rule: " + violations);
            assertEquals(3, violations.getFirst().line(), "the import sits on line 3 of the control");
        }

        @Test
        @DisplayName("a mention in a comment is ignored")
        void mentionInCommentIsIgnored() throws IOException {
            assertEquals(List.of(),
                    violationsInFixture(TestSourceRulesTest::hamcrestImports, "mentions-only.txt"),
                    "a comment that names org.hamcrest is not an import");
        }
    }

    @Nested
    @DisplayName("no test reads a documentation file")
    class DocumentationReads {

        @Test
        @DisplayName("the tree is clean")
        void treeIsClean() throws IOException {
            assertEquals(List.of(), violationsInTree(TestSourceRulesTest::documentationReads),
                    "a test reads a file below doc/ or an *.adoc file");
        }

        @Test
        @DisplayName("the control read is found at its line")
        void controlReadIsFound() throws IOException {
            var violations = violationsInFixture(TestSourceRulesTest::documentationReads, "doc-read.txt");

            assertEquals(1, violations.size(), () -> "the control's doc read must trip the rule: " + violations);
            assertEquals(9, violations.getFirst().line(), "the file-API call sits on line 9 of the control");
        }

        @Test
        @DisplayName("a doc path at rest and a comment that names a read are ignored")
        void dataAndCommentAreIgnored() throws IOException {
            assertEquals(List.of(),
                    violationsInFixture(TestSourceRulesTest::documentationReads, "mentions-only.txt"),
                    "a doc path in a string that is not a file-API argument is data, not a read");
        }
    }

    @Nested
    @DisplayName("every logging class carries a resource lock")
    class LoggerLocks {

        @Test
        @DisplayName("the tree is clean")
        void treeIsClean() throws IOException {
            assertEquals(List.of(), violationsInTree(TestSourceRulesTest::unlockedLoggers),
                    "a class carries @EnableTestLogger without @ResourceLock");
        }

        @Test
        @DisplayName("the control class is found at its declaration")
        void controlClassIsFound() throws IOException {
            var violations = violationsInFixture(TestSourceRulesTest::unlockedLoggers, "unlocked-logger.txt");

            assertEquals(1, violations.size(), () -> "the control's logger must trip the rule: " + violations);
            assertEquals(6, violations.getFirst().line(), "the class declaration sits on line 6 of the control");
            assertEquals("UnlockedLoggingFixture", violations.getFirst().detail());
        }

        @Test
        @DisplayName("a logger named in a comment is ignored")
        void loggerInCommentIsIgnored() throws IOException {
            assertEquals(List.of(),
                    violationsInFixture(TestSourceRulesTest::unlockedLoggers, "mentions-only.txt"),
                    "a comment that names the logger annotation is not a logger class");
        }
    }

    private static List<String> violationsInTree(Function<String, List<Violation>> rule) throws IOException {
        var violations = new ArrayList<String>();
        for (var file : testSources()) {
            for (var violation : rule.apply(stripComments(readText(file)))) {
                violations.add(REPOSITORY.relativize(file) + ":" + violation.line() + " " + violation.detail());
            }
        }
        return violations;
    }

    private static List<Violation> violationsInFixture(Function<String, List<Violation>> rule, String fixture)
            throws IOException {
        var file = REPOSITORY.resolve(FIXTURES).resolve(fixture);
        return rule.apply(stripComments(readText(file)));
    }

    /** {@code org.hamcrest} reaches a test only through an import statement, never a comment. */
    private static List<Violation> hamcrestImports(String stripped) {
        var violations = new ArrayList<Violation>();
        var matcher = Pattern.compile("^[\\t ]*import[\\t ]+(?:static[\\t ]+)?org\\.hamcrest\\.[^;]+;", Pattern.MULTILINE)
                .matcher(stripped);
        while (matcher.find()) {
            violations.add(new Violation(lineOf(stripped, matcher.start()), matcher.group().strip()));
        }
        return violations;
    }

    /**
     * A documentation read is a file-API call whose first argument is a string naming {@code doc/} or
     * ending {@code .adoc}. The call, not the string, is the violation: a {@code doc/} path that is a
     * contract value stays data.
     */
    private static List<Violation> documentationReads(String stripped) {
        var violations = new ArrayList<Violation>();
        var matcher = Pattern.compile("(?:Path\\.of|Paths\\.get|Files\\.read\\w*|new\\s+File"
                + "|getResource(?:AsStream)?)\\s*\\(\\s*\"([^\"]*)\"").matcher(stripped);
        while (matcher.find()) {
            var argument = matcher.group(1);
            if (argument.contains("doc/") || argument.endsWith(".adoc")) {
                violations.add(new Violation(lineOf(stripped, matcher.start()), matcher.group().strip()));
            }
        }
        return violations;
    }

    /**
     * A class that carries the logger annotation must carry the resource lock in the same annotation
     * block, after the logger annotation and before the type declaration. The scan is line-anchored,
     * so a logger named inside a string or a comment is not a logger class.
     */
    private static List<Violation> unlockedLoggers(String stripped) {
        var violations = new ArrayList<Violation>();
        var annotations = Pattern.compile("^[\\t ]*@EnableTestLogger\\b", Pattern.MULTILINE).matcher(stripped);
        while (annotations.find()) {
            var declaration = Pattern.compile("\\b(?:class|interface|enum|record)\\s+(\\w+)").matcher(stripped);
            if (!declaration.find(annotations.end())) {
                continue;
            }
            var block = stripped.substring(annotations.start(), declaration.start());
            if (!Pattern.compile("@ResourceLock\\b").matcher(block).find()) {
                violations.add(new Violation(lineOf(stripped, declaration.start()), declaration.group(1)));
            }
        }
        return violations;
    }

    /** Removes comments while keeping every other character and every line break in place. */
    private static String stripComments(String source) {
        var out = new StringBuilder(source.length());
        var scan = Scan.CODE;
        for (var i = 0; i < source.length(); i++) {
            var c = source.charAt(i);
            var hasNext = i + 1 < source.length();
            var next = hasNext ? source.charAt(i + 1) : '\0';
            switch (scan) {
                case CODE -> {
                    if (c == '/' && next == '/') {
                        scan = Scan.LINE_COMMENT;
                        out.append("  ");
                        i++;
                    } else if (c == '/' && next == '*') {
                        scan = Scan.BLOCK_COMMENT;
                        out.append("  ");
                        i++;
                    } else if (c == '"' && next == '"' && i + 2 < source.length() && source.charAt(i + 2) == '"') {
                        scan = Scan.TEXT_BLOCK;
                        out.append("\"\"\"");
                        i += 2;
                    } else if (c == '"') {
                        scan = Scan.STRING;
                        out.append(c);
                    } else if (c == '\'') {
                        scan = Scan.CHAR;
                        out.append(c);
                    } else {
                        out.append(c);
                    }
                }
                case LINE_COMMENT -> {
                    if (c == '\n') {
                        scan = Scan.CODE;
                        out.append(c);
                    } else {
                        out.append(' ');
                    }
                }
                case BLOCK_COMMENT -> {
                    if (c == '*' && next == '/') {
                        scan = Scan.CODE;
                        out.append("  ");
                        i++;
                    } else {
                        out.append(c == '\n' ? '\n' : ' ');
                    }
                }
                case STRING -> {
                    out.append(c);
                    if (c == '\\' && hasNext) {
                        out.append(source.charAt(++i));
                    } else if (c == '"') {
                        scan = Scan.CODE;
                    }
                }
                case CHAR -> {
                    out.append(c);
                    if (c == '\\' && hasNext) {
                        out.append(source.charAt(++i));
                    } else if (c == '\'') {
                        scan = Scan.CODE;
                    }
                }
                case TEXT_BLOCK -> {
                    if (c == '"' && next == '"' && i + 2 < source.length() && source.charAt(i + 2) == '"') {
                        scan = Scan.CODE;
                        out.append("\"\"\"");
                        i += 2;
                    } else {
                        out.append(c);
                    }
                }
            }
        }
        return out.toString();
    }

    private static int lineOf(String text, int offset) {
        var line = 1;
        for (var i = 0; i < offset; i++) {
            if (text.charAt(i) == '\n') {
                line++;
            }
        }
        return line;
    }

    private static String readText(Path file) throws IOException {
        return Files.readString(file, StandardCharsets.UTF_8);
    }

    private static List<Path> testSources() throws IOException {
        var sources = new ArrayList<Path>();
        try (var modules = Files.list(REPOSITORY)) {
            for (var module : modules.filter(Files::isDirectory).toList()) {
                var tests = module.resolve("src/test/java");
                if (!Files.isDirectory(tests)) {
                    continue;
                }
                try (var files = Files.walk(tests)) {
                    files.filter(path -> path.getFileName().toString().endsWith(".java")).forEach(sources::add);
                }
            }
        }
        sources.sort(Comparator.comparing(Path::toString));
        return sources;
    }

    private static Path repositoryRoot() {
        var location = codeSourceOf(TestSourceRulesTest.class);
        for (var candidate = location; candidate != null; candidate = candidate.getParent()) {
            var pom = candidate.resolve("pom.xml");
            try {
                if (Files.isRegularFile(pom) && Files.readString(pom, StandardCharsets.UTF_8).contains("<modules>")) {
                    return candidate;
                }
            } catch (IOException e) {
                throw new IllegalStateException("cannot read the pom of " + candidate, e);
            }
        }
        throw new IllegalStateException("no aggregator pom.xml above " + location);
    }

    private static Path codeSourceOf(Class<?> type) {
        var source = type.getProtectionDomain().getCodeSource();
        if (source == null) {
            throw new IllegalStateException("the code source of " + type.getName() + " is unknown");
        }
        try {
            return Path.of(source.getLocation().toURI());
        } catch (URISyntaxException | FileSystemNotFoundException e) {
            throw new IllegalStateException("cannot resolve the location of " + type.getName(), e);
        }
    }

    /** The comment scanner's states. */
    private enum Scan {
        CODE, LINE_COMMENT, BLOCK_COMMENT, STRING, CHAR, TEXT_BLOCK
    }

    /** One violation of a rule: the line it sits on and what the scan saw there. */
    private record Violation(int line, String detail) {
    }
}
