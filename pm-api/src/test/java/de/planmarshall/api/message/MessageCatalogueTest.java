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

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;

@EnableGeneratorController
class MessageCatalogueTest {

    @Test
    void shouldExposeSupportedLocalesAndAreas() {
        var meta = MessageCatalogue.getAvailableLocalesAndAreas();
        assertNotNull(meta);
        assertTrue(meta.containsKey("locales"));
        assertTrue(meta.containsKey("areas"));
    }

    @Test
    void shouldLoadAllAreasForEnglishAndGerman() {
        var enAll = MessageCatalogue.getMessages("en", "all");
        var deAll = MessageCatalogue.getMessages("de", "all");

        assertFalse(enAll.isEmpty(), "English messages should not be empty");
        assertFalse(deAll.isEmpty(), "German messages should not be empty");

        // Completeness check required by module-structure.adoc:
        // A key missing in a pack fails the build, and a key in a pack and not in English fails it too.
        var enKeys = new TreeSet<>(enAll.keySet());
        var deKeys = new TreeSet<>(deAll.keySet());

        var missingInDe = new TreeSet<>(enKeys);
        missingInDe.removeAll(deKeys);

        var extraneousInDe = new TreeSet<>(deKeys);
        extraneousInDe.removeAll(enKeys);

        assertTrue(missingInDe.isEmpty(), "Keys missing in German translation: " + missingInDe);
        assertTrue(extraneousInDe.isEmpty(), "Keys in German but missing in English: " + extraneousInDe);
    }

    /**
     * The keys whose arguments differ between the packs by contract. The {@code epic.launchable}
     * event carries {@code plans} (the plan ids the subject names) and {@code count} (their number);
     * German needs the number for the verb's agreement, English names the list alone. The event's
     * contract fixes the arguments, so the packs are not made to agree here.
     */
    private static final Set<String> ASYMMETRIC_ARGUMENTS =
            Set.of("report.subject.epic_launchable");

    @Test
    @DisplayName("every key of every area carries the same ICU argument names in English and German")
    void shouldAgreeOnTheIcuArgumentsOfEveryKey() {
        var mismatches = new TreeSet<String>();

        for (String area : MessageCatalogue.SUPPORTED_AREAS) {
            var en = MessageCatalogue.getMessages("en", area);
            var de = MessageCatalogue.getMessages("de", area);
            for (var entry : en.entrySet()) {
                if (ASYMMETRIC_ARGUMENTS.contains(entry.getKey())) {
                    continue;
                }
                var german = de.get(entry.getKey());
                if (german == null) {
                    mismatches.add(entry.getKey() + ": missing in de");
                    continue;
                }
                var englishArguments = argumentsOf(entry.getValue());
                var germanArguments = argumentsOf(german);
                if (!englishArguments.equals(germanArguments)) {
                    mismatches.add(entry.getKey() + ": en reads " + englishArguments
                            + ", de reads " + germanArguments);
                }
            }
        }

        assertTrue(mismatches.isEmpty(), "Both languages must carry the same ICU arguments: " + mismatches);
    }

    /**
     * The ICU arguments a message declares: the message's own placeholders and the placeholders
     * inside the branch texts of a plural or select. A selector's value is literal text, a
     * placeholder inside it is not.
     *
     * @param template an ICU message
     * @return the argument names it declares, sorted
     */
    private static TreeSet<String> argumentsOf(String template) {
        var names = new TreeSet<String>();
        addMessageArguments(template, 0, template.length(), names);
        return names;
    }

    /** Scans one message — a template or a branch text — for the placeholders it declares. */
    private static void addMessageArguments(String message, int from, int to, Set<String> names) {
        var index = from;
        while (index < to) {
            if (message.charAt(index) != '{') {
                index++;
                continue;
            }
            var close = matchingBrace(message, index, to);
            if (close < 0) {
                return;
            }
            addPlaceholderArguments(message.substring(index + 1, close), names);
            index = close + 1;
        }
    }

    /** @return the index of the brace closing the one at {@code open}, or {@code -1} */
    private static int matchingBrace(String message, int open, int to) {
        var depth = 0;
        for (var index = open; index < to; index++) {
            var ch = message.charAt(index);
            if (ch == '{') {
                depth++;
            } else if (ch == '}' && --depth == 0) {
                return index;
            }
        }
        return -1;
    }

