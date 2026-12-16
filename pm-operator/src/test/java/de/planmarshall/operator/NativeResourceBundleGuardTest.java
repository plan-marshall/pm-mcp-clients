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

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Guards the native image against the next unregistered resource bundle handed to picocli.
 * GraalVM looks a {@code ListResourceBundle} subclass up at run time and fails unless the native
 * configuration registers it; a plain {@code ResourceBundle} passed as an instance is not looked
 * up. The guard scans every class under {@code pm-operator/src/main}, {@code pm-relay/src/main}
 * and {@code pm-exec/src/main} that passes a bundle to picocli ({@code resourceBundle(...)} or
 * {@code setResourceBundle(...)}), resolves the bundle class (including
 * {@code MessageCatalogue.resourceBundle} in {@code PmOperator.applyResourceBundle}), and fails
 * when a {@code ListResourceBundle} subclass is not registered in the native configuration.
 */
@DisplayName("native image resource bundle guard")
class NativeResourceBundleGuardTest {

    private static final List<String> SCANNED_MODULE_SOURCES = List.of(
                        "pm-operator/src/main/java",
                        "pm-relay/src/main/java",
                        "pm-exec/src/main/java");
    private static final List<String> ALL_MODULES = List.of(
                        "pm-api", "pm-exec", "pm-relay", "pm-operator", "pm-mock-runtime");
    private static final Pattern BUNDLE_CALL = Pattern.compile("\\.\\s*(resourceBundle|setResourceBundle)\\s*\\(");
    private static final Pattern CLASS_HEADER = Pattern.compile(
                        "\\b(?:class|record|enum|interface)\\s+([A-Za-z_$][\\w$]*)\\s*([^\\{;]*?)\\{");
    private static final Pattern EXTENDS = Pattern.compile("\\bextends\\s+([A-Za-z_$][\\w$.]*)");
    private static final Pattern NEW_EXPRESSION = Pattern.compile(
                        "new\\s+([A-Za-z_$][\\w$.]*)(?:<[^>]*>)?\\s*\\(.*", Pattern.DOTALL);

    @Test
    @DisplayName("every ResourceBundle passed to picocli is safe in the native image or registered")
    void bundlesPassedToPicocliAreNativeSafe() throws IOException {
        var root = repositoryRoot();
        var files = scannedJavaFiles(root);
        var index = new ClassIndex(root, files);
        var registered = registeredBundles(root);
        var violations = new ArrayList<String>();
        var checked = 0;
        for (var file : files) {
            var code = stripCommentsAndLiterals(Files.readString(file, StandardCharsets.UTF_8));
            var matcher = BUNDLE_CALL.matcher(code);
            while (matcher.find()) {
                var open = code.indexOf('(', matcher.start());
                var close = matchingClose(code, open);
                if (close < 0) {
                    violations.add(display(root, file) + ":" + lineNumber(code, matcher.start())
                                        + " has an unclosed resource-bundle call");
                    continue;
                }
                var argument = code.substring(open + 1, close).trim();
                if (argument.isEmpty()) {
                    // A getter such as spec.resourceBundle(), not a bundle handed to picocli.
                    continue;
                }
                var receiver = receiver(code, matcher.start());
                var location = display(root, file) + ":" + lineNumber(code, matcher.start());
                checked++;
                if ("resourceBundle".equals(matcher.group(1)) && "MessageCatalogue".equals(receiver)) {
                    var issue = factoryIssue(root);
                    if (issue != null) {
                        violations.add(location + " passes MessageCatalogue.resourceBundle: " + issue);
                    }
                    continue;
                }
                var bundleClass = resolveBundleClass(root, index, file, code, argument);
                if (bundleClass == null) {
                    violations.add(location + " passes a bundle of which the guard cannot determine the class: "
                                        + argument);
                    continue;
                }
                if (bundleClass.listResourceBundle() && !isRegistered(registered, bundleClass.name())) {
                    violations.add(location + " passes unregistered ListResourceBundle subclass "
                                        + bundleClass.name() + " to picocli");
                }
            }
        }
        assertTrue(checked > 0, "no bundle handed to picocli was found; the guard would be vacuous");
        assertTrue(violations.isEmpty(), "unregistered ListResourceBundle subclass(es) passed to picocli:\n"
                            + String.join("\n", violations));
    }

