/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.message;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;

@DisplayName("Decomposition message catalogue")
@EnableGeneratorController
class DecompositionCatalogueTest {

    /** Production sources: Java, and the web app's modules and components without their tests. */
    private static final Pattern SOURCE = Pattern.compile("(?!.*\\.(?:test|spec)\\.).*\\.(?:java|js|svelte)");


    @Test
    @DisplayName("loads the decomposition area in English and German with identical keys")
    void shouldLoadDecompositionAreaInEnglishAndGerman() {
        var en = MessageCatalogue.getMessages("en", "decomposition");
        var de = MessageCatalogue.getMessages("de", "decomposition");

        assertFalse(en.isEmpty(), "English decomposition messages must not be empty");
        assertFalse(de.isEmpty(), "German decomposition messages must not be empty");
        assertEquals(new TreeSet<>(en.keySet()), new TreeSet<>(de.keySet()),
                "Keys in English and German decomposition message packs must match exactly");
    }

    @Test
    @DisplayName("contains every key of the decomposition that the code of a client names")
    void shouldContainAllSpecificationKeys() throws Exception {
        var en = MessageCatalogue.getMessages("en", "decomposition");

        // The set is read from the code of both clients, never kept beside it: a key one of them names and no
        // pack holds would be printed as the key.
        var requiredKeys = namedKeys();
        assertFalse(requiredKeys.isEmpty(), "the sources that name the keys were read");

        for (var key : requiredKeys) {
            assertTrue(en.containsKey(key), "Key '" + key + "' must exist in decomposition.en.properties");
            assertNotNull(en.get(key), "Value for '" + key + "' must not be null");
            assertFalse(en.get(key).isBlank(), "Value for '" + key + "' must not be blank");
        }
    }

    @Test
    @DisplayName("is part of the supported areas so both clients can load it")
    void shouldBePartOfTheSupportedAreas() {
        assertTrue(MessageCatalogue.SUPPORTED_AREAS.contains("decomposition"),
                "The decomposition area must be registered so both clients can load it");
    }

    @Test
    @DisplayName("formats the parameterized and pluralized decomposition messages")
    void shouldFormatParameterizedDecompositionMessages() {
        assertEquals("drafting WS-2",
                MessageCatalogue.format("en", "decomposition.drafting", Map.of("workstream", "WS-2")));
        assertEquals("2 plans",
                MessageCatalogue.format("en", "decomposition.plans", Map.of("count", 2)));
        assertEquals("1 plan",
                MessageCatalogue.format("en", "decomposition.plans", Map.of("count", 1)));

        assertEquals("relay-hardening: 2 workstreams, 4 plans committed",
                MessageCatalogue.format("en", "decomposition.committed",
                        Map.of("epic", "relay-hardening", "workstreams", 2, "plans", 4)));
        assertEquals("relay-hardening: 3 workstreams, 1 changed, 1 new, 1 dropped",
                MessageCatalogue.format("en", "decomposition.recommitted",
                        Map.of("epic", "relay-hardening", "workstreams", 3, "changed", 1, "new", 1, "dropped", 1)));

        assertEquals("changed",
                MessageCatalogue.format("en", "decomposition.change", Map.of("change", "changed")));
        assertEquals("1 check fails",
                MessageCatalogue.format("en", "decomposition.checks_fail", Map.of("count", 1)));

        // The line after `committed` is one key for both pages that agree a decomposition.
        assertEquals("can start now: relay-cursor-order; it starts none by itself",
                MessageCatalogue.format("en", "start.decomposition.then",
                        Map.of("mode", "manual", "plans", "relay-cursor-order", "running", 0, "scope", 1)));
        assertEquals("the epic starts its plans by itself (1 of 2 at once)",
                MessageCatalogue.format("en", "start.decomposition.then",
                        Map.of("mode", "automatic", "plans", "", "running", 1, "scope", 2)));
        assertEquals("the epic starts its plans by itself, up to 2 at once",
                MessageCatalogue.format("en", "start.decomposition.then",
                        Map.of("mode", "automatic_uncounted", "plans", "", "running", 0, "scope", 2)));
        assertEquals("das Epic startet seine Pl\u00e4ne selbst (1 von 2 gleichzeitig)",
                MessageCatalogue.format("de", "start.decomposition.then",
                        Map.of("mode", "automatic", "plans", "", "running", 1, "scope", 2)));
        assertTrue(MessageCatalogue.getMessages("en", "decomposition").keySet().stream()
                .noneMatch("decomposition.then"::equals), "the line has one spelling, in the start pack");

        assertEquals("The draft changed while you agreed. Read it and agree again.",
                MessageCatalogue.format("en", "decomposition.agree_changed", Map.of()));
        assertEquals("Der Entwurf hat sich ge\u00e4ndert, w\u00e4hrend du zugestimmt hast. Lies ihn und stimme erneut zu.",
                MessageCatalogue.format("de", "decomposition.agree_changed", Map.of()));

        assertEquals("relay-hardening \u00b7 Zerlegung",
                MessageCatalogue.format("de", "decomposition.title", Map.of("epic", "relay-hardening")));
    }

    @Test
    @DisplayName("says an overlap by the other plans alone, in one spelling for both clients")
    void shouldSayAnOverlapByTheOtherPlansInOneSpelling() {
        var plans = Generators.letterStrings(4, 12).next();

        assertEquals("surface overlaps " + plans,
                MessageCatalogue.format("en", "decomposition.overlaps", Map.of("plans", plans)));
        assertEquals("Bereich \u00fcberschneidet sich mit " + plans,
                MessageCatalogue.format("de", "decomposition.overlaps", Map.of("plans", plans)));
        // The runtime writes the sentence with the paths: a key that took it as its `paths` put the sentence
        // into itself. Neither pack keeps that spelling.
        for (var locale : MessageCatalogue.SUPPORTED_LOCALES) {
            assertFalse(MessageCatalogue.getMessages(locale, "decomposition").containsKey("decomposition.overlap"),
                    "the decomposition pack keeps no key that nests the runtime's sentence, in " + locale);
            assertFalse(MessageCatalogue.getMessages(locale, "start").containsKey("start.decomposition.overlap"),
                    "the start pack keeps no key that nests the runtime's sentence, in " + locale);
        }
    }

    /** @return every key of the area that the production code of a client names */
    private static Set<String> namedKeys() throws IOException {
        var named = Pattern.compile("[\"'`](decomposition\\.[a-z0-9_.]+)[\"'`]");
        var keys = new TreeSet<String>();
        // The two clients name the keys; the contract itself names none of this area.
        for (var root : List.of(Path.of("../pm-operator/src/main/java"), Path.of("../pm-web-app/src"))) {
            var ofRoot = new TreeSet<String>();
            try (Stream<Path> files = Files.walk(root)) {
                for (var file : files.filter(path -> SOURCE.matcher(path.getFileName().toString()).matches())
                        .toList()) {
                    named.matcher(Files.readString(file)).results().map(match -> match.group(1)).forEach(ofRoot::add);
                }
            }
            // A root that names none was not read as it is meant to be: the keys of the others prove nothing for it.
            assertFalse(ofRoot.isEmpty(), root + " names no key of the area");
            keys.addAll(ofRoot);
        }
        return keys;
    }
}