    /** Adds one placeholder's own name and, for a plural or select, its branches' arguments. */
    private static void addPlaceholderArguments(String content, Set<String> names) {
        var trimmed = content.strip();
        var nameEnd = identifierEnd(trimmed);
        var commaAt = nameEnd;
        while (commaAt < trimmed.length() && Character.isWhitespace(trimmed.charAt(commaAt))) {
            commaAt++;
        }
        if (nameEnd == 0 || (commaAt < trimmed.length() && trimmed.charAt(commaAt) != ',')) {
            return;
        }
        names.add(trimmed.substring(0, nameEnd));
        if (commaAt == trimmed.length()) {
            return;
        }
        var rest = trimmed.substring(commaAt + 1).strip();
        var typeEnd = identifierEnd(rest);
        var type = rest.substring(0, typeEnd);
        if ("plural".equals(type) || "select".equals(type) || "selectordinal".equals(type)) {
            addBranchArguments(rest.substring(typeEnd), names);
        }
    }

    /** Scans a plural's or select's {@code selector {message}} list for its messages' arguments. */
    private static void addBranchArguments(String selectors, Set<String> names) {
        var index = 0;
        while (index < selectors.length()) {
            if (selectors.charAt(index) != '{') {
                index++;
                continue;
            }
            var close = matchingBrace(selectors, index, selectors.length());
            if (close < 0) {
                return;
            }
            addMessageArguments(selectors, index + 1, close, names);
            index = close + 1;
        }
    }

    /** @return the index after the identifier at the start of {@code text}, or {@code 0} */
    private static int identifierEnd(String text) {
        if (text.isEmpty() || !(Character.isLetter(text.charAt(0)) || text.charAt(0) == '_')) {
            return 0;
        }
        var end = 1;
        while (end < text.length()
                && (Character.isLetterOrDigit(text.charAt(end)) || text.charAt(end) == '_')) {
            end++;
        }
        return end;
    }

    @Test
    void shouldVerifyAreaIsolation() {
        for (String area : MessageCatalogue.SUPPORTED_AREAS) {
            var enArea = MessageCatalogue.getMessages("en", area);
            var deArea = MessageCatalogue.getMessages("de", area);

            assertFalse(enArea.isEmpty(), "Area '" + area + "' must contain messages in en");
            assertFalse(deArea.isEmpty(), "Area '" + area + "' must contain messages in de");
            assertEquals(enArea.keySet(), deArea.keySet(), "Area '" + area + "' key sets must match between en and de");

            for (var entry : enArea.entrySet()) {
                assertFalse(entry.getValue().isBlank(), "Key '" + entry.getKey() + "' must not be blank in en");
            }
            for (var entry : deArea.entrySet()) {
                assertFalse(entry.getValue().isBlank(), "Key '" + entry.getKey() + "' must not be blank in de");
            }
        }
    }

    @Test
    @DisplayName("should serve the area intent as a pack of its own")
    void shouldServeTheIntentArea() {
        var en = MessageCatalogue.getMessages("en", "intent");
        var de = MessageCatalogue.getMessages("de", "intent");

        assertAll(
                () -> assertTrue(MessageCatalogue.SUPPORTED_AREAS.contains("intent"),
                        "The area intent must be registered"),
                () -> assertFalse(en.isEmpty(), "The English intent pack must carry its texts"),
                () -> assertEquals(en.keySet(), de.keySet(), "Both packs must carry the same keys"),
                () -> assertTrue(en.keySet().stream().allMatch(key -> key.startsWith("intent.")),
                        "The area's keys all live in the area: " + en.keySet()));
    }

    @Test
    @DisplayName("should serve the area shortcuts as a pack of its own")
    void shouldServeTheShortcutsArea() {
        var en = MessageCatalogue.getMessages("en", "shortcuts");
        var de = MessageCatalogue.getMessages("de", "shortcuts");

        assertAll(
                () -> assertTrue(MessageCatalogue.SUPPORTED_AREAS.contains("shortcuts"),
                        "The area shortcuts must be registered"),
                () -> assertFalse(en.isEmpty(), "The English shortcuts pack must carry its texts"),
                () -> assertEquals(en.keySet(), de.keySet(), "Both packs must carry the same keys"),
                () -> assertTrue(en.keySet().stream().allMatch(key -> key.startsWith("shortcuts.")),
                        "The area's keys all live in the area: " + en.keySet()));
    }

