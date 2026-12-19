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

import static org.junit.jupiter.api.Assertions.assertFalse;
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
 * {@code setResourceBundle(...)}), follows forwarding helpers such as
 * {@code PmOperator.applyResourceBundle}, resolves variables and factory results (including
 * {@code MessageCatalogue.resourceBundle} and every {@code applyResourceBundle} call site), and
 * fails when a {@code ListResourceBundle} subclass is not registered in the native configuration.
 */
@DisplayName("native image resource bundle guard")
class NativeResourceBundleGuardTest {

    private static final String API_SOURCE_ROOT = "pm-api/src/main/java";
    private static final Pattern BUNDLE_CALL = Pattern.compile(
                        "\\.\\s*(resourceBundle|setResourceBundle)\\s*\\(");
    private static final Pattern CLASS_KEYWORD = Pattern.compile("\\b(?:class|record|enum|interface)\\b");
    private static final Pattern EXTENDS = Pattern.compile("\\bextends\\s+([A-Za-z_$][\\w$.]*)");
    private static final Pattern NEW_TYPE = Pattern.compile(
                        "^\\s*new\\s++([A-Za-z_$][\\w$.]*)\\s*+(?:<[^>]*+>)?\\s*+\\(");
    private static final Pattern METHOD_HEADER = Pattern.compile(
                        "\\b([A-Za-z_$][\\w$]*)\\s*+\\(([^()]*)\\)\\s*+(?:throws\\s++[^{;]++)?\\{");
    private static final Pattern MESSAGE_CATALOGUE_FACTORY = Pattern.compile(
                        "^\\s*MessageCatalogue\\s*\\.\\s*resourceBundle\\s*\\(");
    private static final Set<String> CONTROL_KEYWORDS = Set.of(
                        "if", "for", "while", "switch", "catch", "try", "synchronized", "return");
    private static final Set<String> NON_TYPE_KEYWORDS = Set.of(
                        "return", "throw", "new", "case", "else", "do", "yield", "assert", "instanceof",
                        "extends", "implements", "permits", "throws", "break", "continue", "package", "import");

    @Test
    @DisplayName("every ResourceBundle passed to picocli is safe in the native image or registered")
    void bundlesPassedToPicocliAreNativeSafe() throws Exception {
        var root = repositoryRoot();
        var sourceRoots = nativeModuleSourceRoots(root);
        var files = javaFiles(root, sourceRoots);
        var indexedRoots = new ArrayList<String>();
        indexedRoots.add(API_SOURCE_ROOT);
        indexedRoots.addAll(sourceRoots);
        var index = new ClassIndex(root, javaFiles(root, indexedRoots));
        var registeredByModule = registeredBundles(root);
        var forwarding = forwardingMethods(files);
        var violations = new ArrayList<String>();
        var checked = 0;
        for (var file : files) {
            var code = stripCommentsAndLiterals(Files.readString(file, StandardCharsets.UTF_8));
            var module = root.relativize(file).getName(0).toString();
            var registered = registeredByModule.getOrDefault(module, Set.of());
            checked += scanDirectCalls(root, index, registered, file, code, violations);
            checked += scanForwardedCalls(root, index, registered, file, code, forwarding, violations);
        }
        assertTrue(checked > 0, "no bundle handed to picocli was found; the guard would be vacuous");
        assertTrue(violations.isEmpty(), "unregistered ListResourceBundle subclass(es) passed to picocli:\n"
                            + String.join("\n", violations));
    }

    @Test
    @DisplayName("the negative control with an unregistered bundle is refused (proves the guard can fail)")
    void negativeControlUnregisteredBundleFails() throws IOException {
        var root = repositoryRoot();
        var fixture = root.resolve("pm-operator/src/test/resources/guard-controls/UnregisteredBundle.java");
        var indexedRoots = List.of(API_SOURCE_ROOT, "pm-operator/src/main/java");
        var index = new ClassIndex(root, javaFiles(root, indexedRoots));
        var registered = registeredBundles(root).getOrDefault("pm-operator", Set.of());
        var code = stripCommentsAndLiterals(Files.readString(fixture, StandardCharsets.UTF_8));
        var violations = new ArrayList<String>();

        scanDirectCalls(root, index, registered, fixture, code, violations);

        assertFalse(violations.isEmpty(), "the negative control must trip the guard");
        assertTrue(violations.getFirst().contains("unregistered ListResourceBundle"), violations.toString());
    }