    private static Path repositoryRoot() {
        for (var current = Path.of("").toAbsolutePath(); current != null; current = current.getParent()) {
            if (Files.isDirectory(current.resolve("pm-operator/src/main/java"))
                                && Files.isRegularFile(current.resolve("pom.xml"))) {
                return current;
            }
        }
        throw new IllegalStateException("cannot locate the repository root from " + Path.of("").toAbsolutePath());
    }

    private static List<Path> scannedJavaFiles(Path root) throws IOException {
        var files = new ArrayList<Path>();
        for (var relative : SCANNED_MODULE_SOURCES) {
            var sourceRoot = root.resolve(relative);
            if (!Files.isDirectory(sourceRoot)) {
                continue;
            }
            try (Stream<Path> paths = Files.walk(sourceRoot)) {
                paths.filter(path -> path.toString().endsWith(".java")).sorted().forEach(files::add);
            }
        }
        return files;
    }

    private static BundleClass resolveBundleClass(Path root, ClassIndex index, Path file, String code,
                        String argument) throws IOException {
        var expression = argument.trim();
        if (expression.startsWith("new ")) {
            var matcher = NEW_EXPRESSION.matcher(expression);
            if (!matcher.matches()) {
                return null;
            }
            var type = simpleType(matcher.group(1));
            if ("ListResourceBundle".equals(type)) {
                return new BundleClass(type, true);
            }
            if ("ResourceBundle".equals(type)) {
                return new BundleClass(type, false);
            }
            var info = index.resolve(file, type);
            return new BundleClass(type, info != null && index.isListResourceBundle(info, new LinkedHashSet<>()));
        }
        if (expression.matches("(?s).*\\bMessageCatalogue\\s*\\.\\s*resourceBundle\\s*\\(.*")) {
            return new BundleClass("MessageCatalogue.resourceBundle", factoryIssue(root) != null);
        }
        if (expression.matches("[A-Za-z_$][\\w$]*")) {
            return resolveVariable(index, file, code, expression);
        }
        var factory = Pattern.compile("([A-Za-z_$][\\w$.]*)\\s*\\.\\s*resourceBundle\\s*\\(").matcher(expression);
        if (factory.find() && "MessageCatalogue".equals(simpleType(factory.group(1)))) {
            return new BundleClass("MessageCatalogue.resourceBundle", factoryIssue(root) != null);
        }
        return null;
    }

    private static BundleClass resolveVariable(ClassIndex index, Path file, String code, String name) {
        var declaration = Pattern.compile("\\b([A-Za-z_$][\\w$.]*(?:<[^>]*>)?)\\s+" + Pattern.quote(name) + "\\b")
                            .matcher(code);
        while (declaration.find()) {
            var type = simpleType(declaration.group(1));
            if ("var".equals(type)) {
                var initializer = Pattern.compile("\\bvar\\s+" + Pattern.quote(name) + "\\s*=\\s*([^;]+);")
                                    .matcher(code);
                if (initializer.find()) {
                    var typeMatcher = NEW_EXPRESSION.matcher(initializer.group(1).trim());
                    if (typeMatcher.matches()) {
                        var newType = simpleType(typeMatcher.group(1));
                        var info = index.resolve(file, newType);
                        return new BundleClass(newType,
                                            info != null && index.isListResourceBundle(info, new LinkedHashSet<>()));
                    }
                }
                return null;
            }
            if ("ListResourceBundle".equals(type)) {
                return new BundleClass(type, true);
            }
            if ("ResourceBundle".equals(type)) {
                // A base-typed parameter or variable carries whatever the callers pass; the call
                // sites of applyResourceBundle are scanned as bundle-producing factory calls.
                return new BundleClass(type, false);
            }
            var info = index.resolve(file, type);
            if (info != null) {
                return new BundleClass(type, index.isListResourceBundle(info, new LinkedHashSet<>()));
            }
            return null;
        }
        return null;
    }