    @Test
    void shouldFormatParameterizedMessages() {
        var formattedEn = MessageCatalogue.format("en", "web.pair.done.paired_as", Map.of("label", "Firefox"));
        assertEquals("Paired as Firefox", formattedEn);

        var formattedDe = MessageCatalogue.format("de", "web.pair.done.paired_as", Map.of("label", "Firefox"));
        assertEquals("Gekoppelt als Firefox", formattedDe);
    }

    @Test
    void shouldFallbackGracefullyForUnknownKeysAndLocales() {
        assertEquals("unknown.key", MessageCatalogue.format("en", "unknown.key", Map.of()));
        assertEquals("en", MessageCatalogue.normalizeLocale("fr"));
        assertEquals("de", MessageCatalogue.normalizeLocale("DE"));
    }

    @Test
    void shouldReturnEmptyMapForUnsupportedAreaWithoutCaching() {
        var result = MessageCatalogue.getMessages("en", "invalid_area_attack");
        assertTrue(result.isEmpty());
    }

    @Test
    void shouldNameTheShownReportsInTheMarkAllTitle() {
        var en = MessageCatalogue.getMessages("en", "reports");
        var de = MessageCatalogue.getMessages("de", "reports");

        assertAll(
                () -> assertEquals(
                        "Mark every shown report read without a filter, only the matching ones with one;"
                                + " older reports stay unread",
                        en.get("report.action.mark_all_read.title")),
                () -> assertEquals(
                        "Markiere ohne Filter jeden gezeigten Bericht als gelesen, mit Filter nur die passenden;"
                                + " ältere Berichte bleiben ungelesen",
                        de.get("report.action.mark_all_read.title")));
    }

    @Test
    void shouldNameTheThemesInGermanAsTheDesignDoes() {
        var de = MessageCatalogue.getMessages("de", "common");

        assertAll(
                () -> assertEquals("Helles Theme", de.get("dev.theme.light")),
                () -> assertEquals("Dunkles Theme", de.get("dev.theme.dark")));
    }

    @Test
    @DisplayName("Names a link that opens a new tab and the pull request chip in both languages")
    void shouldCarryTheLinkAndPullRequestChipTexts() {
        var number = String.valueOf(Generators.integers(1, 999).next());

        assertAll(
                () -> assertEquals("opens in a new tab",
                        MessageCatalogue.getMessages("en", "common").get("common.link.new_tab")),
                () -> assertEquals("öffnet in einem neuen Tab",
                        MessageCatalogue.getMessages("de", "common").get("common.link.new_tab")),
                () -> assertEquals("PR #" + number,
                        MessageCatalogue.format("en", "common.pull_request.chip", Map.of("number", number))),
                () -> assertEquals("PR #" + number,
                        MessageCatalogue.format("de", "common.pull_request.chip", Map.of("number", number))));
    }

    @ParameterizedTest(name = "common.kind.{0} is ''{1}'' and ''{2}''")
    @DisplayName("Carries the seven kind words of texts-and-languages.adoc, kinds")
    @CsvSource({
            "project, project, Projekt",
            "epic, epic, Epic",
            "plan, plan, Plan",
            "side_job, side job, Nebenarbeit",
            "decision, decision, Entscheidung",
            "report, report, Bericht",
            "machine, machine, Maschine"
    })
    void shouldCarryTheKindWords(String kind, String english, String german) {
        var key = "common.kind." + kind;

        assertAll(
                () -> assertEquals(english, MessageCatalogue.getMessages("en", "common").get(key)),
                () -> assertEquals(german, MessageCatalogue.getMessages("de", "common").get(key)));
    }

    @ParameterizedTest(name = "phase.name.{0} is ''{0}'' in both languages")
    @DisplayName("Carries the seven phase words of texts-and-languages.adoc, phases")
    @ValueSource(strings = {"init", "refine", "outline", "plan", "execute", "sanity-check", "finalize"})
    void shouldCarryThePhaseWords(String phase) {
        var key = "phase.name." + phase;

        assertAll(
                () -> assertEquals(phase, MessageCatalogue.getMessages("en", "common").get(key)),
                () -> assertEquals(phase, MessageCatalogue.getMessages("de", "common").get(key)));
    }