    private static int scanDirectCalls(Path root, ClassIndex index, Set<String> registered, Path file,
                        String code, List<String> violations) throws IOException {
        var checked = 0;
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
            if ("resourceBundle".equals(matcher.group(1)) && "MessageCatalogue".equals(receiver)) {
                var issue = factoryIssue(root, index, registered);
                if (issue != null) {
                    violations.add(location + " passes MessageCatalogue.resourceBundle: " + issue);
                }
                continue;
            }
            checked++;
            analyze(root, index, registered, file, code, location, argument, violations);
        }
        return checked;
    }

    private static int scanForwardedCalls(Path root, ClassIndex index, Set<String> registered, Path file,
                        String code, Forwarding forwarding, List<String> violations) throws IOException {
        var checked = 0;
        var declarations = forwarding.declarationOpens().getOrDefault(file, Set.of());
        for (var entry : forwarding.parameters().entrySet()) {
            if (entry.getValue().isEmpty()) {
                continue;
            }
            var callPattern = Pattern.compile("\\b" + Pattern.quote(entry.getKey()) + "\\s*\\(");
            var callMatcher = callPattern.matcher(code);
            while (callMatcher.find()) {
                var open = code.indexOf('(', callMatcher.start());
                if (declarations.contains(open)) {
                    continue;
                }
                var close = matchingClose(code, open);
                if (close < 0) {
                    continue;
                }
                var arguments = splitArguments(code.substring(open + 1, close));
                for (var parameterIndex : entry.getValue()) {
                    if (parameterIndex >= arguments.size()) {
                        continue;
                    }
                    var argument = arguments.get(parameterIndex).trim();
                    if (argument.isEmpty()) {
                        continue;
                    }
                    var location = display(root, file) + ":" + lineNumber(code, callMatcher.start());
                    checked++;
                    analyze(root, index, registered, file, code, location, argument, violations);
                }
            }
        }
        return checked;
    }

    private static void analyze(Path root, ClassIndex index, Set<String> registered, Path file, String code,
                        String location, String expression, List<String> violations) throws IOException {
        var bundleClass = resolveBundleClass(root, index, registered, file, code, expression);
        if (bundleClass == null) {
            violations.add(location + " passes a bundle of which the guard cannot determine the class: "
                                + expression);
            return;
        }
        if ("MessageCatalogue.resourceBundle".equals(bundleClass.name())) {
            if (bundleClass.listResourceBundle()) {
                violations.add(location + " passes MessageCatalogue.resourceBundle: "
                                    + factoryIssue(root, index, registered));
            }
            return;
        }
        if (bundleClass.listResourceBundle() && !isRegistered(registered, bundleClass.fullName())) {
            violations.add(location + " passes unregistered ListResourceBundle subclass "
                                + bundleClass.fullName() + " to picocli");
        }
    }

    private static Forwarding forwardingMethods(List<Path> files) throws IOException {
        var parameters = new HashMap<String, List<Integer>>();
        var declarations = new HashMap<Path, Set<Integer>>();
        var methods = new ArrayList<MethodBody>();
        for (var file : files) {
            var code = stripCommentsAndLiterals(Files.readString(file, StandardCharsets.UTF_8));
            var declared = new LinkedHashSet<Integer>();
            var matcher = METHOD_HEADER.matcher(code);
            while (matcher.find()) {
                var open = code.indexOf('(', matcher.start());
                declared.add(open);
                if (CONTROL_KEYWORDS.contains(matcher.group(1))) {
                    continue;
                }
                var close = matchingClose(code, open);
                var brace = close >= 0 ? code.indexOf('{', close) : -1;
                var bodyClose = matchingBrace(code, brace);
                if (close < 0 || brace < 0 || bodyClose < 0) {
                    continue;
                }
                var methodParameters = splitArguments(code.substring(open + 1, close)).stream()
                                    .map(NativeResourceBundleGuardTest::parameterName)
                                    .toList();
                methods.add(new MethodBody(matcher.group(1), methodParameters,
                                    code.substring(brace + 1, bodyClose)));
            }
            declarations.put(file, declared);
        }
        seedDirectForwarding(methods, parameters);
        var changed = true;
        while (changed) {
            changed = false;
            for (var method : methods) {
                var known = parameters.get(method.name());
                for (var i = 0; i < method.parameters().size(); i++) {
                    var parameterName = method.parameters().get(i);
                    if (parameterName == null || (known != null && known.contains(i))) {
                        continue;
                    }
                    if (forwardsParameter(method.body(), parameterName, parameters)) {
                        parameters.computeIfAbsent(method.name(), key -> new ArrayList<>()).add(i);
                        known = parameters.get(method.name());
                        changed = true;
                    }
                }
            }
        }
        return new Forwarding(parameters, declarations);
    }

    private static void seedDirectForwarding(List<MethodBody> methods, Map<String, List<Integer>> parameters) {
        for (var method : methods) {
            for (var i = 0; i < method.parameters().size(); i++) {
                var parameterName = method.parameters().get(i);
                if (parameterName == null) {
                    continue;
                }
                var names = aliasNames(method.body(), parameterName);
                for (var name : names) {
                    var usedPattern = Pattern.compile("\\.\\s*(?:setResourceBundle|resourceBundle)\\s*\\(\\s*"
                                        + Pattern.quote(name) + "\\s*\\)");
                    if (usedPattern.matcher(method.body()).find()) {
                        parameters.computeIfAbsent(method.name(), key -> new ArrayList<>()).add(i);
                        break;
                    }
                }
            }
        }
    }

    private static List<String> aliasNames(String body, String parameterName) {
        var names = new ArrayList<String>();
        names.add(parameterName);
        var changed = true;
        while (changed) {
            changed = false;
            for (var source : List.copyOf(names)) {
                var aliasPattern = Pattern.compile("(?:ResourceBundle|ListResourceBundle|var)\\s++"
                                    + "([A-Za-z_$][\\w$]*)\\s*+=\\s*+" + Pattern.quote(source) + "\\s*+;");
                var aliasMatcher = aliasPattern.matcher(body);
                while (aliasMatcher.find()) {
                    var alias = aliasMatcher.group(1);
                    if (!names.contains(alias)) {
                        names.add(alias);
                        changed = true;
                    }
                }
            }
        }
        return names;
    }

    private static boolean forwardsParameter(String body, String parameterName,
                        Map<String, List<Integer>> parameters) {
        for (var entry : parameters.entrySet()) {
            if (entry.getValue().isEmpty()) {
                continue;
            }
            var callMatcher = Pattern.compile("\\b" + Pattern.quote(entry.getKey()) + "\\s*\\(").matcher(body);
            while (callMatcher.find()) {
                var open = body.indexOf('(', callMatcher.start());
                var close = matchingClose(body, open);
                if (close < 0) {
                    continue;
                }
                var arguments = splitArguments(body.substring(open + 1, close));
                for (var index : entry.getValue()) {
                    if (index < arguments.size() && parameterName.equals(arguments.get(index).trim())) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static String parameterName(String parameter) {
        var matcher = Pattern.compile("([A-Za-z_$][\\w$]*)\\s*$").matcher(parameter.trim());
        return matcher.find() ? matcher.group(1) : null;
    }

    private static List<String> splitArguments(String text) {
        var result = new ArrayList<String>();
        if (text.isBlank()) {
            return result;
        }
        var depth = 0;
        var start = 0;
        for (var i = 0; i < text.length(); i++) {
            var c = text.charAt(i);
            if (c == '(' || c == '[' || c == '{') {
                depth++;
            } else if (c == ')' || c == ']' || c == '}') {
                depth--;
            } else if (c == '<' && isGenericStart(text, i)) {
                depth++;
            } else if (c == '>' && depth > 0) {
                depth--;
            } else if (c == ',' && depth == 0) {
                result.add(text.substring(start, i));
                start = i + 1;
            }
        }
        result.add(text.substring(start));
        return result;
    }

    private static boolean isGenericStart(String text, int index) {
        if (index == 0 || !Character.isJavaIdentifierPart(text.charAt(index - 1))) {
            return false;
        }
        for (var i = index + 1; i < text.length(); i++) {
            var c = text.charAt(i);
            if (c == '>') {
                return true;
            }
            if (c == '<' || c == '(' || c == ')' || c == '{' || c == '}' || c == ';' || c == '?'
                                || c == '=' || c == '"' || c == '\'') {
                return false;
            }
        }
        return false;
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

    private static List<String> modules(Path root) throws IOException {
        var rootPom = Files.readString(root.resolve("pom.xml"), StandardCharsets.UTF_8);
        var modules = new ArrayList<String>();
        var matcher = Pattern.compile("<module>([^<]+)</module>").matcher(rootPom);
        while (matcher.find()) {
            modules.add(matcher.group(1).trim());
        }
        return modules;
    }

    private static List<String> nativeModuleSourceRoots(Path root) throws IOException {
        var roots = new ArrayList<String>();
        for (var module : modules(root)) {
            var pom = root.resolve(module).resolve("pom.xml");
            if (!Files.isRegularFile(pom)) {
                continue;
            }
            var text = withoutXmlComments(Files.readString(pom, StandardCharsets.UTF_8));
            var hasNative = nativeProfileBlocks(text).stream()
                                .anyMatch(block -> "native".equals(childText(block, "id"))
                                                    && block.contains("native-maven-plugin"));
            if (hasNative) {
                roots.add(module + "/src/main/java");
            }
        }
        return roots;
    }

    private static List<Path> javaFiles(Path root, List<String> relativeRoots) throws IOException {
        var files = new ArrayList<Path>();
        for (var relative : relativeRoots) {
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

    private static BundleClass resolveBundleClass(Path root, ClassIndex index, Set<String> registered, Path file,
                        String code, String argument) throws IOException {
        return resolveBundleClass(root, index, registered, file, code, argument, new LinkedHashSet<>());
    }

    private static BundleClass resolveBundleClass(Path root, ClassIndex index, Set<String> registered, Path file,
                        String code, String argument, Set<String> resolving) throws IOException {
        var expression = argument.trim();
        if (expression.startsWith("new ")) {
            return resolveNew(index, file, expression);
        }
        if (expression.matches("[A-Za-z_$][\\w$]*")) {
            return resolveVariable(root, index, registered, file, code, expression, resolving);
        }
        var factory = MESSAGE_CATALOGUE_FACTORY.matcher(expression);
        if (factory.find()) {
            var open = expression.indexOf('(', factory.start());
            if (matchingClose(expression, open) == expression.length() - 1) {
                return new BundleClass("MessageCatalogue.resourceBundle", "MessageCatalogue.resourceBundle",
                                    factoryIssue(root, index, registered) != null);
            }
        }
        return null;
    }

    private static BundleClass resolveNew(ClassIndex index, Path file, String expression) {
        var matcher = NEW_TYPE.matcher(expression);
        if (!matcher.find()) {
            return null;
        }
        var rawType = matcher.group(1);
        var jdk = jdkBundleType(rawType);
        if (jdk != null) {
            return jdk;
        }
        var type = simpleType(rawType);
        var info = rawType.contains(".") ? index.resolveQualified(rawType) : index.resolve(file, type);
        if (info == null) {
            return new BundleClass(type, rawType.contains(".") ? rawType : type, true);
        }
        return new BundleClass(type, info.fullName(), index.isListResourceBundle(info, new LinkedHashSet<>()));
    }

    private static BundleClass jdkBundleType(String rawType) {
        var type = simpleType(rawType);
        if ("java.util.ListResourceBundle".equals(rawType) || "ListResourceBundle".equals(rawType)) {
            return new BundleClass(type, "java.util.ListResourceBundle", true);
        }
        if ("java.util.ResourceBundle".equals(rawType) || "ResourceBundle".equals(rawType)
                            || "java.util.PropertyResourceBundle".equals(rawType)
                            || "PropertyResourceBundle".equals(rawType)) {
            return new BundleClass(type, "java.util." + type, false);
        }
        return null;
    }

    private static BundleClass resolveVariable(Path root, ClassIndex index, Set<String> registered, Path file,
                        String code, String name, Set<String> resolving) throws IOException {
        if (!resolving.add(name)) {
            return null;
        }
        try {
            var declaration = Pattern.compile("\\b([A-Za-z_$][\\w$.]*(?:<[^>]*>)?)\\s+" + Pattern.quote(name) + "\\b")
                                .matcher(code);
            if (!declaration.find()) {
                return null;
            }
            var rawType = declaration.group(1);
            var type = simpleType(rawType);
            if (NON_TYPE_KEYWORDS.contains(type)) {
                var keywordAssignment = Pattern.compile("(?<![=!<>])\\b" + Pattern.quote(name)
                                    + "\\s*=(?!=)\\s*([^;]+);").matcher(code);
                if (!keywordAssignment.find()) {
                    return null;
                }
                return resolveBundleClass(root, index, registered, file, code, keywordAssignment.group(1).trim(),
                                    resolving);
            }
            var assignment = Pattern.compile("(?<![=!<>])\\b" + Pattern.quote(name) + "\\s*=(?!=)\\s*([^;]+);")
                                .matcher(code);
            BundleClass assigned = null;
            BundleClass registeredList = null;
            var unresolved = false;
            var sawAssignment = false;
            while (assignment.find()) {
                sawAssignment = true;
                var resolved = resolveBundleClass(root, index, registered, file, code, assignment.group(1).trim(),
                                    resolving);
                if (resolved == null) {
                    unresolved = true;
                } else if (resolved.listResourceBundle()
                                    && !isRegistered(registered, resolved.fullName())) {
                    return resolved;
                } else if (resolved.listResourceBundle()) {
                    if (registeredList == null) {
                        registeredList = resolved;
                    }
                } else if (assigned == null) {
                    assigned = resolved;
                }
            }
            if (sawAssignment) {
                if (unresolved) {
                    return null;
                }
                return registeredList != null ? registeredList : assigned;
            }
            if ("var".equals(type)) {
                return null;
            }
            var jdk = jdkBundleType(rawType);
            if (jdk != null) {
                return jdk;
            }
            var info = rawType.contains(".") ? index.resolveQualified(rawType) : index.resolve(file, type);
            if (info == null) {
                return new BundleClass(type, rawType.contains(".") ? rawType : type, true);
            }
            return new BundleClass(type, info.fullName(), index.isListResourceBundle(info, new LinkedHashSet<>()));
        } finally {
            resolving.remove(name);
        }
    }

    private static String factoryIssue(Path root, ClassIndex index, Set<String> registered) throws IOException {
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
        if (Pattern.compile("\\bgetBundle\\s*\\(").matcher(body).find()) {
            return "its implementation looks a resource bundle up at run time";
        }
        var sawReturn = false;
        var directNew = Pattern.compile("return\\s+new\\s+([A-Za-z_$][\\w$.]*)\\s*\\(").matcher(body);
        while (directNew.find()) {
            sawReturn = true;
            var issue = classifyFactoryType(index, registered, source, directNew.group(1));
            if (issue != null) {
                return issue;
            }
        }
        var simpleReturn = Pattern.compile("return\\s+([A-Za-z_$][\\w$]*)\\s*;").matcher(body);
        while (simpleReturn.find()) {
            sawReturn = true;
            var resolved = resolveVariable(root, index, registered, source, body, simpleReturn.group(1),
                                new LinkedHashSet<>());
            if (resolved == null
                                || (resolved.listResourceBundle()
                                && !isRegistered(registered, resolved.fullName()))) {
                return "its implementation returns a bundle that needs registration";
            }
        }
        if (!sawReturn) {
            return "its implementation has no recognizable return new bundle";
        }
        return null;
    }

    private static String classifyFactoryType(ClassIndex index, Set<String> registered, Path source,
                        String rawType) {
        var jdk = jdkBundleType(rawType);
        if (jdk != null) {
            return jdk.listResourceBundle() ? "its implementation returns " + rawType + " which needs registration"
                                : null;
        }
        var type = simpleType(rawType);
        var info = rawType.contains(".") ? index.resolveQualified(rawType) : index.resolve(source, type);
        if (info == null) {
            return "its implementation returns " + type + " which needs registration";
        }
        if (index.isListResourceBundle(info, new LinkedHashSet<>())
                            && !isRegistered(registered, info.fullName())) {
            return "its implementation returns " + type + " which needs registration";
        }
        return null;
    }

    private static Map<String, Set<String>> registeredBundles(Path root) throws IOException {
        var shared = new LinkedHashSet<String>();
        collectNativeImageResources(root.resolve("pm-api").resolve("src/main/resources/META-INF/native-image"),
                            shared);
        var byModule = new HashMap<String, Set<String>>();
        for (var module : modules(root)) {
            var names = new LinkedHashSet<String>(shared);
            collectNativeImageResources(
                                root.resolve(module).resolve("src/main/resources/META-INF/native-image"), names);
            var pom = root.resolve(module).resolve("pom.xml");
            if (Files.isRegularFile(pom)) {
                var xml = withoutXmlComments(Files.readString(pom, StandardCharsets.UTF_8));
                collectIncludeBundles(nativeRegistrationText(xml), names);
            }
            byModule.put(module, names);
        }
        return byModule;
    }

    private static void collectNativeImageResources(Path nativeImageDir, Set<String> names) throws IOException {
        if (!Files.isDirectory(nativeImageDir)) {
            return;
        }
        try (Stream<Path> paths = Files.walk(nativeImageDir)) {
            var configFiles = paths.filter(path -> path.toString().endsWith(".json")
                                || path.toString().endsWith(".properties"))
                                .sorted().toList();
            for (var config : configFiles) {
                var text = Files.readString(config, StandardCharsets.UTF_8);
                if (config.toString().endsWith(".json")) {
                    collectJsonBundles(text, names);
                } else {
                    collectIncludeBundles(withoutPropertiesComments(text), names);
                }
            }
        }
    }

    private static List<String> nativeProfileBlocks(String xml) {
        var blocks = new ArrayList<String>();
        var from = 0;
        while (true) {
            var start = xml.indexOf("<profile", from);
            if (start < 0) {
                return blocks;
            }
            var openEnd = xml.indexOf('>', start);
            if (openEnd < 0) {
                return blocks;
            }
            var end = xml.indexOf("</profile>", openEnd);
            if (end < 0) {
                return blocks;
            }
            blocks.add(xml.substring(openEnd + 1, end));
            from = end + "</profile>".length();
        }
    }

    private static String nativeRegistrationText(String xml) {
        var result = new StringBuilder();
        var from = 0;
        while (true) {
            var start = xml.indexOf("<profile", from);
            if (start < 0) {
                result.append(xml, from, xml.length());
                return result.toString();
            }
            var openEnd = xml.indexOf('>', start);
            if (openEnd < 0) {
                result.append(xml, from, xml.length());
                return result.toString();
            }
            var end = xml.indexOf("</profile>", openEnd);
            if (end < 0) {
                result.append(xml, from, xml.length());
                return result.toString();
            }
            result.append(xml, from, start);
            var block = xml.substring(openEnd + 1, end);
            if ("native".equals(childText(block, "id"))) {
                result.append(block);
            }
            from = end + "</profile>".length();
        }
    }

    private static String childText(String block, String tag) {
        var start = block.indexOf("<" + tag);
        if (start < 0) {
            return "";
        }
        var openEnd = block.indexOf('>', start);
        if (openEnd < 0) {
            return "";
        }
        var close = block.indexOf("</" + tag, openEnd + 1);
        if (close < 0) {
            return "";
        }
        return block.substring(openEnd + 1, close).trim();
    }

    private static String withoutXmlComments(String text) {
        var result = new StringBuilder();
        var from = 0;
        while (true) {
            var start = text.indexOf("<!--", from);
            if (start < 0) {
                result.append(text, from, text.length());
                return result.toString();
            }
            result.append(text, from, start);
            var end = text.indexOf("-->", start + 4);
            if (end < 0) {
                return result.toString();
            }
            from = end + 3;
        }
    }

    private static String withoutPropertiesComments(String text) {
        var result = new StringBuilder();
        for (var line : text.split("\\R")) {
            var trimmed = line.strip();
            if (!trimmed.startsWith("#") && !trimmed.startsWith("!")) {
                result.append(line).append('\n');
            }
        }
        return result.toString();
    }

    private static void collectJsonBundles(String text, Set<String> names) {
        var bundles = Pattern.compile("\"bundles\"\\s*:\\s*\\[(.*?)\\]", Pattern.DOTALL).matcher(text);
        while (bundles.find()) {
            var name = Pattern.compile("\"name\"\\s*:\\s*\"([^\"]+)\"").matcher(bundles.group(1));
            while (name.find()) {
                names.add(name.group(1));
            }
        }
    }

    private static void collectIncludeBundles(String text, Set<String> names) {
        var matcher = Pattern.compile("(?:-H:IncludeResourceBundles|--include-resource-bundles)[=\\s]+([\\w.$,-]+)")
                            .matcher(text);
        while (matcher.find()) {
            for (var name : matcher.group(1).split(",")) {
                if (!name.isBlank()) {
                    names.add(name.trim());
                }
            }
        }
    }

    private static boolean isRegistered(Set<String> registered, String fullName) {
        return registered.contains(fullName);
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

    private record BundleClass(String name, String fullName, boolean listResourceBundle) {
    }

    private record ClassInfo(String name, String fullName, String superClass, Path file) {
    }

    private record MethodBody(String name, List<String> parameters, String body) {
    }

    private record Header(String name, String fullName, String superClass, Path file, int start, int bodyEnd) {
    }

    private record Forwarding(Map<String, List<Integer>> parameters, Map<Path, Set<Integer>> declarationOpens) {
    }

    private static final class ClassIndex {
        private final Path root;
        private final Map<Path, Map<String, ClassInfo>> byFile = new HashMap<>();
        private final Map<String, List<ClassInfo>> byModule = new HashMap<>();

        ClassIndex(Path root, List<Path> files) throws IOException {
            this.root = root;
            for (var file : files) {
                var code = stripCommentsAndLiterals(Files.readString(file, StandardCharsets.UTF_8));
                var packageName = packageName(code);
                var headers = new ArrayList<Header>();
                var keyword = CLASS_KEYWORD.matcher(code);
                while (keyword.find()) {
                    var nameStart = skipWhitespace(code, keyword.end());
                    var nameEnd = identifierEnd(code, nameStart);
                    if (nameEnd == nameStart) {
                        continue;
                    }
                    var brace = headerBrace(code, nameEnd);
                    if (brace < 0) {
                        continue;
                    }
                    var name = code.substring(nameStart, nameEnd);
                    var header = code.substring(nameStart, brace);
                    var extendsMatcher = EXTENDS.matcher(header);
                    var superClass = extendsMatcher.find() ? simpleType(extendsMatcher.group(1)) : null;
                    var bodyEnd = matchingBrace(code, brace);
                    var parent = enclosingHeader(headers, keyword.start());
                    var fullName = parent != null ? parent.fullName() + "$" + name
                                        : (packageName.isEmpty() ? name : packageName + "." + name);
                    headers.add(new Header(name, fullName, superClass, file, keyword.start(), bodyEnd));
                }
                var declarations = new HashMap<String, ClassInfo>();
                var moduleDeclarations = byModule.computeIfAbsent(moduleName(file), key -> new ArrayList<>());
                for (var header : headers) {
                    var info = new ClassInfo(header.name(), header.fullName(), header.superClass(), file);
                    declarations.putIfAbsent(header.name(), info);
                    moduleDeclarations.add(info);
                }
                byFile.put(file, declarations);
            }
        }

        private static String packageName(String code) {
            var matcher = Pattern.compile("\\bpackage\\s+([A-Za-z_$][\\w$.]*)\\s*;").matcher(code);
            return matcher.find() ? matcher.group(1) : "";
        }

        private static int skipWhitespace(String code, int from) {
            var i = from;
            while (i < code.length() && Character.isWhitespace(code.charAt(i))) {
                i++;
            }
            return i;
        }

        private static int identifierEnd(String code, int from) {
            var i = from;
            while (i < code.length() && Character.isJavaIdentifierPart(code.charAt(i))) {
                i++;
            }
            return i;
        }

        private static int headerBrace(String code, int from) {
            var i = from;
            while (i < code.length()) {
                var c = code.charAt(i);
                if (c == '{') {
                    return i;
                }
                if (c == ';') {
                    return -1;
                }
                i++;
            }
            return -1;
        }

        private static Header enclosingHeader(List<Header> headers, int start) {
            Header enclosing = null;
            for (var header : headers) {
                if (header.start() < start && header.bodyEnd() > start
                                    && (enclosing == null || header.start() > enclosing.start())) {
                    enclosing = header;
                }
            }
            return enclosing;
        }

        private String moduleName(Path file) {
            return root.relativize(file).getName(0).toString();
        }

        ClassInfo resolveQualified(String qualifiedName) {
            var matches = new ArrayList<ClassInfo>();
            for (var moduleDeclarations : byModule.values()) {
                for (var info : moduleDeclarations) {
                    var sourceName = info.fullName().replace('$', '.');
                    if (info.fullName().equals(qualifiedName)
                                        || sourceName.equals(qualifiedName)
                                        || sourceName.endsWith("." + qualifiedName)) {
                        matches.add(info);
                    }
                }
            }
            var distinct = matches.stream().map(ClassInfo::fullName).distinct().toList();
            return distinct.size() == 1 ? matches.getFirst() : null;
        }

        ClassInfo resolve(Path file, String simpleName) {
            var local = byFile.get(file);
            if (local != null && local.containsKey(simpleName)) {
                return local.get(simpleName);
            }
            var matches = new ArrayList<ClassInfo>();
            for (var moduleDeclarations : byModule.values()) {
                for (var info : moduleDeclarations) {
                    if (info.name().equals(simpleName)) {
                        matches.add(info);
                    }
                }
            }
            if (matches.size() == 1) {
                return matches.getFirst();
            }
            var distinct = matches.stream().map(ClassInfo::fullName).distinct().toList();
            return distinct.size() == 1 ? matches.getFirst() : null;
        }

        boolean isListResourceBundle(ClassInfo info, Set<String> visited) {
            if (!visited.add(info.fullName())) {
                return false;
            }
            if (info.superClass() == null) {
                return false;
            }
            if ("ListResourceBundle".equals(info.superClass())) {
                return true;
            }
            if ("ResourceBundle".equals(info.superClass()) || "PropertyResourceBundle".equals(info.superClass())) {
                return false;
            }
            var parent = resolve(info.file(), info.superClass());
            if (parent == null) {
                return true;
            }
            return isListResourceBundle(parent, visited);
        }
    }
}