    private static String factoryIssue(Path root) throws IOException {
        var source = root.resolve("pm-api/src/main/java/de/planmarshall/api/message/MessageCatalogue.java");
        if (!Files.isRegularFile(source)) {
            return "MessageCatalogue source is not readable";
        }
        var code = stripCommentsAndLiterals(Files.readString(source, StandardCharsets.UTF_8));
        var method = Pattern.compile("\\bResourceBundle\\s+resourceBundle\\s*\\(").matcher(code);
        if (!method.find()) {
            return "MessageCatalogue.resourceBundle is not declared";
        }
        var open = code.indexOf('(', method.start());
        var close = matchingClose(code, open);
        if (close < 0) {
            return "MessageCatalogue.resourceBundle has no balanced parameter list";
        }
        var brace = code.indexOf('{', close);
        var bodyClose = matchingBrace(code, brace);
        if (brace < 0 || bodyClose < 0) {
            return "MessageCatalogue.resourceBundle has no readable body";
        }
        var body = code.substring(brace + 1, bodyClose);
        if (body.contains("ListResourceBundle") || body.contains("ResourceBundle.getBundle(")) {
            return "its implementation looks a resource bundle up at run time";
        }
        return null;
    }

    private static Set<String> registeredBundles(Path root) throws IOException {
        var names = new LinkedHashSet<String>();
        for (var module : ALL_MODULES) {
            var nativeImageDir = root.resolve(module).resolve("src/main/resources/META-INF/native-image");
            if (Files.isDirectory(nativeImageDir)) {
                try (Stream<Path> paths = Files.walk(nativeImageDir)) {
                    var jsonFiles = paths.filter(path -> path.toString().endsWith(".json")).sorted().toList();
                    for (var json : jsonFiles) {
                        var text = Files.readString(json, StandardCharsets.UTF_8);
                        var bundles = Pattern.compile("\"bundles\"\\s*:\\s*\\[(.*?)\\]", Pattern.DOTALL).matcher(text);
                        while (bundles.find()) {
                            var entry = bundles.group(1);
                            var name = Pattern.compile("\"name\"\\s*:\\s*\"([^\"]+)\"").matcher(entry);
                            while (name.find()) {
                                names.add(name.group(1));
                            }
                        }
                    }
                }
            }
            var pom = root.resolve(module).resolve("pom.xml");
            if (Files.isRegularFile(pom)) {
                collectPomBundles(pom, names);
            }
        }
        var rootPom = root.resolve("pom.xml");
        if (Files.isRegularFile(rootPom)) {
            collectPomBundles(rootPom, names);
        }
        return names;
    }

    private static void collectPomBundles(Path pom, Set<String> names) throws IOException {
        var text = Files.readString(pom, StandardCharsets.UTF_8);
        var matcher = Pattern.compile("(?:-H:IncludeResourceBundles|--include-resource-bundles)=([\\w.$,-]+)")
                            .matcher(text);
        while (matcher.find()) {
            for (var name : matcher.group(1).split(",")) {
                if (!name.isBlank()) {
                    names.add(name.trim());
                }
            }
        }
    }

    private static boolean isRegistered(Set<String> registered, String name) {
        return registered.stream().anyMatch(entry -> entry.equals(name)
                            || entry.endsWith("." + name)
                            || entry.endsWith("$" + name));
    }

    private static String receiver(String code, int dotIndex) {
        var end = dotIndex;
        while (end > 0 && Character.isWhitespace(code.charAt(end - 1))) {
            end--;
        }
        var start = end;
        while (start > 0 && (Character.isJavaIdentifierPart(code.charAt(start - 1))
                            || code.charAt(start - 1) == '.')) {
            start--;
        }
        return code.substring(start, end);
    }

    private static String simpleType(String type) {
        var clean = type.trim();
        var generic = clean.indexOf('<');
        if (generic >= 0) {
            clean = clean.substring(0, generic);
        }
        var dot = clean.lastIndexOf('.');
        return dot >= 0 ? clean.substring(dot + 1) : clean;
    }

