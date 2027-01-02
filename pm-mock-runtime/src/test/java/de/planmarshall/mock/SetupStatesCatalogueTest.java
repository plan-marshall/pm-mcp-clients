/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.mock;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;


import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import de.planmarshall.api.json.JsonTree;
import de.planmarshall.mock.runtime.MockRuntimeEngine;
import de.planmarshall.mock.scenario.ScenarioLoader;
import de.planmarshall.mock.scenario.StateDefinition;

/**
 * The states of the machine's setup the mock serves, held against the engine's state catalogue: a
 * state the engine does not define is either a known ask, named here with the others, or a defect
 * of the scenario. A client built against a state only the mock has works against no engine.
 *
 * <p>The catalogue is the engine's ({@code plan-marshall/pm-mcp-core},
 * {@code doc/specification/state-catalogue/14-machine-onboarding.adoc},
 * {@code 19-onboarding-aspects-models-providers.adoc} and {@code 21-kit-intake-and-harnesses.adoc},
 * read at {@code 8bb222261}). A test reads no document, so its ids stand here as literals: when the
 * catalogue gains or loses a state, this set follows by hand.
 */
@DisplayName("SetupStatesCatalogue")
class SetupStatesCatalogueTest {

    /** The states of the machine's setup the engine's catalogue defines, by file and in its order. */
    private static final Set<String> CATALOGUE = Stream.of("""
            onboard.entry onboard.mode onboard.auto onboard.language onboard.ecosystems
            onboard.harnesses onboard.models onboard.assign-roles onboard.credential-store
            onboard.providers onboard.plan-defaults onboard.next onboard.auto-result
            onboard.completed settings.choose settings.withdraw settings.remove-consent
            settings.documents-mode settings.diagrams-format settings.cleanup-durations
            settings.record settings.credential settings.store-credential
            settings.verify-providers settings.kit-intake settings.kit-check-consent
            onboard.kit-update auto.consent auto.run auto.result auto.started auto.declined
            auto.finished auto.change language.detect language.choose language.record
            ecosystems.consent ecosystems.scan ecosystems.choose ecosystems.record
            """, """
            catalogue.consent catalogue.models catalogue.advise catalogue.select catalogue.record
            roles.load roles.default roles.review roles.consent roles.propose roles.validate
            roles.write roles.speech roles.speech-consent roles.speech-check roles.speech-write
            store.detect store.choose store.unavailable store.consent store.check
            store.confirm-move store.move store.record providers.consent providers.scan
            providers.select providers.credentials providers.verify-consent providers.verify
            providers.failed providers.record defaults.load defaults.review defaults.validate
            defaults.record language.done ecosystems.done harness.done catalogue.done roles.done
            store.done providers.done defaults.done
            """, """
            kit-intake.fetch kit-intake.validate kit-intake.screen kit-intake.suspicious
            kit-intake.label kit-intake.confirm kit-intake.record kit-intake.recorded
            kit-intake.refused kit-intake.rejected harness.consent harness.scan harness.none
            harness.icons-consent harness.fetch-icons harness.choose harness.probe-consent
            harness.probe harness.blocked harness.confirm harness.enrol harness.bundle
            harness.apply-bundle harness.add harness.add-consent harness.verify-profile
            harness.add-confirm harness.install-profile
            """)
            .flatMap(file -> Stream.of(file.strip().split("\\s+")))
            .collect(Collectors.toUnmodifiableSet());

    /**
     * The states of the setup the mock serves and the catalogue does not define: each is an ask to
     * the engine, listed with its reason in the landing of PLAN-UI3-27. A state added here is added
     * there, and one the catalogue takes up leaves this set.
     */
    private static final Set<String> KNOWN_ASKS = Set.of(
            "auto.scan",
            "harness.all-failed",
            "harness.not-logged-in",
            "harness.probe-failed",
            "harness.tokens-complete",
            "harness.tokens-not-reported",
            "harness.tokens-partial",
            "harness.unknown",
            "onboard.summary",
            "providers.verified",
            "settings.conflict",
            "settings.plan-defaults",
            "settings.reduced-aspects");