    @ParameterizedTest(name = "role.name.{0} is ''{0}'' in both languages")
    @DisplayName("Carries the role words of texts-and-languages.adoc, phases and roles")
    @ValueSource(strings = {"implement", "architecture", "outline", "enrich", "decompose", "settings"})
    void shouldCarryTheRoleWords(String role) {
        var key = "role.name." + role;

        assertAll(
                () -> assertEquals(role, MessageCatalogue.getMessages("en", "common").get(key)),
                () -> assertEquals(role, MessageCatalogue.getMessages("de", "common").get(key)));
    }

    @ParameterizedTest(name = "common.action.{0} is ''{1}'' and ''{2}''")
    @DisplayName("Carries the shared acts of texts-and-languages.adoc, keys")
    @CsvSource({
            "back, Back, Zurück",
            "cancel, Cancel, Abbrechen",
            "close, Close, Schließen",
            "later, Later, Später",
            "retry, Try again, Erneut versuchen",
            "save, Save, Speichern"
    })
    void shouldCarryTheSharedActs(String act, String english, String german) {
        var key = "common.action." + act;

        assertAll(
                () -> assertEquals(english, MessageCatalogue.getMessages("en", "common").get(key)),
                () -> assertEquals(german, MessageCatalogue.getMessages("de", "common").get(key)));
    }

    @Test
    @DisplayName("Gives the shared acts one key each: no retired act key survives in either pack")
    void shouldRetireTheDuplicateActKeys() {
        var retired = List.of(
                "web.common.back", "web.common.close", "web.common.save", "web.common.cancel",
                "web.common.retry", "common.actions.back", "common.actions.back.title",
                "common.back", "common.close", "common.save", "decision.waiver.later");
        var present = new ArrayList<String>();
        for (var locale : List.of("en", "de")) {
            var messages = MessageCatalogue.getMessages(locale, "all");
            for (String key : retired) {
                if (messages.containsKey(key)) {
                    present.add(locale + ":" + key);
                }
            }
        }

        assertTrue(present.isEmpty(), "a retired act key survives: " + present);
    }

    @Test
    @DisplayName("Carries the three marker words of components-tags.adoc, markers")
    void shouldCarryTheMarkerWords() {
        var en = MessageCatalogue.getMessages("en", "common");
        var de = MessageCatalogue.getMessages("de", "common");

        assertAll(
                () -> assertEquals("recommended", en.get("common.marker.recommended")),
                () -> assertEquals("empfohlen", de.get("common.marker.recommended")),
                () -> assertEquals("default", en.get("common.marker.default")),
                () -> assertEquals("Standard", de.get("common.marker.default")),
                () -> assertEquals("this one", en.get("common.marker.this_one")),
                () -> assertEquals("dieses Gerät", de.get("common.marker.this_one")));
    }

    @Test
    @DisplayName("no message pack has duplicate keys, read as the production loader reads them")
    void shouldHaveNoDuplicateKeysInAnyMessagePack() throws Exception {
        var duplicates = new ArrayList<String>();
        for (String area : MessageCatalogue.SUPPORTED_AREAS) {
            for (String locale : MessageCatalogue.SUPPORTED_LOCALES) {
                var path = "messages/" + area + "." + locale + ".properties";
                try (var stream = getClass().getClassLoader().getResourceAsStream(path)) {
                    assertNotNull(stream, "Missing resource: " + path);
                    try (var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                        duplicates.addAll(duplicateKeysOf(path, reader));
                    }
                }
            }
        }
        assertTrue(duplicates.isEmpty(), "Duplicate keys found in message packs:\n" + String.join("\n", duplicates));
    }

    /**
     * The packs are read with {@link Properties#load(java.io.Reader)}, which accepts whitespace as a
     * key separator as well: a scan for {@code =} and {@code :} alone would miss that form.
     *
     * @param path   the pack, for the message
     * @param reader its text
     * @return one entry per key the pack defines twice
     * @throws IOException when the pack cannot be read
     */
    private static List<String> duplicateKeysOf(String path, Reader reader) throws IOException {
        var seen = new HashSet<String>();
        var duplicates = new ArrayList<String>();
        var properties = new Properties() {
            @Override
            public synchronized Object put(Object key, Object value) {
                var name = String.valueOf(key);
                if (!seen.add(name)) {
                    duplicates.add(path + " duplicate key: " + name);
                }
                return super.put(key, value);
            }
        };
        properties.load(reader);
        return duplicates;
    }

