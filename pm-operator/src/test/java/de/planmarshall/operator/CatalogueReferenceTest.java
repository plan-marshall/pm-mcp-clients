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

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import de.planmarshall.api.json.JsonTree;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.onboarding.DocumentsMode;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Every key of the terminal's own families of texts is used by production code: a text nothing shows
 * reads in the catalogue and the design as if it were built (TE-248). The other way round, a key without
 * a text would be printed as it is named.
 */
@DisplayName("no key of the terminal's texts is without a use")
@EnableGeneratorController
class CatalogueReferenceTest {

    private static final Pattern FAMILIES = Pattern.compile(
                        "(?:operator\\.(?:projects|devices|consents|credentials|reports|actions\\.settings)|onboard\\.settings)\\..+");
    private static final List<Path> SOURCES = List.of(Path.of("src/main/java"), Path.of("../pm-api/src/main/java"),
                        Path.of("../pm-web-app/src"));

    /** The scenario that holds the states of the settings, whose titles both clients compose. */
    private static final Path STATES = Path.of("../pm-mock-runtime/src/main/resources/scenarios/onboarding.json");

    @ParameterizedTest
    @MethodSource("locales")
    @DisplayName("each key is named by production code or composed by it")
    void everyKeyIsUsed(String locale) throws Exception {
        var used = composedKeys();
        used.addAll(literals());

        var unused = new TreeSet<>(keys(locale));
        unused.removeAll(used);

        assertEquals(Set.of(), unused);
    }

    @ParameterizedTest
    @MethodSource("locales")
    @DisplayName("each key production code names or composes has its text")
    void everyUsedKeyHasItsText(String locale) throws Exception {
        var missing = composedKeys();
        missing.addAll(literals());

        missing.removeAll(keys(locale));

        assertEquals(Set.of(), missing);
    }

    @Test
    @DisplayName("each text of the terminal its code names is in the packs, or is the stem of the keys it composes")
    void everyNamedTextExists() throws Exception {
        var packed = packed("en");
        var named = Pattern.compile("\"(operator\\.[\\w.-]+)\"");
        var missing = new TreeSet<String>();
        for (var source : productionFiles()) {
            named.matcher(Files.readString(source)).results().map(match -> match.group(1))
                                .filter(key -> !isPacked(key, packed)).forEach(missing::add);
        }

        assertEquals(Set.of(), missing);
    }

    @Test
    @DisplayName("a whole key is in the packs itself: a longer key that begins with it does not stand for it")
    void aLongerKeyIsNoneOfTheNamedOne() {
        // Two keys of no catalogue: one whole, one below a stem. The first letters keep the two apart.
        var whole = "operator.w" + Generators.letterStrings(4, 8).next().toLowerCase(Locale.ROOT);
        var stem = "operator.s" + Generators.letterStrings(4, 8).next().toLowerCase(Locale.ROOT);
        var packed = Set.of(whole + "_slot", stem + ".back");

        assertAll(
                            () -> assertFalse(isPacked(whole, packed)),
                            () -> assertTrue(isPacked(whole + "_slot", packed)),
                            () -> assertTrue(isPacked(stem + ".", packed)),
                            () -> assertTrue(isPacked(stem, packed)),
                            () -> assertFalse(isPacked(stem + "s", packed)));
    }

    /**
     * @param key    a text of the catalogue as production code names it
     * @param packed the keys of the packs
     * @return whether the packs hold the key itself, or keys below it: a stem ends where a part of a key
     *         ends, so a key that only begins with the same letters is not below it
     */
    private static boolean isPacked(String key, Set<String> packed) {
        var stem = key.endsWith(".") ? key : key + ".";
        return packed.contains(key) || packed.stream().anyMatch(text -> text.startsWith(stem));
    }

    @Test
    @DisplayName("the test reads the packs and the sources it is about")
    void readsPacksAndSources() throws Exception {
        assertFalse(keys("en").isEmpty());
        for (var locale : locales()) {
            assertEquals(keys("en"), keys(locale), locale);
        }
        assertFalse(literals().isEmpty());
        assertFalse(settingsStates().isEmpty());
        assertEquals(Set.of("operator.credentials.not_present.fix"), localFixKeys());
    }

    private static Set<String> locales() {
        return MessageCatalogue.SUPPORTED_LOCALES;
    }

