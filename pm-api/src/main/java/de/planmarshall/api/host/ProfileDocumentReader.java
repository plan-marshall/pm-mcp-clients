/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.host;

import com.fasterxml.jackson.core.JsonFactory;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.core.StreamReadFeature;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.TreeSet;
import lombok.experimental.UtilityClass;
import org.jspecify.annotations.Nullable;

import de.planmarshall.api.MachinePaths;
import de.planmarshall.api.json.JsonNumber;
import de.planmarshall.api.json.JsonTree;

/**
 * The generic reader of the harness profile documents below {@code classpath:/profiles} and the
 * verified machine profiles under {@code <PM_MCP_BASE>/profiles}: it extracts the {@code client_id},
 * the {@code detection} object, and the {@code identity} object of every document with the streaming
 * API of {@code jackson-core}, and skips every other section (tools, configuration, prompt
 * extensions) by jumping over its tokens.
 * <p>
 * The reader names no harness. Which documents are shipped is data, the catalog
 * {@code classpath:/META-INF/pm-api/profiles.index} of client ids: discovery never enumerates a
 * classpath directory, which an archive or a native image does not expose, and an unrelated document
 * below the directory is not read. The file name of a document is its client id. A document that is
 * not in the closed form of the two objects is refused as a whole, never partly taken.
 */
@UtilityClass
public class ProfileDocumentReader {

    /** The resource directory of the shipped profile documents. */
    private static final String PROFILES = "profiles";

    /** The suffix of a profile document. */
    private static final String DOCUMENT_SUFFIX = ".json";

    /** The resource catalog of the shipped client ids, one per line. */
    private static final String INDEX = "META-INF/pm-api/profiles.index";

    /** The canonical client id of the schema: the file name of the document. */
    private static final String CLIENT_ID_PATTERN = "[a-z][a-z0-9-]{0,31}";

