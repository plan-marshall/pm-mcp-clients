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

import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;

/**
 * The texts of the fields the operator chooses an identity mark with ({@code common.mark.*}), in
 * English and German: the literal wording of every field text, a name for each of the ten colours
 * and the twenty-four glyphs, and the sentences built from the members of a refusal.
 *
 * <p>The German values follow the German rule set of PLAN-11: sentences address the reader with
 * <em>du</em>, and no English noun stands inside a German sentence.
 */
@DisplayName("Identity mark catalogue texts")
@EnableGeneratorController
class IdentityMarkCatalogueTest {

    private static final String PREFIX = "common.mark.";

    /** The ten identity colours, in the order of the palette. */
    private static final List<String> HUES = List.of("indigo", "ocean", "lagoon", "pine", "moss", "ochre", "rust",
            "brick", "plum", "slate");

    /** The twenty-four glyphs, in the order of the grid. */
    private static final List<String> GLYPHS = List.of("feather", "wave", "mountain", "flame", "drop", "key",
            "compass", "anchor", "cup", "moon", "cloud", "rocket", "bridge", "leaf", "gem", "tree", "fish", "sprout",
            "bolt", "spark", "planet", "shell", "lantern", "kite");

    /** A German value must not keep one of these English words of the English pack. */
    private static final Pattern ENGLISH_WORDS = Pattern.compile(
            "\\b(Letters|Glyph|Colour|Preview|Tone|Tones|Mark|Save|Take|Free|pairs|proposed|uses)\\b");

    /** A placeholder of a text: its name is a key of the wire, the same in every language. */
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{[a-z_]+}");

    private static String text(String locale, String key) {
        return MessageCatalogue.get(locale, PREFIX + key);
    }

    private static TreeSet<String> markKeys(String locale) {
        return MessageCatalogue.getMessages(locale, "common").keySet().stream()
                .filter(key -> key.startsWith(PREFIX))
                .collect(Collectors.toCollection(TreeSet::new));
    }

    @ParameterizedTest(name = "{0}")
    @DisplayName("the field texts are literal in English and German")
    @CsvSource(delimiter = '|', textBlock = """
            title                | Identity mark | Kennzeichen
            letters              | Letters | Buchstaben
            letters.hint         | Two characters: a letter, then a letter or a digit. Empty the field to take the proposal again. | Zwei Zeichen: ein Buchstabe, dann ein Buchstabe oder eine Ziffer. Leere das Feld, um den Vorschlag wieder zu übernehmen.
            letters.invalid      | Enter a letter, then a letter or a digit. | Gib einen Buchstaben ein, dann einen Buchstaben oder eine Ziffer.
            in_use               | {holder} uses {pair}. Free pairs: {pairs}. | {holder} verwendet {pair}. Freie Paare: {pairs}.
            in_use.none_free     | {holder} uses {pair}. | {holder} verwendet {pair}.
            take                 | Take {pair} | {pair} übernehmen
            kind                 | Mark | Zeichen
            kind.letters         | Letters | Buchstaben
            kind.glyph           | Glyph | Symbol
            kind.letters.note    | The tile shows the letters. | Die Kachel zeigt die Buchstaben.
            kind.glyph.note      | The glyph stands in the tile; the letters stay the name of the mark. | Das Symbol steht in der Kachel; die Buchstaben bleiben der Name des Kennzeichens.
            glyphs               | Glyph | Symbol
            colour               | Colour | Farbe
            colour.proposed      | {colour} (proposed) | {colour} (vorgeschlagen)
            colour.hint.project  | Proposed: the least used colour among the active projects. | Vorgeschlagen: die am wenigsten verwendete Farbe unter den aktiven Projekten.
            colour.hint.epic     | Proposed: the least used tone among the other active epics of the project. | Vorgeschlagen: der am wenigsten verwendete Ton unter den anderen aktiven Epics des Projekts.
            tones                | Tones of the project's colour | Töne der Projektfarbe
            tone                 | Tone {number} | Ton {number}
            other_colours        | Other colours | Andere Farben
            epic_back            | The tile behind always takes the project's colour. | Die Kachel dahinter hat immer die Farbe des Projekts.
            preview              | Preview | Vorschau
            preview.others       | Beside the others | Neben den anderen
            proposal_failed      | The proposed mark could not be read. | Das vorgeschlagene Kennzeichen konnte nicht gelesen werden.
            held_failed          | The mark of the project could not be read. | Das Kennzeichen des Projekts konnte nicht gelesen werden.
            save                 | Save the mark | Kennzeichen speichern
            saved                | The mark is saved. | Das Kennzeichen ist gespeichert.
            save_failed          | The mark could not be saved. | Das Kennzeichen konnte nicht gespeichert werden.
            """)
    void fieldTexts(String key, String english, String german) {
        assertAll(
                () -> assertEquals(english, text("en", key), "en " + key),
                () -> assertEquals(german, text("de", key), "de " + key));
    }

    @ParameterizedTest(name = "{0}")
    @DisplayName("each of the ten colours has its name in English and German")
    @CsvSource({"indigo,Indigo,Indigo", "ocean,Ocean,Ozean", "lagoon,Lagoon,Lagune", "pine,Pine,Kiefer",
            "moss,Moss,Moos", "ochre,Ochre,Ocker", "rust,Rust,Rost", "brick,Brick,Ziegel", "plum,Plum,Pflaume",
            "slate,Slate,Schiefer"})
    void colourNames(String hue, String english, String german) {
        assertAll(
                () -> assertEquals(english, text("en", "colour." + hue)),
                () -> assertEquals(german, text("de", "colour." + hue)));
    }