    /**
     * The families of states that are not the machine's setup: the ways into the clients, the
     * pairing of a browser, the shared operator interaction, the status alone and the showroom.
     */
    private static final Set<String> OTHER_FRAMES = Set.of("entry", "web", "wait", "status", "showroom");

    private static final List<String> SETUP_SCENARIOS =
            List.of(StandardScenarios.ONBOARDING, StandardScenarios.FULLY_ONBOARDED);

    @ParameterizedTest(name = "in {0}")
    @ValueSource(strings = {StandardScenarios.ONBOARDING, StandardScenarios.FULLY_ONBOARDED})
    @DisplayName("serves no state of the machine's setup that the engine's catalogue does not define, the known asks apart")
    void shouldServeOnlyCatalogueStatesAndKnownAsks(String name) {
        var unknown = new TreeSet<>(setupStates(name));
        unknown.removeAll(CATALOGUE);
        unknown.removeAll(KNOWN_ASKS);

        assertEquals(Set.of(), unknown,
                "states of the setup that the engine's catalogue does not define and no ask names");
    }

    @ParameterizedTest(name = "in {0}")
    @ValueSource(strings = {StandardScenarios.ONBOARDING, StandardScenarios.FULLY_ONBOARDED})
    @DisplayName("serves each state of the machine's setup under the id its key names before the mark")
    void shouldServeEachStateUnderTheIdOfItsKey(String name) {
        var scenario = ScenarioLoader.load(name);

        assertAll(scenario.states().entrySet().stream()
                .filter(entry -> isOfTheSetup(entry.getKey()))
                .<Executable>map(entry -> () -> {
                    var representation = JsonTree.asObject(entry.getValue().representation());
                    var state = JsonTree.asObject(representation.get("state"));
                    assertEquals(MockRuntimeEngine.servedStateId(entry.getKey()), JsonTree.string(state, "state_id"),
                            entry.getKey());
                }));
    }

    @ParameterizedTest(name = "in {0}")
    @ValueSource(strings = {StandardScenarios.ONBOARDING, StandardScenarios.FULLY_ONBOARDED})
    @DisplayName("offers the implicit step_out with reason on every later run's operator wait, and back only where the catalogue has it")
    void shouldOfferStepOutOnEveryLaterRunState(String name) {
        var states = ScenarioLoader.load(name).states();
        var laterWrong = new TreeSet<String>();
        for (var entry : states.entrySet()) {
            var speechWalk = isWaitOfTheSpeechRole(entry);
            if (!entry.getKey().contains("@later") && !speechWalk) {
                continue;
            }
            var representation = JsonTree.asObject(entry.getValue().representation());
            var state = representation == null ? null : JsonTree.object(representation, "state");
            if (state != null && "working".equals(JsonTree.string(state, "kind"))) {
                continue;
            }
            var links = JsonTree.asArray(representation == null ? null : representation.get("links"));
            if (links == null) {
                laterWrong.add(entry.getKey() + ": no links");
                continue;
            }
            var ids = new ArrayList<String>();
            Map<String, Object> stepOut = null;
            for (var item : links) {
                var link = JsonTree.asObject(item);
                if (link == null) {
                    continue;
                }
                var id = JsonTree.string(link, "id");
                if (id == null) {
                    continue;
                }
                ids.add(id);
                if ("step_out".equals(id)) {
                    stepOut = link;
                }
            }
            if (stepOut == null) {
                laterWrong.add(entry.getKey() + ": no step_out");
                continue;
            }
            if (!"abort".equals(JsonTree.string(stepOut, "rel"))) {
                laterWrong.add(entry.getKey() + ": step_out rel");
            }
            var params = JsonTree.asObject(stepOut.get("params"));
            if (params == null || !"text[1..2000]".equals(JsonTree.string(params, "reason"))) {
                laterWrong.add(entry.getKey() + ": step_out reason grammar");
            }
            var declaresBack = "store.confirm-move".equals(MockRuntimeEngine.servedStateId(entry.getKey()))
                    || "roles.speech".equals(entry.getKey());
            if (ids.contains("back") != declaresBack || ids.contains("settings")) {
                laterWrong.add(entry.getKey() + ": serves an invented way out beside step_out");
            }
        }
        assertEquals(Set.of(), laterWrong, "later-run states without the catalogue's way out");
    }