    private static int matchingClose(String code, int open) {
        if (open < 0) {
            return -1;
        }
        var depth = 0;
        for (var i = open; i < code.length(); i++) {
            var c = code.charAt(i);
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

    private static int matchingBrace(String code, int open) {
        if (open < 0) {
            return -1;
        }
        var depth = 0;
        for (var i = open; i < code.length(); i++) {
            var c = code.charAt(i);
            if (c == '{') {
                depth++;
            } else if (c == '}') {
                depth--;
                if (depth == 0) {
                    return i;
                }
            }
        }
        return -1;
    }

    private static int lineNumber(String code, int offset) {
        var line = 1;
        for (var i = 0; i < offset && i < code.length(); i++) {
            if (code.charAt(i) == '\n') {
                line++;
            }
        }
        return line;
    }

    private static String display(Path root, Path file) {
        return root.relativize(file).toString();
    }

    /**
     * Replaces comments and string/char literals with spaces, keeping newlines and offsets so that
     * a brace or parenthesis inside prose or text never counts as code.
     */
    private static String stripCommentsAndLiterals(String source) {
        var out = source.toCharArray();
        var i = 0;
        var n = out.length;
        while (i < n) {
            if (source.startsWith("//", i)) {
                while (i < n && source.charAt(i) != '\n') {
                    out[i++] = ' ';
                }
            } else if (source.startsWith("/*", i)) {
                out[i++] = ' ';
                out[i++] = ' ';
                while (i < n && !source.startsWith("*/", i)) {
                    if (source.charAt(i) != '\n') {
                        out[i] = ' ';
                    }
                    i++;
                }
                if (i < n) {
                    out[i++] = ' ';
                    out[i++] = ' ';
                }
            } else if (source.startsWith("\"\"\"", i)) {
                out[i++] = ' ';
                out[i++] = ' ';
                out[i++] = ' ';
                while (i < n && !source.startsWith("\"\"\"", i)) {
                    if (source.charAt(i) != '\n') {
                        out[i] = ' ';
                    }
                    i++;
                }
                for (var k = 0; k < 3 && i < n; k++) {
                    out[i++] = ' ';
                }
            } else if (source.charAt(i) == '"' || source.charAt(i) == '\'') {
                var quote = source.charAt(i);
                out[i++] = ' ';
                while (i < n) {
                    var c = source.charAt(i);
                    if (c == '\\') {
                        out[i++] = ' ';
                        if (i < n) {
                            if (source.charAt(i) != '\n') {
                                out[i] = ' ';
                            }
                            i++;
                        }
                    } else if (c == quote) {
                        out[i++] = ' ';
                        break;
                    } else {
                        if (c != '\n') {
                            out[i] = ' ';
                        }
                        i++;
                    }
                }
            } else {
                i++;
            }
        }
        return new String(out);
    }

    private record BundleClass(String name, boolean listResourceBundle) {
    }

    private record ClassInfo(String name, String superClass, Path file) {
    }

    private static final class ClassIndex {
        private final Path root;
        private final Map<Path, Map<String, ClassInfo>> byFile = new HashMap<>();
        private final Map<String, Map<String, ClassInfo>> byModule = new HashMap<>();

        ClassIndex(Path root, List<Path> files) throws IOException {
            this.root = root;
            for (var file : files) {
                var code = stripCommentsAndLiterals(Files.readString(file, StandardCharsets.UTF_8));
                var declarations = new HashMap<String, ClassInfo>();
                var module = moduleName(file);
                var moduleDeclarations = byModule.computeIfAbsent(module, key -> new HashMap<>());
                var matcher = CLASS_HEADER.matcher(code);
                while (matcher.find()) {
                    var name = matcher.group(1);
                    var header = matcher.group(2);
                    var extendsMatcher = EXTENDS.matcher(header);
                    var superClass = extendsMatcher.find() ? simpleType(extendsMatcher.group(1)) : null;
                    var info = new ClassInfo(name, superClass, file);
                    declarations.putIfAbsent(name, info);
                    moduleDeclarations.putIfAbsent(name, info);
                }
                byFile.put(file, declarations);
            }
        }

        private String moduleName(Path file) {
            return root.relativize(file).getName(0).toString();
        }

        ClassInfo resolve(Path file, String simpleName) {
            var local = byFile.get(file);
            if (local != null && local.containsKey(simpleName)) {
                return local.get(simpleName);
            }
            for (var entry : byModule.getOrDefault(moduleName(file), Map.of()).entrySet()) {
                if (entry.getKey().equals(simpleName)) {
                    return entry.getValue();
                }
            }
            return null;
        }

        boolean isListResourceBundle(ClassInfo info, Set<String> visited) {
            if (!visited.add(info.name())) {
                return false;
            }
            if (info.superClass() == null) {
                return false;
            }
            if ("ListResourceBundle".equals(info.superClass())) {
                return true;
            }
            if ("ResourceBundle".equals(info.superClass())) {
                return false;
            }
            var parent = resolve(info.file(), info.superClass());
            return parent != null && isListResourceBundle(parent, visited);
        }
    }
}
