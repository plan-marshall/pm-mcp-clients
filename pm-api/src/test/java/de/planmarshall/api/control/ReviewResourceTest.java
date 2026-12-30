/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.control;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import de.planmarshall.api.json.JsonFormatException;

/**
 * The review of an epic's register: the defaults of a review that names only itself, the open items
 * it shows, and the identifiers its codec requires.
 */
@DisplayName("ReviewResource")
@EnableGeneratorController
class ReviewResourceTest {

    private static String text() {
        return Generators.nonBlankStrings().next();
    }

    /** Every kind the client knows, and one it does not. */
    private static Stream<String> kinds() {
        return Stream.concat(Stream.of(ReviewProposal.Kind.values()).map(ReviewProposal.Kind::wireValue),
                Stream.of("merge"));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("kinds")
    @DisplayName("Should carry an item's proposal with its kind and rationale, also one of an unknown kind")
    void shouldCarryTheProposal(String kind) throws Exception {
        var proposal = Map.<String, Object>of("kind", kind, "rationale", text());

        var item = ReviewItemResource.fromMap(Map.of("item_id", text(), "proposal", proposal));

        assertEquals(proposal, item.toMap().get("proposal"));
    }

    @Test
    @DisplayName("Should read an item whose proposal is not made yet, and one without a rationale, as without one")
    void shouldReadAMissingProposal() {
        var none = new HashMap<String, Object>();
        none.put("item_id", text());
        none.put("proposal", null);

        assertAll(
                () -> assertFalse(ReviewItemResource.fromMap(none).toMap().containsKey("proposal")),
                () -> assertFalse(ReviewItemResource.fromMap(Map.of("item_id", text(), "proposal", Map.of("kind", "drop")))
                        .toMap().containsKey("proposal")));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("kinds")
    @DisplayName("Should answer a known proposal, and decide the item only where it needs no plan and no trigger")
    void shouldAnswerTheProposal(String kind) {
        var item = new ReviewItemResource(text(), null, text(), List.of(), text(), null, null,
                new ReviewProposal(kind, text()), text());

        assertAll(
                () -> assertEquals(!"merge".equals(kind), item.hasProposalToAnswer()),
                () -> assertEquals(Set.of("keep", "drop").contains(kind), item.isDecidedByItsProposal()));
    }

    @Test
    @DisplayName("Should answer no proposal of an item without one, and none that names no version it was seen at")
    void shouldAnswerNothingUnbound() throws Exception {
        var unversioned = ReviewItemResource.fromMap(Map.of("item_id", text(), "version", " ", "proposal",
                Map.of("kind", "keep", "rationale", text())));

        assertAll(
                () -> assertFalse(item(text(), "open").hasProposalToAnswer()),
                () -> assertFalse(item(text(), "open").isDecidedByItsProposal()),
                () -> assertFalse(unversioned.hasProposalToAnswer()),
                () -> assertFalse(unversioned.isDecidedByItsProposal()),
                () -> assertFalse(unversioned.toMap().containsKey("version")));
    }

    @Test
    @DisplayName("Should carry the version of the record an item stands on")
    void shouldCarryTheVersion() throws Exception {
        var version = text();

        assertEquals(version, ReviewItemResource.fromMap(Map.of("item_id", text(), "version", version)).toMap()
                .get("version"));
    }

    @ParameterizedTest(name = "{0}, read back: {1}")
    @CsvSource({"item, false, EDIT", "confirm-plan, false, EDIT", "read-back, true, INSTRUCT_AGAIN",
            "read-back-plan, true, INSTRUCT_AGAIN", "instruct, false,", "instruct-plan, false,"})
    @DisplayName("Should name the act that opens an instruction in the review's state, and none where it is open")
    void shouldNameTheInstructionOpener(String state, boolean readBack, ReviewItemAction opener) throws Exception {
        var map = new HashMap<String, Object>(Map.of("review_id", text(), "epic_id", text(), "state", state));
        if (readBack) {
            map.put("read_back", Map.of("kind", "rules", "before", text(), "after", text()));
        }

        assertEquals(opener, ReviewResource.fromMap(map).instructionOpener());
    }

    @Test
    @DisplayName("Should name each act as the route does")
    void shouldNameTheActs() {
        assertEquals(List.of("keep", "drop", "promote", "edit", "instruct", "accept", "instruct_again", "discard", "stage",
                "back"), Stream.of(ReviewItemAction.values()).map(ReviewItemAction::wireValue).toList());
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(ReviewDisposition.class)
    @DisplayName("Should read an item by its disposition and write it under that name, never as state")
    void shouldReadTheDisposition(ReviewDisposition disposition) throws Exception {
        var wire = disposition.value();
        var item = ReviewItemResource.fromMap(Map.of("item_id", text(), "disposition", wire));

        assertAll(
                () -> assertEquals(disposition, item.disposition()),
                () -> assertEquals(wire, item.toMap().get("disposition")),
                () -> assertFalse(item.toMap().containsKey("state")),
                () -> assertEquals(item, ReviewItemResource.fromJson(item.toJson())));
    }

    @Test
    @DisplayName("Should not read the disposition of an item from a member state")
    void shouldNotReadState() throws Exception {
        var item = ReviewItemResource.fromMap(Map.of("item_id", text(), "state", "kept"));

        assertEquals(ReviewDisposition.OPEN, item.disposition());
    }

    private static ReviewItemResource item(String id, String state) {
        return new ReviewItemResource(id, null, text(), List.of(), text(), null, ReviewDisposition.parse(state),
                null, null);
    }

    @Test
    @DisplayName("should read a review that names only itself as an open, empty findings review")
    void shouldDefaultAMinimalReview() throws Exception {
        var reviewId = text();
        var epicId = text();

        var review = ReviewResource.fromMap(Map.of("review_id", reviewId, "epic_id", epicId));

        assertAll(
                () -> assertEquals("findings", review.register()),
                () -> assertEquals("open", review.state()),
                () -> assertTrue(review.items().isEmpty()),
                () -> assertEquals(0, review.decided()),
                () -> assertEquals(0, review.total()),
                () -> assertNull(review.draftedPlan()),
                () -> assertFalse(review.toMap().containsKey("drafted_plan")),
                () -> assertFalse(review.toMap().containsKey("read_back")),
                () -> assertEquals(review, ReviewResource.fromJson(review.toJson())));
    }

    @Test
    @DisplayName("should replace a blank register and state and absent items of a constructed review")
    void shouldDefaultBlankMembers() {
        var blank = " ".repeat(Generators.integers(0, 3).next());

        var review = new ReviewResource(text(), text(), blank, null, 0, 0, blank, null, null);

        assertAll(
                () -> assertEquals("findings", review.register()),
                () -> assertEquals("open", review.state()),
                () -> assertTrue(review.items().isEmpty()));
    }

    @ParameterizedTest(name = "without {0}")
    @ValueSource(strings = {"review_id", "epic_id"})
    @DisplayName("should refuse a review without its id or its epic")
    void shouldRefuseAReviewWithoutItsIds(String missing) {
        var map = new HashMap<String, Object>(Map.of("review_id", text(), "epic_id", text()));
        map.remove(missing);

        assertThrows(JsonFormatException.class, () -> ReviewResource.fromMap(map));
    }

    @Test
    @DisplayName("should show only the undecided items as open and find an item by its id")
    void shouldFilterOpenItemsAndFindAnItem() {
        var decidedState = Arrays.stream(ReviewDisposition.values())
                .filter(disposition -> disposition != ReviewDisposition.OPEN)
                .findFirst().orElseThrow().value();
        var decided = item("F-0001", decidedState);
        var open = item("F-0002", ReviewDisposition.OPEN.value());

        var review = new ReviewResource(text(), text(), "findings", List.of(decided, open), 1, 2, "open", null,
                null);

        assertAll(
                () -> assertEquals(List.of(open), review.openItems()),
                () -> assertEquals(open, review.item("F-0002")),
                () -> assertNull(review.item("F-0003")));
    }
}