    @Nested
    @DisplayName("an unknown key is its own template")
    class KeyAsTemplate {

        @Test
        @DisplayName("should substitute a typed placeholder without a body and keep it when its value is absent")
        void shouldSubstituteATypedPlaceholder() {
            var value = Generators.integers(0, 10_000).next();

            assertAll(
                    () -> assertEquals("n=" + value,
                            MessageCatalogue.format("n={count, number}", Map.of("count", value))),
                    () -> assertEquals("n={count, number}",
                            MessageCatalogue.format("n={count, number}", Map.of())),
                    () -> assertEquals("d=" + value,
                            MessageCatalogue.format("en", "d={when, date, short}", Map.of("when", value))),
                    () -> assertEquals("d={when, date, short}",
                            MessageCatalogue.format("en", "d={when, date, short}", Map.of())));
        }

        @Test
        @DisplayName("should keep an unclosed placeholder as written and read no parameters as none")
        void shouldKeepAnUnclosedPlaceholder() {
            var value = Generators.nonBlankStrings().next();

            assertAll(
                    () -> assertEquals("open {name", MessageCatalogue.format("en", "open {name",
                            Map.of("name", value))),
                    () -> assertEquals("p={name}", MessageCatalogue.format("en", "p={name}", null)));
        }

        @Test
        @DisplayName("should count a plural from a number written as text and ignore text after the last case")
        void shouldCountAPluralFromText() {
            var count = Generators.integers(2, 99).next();
            var template = "{n, plural, one {one file} other {# files} trailing}";

            assertAll(
                    () -> assertEquals(count + " files",
                            MessageCatalogue.format("en", template, Map.of("n", " " + count + " "))),
                    () -> assertEquals("one file", MessageCatalogue.format("en", template, Map.of("n", "1"))));
        }
    }

    @Test
    @DisplayName("should read a blank area and ALL in any case as every area")
    void shouldReadBlankAndUpperCaseAllAsEveryArea() {
        var all = MessageCatalogue.getMessages("en", "all");

        assertAll(
                () -> assertEquals(all, MessageCatalogue.getMessages("en", " ")),
                () -> assertEquals(all, MessageCatalogue.getMessages("en", "ALL")),
                () -> assertEquals(all, MessageCatalogue.getMessages("en", null)));
    }

    @Test
    @DisplayName("the resource bundle serves every area's keys for its locale, in the language asked for")
    void shouldServeTheCatalogueAsAResourceBundle() {
        var german = MessageCatalogue.resourceBundle("de");
        var unsupported = MessageCatalogue.resourceBundle("zz");

        assertAll(
                () -> assertEquals(MessageCatalogue.get("de", "plan.changes.title"),
                        german.getString("plan.changes.title")),
                () -> assertTrue(german.keySet().contains("plan.changes.file_not_found")),
                () -> assertTrue(german.keySet().contains("plan.changes.unavailable")),
                () -> assertEquals(MessageCatalogue.get("en", "plan.changes.not_captured"),
                        unsupported.getString("plan.changes.not_captured"),
                        "an unsupported locale reads English"),
                () -> assertFalse(unsupported.containsKey("no.such.key")));
    }

    @Test
    @DisplayName("a key read without parameters renders the locale's own text, and a selector key stays a template")
    void shouldGetAKeyWithoutParameters() {
        assertAll(
                () -> assertEquals(MessageCatalogue.format("de", "plan.changes.unavailable", Map.of()),
                        MessageCatalogue.get("de", "plan.changes.unavailable")),
                () -> assertEquals(MessageCatalogue.get("en", "common.unknown"),
                        MessageCatalogue.get("common.unknown")),
                () -> assertTrue(MessageCatalogue.get("de", "plan.changes.unavailable").contains("nderungen")),
                () -> assertTrue(MessageCatalogue.get("de", "operator.cleanup.durations.after")
                        .contains("{days, plural"), "a template is returned unevaluated: "
                        + MessageCatalogue.get("de", "operator.cleanup.durations.after")));
    }
}