    @ParameterizedTest(name = "{0}")
    @DisplayName("each of the twenty-four glyphs has its name in English and German")
    @CsvSource({"feather,Feather,Feder", "wave,Wave,Welle", "mountain,Mountain,Berg", "flame,Flame,Flamme",
            "drop,Drop,Tropfen", "key,Key,Schlüssel", "compass,Compass,Kompass", "anchor,Anchor,Anker",
            "cup,Cup,Tasse", "moon,Moon,Mond", "cloud,Cloud,Wolke", "rocket,Rocket,Rakete", "bridge,Bridge,Brücke",
            "leaf,Leaf,Blatt", "gem,Gem,Edelstein", "tree,Tree,Baum", "fish,Fish,Fisch", "sprout,Sprout,Spross",
            "bolt,Bolt,Blitz", "spark,Spark,Funke", "planet,Planet,Planet", "shell,Shell,Muschel",
            "lantern,Lantern,Laterne", "kite,Kite,Drachen"})
    void glyphNames(String glyph, String english, String german) {
        assertAll(
                () -> assertEquals(english, text("en", "glyph." + glyph)),
                () -> assertEquals(german, text("de", "glyph." + glyph)));
    }

    @Test
    @DisplayName("the packs name exactly the ten colours and the twenty-four glyphs, and the same keys")
    void closedSets() {
        var english = markKeys("en");
        var expectedNames = new TreeSet<String>();
        HUES.forEach(hue -> expectedNames.add(PREFIX + "colour." + hue));
        GLYPHS.forEach(glyph -> expectedNames.add(PREFIX + "glyph." + glyph));
        var named = english.stream()
                .filter(key -> key.startsWith(PREFIX + "glyph.")
                        || key.startsWith(PREFIX + "colour.") && !key.startsWith(PREFIX + "colour.hint.")
                        && !key.equals(PREFIX + "colour.proposed"))
                .collect(Collectors.toCollection(TreeSet::new));

        assertAll(
                () -> assertEquals(expectedNames, named, "the colour and glyph names"),
                () -> assertEquals(english, markKeys("de"), "the keys of both packs"),
                () -> assertEquals(62, english.size(), "28 field texts, 10 colours and 24 glyphs"));
    }

    @Test
    @DisplayName("a refused pair is said with its holder and the free pairs the runtime sent")
    void refusalSentences() {
        var holder = Generators.letterStrings(3, 12).next();
        var pair = Generators.letterStrings(2, 2).next().toUpperCase();
        var free = Generators.letterStrings(2, 2).next().toUpperCase() + ", "
                + Generators.letterStrings(2, 2).next().toUpperCase();
        var facts = Map.of("holder", holder, "pair", pair, "pairs", free);

        assertAll(
                () -> assertEquals(holder + " uses " + pair + ". Free pairs: " + free + ".",
                        MessageCatalogue.format("en", PREFIX + "in_use", facts)),
                () -> assertEquals(holder + " verwendet " + pair + ". Freie Paare: " + free + ".",
                        MessageCatalogue.format("de", PREFIX + "in_use", facts)),
                () -> assertEquals(holder + " uses " + pair + ".",
                        MessageCatalogue.format("en", PREFIX + "in_use.none_free", facts)),
                () -> assertEquals(holder + " verwendet " + pair + ".",
                        MessageCatalogue.format("de", PREFIX + "in_use.none_free", facts)),
                () -> assertEquals("Take " + pair, MessageCatalogue.format("en", PREFIX + "take", facts)),
                () -> assertEquals(pair + " übernehmen", MessageCatalogue.format("de", PREFIX + "take", facts)));
    }

    @Test
    @DisplayName("the proposed colour and a tone take their value")
    void valuesInTexts() {
        var tone = Generators.integers(1, 6).next();
        var colour = Generators.letterStrings(3, 10).next();

        assertAll(
                () -> assertEquals(colour + " (proposed)",
                        MessageCatalogue.format("en", PREFIX + "colour.proposed", Map.of("colour", colour))),
                () -> assertEquals(colour + " (vorgeschlagen)",
                        MessageCatalogue.format("de", PREFIX + "colour.proposed", Map.of("colour", colour))),
                () -> assertEquals("Tone " + tone,
                        MessageCatalogue.format("en", PREFIX + "tone", Map.of("number", tone))),
                () -> assertEquals("Ton " + tone,
                        MessageCatalogue.format("de", PREFIX + "tone", Map.of("number", tone))));
    }

    @Test
    @DisplayName("no German text keeps an English word of the English pack")
    void germanTextsAreGerman() {
        var english = MessageCatalogue.getMessages("en", "common");
        var violations = MessageCatalogue.getMessages("de", "common").entrySet().stream()
                .filter(entry -> entry.getKey().startsWith(PREFIX))
                // Indigo and Planet are spelt alike in both languages.
                .filter(entry -> ENGLISH_WORDS.matcher(PLACEHOLDER.matcher(entry.getValue()).replaceAll("")).find()
                        || entry.getValue().equals(english.get(entry.getKey()))
                        && !List.of("Indigo", "Planet").contains(entry.getValue()))
                .map(entry -> entry.getKey() + "=" + entry.getValue())
                .toList();

        assertFalse(markKeys("de").isEmpty(), "the German pack carries the mark's texts");
        assertEquals(List.of(), violations, "German values that are English");
    }
}
