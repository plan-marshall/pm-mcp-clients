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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystemNotFoundException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Guards the hygiene rules of the test tree that no compiler enforces, so a regression is a red
 * build instead of a review note:
 * <ul>
 * <li>No test source imports {@code org.hamcrest}. The root POM keeps the artefact in
 * {@code bannedDependencies} because Awaitility brings it transitively; the guard bans the import,
 * not the jar.</li>
 * <li>No test reads a documentation file. ADR {@code 002-tests-read-no-documentation} states that a
 * test reads the {@code src/} of a module and never a file below {@code doc/}; this guard also forbids
 * reading any {@code *.adoc} file. The rule keys on a file-API call ({@code Path.of},
 * {@code Paths.get}, {@code .resolve(}, {@code Files.read*}, {@code Files.lines},
 * {@code Files.newBufferedReader}, {@code Files.newInputStream}, {@code Files.walk},
 * {@code Files.list}, {@code new File}, {@code new FileReader}, {@code new Scanner},
 * {@code getPath(}, {@code getResource*}) whose arguments name a path segment {@code doc} or end
 * {@code .adoc}, because a bare mention of a {@code doc/} path is contract data in many tests and a
 * literal such as {@code javadoc/} is not the {@code doc} directory.</li>
 * <li>Every class carrying {@code @EnableTestLogger} also carries {@code @ResourceLock} on the shared
 * JUL root logger. The logger installs a JUL handler and the modules run test classes concurrently, so
 * two logging classes need a lock on the same resource for the assertions to stay deterministic.</li>
 * <li>A module whose main tree marks at least one package {@code @NullMarked} is a JSpecify module,
 * and in it every {@code package-info.java} carries the marker and every package that holds a class
 * has one. A module that marks no package is not a JSpecify module and passes.</li>
 * </ul>
 * <p>
 * The scan reads {@code src/test/java} text and the main {@code package-info.java} files, which ADR
 * 002 allows. It finds the repository root from
 * the code source of this class, so it needs no system property and no copy of a sibling tree: a full
 * checkout holds the test sources of every module and a conforming build scans them all from this one
 * test. The module list comes from the root POM's {@code <module>} declarations, never a copy. The
 * file-and-line rules name both; the package rule names the file. The fixtures below
 * {@code pm-api/src/test/resources/guard} prove that a rule trips on a positive control and stays
 * silent on a mention in a comment, on a string that is not a file-API argument, and on a text-block
 * example.
 */
@DisplayName("test-source rules of the repository")
class TestSourceRulesTest {

    /** The aggregator checkout, resolved from the compiled location of this class. */
    private static final Path REPOSITORY = repositoryRoot();

    /** Where the positive and negative controls of the rules live, relative to the module. */
    private static final String FIXTURES = "pm-api/src/test/resources/guard";

    /** The resource key both logging classes lock: the JUL root logger. */
    private static final String SHARED_LOGGER_LOCK = "jul-root-logger";

    /** The package marker that makes a module a JSpecify module. */
    private static final Pattern NULL_MARKED =
            Pattern.compile("@\\s*(?:\\w+\\s*\\.\\s*)*NullMarked\\b");

    /** The declaration modifiers a type may carry between its annotations and its keyword. */
    private static final Set<String> DECLARATION_MODIFIERS = Set.of("public", "protected", "private", "final",
            "abstract", "static", "sealed", "non-sealed", "strictfp");

    @Test
    @DisplayName("the scan reaches the test sources of every module the root POM declares")
    void scanReachesEveryModule() throws Exception {
        var expected = moduleTestRoots();
        var discovered = discoveredTestRoots();
        var names = testSources().stream().map(path -> path.getFileName().toString()).toList();

        assertEquals(expected, discovered, "the scan discovers every module's src/test/java, and no other");
        assertTrue(names.contains("HarnessIsolationArchTest.java"), "the scan reaches pm-api's test sources");
    }

    @Nested
    @DisplayName("no test source imports org.hamcrest")
    class HamcrestImports {

        @Test
        @DisplayName("the tree is clean")
        void treeIsClean() throws Exception {
            assertEquals(List.of(), violationsInTree(TestSourceRulesTest::hamcrestImports),
                    "a test source imports org.hamcrest");
        }

        @Test
        @DisplayName("the control import is found at its line")
        void controlImportIsFound() throws Exception {
            var violations = violationsInFixture(TestSourceRulesTest::hamcrestImports, "hamcrest-import.txt");

            assertEquals(1, violations.size(), () -> "the control's import must trip the rule: " + violations);
            assertEquals(3, violations.getFirst().line(), "the import sits on line 3 of the control");
        }

        @Test
        @DisplayName("an import wrapped over two lines is found at its first line")
        void wrappedImportIsFound() throws Exception {
            var violations = violationsInFixture(TestSourceRulesTest::hamcrestImports, "hamcrest-wrapped.txt");

            assertEquals(1, violations.size(), () -> "a wrapped import must trip the rule: " + violations);
            assertEquals(3, violations.getFirst().line(), "the wrapped import starts on line 3 of the control");
        }

        @Test
        @DisplayName("a mention in a comment or a text block is ignored")
        void mentionInCommentIsIgnored() throws Exception {
            assertEquals(List.of(),
                    violationsInFixture(TestSourceRulesTest::hamcrestImports, "mentions-only.txt"),
                    "a comment or a text block that names org.hamcrest is not an import");
        }
    }

    @Nested
    @DisplayName("no test reads a documentation file")
    class DocumentationReads {

        @Test
        @DisplayName("the tree is clean")
        void treeIsClean() throws Exception {
            assertEquals(List.of(), violationsInTree(TestSourceRulesTest::documentationReads),
                    "a test reads a file below doc/ or an *.adoc file");
        }

        @Test
        @DisplayName("the control read is found at its line")
        void controlReadIsFound() throws Exception {
            var violations = violationsInFixture(TestSourceRulesTest::documentationReads, "doc-read.txt");

            assertEquals(1, violations.size(), () -> "the control's doc read must trip the rule: " + violations);
            assertEquals(9, violations.getFirst().line(), "the file-API call sits on line 9 of the control");
        }

        @Test
        @DisplayName("a read of a split path is found at its line")
        void splitPathIsFound() throws Exception {
            var violations = violationsInFixture(TestSourceRulesTest::documentationReads, "doc-read-split.txt");

            assertEquals(1, violations.size(), () -> "a split doc path must trip the rule: " + violations);
            assertEquals(9, violations.getFirst().line(), "the split read sits on line 9 of the control");
        }

        @Test
        @DisplayName("a doc path at rest, a comment and a text-block example are ignored")
        void dataAndCommentAreIgnored() throws Exception {
            assertEquals(List.of(),
                    violationsInFixture(TestSourceRulesTest::documentationReads, "mentions-only.txt"),
                    "a doc path that is not a file-API argument is data, not a read");
        }

        @Test
        @DisplayName("a split Path.of whose segment is doc is found")
        void splitPathSegmentIsFound() throws Exception {
            var violations = violationsInFixture(TestSourceRulesTest::documentationReads,
                    "doc-read-pathof-split.txt");

            assertEquals(1, violations.size(), () -> "a split doc path must trip the rule: " + violations);
            assertTrue(violations.getFirst().detail().contains("Path.of"),
                    violations.getFirst().detail());
        }

        @Test
        @DisplayName("a split Paths.get whose segment is doc is found")
        void pathsGetSegmentIsFound() throws Exception {
            var violations = violationsInFixture(TestSourceRulesTest::documentationReads,
                    "doc-read-paths-get-split.txt");

            assertEquals(1, violations.size(), () -> "a split Paths.get doc path must trip the rule: " + violations);
            assertTrue(violations.getFirst().detail().contains("Paths.get"), violations.getFirst().detail());
        }

        @Test
        @DisplayName("a Files.lines read is found")
        void filesLinesIsFound() throws Exception {
            var violations = violationsInFixture(TestSourceRulesTest::documentationReads, "doc-read-files-lines.txt");

            assertEquals(1, violations.size(), () -> "a Files.lines doc read must trip the rule: " + violations);
            assertTrue(violations.getFirst().detail().contains("Files.lines"), violations.getFirst().detail());
        }

        @Test
        @DisplayName("a Files.newBufferedReader read is found")
        void newBufferedReaderIsFound() throws Exception {
            var violations = violationsInFixture(TestSourceRulesTest::documentationReads,
                    "doc-read-new-buffered-reader.txt");

            assertEquals(1, violations.size(), () -> "a buffered doc read must trip the rule: " + violations);
            assertTrue(violations.getFirst().detail().contains("Files.newBufferedReader"),
                    violations.getFirst().detail());
        }

        @Test
        @DisplayName("a javadoc or adoc segment is not a doc read")
        void similarSegmentIsIgnored() throws Exception {
            assertEquals(List.of(),
                    violationsInFixture(TestSourceRulesTest::documentationReads, "doc-read-javadoc.txt"),
                    "a literal whose segment is javadoc or adoc does not name the doc directory");
        }

        @Test
        @DisplayName("a .resolve doc read is found")
        void resolveReadIsFound() throws Exception {
            var violations = violationsInFixture(TestSourceRulesTest::documentationReads, "doc-read-resolve.txt");

            assertEquals(1, violations.size(), () -> "a .resolve doc read must trip the rule: " + violations);
            assertTrue(violations.getFirst().detail().contains(".resolve("), violations.getFirst().detail());
        }

        @Test
        @DisplayName("a Files.newInputStream doc read is found")
        void newInputStreamReadIsFound() throws Exception {
            var violations = violationsInFixture(TestSourceRulesTest::documentationReads,
                    "doc-read-new-input-stream.txt");

            assertEquals(1, violations.size(),
                    () -> "a Files.newInputStream doc read must trip the rule: " + violations);
            assertTrue(violations.getFirst().detail().contains("Files.newInputStream"),
                    violations.getFirst().detail());
        }

        @Test
        @DisplayName("a Files.walk doc read is found")
        void filesWalkReadIsFound() throws Exception {
            var violations = violationsInFixture(TestSourceRulesTest::documentationReads, "doc-read-files-walk.txt");

            assertEquals(1, violations.size(), () -> "a Files.walk doc read must trip the rule: " + violations);
            assertTrue(violations.getFirst().detail().contains("Files.walk"), violations.getFirst().detail());
        }

        @Test
        @DisplayName("a Files.list doc read is found")
        void filesListReadIsFound() throws Exception {
            var violations = violationsInFixture(TestSourceRulesTest::documentationReads, "doc-read-files-list.txt");

            assertEquals(1, violations.size(), () -> "a Files.list doc read must trip the rule: " + violations);
            assertTrue(violations.getFirst().detail().contains("Files.list"), violations.getFirst().detail());
        }

        @Test
        @DisplayName("a new FileReader doc read is found")
        void fileReaderReadIsFound() throws Exception {
            var violations = violationsInFixture(TestSourceRulesTest::documentationReads,
                    "doc-read-file-reader.txt");

            assertEquals(1, violations.size(),
                    () -> "a new FileReader doc read must trip the rule: " + violations);
            assertTrue(violations.getFirst().detail().contains("new FileReader"), violations.getFirst().detail());
        }

        @Test
        @DisplayName("a new Scanner doc read is found")
        void scannerReadIsFound() throws Exception {
            var violations = violationsInFixture(TestSourceRulesTest::documentationReads, "doc-read-scanner.txt");

            assertEquals(1, violations.size(), () -> "a new Scanner doc read must trip the rule: " + violations);
            assertTrue(violations.getFirst().detail().contains("new Scanner"), violations.getFirst().detail());
        }

        @Test
        @DisplayName("a getPath doc read is found")
        void getPathReadIsFound() throws Exception {
            var violations = violationsInFixture(TestSourceRulesTest::documentationReads, "doc-read-get-path.txt");

            assertEquals(1, violations.size(), () -> "a getPath doc read must trip the rule: " + violations);
            assertTrue(violations.getFirst().detail().contains("getPath("), violations.getFirst().detail());
        }

        @ParameterizedTest(name = "{0} with javadoc or adoc segment stays silent")
        @MethodSource("docReadJavadocFixtures")
        @DisplayName("a javadoc or adoc segment in any added form stays silent")
        void addedFormsSimilarSegmentIsIgnored(String fixture) throws Exception {
            assertEquals(List.of(),
                    violationsInFixture(TestSourceRulesTest::documentationReads, fixture),
                    "a literal whose segment is javadoc or adoc does not name the doc directory");
        }

        /** Discovers every {@code doc-read-*-javadoc.txt} negative control under the fixture directory. */
        static Stream<String> docReadJavadocFixtures() throws IOException {
            var dir = REPOSITORY.resolve(FIXTURES);
            final List<String> fixtures;
            try (var entries = Files.list(dir)) {
                fixtures = entries
                        .filter(Files::isRegularFile)
                        .map(path -> path.getFileName().toString())
                        .filter(name -> name.startsWith("doc-read-") && name.endsWith("-javadoc.txt"))
                        .sorted()
                        .toList();
            }
            if (fixtures.isEmpty()) {
                throw new IllegalStateException("no doc-read-*-javadoc.txt fixtures under " + dir);
            }
            return fixtures.stream();
        }
    }

    @Nested
    @DisplayName("every logging class locks the shared JUL logger")
    class LoggerLocks {

        @Test
        @DisplayName("the tree is clean")
        void treeIsClean() throws Exception {
            assertEquals(List.of(), violationsInTree(TestSourceRulesTest::unlockedLoggers),
                    "a class carries @EnableTestLogger without @ResourceLock on the shared JUL logger");
        }

        @Test
        @DisplayName("an unlocked logger class is found at its declaration")
        void missingLockIsFound() throws Exception {
            var violations = violationsInFixture(TestSourceRulesTest::unlockedLoggers, "unlocked-logger.txt");

            assertEquals(1, violations.size(), () -> "the control's logger must trip the rule: " + violations);
            assertEquals(6, violations.getFirst().line(), "the class declaration sits on line 6 of the control");
            assertEquals("UnlockedLoggingFixture", violations.getFirst().detail());
        }

        @Test
        @DisplayName("a lock on another resource is found")
        void foreignLockIsFound() throws Exception {
            var violations = violationsInFixture(TestSourceRulesTest::unlockedLoggers, "wrong-lock.txt");

            assertEquals(1, violations.size(), () -> "a foreign lock must trip the rule: " + violations);
            assertEquals(8, violations.getFirst().line(), "the class declaration sits on line 8 of the control");
            assertEquals("WrongLockFixture", violations.getFirst().detail());
        }

        @Test
        @DisplayName("a shared lock above the logger annotation is accepted")
        void lockBeforeLoggerIsAccepted() throws Exception {
            assertEquals(List.of(),
                    violationsInFixture(TestSourceRulesTest::unlockedLoggers, "locked-logger.txt"),
                    "the lock may stand above or below the logger annotation");
        }

        @Test
        @DisplayName("a logger named in a comment is ignored")
        void loggerInCommentIsIgnored() throws Exception {
            assertEquals(List.of(),
                    violationsInFixture(TestSourceRulesTest::unlockedLoggers, "mentions-only.txt"),
                    "a comment that names the logger annotation is not a logger class");
        }

        @ParameterizedTest(name = "a {0} logger class without the lock trips the rule")
        @MethodSource("declarationModifiers")
        @DisplayName("a logger class declared with any modifier without the lock is found")
        void modifierWithoutLockIsFound(String modifier) throws Exception {
            var violations = violationsInFixture(TestSourceRulesTest::unlockedLoggers,
                    "modifier-unlocked-" + modifier + ".txt");

            assertEquals(1, violations.size(),
                    () -> "the " + modifier + " logger must trip the rule: " + violations);
            assertEquals("ModifierLoggingFixture", violations.getFirst().detail());
        }

        @ParameterizedTest(name = "a {0} logger class with the lock passes")
        @MethodSource("declarationModifiers")
        @DisplayName("a logger class declared with any modifier and the lock passes")
        void modifierWithLockPasses(String modifier) throws Exception {
            assertEquals(List.of(),
                    violationsInFixture(TestSourceRulesTest::unlockedLoggers, "modifier-locked-" + modifier + ".txt"),
                    "a " + modifier + " class with the lock is clean");
        }

        /** The modifier matrix of both cases comes from the scanner's own set, never a copy. */
        static Stream<String> declarationModifiers() {
            return DECLARATION_MODIFIERS.stream().sorted();
        }

        @Test
        @DisplayName("an annotation between the modifiers does not hide the logger")
        void interleavedAnnotationIsFound() throws Exception {
            var violations = violationsInFixture(TestSourceRulesTest::unlockedLoggers,
                    "modifier-unlocked-interleaved.txt");

            assertEquals(1, violations.size(), () -> "the interleaved logger must trip the rule: " + violations);
            assertEquals("ModifierLoggingFixture", violations.getFirst().detail());
        }

        @Test
        @DisplayName("a lock annotation with whitespace before its arguments is accepted")
        void spacedLockAnnotationIsAccepted() throws Exception {
            assertEquals(List.of(),
                    violationsInFixture(TestSourceRulesTest::unlockedLoggers, "modifier-locked-whitespace.txt"),
                    "a lock with whitespace before its arguments still locks the logger");
        }

        @Test
        @DisplayName("a foreign lock with whitespace before its arguments is still found")
        void spacedForeignLockIsFound() throws Exception {
            var violations = violationsInFixture(TestSourceRulesTest::unlockedLoggers,
                    "modifier-locked-whitespace-wrong.txt");

            assertEquals(1, violations.size(),
                    () -> "a foreign lock behind whitespace must not count as the shared lock: " + violations);
            assertEquals("WrongLockWhitespaceFixture", violations.getFirst().detail());
        }
    }

    @Nested
    @DisplayName("every package of a JSpecify module carries @NullMarked")
    class NullMarkedPackages {

        @Test
        @DisplayName("the tree is clean")
        void treeIsClean() throws Exception {
            assertEquals(List.of(), nullMarkedViolationsIn(moduleMainRoots()),
                    "a package of a JSpecify module lacks @NullMarked or its package-info.java");
        }

        @Test
        @DisplayName("a module with one marked and one unmarked package trips on the unmarked one")
        void partiallyMarkedModuleTrips() throws Exception {
            var violations = nullMarkedViolationsIn(fixtureMainRoots("jspecify-partial"));

            assertEquals(1, violations.size(), () -> "the unmarked package must trip the rule: " + violations);
            assertTrue(violations.getFirst().contains("unmarked/package-info.java"), violations.getFirst());
        }

        @Test
        @DisplayName("a fully marked module passes")
        void fullyMarkedModulePasses() throws Exception {
            assertEquals(List.of(), nullMarkedViolationsIn(fixtureMainRoots("jspecify-complete")),
                    "a module whose every package is marked is clean");
        }

        @Test
        @DisplayName("a module with no marker at all passes")
        void unmarkedModulePasses() throws Exception {
            assertEquals(List.of(), nullMarkedViolationsIn(fixtureMainRoots("jspecify-absent")),
                    "a module that marks no package is not a JSpecify module");
        }

        @Test
        @DisplayName("a package that holds a class without a package-info.java trips")
        void classWithoutPackageInfoTrips() throws Exception {
            var violations = nullMarkedViolationsIn(fixtureMainRoots("jspecify-missing-info"));

            assertEquals(1, violations.size(), () -> "a class without a package-info.java must trip the rule: "
                    + violations);
            assertTrue(violations.getFirst().contains("uncovered"), violations.getFirst());
        }

        @Test
        @DisplayName("a type-level marker does not mark the package")
        void typeLevelMarkerDoesNotMarkThePackage() throws Exception {
            assertEquals(List.of(), nullMarkedViolationsIn(fixtureMainRoots("jspecify-type-marker")),
                    "a marker on a type after the package declaration does not mark the package");
        }

        @Test
        @DisplayName("whitespace inside a qualified marker still marks the package")
        void spacedQualifiedMarkerMarksThePackage() throws Exception {
            var violations = nullMarkedViolationsIn(fixtureMainRoots("jspecify-spaced-marker"));

            assertEquals(1, violations.size(),
                    () -> "a legally spaced qualified marker must still open the module: " + violations);
            assertTrue(violations.getFirst().contains("unmarked"), violations.getFirst());
        }
    }

    /**
     * Whether a {@code package-info.java} marks its package: the annotation must sit in the
     * annotation block before the {@code package} declaration. A type-level marker in the same file
     * does not mark the package.
     */
    private static boolean marksPackage(String source) {
        var code = views(source).code();
        var packageIndex = code.indexOf("package");
        var matcher = NULL_MARKED.matcher(code);
        return matcher.find() && packageIndex >= 0 && matcher.start() < packageIndex;
    }

    private static List<String> violationsInTree(Function<Views, List<Violation>> rule) throws IOException {
        var violations = new ArrayList<String>();
        for (var file : testSources()) {
            var views = views(readText(file));
            for (var violation : rule.apply(views)) {
                violations.add(REPOSITORY.relativize(file) + ":" + violation.line() + " " + violation.detail());
            }
        }
        return violations;
    }

    private static List<Violation> violationsInFixture(Function<Views, List<Violation>> rule, String fixture)
            throws IOException {
        var file = REPOSITORY.resolve(FIXTURES).resolve(fixture);
        return rule.apply(views(readText(file)));
    }

    /** The {@code src/main/java} root of one fixture module below the fixtures directory. */
    private static List<Path> fixtureMainRoots(String module) {
        return List.of(REPOSITORY.resolve(FIXTURES).resolve(module).resolve("src/main/java"));
    }

    /**
     * The null-marked rule reads whole modules, not one file: a module whose main tree marks at least
     * one package is a JSpecify module, and in it every {@code package-info.java} carries the marker
     * and every package that holds a class has one. A module with no marker at all passes, because it
     * is not a JSpecify module yet.
     */
    private static List<String> nullMarkedViolationsIn(Collection<Path> moduleMainRoots) throws IOException {
        var violations = new ArrayList<String>();
        for (var root : moduleMainRoots) {
            var packageInfos = new ArrayList<Path>();
            var packagesHoldingClasses = new LinkedHashSet<Path>();
            try (var files = Files.walk(root)) {
                for (var file : files.filter(Files::isRegularFile).toList()) {
                    var name = file.getFileName().toString();
                    if ("package-info.java".equals(name)) {
                        packageInfos.add(file);
                    } else if (name.endsWith(".java")) {
                        packagesHoldingClasses.add(file.getParent());
                    }
                }
            }
            var marked = new ArrayList<Path>();
            for (var info : packageInfos) {
                if (marksPackage(readText(info))) {
                    marked.add(info);
                }
            }
            if (marked.isEmpty()) {
                continue;
            }
            for (var info : packageInfos) {
                if (!marked.contains(info)) {
                    violations.add(REPOSITORY.relativize(info) + " lacks @NullMarked");
                }
            }
            for (var directory : packagesHoldingClasses) {
                if (!Files.isRegularFile(directory.resolve("package-info.java"))) {
                    violations.add(REPOSITORY.relativize(directory)
                            + " holds a class but has no package-info.java");
                }
            }
        }
        violations.sort(Comparator.naturalOrder());
        return violations;
    }

    /** {@code org.hamcrest} reaches a test only through an import statement, never a comment or a literal. */
    private static List<Violation> hamcrestImports(Views views) {
        var violations = new ArrayList<Violation>();
        var matcher = Pattern.compile("^[\\t ]*import\\s+(?:static\\s+)?org\\s*\\.\\s*hamcrest\\s*\\.",
                Pattern.MULTILINE).matcher(views.code());
        while (matcher.find()) {
            violations.add(new Violation(lineOf(views.code(), matcher.start()), "org.hamcrest import"));
        }
        return violations;
    }

    /**
     * A documentation read is a file-API call whose arguments include a string that names a path
     * segment {@code doc} or ends {@code .adoc}. The call, not the string, is the violation: a
     * {@code doc} path that is a contract value stays data. Matching the call on {@code code} keeps a
     * call written inside a string or a text block out of the scan; the arguments are read from
     * {@code arguments} at the same offsets.
     */
    private static List<Violation> documentationReads(Views views) {
        var byLine = new LinkedHashMap<Integer, Violation>();
        var calls = Pattern.compile("(?:\\b(?:Path\\.of|Paths\\.get"
                + "|Files\\.(?:read\\w*|lines|newBufferedReader|newInputStream|walk|list)"
                + "|new\\s+(?:File(?:Reader)?|Scanner)|getPath|getResource(?:AsStream)?)"
                + "|\\.resolve)\\s*\\(").matcher(views.code());
        while (calls.find()) {
            var open = calls.end() - 1;
            var close = matchingCloseParen(views.code(), open);
            if (close < 0) {
                continue;
            }
            var arguments = views.arguments().substring(open + 1, close);
            var literals = Pattern.compile("\"([^\"]*)\"").matcher(arguments);
            while (literals.find()) {
                if (namesDocumentation(literals.group(1))) {
                    var line = lineOf(views.code(), calls.start());
                    byLine.putIfAbsent(line, new Violation(line, calls.group().strip()));
                }
            }
        }
        return new ArrayList<>(byLine.values());
    }

    /**
     * Whether a path literal names the {@code doc} directory or an {@code .adoc} file. The match is
     * on a path segment equal to {@code doc}, so a literal such as {@code javadoc/} or {@code adoc/}
     * that merely ends in {@code doc/} is not a documentation read.
     */
    private static boolean namesDocumentation(String literal) {
        if (literal.endsWith(".adoc")) {
            return true;
        }
        for (var segment : literal.split("/", -1)) {
            if ("doc".equals(segment)) {
                return true;
            }
        }
        return false;
    }

    /**
     * A class that carries the logger annotation must carry the resource lock on the shared JUL root
     * logger, in the same annotation block, in either order. The annotation block is read backwards
     * from the type declaration, so the order of the annotations does not matter.
     */
    private static List<Violation> unlockedLoggers(Views views) {
        var violations = new ArrayList<Violation>();
        var declarations = Pattern.compile("\\b(?:class|interface|enum|record)\\s+(\\w+)")
                .matcher(views.code());
        var logger = Pattern.compile("@(?:[\\w.]+\\.)?EnableTestLogger\\b");
        var lock = Pattern.compile("@(?:[\\w.]+\\.)?ResourceLock\\s*\\(\\s*\"" + SHARED_LOGGER_LOCK + "\"\\s*\\)");
        while (declarations.find()) {
            var headerStart = annotationBlockStart(views.code(), declarations.start());
            if (headerStart >= declarations.start()) {
                continue;
            }
            var header = views.arguments().substring(headerStart, declarations.start());
            if (logger.matcher(header).find() && !lock.matcher(header).find()) {
                violations.add(new Violation(lineOf(views.code(), declarations.start()), declarations.group(1)));
            }
        }
        return violations;
    }

    /**
     * The start of the contiguous annotation-and-modifier run above a type declaration, or the
     * declaration itself when none precedes it. The scan is backward and token-shaped: it steps over
     * an argument list by matching its parentheses, then over a name to its {@code @} or over a
     * declaration modifier ({@code public}, {@code final}, …). Both are stepped over, in any order,
     * so a marked class declared with a modifier — or with an annotation between its modifiers —
     * reads like one without.
     */
    private static int annotationBlockStart(String code, int declarationStart) {
        var start = declarationStart;
        var cursor = declarationStart;
        while (cursor > 0) {
            var afterWhitespace = cursor;
            while (afterWhitespace > 0 && Character.isWhitespace(code.charAt(afterWhitespace - 1))) {
                afterWhitespace--;
            }
            if (afterWhitespace <= 0) {
                break;
            }
            var nameEnd = afterWhitespace;
            var before = afterWhitespace;
            if (code.charAt(before - 1) == ')') {
                before = matchingOpenParen(code, before - 1);
                if (before < 0) {
                    break;
                }
                while (before > 0 && Character.isWhitespace(code.charAt(before - 1))) {
                    before--;
                }
            }
            var nameStart = before;
            while (nameStart > 0 && (Character.isJavaIdentifierPart(code.charAt(nameStart - 1))
                    || code.charAt(nameStart - 1) == '.' || code.charAt(nameStart - 1) == '-')) {
                nameStart--;
            }
            if (nameStart > 0 && code.charAt(nameStart - 1) == '@') {
                start = nameStart - 1;
                cursor = start;
                continue;
            }
            if (nameEnd == before && DECLARATION_MODIFIERS.contains(code.substring(nameStart, nameEnd))) {
                cursor = nameStart;
                continue;
            }
            break;
        }
        return start;
    }

    private static int matchingOpenParen(String text, int closeIndex) {
        var depth = 0;
        for (var i = closeIndex; i >= 0; i--) {
            var c = text.charAt(i);
            if (c == ')') {
                depth++;
            } else if (c == '(') {
                depth--;
                if (depth == 0) {
                    return i;
                }
            }
        }
        return -1;
    }

    private static int matchingCloseParen(String text, int openIndex) {
        var depth = 0;
        for (var i = openIndex; i < text.length(); i++) {
            var c = text.charAt(i);
            if (c == '(') {
                depth++;
            } else if (c == ')') {
                depth--;
                if (depth == 0) {
                    return i;
                }
            }
        }
        return -1;
    }

    /**
     * Two length-preserving views of a source file: {@code arguments} keeps normal string literals,
     * {@code code} masks them. Both mask comments and text blocks, so a mention in a comment or a
     * text-block example never reaches a rule. Keeping the length means both views share every offset
     * and every line number.
     */
    private static Views views(String source) {
        var arguments = new StringBuilder(source.length());
        var code = new StringBuilder(source.length());
        var scan = Scan.CODE;
        for (var i = 0; i < source.length(); i++) {
            var c = source.charAt(i);
            var hasNext = i + 1 < source.length();
            var next = hasNext ? source.charAt(i + 1) : '\0';
            switch (scan) {
                case CODE -> {
                    if (c == '/' && next == '/') {
                        arguments.append("  ");
                        code.append("  ");
                        scan = Scan.LINE_COMMENT;
                        i++;
                    } else if (c == '/' && next == '*') {
                        arguments.append("  ");
                        code.append("  ");
                        scan = Scan.BLOCK_COMMENT;
                        i++;
                    } else if (c == '"' && next == '"' && i + 2 < source.length()
                            && source.charAt(i + 2) == '"') {
                        arguments.append("   ");
                        code.append("   ");
                        scan = Scan.TEXT_BLOCK;
                        i += 2;
                    } else if (c == '"') {
                        arguments.append(c);
                        code.append(' ');
                        scan = Scan.STRING;
                    } else if (c == '\'') {
                        arguments.append(' ');
                        code.append(' ');
                        scan = Scan.CHAR;
                    } else {
                        arguments.append(c);
                        code.append(c);
                    }
                }
                case LINE_COMMENT -> {
                    if (c == '\n') {
                        arguments.append(c);
                        code.append(c);
                        scan = Scan.CODE;
                    } else {
                        arguments.append(' ');
                        code.append(' ');
                    }
                }
                case BLOCK_COMMENT -> {
                    if (c == '*' && next == '/') {
                        arguments.append("  ");
                        code.append("  ");
                        scan = Scan.CODE;
                        i++;
                    } else {
                        var masked = c == '\n' ? '\n' : ' ';
                        arguments.append(masked);
                        code.append(masked);
                    }
                }
                case STRING -> {
                    arguments.append(c);
                    code.append(c == '\n' ? '\n' : ' ');
                    if (c == '\\' && hasNext) {
                        arguments.append(source.charAt(++i));
                        code.append(' ');
                    } else if (c == '"') {
                        scan = Scan.CODE;
                    }
                }
                case CHAR -> {
                    var masked = c == '\n' ? '\n' : ' ';
                    arguments.append(masked);
                    code.append(masked);
                    if (c == '\\' && hasNext) {
                        var escaped = source.charAt(++i);
                        arguments.append(escaped == '\n' ? '\n' : ' ');
                        code.append(' ');
                    } else if (c == '\'') {
                        scan = Scan.CODE;
                    }
                }
                case TEXT_BLOCK -> {
                    if (c == '"' && next == '"' && i + 2 < source.length() && source.charAt(i + 2) == '"') {
                        arguments.append("   ");
                        code.append("   ");
                        scan = Scan.CODE;
                        i += 2;
                    } else {
                        var masked = c == '\n' ? '\n' : ' ';
                        arguments.append(masked);
                        code.append(masked);
                    }
                }
            }
        }
        return new Views(arguments.toString(), code.toString());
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
        for (var tests : discoveredTestRoots()) {
            try (var files = Files.walk(tests)) {
                files.filter(path -> path.getFileName().toString().endsWith(".java")).forEach(sources::add);
            }
        }
        sources.sort(Comparator.comparing(Path::toString));
        return sources;
    }

    /** The {@code src/test/java} roots of the modules the root POM declares. */
    private static Set<Path> moduleTestRoots() throws IOException {
        var modules = new LinkedHashSet<Path>();
        var pom = Files.readString(REPOSITORY.resolve("pom.xml"), StandardCharsets.UTF_8);
        var matcher = Pattern.compile("<module>\\s*([^<\\s]+)\\s*</module>").matcher(pom);
        while (matcher.find()) {
            var tests = REPOSITORY.resolve(matcher.group(1)).resolve("src/test/java");
            if (Files.isDirectory(tests)) {
                modules.add(tests);
            }
        }
        return modules;
    }

    /** The {@code src/main/java} roots of the modules the root POM declares. */
    private static Set<Path> moduleMainRoots() throws IOException {
        var modules = new LinkedHashSet<Path>();
        var pom = Files.readString(REPOSITORY.resolve("pom.xml"), StandardCharsets.UTF_8);
        var matcher = Pattern.compile("<module>\\s*([^<\\s]+)\\s*</module>").matcher(pom);
        while (matcher.find()) {
            var main = REPOSITORY.resolve(matcher.group(1)).resolve("src/main/java");
            if (Files.isDirectory(main)) {
                modules.add(main);
            }
        }
        return modules;
    }

    /** The {@code src/test/java} roots actually found under the repository root. */
    private static Set<Path> discoveredTestRoots() throws IOException {
        var roots = new LinkedHashSet<Path>();
        try (var children = Files.list(REPOSITORY)) {
            for (var child : children.filter(Files::isDirectory).toList()) {
                var tests = child.resolve("src/test/java");
                if (Files.isDirectory(tests)) {
                    roots.add(tests);
                }
            }
        }
        return roots;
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

    /** The comment and literal scanner's states. */
    private enum Scan {
        CODE, LINE_COMMENT, BLOCK_COMMENT, STRING, CHAR, TEXT_BLOCK
    }

    /** Two length-preserving views of one source file: literals kept, and literals masked. */
    private record Views(String arguments, String code) {
    }

    /** One violation of a rule: the line it sits on and what the scan saw there. */
    private record Violation(int line, String detail) {
    }
}