    private static final JsonFactory FACTORY = JsonFactory.builder()
            .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION).build();

    /**
     * One detection object: how a harness is recognised in an environment.
     *
     * @param precedence       the position in the fixed detection order, lower wins
     * @param primarySignals   the signals that establish the detection, any one matches
     * @param secondarySignals the signals consulted only when no primary signal of any harness matched
     */
    public record Detection(int precedence, List<HostDetection.Signal> primarySignals,
                            List<HostDetection.Signal> secondarySignals) {

        /**
         * Copies the lists.
         *
         * @param precedence       the precedence
         * @param primarySignals   the primary signals
         * @param secondarySignals the secondary signals
         */
        public Detection {
            primarySignals = List.copyOf(primarySignals);
            secondarySignals = List.copyOf(secondarySignals);
        }
    }

    /**
     * One identity object: the version probe of the harness. The fields after {@code versionPattern} are the legacy
     * members of the earlier profile schema; a document of the current schema omits them, and the reader then reports
     * a harness without a session-id variable, the model source {@code declared}, and no provisional marker.
     *
     * @param sessionIdVariable the variable holding the harness session identifier, {@code null} if none
     * @param versionProbe      the argument vector printing the harness build, {@code null} if none
     * @param versionPattern    the pattern over the probe's output, {@code null} without a probe
     * @param modelSource       where the model identity comes from
     * @param provisional       {@code true} if a value is provisional
     */
    public record Identity(@Nullable String sessionIdVariable, @Nullable List<String> versionProbe,
                           @Nullable String versionPattern,
                           String modelSource, boolean provisional) {

        /**
         * Copies the probe.
         *
         * @param sessionIdVariable the session ID variable
         * @param versionProbe      the version probe
         * @param versionPattern    the version pattern
         * @param modelSource       the model source
         * @param provisional       whether a value is provisional
         */
        public Identity {
            versionProbe = versionProbe == null ? null : List.copyOf(versionProbe);
        }
    }

    /**
     * One profile document reduced to its two harness-detection objects.
     *
     * @param clientId  the client id, equal to the file name of the document
     * @param detection the detection object
     * @param identity  the identity object
     */
    public record Profile(String clientId, Detection detection, Identity identity) {
    }

    /**
     * Reads the effective machine profile set for a machine root: the shipped profiles, each
     * replaced by its verified machine profile ({@code <base>/profiles/<client_id>.json} with a
     * matching {@code profile_digest} in {@code <base>/profiles/verification/<client_id>.json}),
     * plus the verified machine profiles of added harnesses. A machine profile of a shipped harness
     * adds its signals to the shipped ones and never removes a shipped signal.
     *
     * @param base the machine root {@code <PM_MCP_BASE>}
     * @return the profiles in ascending detection precedence
     */
    public static List<Profile> readEffectiveProfiles(Path base) {
        var byId = new LinkedHashMap<String, Profile>();
        for (var profile : readShippedProfiles()) {
            byId.put(profile.clientId(), profile);
        }
        mergeMachineProfiles(base, byId);
        var profiles = List.copyOf(byId.values());
        requireDistinctPrecedence(profiles);
        return profiles.stream().sorted(Comparator.comparingInt(profile -> profile.detection().precedence())).toList();
    }

    private static void mergeMachineProfiles(Path base, Map<String, Profile> byId) {
        var machineDir = base.resolve(PROFILES);
        if (!Files.isDirectory(machineDir)) {
            return;
        }
        for (var file : machineFiles(machineDir)) {
            mergeMachineProfile(base, file, byId);
        }
    }

    private static List<Path> machineFiles(Path machineDir) {
        try (var listing = Files.list(machineDir)) {
            return listing.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith(DOCUMENT_SUFFIX)).sorted().toList();
        } catch (IOException _) {
            return List.of();
        }
    }

    private static void mergeMachineProfile(Path base, Path file, Map<String, Profile> byId) {
        var name = file.getFileName().toString();
        var clientId = name.substring(0, name.length() - DOCUMENT_SUFFIX.length());
        try {
            var bytes = Files.readAllBytes(file);
            if (!verified(base, clientId, bytes)) {
                return;
            }
            var machine = parseDocument(new ByteArrayInputStream(bytes));
            if (!clientId.equals(machine.clientId())) {
                return;
            }
            var shipped = byId.get(clientId);
            byId.put(clientId, shipped == null ? machine : merge(shipped, machine));
        } catch (IOException | IllegalStateException _) {
            // an unreadable, malformed or unverified machine profile leaves the lower set in force
        }
    }

    /**
     * Reads the effective machine profile set for an environment.
     *
     * @param environment the process environment carrying {@code PM_MCP_BASE}
     * @return the profiles in ascending detection precedence
     */
    public static List<Profile> readEffectiveProfiles(Map<String, String> environment) {
        var paths = MachinePaths.resolve(environment, Path.of(System.getProperty("user.home")),
                MachinePaths.Os.current());
        return readEffectiveProfiles(paths.base());
    }

    private static Profile merge(Profile shipped, Profile machine) {
        var shippedSignals = shipped.detection();
        var machineSignals = machine.detection();
        var primary = new LinkedHashSet<>(shippedSignals.primarySignals());
        primary.addAll(machineSignals.primarySignals());
        var secondary = new LinkedHashSet<>(shippedSignals.secondarySignals());
        secondary.addAll(machineSignals.secondarySignals());
        return new Profile(shipped.clientId(),
                new Detection(machineSignals.precedence(), List.copyOf(primary), List.copyOf(secondary)),
                machine.identity());
    }

    private static boolean verified(Path base, String clientId, byte[] document) {
        var verification = base.resolve(PROFILES).resolve("verification").resolve(clientId + DOCUMENT_SUFFIX);
        if (!Files.isRegularFile(verification)) {
            return false;
        }
        try (var input = Files.newInputStream(verification)) {
            var expected = readProfileDigest(input);
            if (expected == null) {
                return false;
            }
            return expected.strip().equalsIgnoreCase(canonicalSha256(document));
        } catch (IOException | IllegalStateException | IllegalArgumentException _) {
            return false;
        }
    }

    /**
     * The digest a profile verification entry binds: SHA-256 of the canonical JSON form (RFC 8785)
     * of the document, not of its raw file bytes.
     *
     * @param document the UTF-8 JSON document
     * @return the lowercase-hex SHA-256 digest
     * @throws IOException on malformed JSON
     */
    private static String canonicalSha256(byte[] document) throws IOException {
        var canonical = canonicalize(JsonTree.parse(document));
        return sha256(JsonTree.write(canonical).getBytes(StandardCharsets.UTF_8));
    }

    private static @Nullable Object canonicalize(@Nullable Object value) {
        if (value instanceof Map<?, ?> map) {
            var sorted = new TreeMap<String, Object>();
            for (var entry : map.entrySet()) {
                sorted.put(String.valueOf(entry.getKey()), canonicalize(entry.getValue()));
            }
            return sorted;
        }
        if (value instanceof List<?> list) {
            return list.stream().map(ProfileDocumentReader::canonicalize).toList();
        }
        if (value instanceof JsonNumber(String text)) {
            return canonicalNumber(text);
        }
        return value;
    }

    private static JsonNumber canonicalNumber(String text) {
        try {
            var number = new BigDecimal(text);
            if (number.signum() == 0) {
                return new JsonNumber("0");
            }
            double value = number.doubleValue();
            if (!Double.isFinite(value)) {
                var stripped = number.stripTrailingZeros();
                return new JsonNumber(stripped.scale() <= 0 ? stripped.toBigInteger().toString()
                                    : stripped.toPlainString());
            }
            return new JsonNumber(ecmaNumber(value));
        } catch (NumberFormatException _) {
            return new JsonNumber(text);
        }
    }

    private static String ecmaNumber(double value) {
        var abs = Math.abs(value);
        if (abs >= 1e-6 && abs < 1e21) {
            var plain = new BigDecimal(Double.toString(value)).stripTrailingZeros();
            return plain.scale() <= 0 ? plain.toBigInteger().toString() : plain.toPlainString();
        }
        var scientific = new BigDecimal(Double.toString(value)).stripTrailingZeros();
        var digits = scientific.unscaledValue().abs().toString();
        int exponent = digits.length() - 1 - scientific.scale();
        var mantissa = digits.length() == 1 ? digits : digits.charAt(0) + "." + digits.substring(1);
        return mantissa + "e" + (exponent >= 0 ? "+" : "-") + Math.abs(exponent);
    }

    private static @Nullable String readProfileDigest(InputStream input) {
        try (var parser = FACTORY.createParser(input)) {
            if (parser.nextToken() != JsonToken.START_OBJECT) {
                return null;
            }
            String digest = null;
            while (parser.nextToken() == JsonToken.FIELD_NAME) {
                var field = parser.currentName();
                parser.nextToken();
                if ("profile_digest".equals(field) && parser.currentToken() == JsonToken.VALUE_STRING) {
                    var value = parser.getText();
                    digest = value.startsWith("sha256:") ? value.substring("sha256:".length()) : value;
                } else {
                    parser.skipChildren();
                }
            }
            if (parser.currentToken() != JsonToken.END_OBJECT || parser.nextToken() != null) {
                return null;
            }
            return digest;
        } catch (IOException _) {
            return null;
        }
    }

    private static String sha256(byte[] document) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(document));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is unavailable", e);
        }
    }

    /**
     * Reads every shipped profile document named by the catalog below {@code classpath:/profiles}, in
     * ascending {@code detection.precedence}.
     *
     * @return the documents in detection precedence
     * @throws IllegalStateException if the catalog is absent or empty, a named document is absent or is
     *                               not in the closed form of the two objects, or two documents share a
     *                               precedence
     */
    public static List<Profile> readShippedProfiles() {
        return readShippedProfiles(ProfileDocumentReader.class.getClassLoader());
    }

    /**
     * Reads every profile document named by the catalog of one class loader, in ascending
     * {@code detection.precedence}.
     *
     * @param loader the class loader holding the catalog and the documents
     * @return the documents in detection precedence
     * @throws IllegalStateException if the catalog is absent or empty, a named document is absent or is
     *                               not in the closed form of the two objects, or two documents share a
     *                               precedence
     */
    static List<Profile> readShippedProfiles(ClassLoader loader) {
        var documents = new TreeMap<String, Profile>();
        for (var clientId : catalogEntries(loader)) {
            documents.putIfAbsent(clientId, readDocument(loader, clientId + DOCUMENT_SUFFIX));
        }
        if (documents.isEmpty()) {
            throw new IllegalStateException("the profile catalog names no document: " + INDEX);
        }
        var profiles = List.copyOf(documents.values());
        requireDistinctPrecedence(profiles);
        return profiles.stream().sorted(Comparator.comparingInt(profile -> profile.detection().precedence())).toList();
    }

    /**
     * Reads one profile document.
     *
     * @param input the UTF-8 JSON of the document
     * @return the document
     * @throws IllegalStateException if the JSON is malformed or not in the closed form of the two objects
     */
    static Profile parseDocument(InputStream input) {
        try (var parser = FACTORY.createParser(input)) {
            parser.nextToken();
            var profile = parseProfile(parser);
            if (parser.nextToken() != null) {
                throw new IllegalStateException("trailing content after the client profile document");
            }
            return profile;
        } catch (IOException e) {
            throw new IllegalStateException("malformed client profile document", e);
        }
    }

    private static List<String> catalogEntries(ClassLoader loader) {
        var entries = new ArrayList<String>();
        try (var input = loader.getResourceAsStream(INDEX)) {
            if (input == null) {
                throw new IllegalStateException("the profile catalog is not on the classpath: " + INDEX);
            }
            try (var lines = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
                String line;
                while ((line = lines.readLine()) != null) {
                    var entry = line.trim();
                    if (!entry.isEmpty() && !entry.startsWith("#")) {
                        entries.add(entry);
                    }
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException("cannot read the profile catalog " + INDEX, e);
        }
        return entries;
    }

    private static Profile readDocument(ClassLoader loader, String name) {
        var resource = PROFILES + "/" + name;
        try (var input = loader.getResourceAsStream(resource)) {
            if (input == null) {
                throw new IllegalStateException("the catalog names a document that is not on the classpath: " + resource);
            }
            var profile = parseDocument(input);
            if (!name.equals(profile.clientId() + DOCUMENT_SUFFIX)) {
                throw new IllegalStateException("the file name of a profile document is its client id: " + name
                        + " declares " + profile.clientId());
            }
            return profile;
        } catch (IOException e) {
            throw new UncheckedIOException("cannot read the client profile document " + resource, e);
        }
    }

    private static void requireDistinctPrecedence(List<Profile> profiles) {
        var precedences = new TreeSet<Integer>();
        for (var profile : profiles) {
            if (!precedences.add(profile.detection().precedence())) {
                throw new IllegalStateException(
                        "two profile documents share the detection precedence " + profile.detection().precedence());
            }
        }
    }

    private static Profile parseProfile(JsonParser parser) throws IOException {
        requireObject(parser, "a client profile document");
        String clientId = null;
        Detection detection = null;
        Identity identity = null;
        while (parser.nextToken() == JsonToken.FIELD_NAME) {
            var field = parser.currentName();
            parser.nextToken();
            switch (field) {
                case "client_id" -> clientId = readText(parser, "client_id");
                case "detection" -> detection = parseDetection(parser);
                case "identity" -> identity = parseIdentity(parser);
                default -> parser.skipChildren();
            }
        }
        if (clientId == null || !clientId.matches(CLIENT_ID_PATTERN)) {
            throw new IllegalStateException("client_id must be a client id of the schema");
        }
        var requiredDetection = required(detection, "detection is required");
        var requiredIdentity = required(identity, "identity is required");
        return new Profile(clientId, requiredDetection, requiredIdentity);
    }

    private static <T> T required(@Nullable T value, String message) {
        if (value == null) {
            throw new IllegalStateException(message);
        }
        return value;
    }

    private static Detection parseDetection(JsonParser parser) throws IOException {
        requireObject(parser, "detection");
        Integer precedence = null;
        List<HostDetection.Signal> primarySignals = null;
        List<HostDetection.Signal> secondarySignals = null;
        while (parser.nextToken() == JsonToken.FIELD_NAME) {
            var field = parser.currentName();
            parser.nextToken();
            switch (field) {
                case "precedence" -> precedence = readInt(parser, "detection.precedence");
                case "primary_signals" -> primarySignals = parseSignals(parser);
                case "secondary_signals" -> secondarySignals = parseSignals(parser);
                default -> parser.skipChildren();
            }
        }
        if (precedence == null || precedence < 1) {
            throw new IllegalStateException("detection.precedence must be a positive integer");
        }
        var signalsRequired = "detection.primary_signals and detection.secondary_signals are required";
        var primary = required(primarySignals, signalsRequired);
        var secondary = required(secondarySignals, signalsRequired);
        return new Detection(precedence, primary, secondary);
    }

    private static Identity parseIdentity(JsonParser parser) throws IOException {
        requireObject(parser, "identity");
        String sessionIdVariable = null;
        List<String> versionProbe = null;
        String versionPattern = null;
        String modelSource = "declared";
        var provisional = false;
        var probeDeclared = false;
        var patternDeclared = false;
        while (parser.nextToken() == JsonToken.FIELD_NAME) {
            var field = parser.currentName();
            parser.nextToken();
            switch (field) {
                case "session_id_variable" -> sessionIdVariable = readText(parser, "identity.session_id_variable");
                case "version_probe" -> {
                    versionProbe = readStrings(parser, "identity.version_probe").orElse(null);
                    probeDeclared = true;
                }
                case "version_pattern" -> {
                    versionPattern = readText(parser, "identity.version_pattern");
                    patternDeclared = true;
                }
                case "model_source" -> {
                    var declared = readText(parser, "identity.model_source");
                    if (declared != null && !declared.isBlank()) {
                        modelSource = declared;
                    }
                }
                case "provisional" -> provisional = readBoolean(parser, "identity.provisional");
                default -> parser.skipChildren();
            }
        }
        if (!probeDeclared || !patternDeclared) {
            throw new IllegalStateException("identity.version_probe and identity.version_pattern are required, "
                    + "null declared where absent");
        }
        if ((versionProbe == null) != (versionPattern == null)) {
            throw new IllegalStateException("identity.version_pattern is null if and only if version_probe is null");
        }
        return new Identity(sessionIdVariable, versionProbe, versionPattern, modelSource, provisional);
    }

    private static List<HostDetection.Signal> parseSignals(JsonParser parser) throws IOException {
        if (parser.currentToken() != JsonToken.START_ARRAY) {
            throw new IllegalStateException("detection signals must be an array");
        }
        var signals = new ArrayList<HostDetection.Signal>();
        while (parser.nextToken() != JsonToken.END_ARRAY) {
            signals.add(parseSignal(parser));
        }
        return signals;
    }

    private static HostDetection.Signal parseSignal(JsonParser parser) throws IOException {
        requireObject(parser, "a signal");
        String variable = null;
        String equals = null;
        var equalsDeclared = false;
        while (parser.nextToken() == JsonToken.FIELD_NAME) {
            var field = parser.currentName();
            parser.nextToken();
            switch (field) {
                case "variable" -> variable = readText(parser, "signal.variable");
                case "equals" -> {
                    equals = readText(parser, "signal.equals");
                    equalsDeclared = true;
                }
                default -> parser.skipChildren();
            }
        }
        if (variable == null || variable.isBlank()) {
            throw new IllegalStateException("signal.variable is required");
        }
        if (!equalsDeclared) {
            throw new IllegalStateException("signal.equals is required, null if the presence suffices");
        }
        return new HostDetection.Signal(variable, equals);
    }

    private static Optional<List<String>> readStrings(JsonParser parser, String field) throws IOException {
        if (parser.currentToken() == JsonToken.VALUE_NULL) {
            return Optional.empty();
        }
        if (parser.currentToken() != JsonToken.START_ARRAY) {
            throw new IllegalStateException(field + " must be an array or null");
        }
        var values = new ArrayList<String>();
        while (parser.nextToken() != JsonToken.END_ARRAY) {
            if (parser.currentToken() != JsonToken.VALUE_STRING) {
                throw new IllegalStateException(field + " must hold strings");
            }
            values.add(parser.getText());
        }
        if (values.isEmpty()) {
            throw new IllegalStateException(field + " must not be empty");
        }
        return Optional.of(values);
    }

    /**
     * @param parser the parser, positioned at the value
     * @param field  the field the text belongs to
     * @return the text, or {@code null} for JSON null
     * @throws IOException on a read failure
     */
    private static @Nullable String readText(JsonParser parser, String field) throws IOException {
        if (parser.currentToken() == JsonToken.VALUE_NULL) {
            return null;
        }
        if (parser.currentToken() != JsonToken.VALUE_STRING) {
            throw new IllegalStateException(field + " must be a string or null");
        }
        return parser.getText();
    }

    private static int readInt(JsonParser parser, String field) throws IOException {
        if (parser.currentToken() != JsonToken.VALUE_NUMBER_INT) {
            throw new IllegalStateException(field + " must be an integer");
        }
        return parser.getIntValue();
    }

    private static boolean readBoolean(JsonParser parser, String field) {
        var token = parser.currentToken();
        if (token != JsonToken.VALUE_TRUE && token != JsonToken.VALUE_FALSE) {
            throw new IllegalStateException(field + " must be a boolean");
        }
        return token == JsonToken.VALUE_TRUE;
    }

    private static void requireObject(JsonParser parser, String what) {
        if (parser.currentToken() != JsonToken.START_OBJECT) {
            throw new IllegalStateException(what + " must be a JSON object");
        }
    }
}