    private static Set<String> composedKeys() throws IOException {
        var keys = new TreeSet<String>();
        settingsStates().forEach(state -> keys.add("onboard." + state + ".title"));
        PlanSettingsDialogue.GROUPS.forEach(group -> keys.add(PlanSettingsDialogue.PREFIX + group));
        for (var mode : DocumentsMode.values()) {
            keys.add("onboard.settings.documents." + mode.wireValue());
            keys.add("onboard.settings.documents." + mode.wireValue() + "_text");
        }
        keys.addAll(localFixKeys());
        return keys;
    }

    /** A call of {@code RefusalRenderer.local}: its third argument is the key, a text or a constant of the file. */
    private static final Pattern LOCAL_REFUSAL = Pattern.compile(
                        "RefusalRenderer\\.local\\(\\s*[^,;]+,\\s*[^,;]+,\\s*(\"[^\"]+\"|[A-Z][A-Z0-9_]*)\\s*,");

    /**
     * @return the fix lines {@code RefusalRenderer.local} composes: {@code <key>.fix} for the key of
     *         every call production code makes, where the packs hold that text, as the renderer asks
     */
    private static Set<String> localFixKeys() throws IOException {
        var packed = packed("en");
        var keys = new TreeSet<String>();
        for (var source : productionFiles()) {
            var text = Files.readString(source);
            var calls = LOCAL_REFUSAL.matcher(text);
            while (calls.find()) {
                var fix = keyOf(calls.group(1), text, source) + ".fix";
                if (packed.contains(fix) && FAMILIES.matcher(fix).matches()) {
                    keys.add(fix);
                }
            }
        }
        return keys;
    }

    /** @return the key an argument names: the text itself, or the text of the constant the file declares */
    private static String keyOf(String argument, String text, Path source) {
        if (argument.startsWith("\"")) {
            return argument.substring(1, argument.length() - 1);
        }
        var constant = Pattern.compile("String\\s+" + argument + "\\s*=\\s*\"([^\"]+)\"").matcher(text);
        assertTrue(constant.find(), () -> source + " declares no text for " + argument);
        return constant.group(1);
    }

    /** @return the ids of the settings' states, from which a client composes {@code onboard.<state>.title} */
    private static List<String> settingsStates() throws IOException {
        var scenario = JsonTree.asObject(JsonTree.parse(Files.readString(STATES)));
        var states = JsonTree.object(scenario, "states");
        return states == null ? List.of()
                            : states.keySet().stream().filter(state -> state.startsWith("settings.")).toList();
    }

    private static Set<String> keys(String locale) throws IOException {
        var keys = packed(locale);
        keys.removeIf(key -> !FAMILIES.matcher(key).matches());
        return keys;
    }

    private static Set<String> packed(String locale) throws IOException {
        var keys = new TreeSet<String>();
        try (Stream<Path> packs = Files.list(Path.of("../pm-api/src/main/resources/messages"))) {
            for (var pack : packs.filter(path -> path.toString().endsWith("." + locale + ".properties")).toList()) {
                var properties = new Properties();
                try (var reader = Files.newBufferedReader(pack, StandardCharsets.UTF_8)) {
                    properties.load(reader);
                }
                keys.addAll(properties.stringPropertyNames());
            }
        }
        return keys;
    }

    /** @return every quoted text of the production sources that is a key of the families, no prefix of one */
    private static Set<String> literals() throws IOException {
        var quoted = Pattern.compile("[\"'`](" + FAMILIES.pattern().replace("..+", ".[\\w.-]*[\\w-]") + ")[\"'`]");
        var found = new TreeSet<String>();
        for (var source : productionFiles()) {
            var matcher = quoted.matcher(Files.readString(source));
            while (matcher.find()) {
                found.add(matcher.group(1));
            }
        }
        return found;
    }

    private static List<Path> productionFiles() throws IOException {
        var files = new ArrayList<Path>();
        for (var root : SOURCES) {
            try (Stream<Path> paths = Files.walk(root)) {
                paths.filter(path -> path.toString().matches(".*\\.(?:java|ts|js|svelte)"))
                                    .filter(path -> !path.toString().contains(".test."))
                                    .filter(path -> !path.toString().contains("/routes/dev/"))
                                    .forEach(files::add);
            }
        }
        return files;
    }
}