    @ParameterizedTest(name = "in {0}")
    @ValueSource(strings = {StandardScenarios.ONBOARDING, StandardScenarios.FULLY_ONBOARDED})
    @DisplayName("offers no step_out on a state of the first run")
    void shouldOfferNoStepOutOnAFirstRunState(String name) {
        var firstRunWithStepOut = ScenarioLoader.load(name).states().entrySet().stream()
                .filter(entry -> !entry.getKey().contains("@later"))
                // One definition for both runs: that the first run is not served the link is held
                // against the running mock in LaterRunRecordsScenarioTest.
                .filter(entry -> !isWaitOfTheSpeechRole(entry))
                .filter(entry -> {
                    var representation = JsonTree.asObject(entry.getValue().representation());
                    var links = JsonTree.asArray(representation == null ? null : representation.get("links"));
                    return links != null && links.stream()
                            .map(JsonTree::asObject)
                            .filter(Objects::nonNull)
                            .anyMatch(link -> "step_out".equals(JsonTree.string(link, "id")));
                })
                .map(Map.Entry::getKey)
                .toList();

        assertEquals(List.of(), firstRunWithStepOut);
    }

    @Test
    @DisplayName("names as an ask only a state a scenario serves and the catalogue does not define")
    void shouldNameNoAskThatIsNotOne() {
        var served = SETUP_SCENARIOS.stream()
                .flatMap(name -> setupStates(name).stream())
                .collect(Collectors.toSet());
        var notServed = new TreeSet<>(KNOWN_ASKS);
        notServed.removeAll(served);
        var defined = new TreeSet<>(KNOWN_ASKS);
        defined.retainAll(CATALOGUE);

        assertAll(
                () -> assertEquals(Set.of(), notServed, "asks no scenario serves any more"),
                () -> assertEquals(Set.of(), defined, "asks the catalogue defines"));
    }

    /**
     * @param name a scenario
     * @return the ids its states of the machine's setup are served under
     */
    private static Set<String> setupStates(String name) {
        return ScenarioLoader.load(name).states().keySet().stream()
                .filter(SetupStatesCatalogueTest::isOfTheSetup)
                .map(MockRuntimeEngine::servedStateId)
                .collect(Collectors.toSet());
    }

    /**
     * @param key a state as the scenario keys it
     * @return whether it is a state of the machine's setup or its settings, by its family
     */
    private static boolean isOfTheSetup(String key) {
        var dot = key.indexOf('.');
        return !OTHER_FRAMES.contains(dot < 0 ? key : key.substring(0, dot));
    }

    /**
     * @param entry a state of a scenario
     * @return whether it is a wait of the speech role, which one definition serves in the first run and
     *         in a later one: read from the scenario, so that a wait added there is held too
     *         ({@code SpeechWalkStatesTest} holds that these are the states of the registry's walk)
     */
    private static boolean isWaitOfTheSpeechRole(Map.Entry<String, StateDefinition> entry) {
        var representation = JsonTree.asObject(entry.getValue().representation());
        var state = representation == null ? null : JsonTree.object(representation, "state");
        return entry.getKey().startsWith("roles.speech") && state != null
                && "operator_wait".equals(JsonTree.string(state, "kind"));
    }
}
