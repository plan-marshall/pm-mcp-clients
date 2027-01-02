/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.api.onboarding;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import de.planmarshall.api.MachineApiPaths;
import de.planmarshall.api.message.MessageCatalogue;
import de.planmarshall.api.system.CleanupDurations;

@DisplayName("Onboarding records")
@EnableGeneratorController
class OnboardingRecordsTest {

    @Nested
    @DisplayName("OnboardingAspect")
    class AspectTests {

        @Test
        @DisplayName("carries the seven aspects at their steps of the eight-step first run")
        void shouldCarrySevenAspectsInOrder() {
            var aspects = OnboardingAspect.values();
            assertEquals(7, aspects.length);
            assertEquals(8, OnboardingAspect.FIRST_RUN_STEPS);
            assertEquals(1, OnboardingAspect.LANGUAGE.step());
            for (int i = 1; i < aspects.length; i++) {
                // Step 2 is the ecosystems, which this catalogue does not carry yet.
                assertEquals(i + 2, aspects[i].step(), "aspect " + aspects[i] + " must keep its step");
                assertTrue(aspects[i].stepNameKey().startsWith("onboard.step."));
            }
            assertEquals(OnboardingAspect.FIRST_RUN_STEPS, OnboardingAspect.PLANS.step());
            assertEquals(OnboardingAspect.HARNESSES, OnboardingAspect.parse("harness"));
            assertEquals(OnboardingAspect.PLANS, OnboardingAspect.parse("PLANS"));
            assertNull(OnboardingAspect.fromWire("nope"));
            assertThrows(IllegalArgumentException.class, () -> OnboardingAspect.parse("nope"));
        }

        @ParameterizedTest
        @CsvSource({
                "1,onboard.step.language",
                "2,onboard.step.ecosystems",
                "3,onboard.step.harnesses",
                "4,onboard.step.models",
                "5,onboard.step.roles",
                "6,onboard.step.credentials",
                "7,onboard.step.providers",
                "8,onboard.step.plans"
        })
        @DisplayName("names every step of the first run by the design's number, the ecosystems among them")
        void shouldNameEveryStepOfTheFirstRun(int step, String key) {
            assertEquals(key, OnboardingAspect.stepNameKeyOf(step));
        }

        @Test
        @DisplayName("names no step outside the first run, and carries no aspect for the ecosystems")
        void shouldNameNoStepOutsideTheRun() {
            assertNull(OnboardingAspect.stepNameKeyOf(0));
            assertNull(OnboardingAspect.stepNameKeyOf(OnboardingAspect.FIRST_RUN_STEPS + 1));
            assertNull(OnboardingAspect.ofStep(2));
            assertEquals(OnboardingAspect.HARNESSES, OnboardingAspect.ofStep(3));
        }

        // Step 2, the ecosystems, was asked of nobody: before the harnesses the language, step 1, is
        // the last one done.
        @ParameterizedTest
        @CsvSource({"LANGUAGE,0", "HARNESSES,1", "MODELS,3", "PLANS,7"})
        @DisplayName("counts as done before an aspect the step of the aspect before it, never a step nobody was asked")
        void shouldCountTheStepBeforeAnAspect(OnboardingAspect aspect, int done) {
            assertEquals(done, aspect.stepBefore());
        }

        @ParameterizedTest
        @CsvSource({"0,1", "1,3", "2,3", "3,4", "7,8", "8,8"})
        @DisplayName("finds the step a run goes on with after the last one done: the next one that has an aspect")
        void shouldFindTheStepARunGoesOnWith(int done, int next) {
            assertEquals(next, OnboardingAspect.stepAfter(done));
        }
    }

    @Nested
    @DisplayName("ConsentKind")
    class ConsentKindTests {

        @Test
        @DisplayName("is a closed list whose titles all reside in the common area")
        void shouldBeClosedList() {
            assertEquals(22, ConsentKind.values().length);
            for (var kind : ConsentKind.values()) {
                assertTrue(kind.titleKey().startsWith("common.consent.kind.")
                        || kind.titleKey().startsWith("onboard.auto."));
            }
            assertEquals("common.consent.kind.scan_harnesses", ConsentKind.SCAN_HARNESSES.titleKey());
            assertEquals("onboard.auto.consent.title", ConsentKind.AUTO_RUN.titleKey());
        }

        @Test
        @DisplayName("names the kinds that may never be remembered")
        void shouldNameOnceOnlyKinds() {
            assertFalse(ConsentKind.AUTO_RUN.rememberable());
            assertFalse(ConsentKind.VERIFY_HARNESS_PROFILE.rememberable());
            assertTrue(ConsentKind.SCAN_HARNESSES.rememberable());
        }

        @ParameterizedTest
        @CsvSource({
                "scan_harnesses, yes|yes_remember|no",
                "fetch_icons, yes|yes_remember|no",
                "probe_harness_login, yes|yes_remember|no",
                "verify_harness_profile, yes|no",
                "probe_harness_models, yes|yes_remember|no",
                "model_advice, yes|yes_remember|no",
                "check_credential_store, yes|yes_remember|no",
                "scan_providers, yes|yes_remember|no",
                "verify_providers, yes|yes_remember|no",
                "inspect_checkout, yes|yes_remember|no",
                "run_checkout_scripts, yes|yes_remember|no",
                "model_cost, yes|yes_remember|no",
                "check_updates, yes|yes_remember|no",
                "update_kit_skill, yes_remember|no",
                "update_kit_server, yes_remember|no",
                "update_project_skill, yes_remember|no",
                "check_kit_updates, yes_remember|no",
                "install_release, yes_remember|no",
                "scan_speech_model, yes|yes_remember|no",
                "transcribe_browser, yes_remember|no",
                "transcribe_provider, yes_remember|no",
                "auto_run, yes|no"})
        @DisplayName("offers exactly the answers the design gives the kind")
        void shouldOfferTheAnswersOfTheDesign(String kind, String answers) {
            var offered = ConsentKind.parse(kind).answers().stream().map(ConsentAnswer::wireValue).toList();

            assertEquals(List.of(answers.split("\\|")), offered);
        }

        @Test
        @DisplayName("names every kind of the design, so no kind is left without its answers")
        void shouldCoverEveryKindWithAnswers() {
            for (var kind : ConsentKind.values()) {
                assertEquals(kind.rememberable(), kind.answers().contains(ConsentAnswer.YES_REMEMBER),
                        kind.wireValue());
                assertEquals(!kind.onlyRemembered(), kind.answers().contains(ConsentAnswer.YES), kind.wireValue());
                assertEquals(ConsentAnswer.NO, kind.answers().getLast(), kind.wireValue());
            }
        }

        @ParameterizedTest
        @CsvSource({
                "SCAN_SPEECH_MODEL, scan_speech_model, GOES_ON, false",
                "TRANSCRIBE_BROWSER, transcribe_browser, GOES_ON, true",
                "TRANSCRIBE_PROVIDER, transcribe_provider, GOES_ON, true"})
        @DisplayName("carries the three kinds of the speech role")
        void shouldCarryTheSpeechKinds(ConsentKind kind, String wire, ConsentKind.NoBehavior no,
                                       boolean onlyRemembered) {
            assertEquals(wire, kind.wireValue());
            assertEquals(no, kind.noBehavior());
            assertEquals(onlyRemembered, kind.onlyRemembered());
            assertTrue(kind.rememberable());
            assertEquals("common.consent.kind." + wire, kind.titleKey());
        }

        @ParameterizedTest
        @CsvSource({"YES, yes", "YES_REMEMBER, yes_remember", "NO, no"})
        @DisplayName("names each answer as the link of the consent state")
        void shouldNameAnswers(ConsentAnswer answer, String wire) {
            assertEquals(wire, answer.wireValue());
            assertEquals(answer, ConsentAnswer.fromWire(wire));
            assertNull(ConsentAnswer.fromWire(wire + "x"));
        }
    }

    @Nested
    @DisplayName("ConsentRecord")
    class ConsentRecordTests {

        @Test
        @DisplayName("round-trips through JSON with its channel and script count")
        void shouldRoundTrip() throws Exception {
            var recordedAt = Generators.nonBlankStrings().next();
            var channel = Generators.nonBlankStrings().next();
            var projectId = Generators.nonBlankStrings().next();
            var scriptCount = Generators.integers(0, 100).next();
            var consent = new ConsentRecord(ConsentKind.RUN_CHECKOUT_SCRIPTS, ConsentStatus.REMEMBERED,
                    true, recordedAt, channel, projectId, scriptCount, Generators.letterStrings(6, 12).next());

            var parsed = ConsentRecord.fromJson(consent.toJson());

            assertEquals(consent, parsed);
            assertEquals("common.consent.kind.run_checkout_scripts", parsed.titleKey());
        }

        @Test
        @DisplayName("keeps the id the runtime names it by, which its withdrawal is addressed to")
        void shouldKeepItsId() throws Exception {
            var consentId = Generators.letterStrings(6, 12).next();

            var parsed = ConsentRecord.fromMap(Map.of("kind", "inspect_checkout", "consent_id", consentId));

            assertEquals(consentId, parsed.toMap().get("consent_id"), "the id must survive the record");
        }

        @Test
        @DisplayName("serves no id member for a record the runtime names no id for")
        void shouldLeaveOutAMissingId() throws Exception {
            var parsed = ConsentRecord.fromJson("{\"kind\":\"scan_harnesses\"}");

            assertNull(parsed.consentId());
            assertFalse(parsed.toMap().containsKey("consent_id"));
        }

        @Test
        @DisplayName("is withdrawn at the path of its id, the id as one segment")
        void shouldBeAddressedByItsId() {
            assertEquals("/api/v1/machine/consents/con%2F1%20a%3Fb", MachineApiPaths.consent("con/1 a?b"));
        }

        @ParameterizedTest(name = "\"{0}\"")
        @ValueSource(strings = {"", ".", ".."})
        @DisplayName("has no path for an id that leaves its segment: the empty one and the dot segments")
        void shouldRefuseAnIdThatLeavesItsSegment(String id) {
            assertAll(
                    () -> assertThrows(IllegalArgumentException.class, () -> MachineApiPaths.consent(id)),
                    () -> assertFalse(MachineApiPaths.isConsentId(id)));
        }

        @Test
        @DisplayName("takes every other id as one segment, a dot inside it included")
        void shouldTakeAnIdOfItsOwnSegment() {
            var id = Generators.letterStrings(1, 12).next();

            assertAll(
                    () -> assertTrue(MachineApiPaths.isConsentId(id)),
                    () -> assertTrue(MachineApiPaths.isConsentId("." + id)),
                    () -> assertFalse(MachineApiPaths.isConsentId(null)),
                    () -> assertEquals("/api/v1/machine/consents/..." + id, MachineApiPaths.consent("..." + id)));
        }

        @Test
        @DisplayName("defaults a missing status to remembered")
        void shouldDefaultStatus() throws Exception {
            var parsed = ConsentRecord.fromJson("{\"kind\":\"scan_harnesses\"}");
            assertEquals(ConsentStatus.REMEMBERED, parsed.status());
            assertFalse(parsed.remember());
            assertEquals(ConsentKind.SCAN_HARNESSES, parsed.knownKind());
        }

        @Test
        @DisplayName("keeps a consent of a kind this contract does not know, by its wire name and with its values")
        void shouldKeepAConsentOfAnUnknownKind() throws Exception {
            var wireName = "kind_of_" + Generators.letterStrings(4, 12).next().toLowerCase(Locale.ROOT);
            var recordedAt = Generators.nonBlankStrings().next();
            var channel = Generators.nonBlankStrings().next();
            var consent = new ConsentRecord(wireName, ConsentStatus.REMEMBERED, true, recordedAt, channel, null,
                    null, null, List.of());

            var parsed = ConsentRecord.fromJson(consent.toJson());

            assertAll(
                    () -> assertEquals(consent, parsed),
                    () -> assertEquals(wireName, parsed.kind()),
                    () -> assertNull(parsed.knownKind(), "no kind of the contract answers to the name"),
                    () -> assertNull(parsed.titleKey(), "a kind without a title is named by its wire name"),
                    () -> assertEquals(recordedAt, parsed.grantedAt()),
                    () -> assertEquals(channel, parsed.channel()));
        }

        @Test
        @DisplayName("gives a kind back as it was read, also where the name differs from the contract's in case")
        void shouldKeepTheWireNameAsRead() throws Exception {
            var served = ConsentKind.CHECK_UPDATES.wireValue().toUpperCase(Locale.ROOT);

            var parsed = ConsentRecord.fromJson("{\"kind\":\"" + served + "\",\"status\":\"remembered\"}");

            assertAll(
                    () -> assertEquals(served, parsed.kind(), "the name a withdrawal sends back"),
                    () -> assertEquals(served, parsed.toMap().get("kind")),
                    () -> assertEquals(ConsentKind.CHECK_UPDATES, parsed.knownKind()));
        }

        @Test
        @DisplayName("refuses a consent that names no kind at all")
        void shouldRefuseAConsentWithoutAKind() {
            assertThrows(IOException.class, () -> ConsentRecord.fromJson("{\"status\":\"remembered\"}"));
            assertThrows(IOException.class, () -> ConsentRecord.fromJson("{\"kind\":\" \"}"));
        }

        @ParameterizedTest
        @CsvSource({
                "update_kit_skill, STAYS",
                "update_kit_server, STAYS",
                "update_project_skill, STAYS",
                "check_kit_updates, GOES_ON",
                "install_release, GOES_ON"})
        @DisplayName("carries the five consents to updates, each only remembered")
        void shouldCarryTheConsentsToUpdates(String wire, ConsentKind.NoBehavior no) {
            var kind = ConsentKind.parse(wire);

            assertAll(
                    () -> assertTrue(kind.onlyRemembered(), wire),
                    () -> assertTrue(kind.rememberable(), wire),
                    () -> assertEquals(no, kind.noBehavior(), wire),
                    () -> assertEquals("common.consent.kind." + wire, kind.titleKey()));
        }

        @ParameterizedTest
        @CsvSource(delimiter = '|', value = {
                "en|update_kit_skill|update skills without asking",
                "de|update_kit_skill|Skills ohne Rückfrage aktualisieren",
                "en|update_kit_server|update MCP servers without asking",
                "de|update_kit_server|MCP-Server ohne Rückfrage aktualisieren",
                "en|update_project_skill|update the skills of api-sheriff without asking",
                "de|update_project_skill|Skills von api-sheriff ohne Rückfrage aktualisieren",
                "en|check_kit_updates|look for newer releases of the kit daily",
                "de|check_kit_updates|täglich nach neueren Versionen des Kits suchen",
                "en|install_release|upgrade PM-MCP without asking",
                "de|install_release|PM-MCP ohne Rückfrage aktualisieren"})
        @DisplayName("titles the five consents to updates as the design does, in both languages")
        void shouldTitleTheConsentsToUpdates(String locale, String wire, String title) {
            var project = Generators.letterStrings(4, 12).next();

            assertEquals(title.replace("api-sheriff", project),
                    MessageCatalogue.format(locale, ConsentKind.parse(wire).titleKey(), Map.of("project", project)));
        }
    }

    @Nested
    @DisplayName("HarnessScanResult")
    class HarnessScanResultTests {

        @Test
        @DisplayName("round-trips a partial report with its missing figures and default mark")
        void shouldRoundTripPartial() throws Exception {
            var harnessId = Generators.nonBlankStrings().next();
            var name = Generators.nonBlankStrings().next();
            var executable = Generators.nonBlankStrings().next();
            var version = Generators.nonBlankStrings().next();
            var missingFigure = Generators.nonBlankStrings().next();
            var harness = new HarnessScanResult(harnessId, name, executable,
                    version, true, true, true, TokenUsageCoverage.PARTIAL,
                    List.of(missingFigure), true, null);

            var parsed = HarnessScanResult.fromJson(harness.toJson());

            assertEquals(harness, parsed);
            assertTrue(parsed.isDefault());
            assertEquals(List.of(missingFigure), parsed.missingFigures());
        }

        @Test
        @DisplayName("tolerates a harness that was not found")
        void shouldTolerateNotFound() throws Exception {
            var parsed = HarnessScanResult.fromJson(
                    "{\"harness_id\":\"agy\",\"name\":\"Antigravity\",\"found\":false}");
            assertFalse(parsed.found());
            assertEquals(TokenUsageCoverage.NOT_REPORTED, parsed.tokenUsage());
        }
    }

    @Nested
    @DisplayName("ModelCatalogueEntry")
    class ModelCatalogueEntryTests {

        @Test
        @DisplayName("round-trips and compares by harness and model")
        void shouldRoundTrip() throws Exception {
            var harnessId = Generators.nonBlankStrings().next();
            var modelId = Generators.nonBlankStrings().next();
            var source = Generators.nonBlankStrings().next();
            var otherSource = Generators.nonBlankStrings().next();
            var entry = new ModelCatalogueEntry(harnessId, modelId, source);

            var parsed = ModelCatalogueEntry.fromJson(entry.toJson());

            assertEquals(entry, parsed);
            assertTrue(parsed.sameModel(new ModelCatalogueEntry(harnessId, modelId, otherSource)));
            var list = ModelCatalogueEntry.listFromJson("[" + entry.toJson() + "]");
            assertEquals(1, list.size());
        }
    }

    @Nested
    @DisplayName("RoleAssignment")
    class RoleAssignmentTests {

        @Test
        @DisplayName("reports an unassigned role")
        void shouldReportUnassigned() throws Exception {
            var roleId = Generators.nonBlankStrings().next();
            var harnessId = Generators.nonBlankStrings().next();
            var modelId = Generators.nonBlankStrings().next();
            var effort = Generators.nonBlankStrings().next();
            var origin = Generators.nonBlankStrings().next();
            var assigned = new RoleAssignment(roleId, harnessId, modelId, effort, origin);
            var parsed = RoleAssignment.fromJson(assigned.toJson());
            assertEquals(assigned, parsed);
            assertTrue(parsed.assigned());

            var openRoleId = Generators.nonBlankStrings().next();
            var openOrigin = Generators.nonBlankStrings().next();
            var open = new RoleAssignment(openRoleId, null, null, null, openOrigin);
            assertFalse(open.assigned());
            assertEquals(open, RoleAssignment.fromJson(open.toJson()));
        }
    }

    @Nested
    @DisplayName("PlanDefaults")
    class PlanDefaultsTests {

        @Test
        @DisplayName("ships a pull request, tests first, and the key points with no posture")
        void shouldShipDefaults() throws Exception {
            var shipped = PlanDefaults.shipped();
            assertEquals(PlanDefaults.LANDING_PULL_REQUEST, shipped.landing());
            assertEquals(PlanDefaults.METHOD_TEST_FIRST, shipped.method());
            assertEquals(PlanDefaults.ASK_KEY_POINTS, shipped.asking());
            assertNull(shipped.posture());
            assertEquals(shipped, PlanDefaults.fromJson(shipped.toJson()));
        }

        @ParameterizedTest
        @ValueSource(strings = {"landing.pull-request", "landing.main", "landing.files"})
        @DisplayName("accepts every landing variant")
        void shouldAcceptLandingVariants(String landing) throws Exception {
            var defaults = new PlanDefaults(landing, PlanDefaults.METHOD_TESTS_AFTER,
                    PlanDefaults.ASK_EVERY_PHASE, "full");
            assertEquals(defaults, PlanDefaults.fromJson(defaults.toJson()));
        }
    }

    @Nested
    @DisplayName("MachineSettingsRecord")
    class MachineSettingsRecordTests {

        @Test
        @DisplayName("round-trips the whole machine settings record")
        void shouldRoundTrip() throws Exception {
            var revision = Generators.integers(0, 100).next();
            var aspectLabel = Generators.nonBlankStrings().next();
            var aspectLanguage = Generators.nonBlankStrings().next();
            var uiLanguage = Generators.nonBlankStrings().next();
            var documentsLanguage = Generators.nonBlankStrings().next();
            var consentAt = Generators.nonBlankStrings().next();
            var consentOrigin = Generators.nonBlankStrings().next();
            var settings = new MachineSettingsRecord(
                    revision,
                    List.of(new MachineSettingsAspectSummary(OnboardingAspect.LANGUAGE, aspectLabel, aspectLanguage)),
                    uiLanguage, documentsLanguage, DocumentsMode.ASK,
                    CleanupDurations.defaults(), PlanDefaults.shipped(),
                    List.of(new ConsentRecord(ConsentKind.SCAN_HARNESSES, ConsentStatus.REMEMBERED, true,
                            consentAt, consentOrigin, null, null, null)),
                    List.of(new MachineCredentialStatus("github", "GitHub", "fine-grained", 9, false, null)));

            var parsed = MachineSettingsRecord.fromJson(settings.toJson());

            assertEquals(settings, parsed);
            assertEquals(1, parsed.aspects().size());
            assertTrue(parsed.credentials().getFirst().expiresSoon());
        }

        @Test
        @DisplayName("reads a settings record with a consent of an unknown kind, with all its other values")
        void shouldReadARecordWithAConsentOfAnUnknownKind() throws Exception {
            var revision = Generators.integers(1, 100).next();
            var wireName = "kind_of_" + Generators.letterStrings(4, 12).next().toLowerCase(Locale.ROOT);
            var json = "{\"revision\":" + revision + ",\"language_interface\":\"de\",\"consents\":["
                    + "{\"kind\":\"scan_harnesses\",\"status\":\"remembered\",\"remember\":true},"
                    + "{\"kind\":\"" + wireName + "\",\"status\":\"remembered\",\"remember\":true}],"
                    + "\"credentials\":[{\"key\":\"github\",\"label\":\"GitHub\"}]}";

            var settings = MachineSettingsRecord.fromJson(json);

            assertAll(
                    () -> assertEquals(revision, settings.revision()),
                    () -> assertEquals("de", settings.languageInterface()),
                    () -> assertEquals(List.of("scan_harnesses", wireName),
                            settings.consents().stream().map(ConsentRecord::kind).toList()),
                    () -> assertNull(settings.consents().getLast().knownKind()),
                    () -> assertEquals(1, settings.credentials().size()),
                    () -> assertEquals(settings, MachineSettingsRecord.fromJson(settings.toJson()),
                            "the unknown consent survives the way back to the wire"));
        }

        @Test
        @DisplayName("defaults an empty settings record and an empty set of plan defaults")
        void shouldDefaultAnEmptyRecord() throws Exception {
            var settings = MachineSettingsRecord.fromJson("{}");
            assertEquals(0, settings.revision());
            assertEquals(DocumentsMode.ASK, settings.documentsMode());
            assertTrue(settings.aspects().isEmpty());
            assertTrue(settings.consents().isEmpty());
            assertTrue(settings.credentials().isEmpty());

            var defaults = PlanDefaults.fromJson("{}");
            assertEquals(PlanDefaults.LANDING_PULL_REQUEST, defaults.landing());
            assertEquals(PlanDefaults.METHOD_TEST_FIRST, defaults.method());
            assertEquals(PlanDefaults.ASK_KEY_POINTS, defaults.asking());
        }
    }

    @Nested
    @DisplayName("MachineSettingsUpdate")
    class MachineSettingsUpdateTests {

        @Test
        @DisplayName("round-trips a request and a conflict result")
        void shouldRoundTripUpdate() throws Exception {
            var request = new MachineSettingsUpdateRequest("plan_defaults", null, Generators.integers(0, 100).next());
            assertNull(request.value());
            assertEquals(request, MachineSettingsUpdateRequest.fromJson(request.toJson()));

            var appliedRevision = Generators.integers(0, 100).next();
            var applied = MachineSettingsUpdateResult.applied(appliedRevision);
            assertTrue(applied.applied());
            assertEquals(applied, MachineSettingsUpdateResult.fromJson(applied.toJson()));

            var conflictRevision = Generators.integers(0, 100).next();
            var conflict = MachineSettingsUpdateResult.conflict(conflictRevision, "copy");
            assertTrue(conflict.conflict());
            assertEquals("copy", conflict.currentValue());
            assertEquals(conflict, MachineSettingsUpdateResult.fromJson(conflict.toJson()));
        }
    }

    @Nested
    @DisplayName("MachineOnboardingState")
    class MachineOnboardingStateTests {

        @Test
        @DisplayName("round-trips the state with the completed aspects")
        void shouldRoundTrip() throws Exception {
            var state = new MachineOnboardingState("providers.select", OnboardingAspect.PROVIDERS,
                    List.of(OnboardingAspect.LANGUAGE, OnboardingAspect.HARNESSES), false, 11);

            var parsed = MachineOnboardingState.fromJson(state.toJson());

            assertEquals(state, parsed);
            // The design's number of the last step done: the harnesses are step 3.
            assertEquals(3, parsed.completedSteps());
            assertEquals(0, new MachineOnboardingState("onboard.mode", null, List.of(), false, 1).completedSteps());
            assertFalse(parsed.completed());
        }

        @Test
        @DisplayName("derives the aspect from a state id and recognizes the resting state")
        void shouldDeriveAspect() {
            assertEquals(OnboardingAspect.CREDENTIALS, MachineOnboardingState.aspectOf("store.choose"));
            assertEquals(OnboardingAspect.PLANS, MachineOnboardingState.aspectOf("defaults.review"));
            assertNull(MachineOnboardingState.aspectOf("onboard.completed"));
            assertTrue(new MachineOnboardingState("onboard.completed", null, List.of(), false, 1).completed());
        }

        @ParameterizedTest
        @ValueSource(strings = {"providers.select", "providers.credentials", "providers.verify-consent"})
        @DisplayName("takes the states of the providers' own family as the providers' step")
        void shouldTakeTheProviderStatesAsTheProviders(String stateId) {
            assertEquals(OnboardingAspect.PROVIDERS, MachineOnboardingState.aspectOf(stateId));
        }

        @ParameterizedTest
        @ValueSource(strings = {"github.consent", "github.check", "sonar.key"})
        @DisplayName("takes a state of a family the engine's catalogue does not have as no aspect's")
        void shouldTakeAStateOfNoFamilyAsNoAspects(String stateId) {
            assertNull(MachineOnboardingState.aspectOf(stateId));
        }
    }

    @Nested
    @DisplayName("Events")
    class EventTests {
    }

    @Nested
    @DisplayName("Automatic onboarding result")
    class AutoResultTests {

        @Test
        @DisplayName("round-trips an item and its closed list of reasons")
        void shouldRoundTripItem() throws Exception {
            var summary = Generators.nonBlankStrings().next();
            var item = new AutoResultItem(OnboardingAspect.HARNESSES, summary, AutoResultReason.ALL_SUPPORTED);

            var parsed = AutoResultItem.fromJson(item.toJson());

            assertEquals(item, parsed);
            assertEquals("onboard.auto.reason.all_supported", parsed.reason().titleKey());
            assertEquals(List.of(item), AutoResultItem.listFromJson("[" + item.toJson() + "]"));
        }

        @Test
        @DisplayName("is a closed list of four reasons and refuses an unknown one")
        void shouldBeClosedList() {
            assertEquals(4, AutoResultReason.values().length);
            assertEquals(AutoResultReason.DETECTED, AutoResultReason.fromWire("detected"));
            assertEquals(AutoResultReason.ASKED, AutoResultReason.fromWire("ASKED"));
            assertNull(AutoResultReason.fromWire("nope"));
            assertNull(AutoResultReason.fromWire(""));
            assertThrows(IllegalArgumentException.class, () -> AutoResultReason.parse("nope"));
        }
    }

    @Nested
    @DisplayName("HarnessUsageReport")
    class HarnessUsageReportTests {

        @Test
        @DisplayName("round-trips a complete report with a not-applicable figure")
        void shouldRoundTripComplete() throws Exception {
            var report = new HarnessUsageReport(TokenUsageCoverage.COMPLETE, Map.of(
                    UsageFigure.INPUT, UsageFigureStatus.REPORTED,
                    UsageFigure.CACHE_READ, UsageFigureStatus.REPORTED,
                    UsageFigure.CACHE_WRITE, UsageFigureStatus.NOT_APPLICABLE,
                    UsageFigure.OUTPUT, UsageFigureStatus.REPORTED));

            var parsed = HarnessUsageReport.fromJson(report.toJson());

            assertEquals(report, parsed);
            assertTrue(parsed.missingFigures().isEmpty());
            assertEquals(UsageFigureStatus.NOT_APPLICABLE, parsed.statusOf(UsageFigure.CACHE_WRITE));
            assertNull(parsed.statusOf(UsageFigure.REASONING));
        }

        @Test
        @DisplayName("round-trips a partial report that names what is missing, in catalogue order")
        void shouldRoundTripPartial() throws Exception {
            var report = new HarnessUsageReport(TokenUsageCoverage.PARTIAL, Map.of(
                    UsageFigure.INPUT, UsageFigureStatus.REPORTED,
                    UsageFigure.CACHE_READ, UsageFigureStatus.NOT_REPORTED,
                    UsageFigure.CACHE_WRITE, UsageFigureStatus.NOT_REPORTED,
                    UsageFigure.OUTPUT, UsageFigureStatus.REPORTED));

            var parsed = HarnessUsageReport.fromJson(report.toJson());

            assertEquals(report, parsed);
            assertEquals(List.of("cache_read", "cache_write"), parsed.missingFigures());
        }

        @Test
        @DisplayName("round-trips a not-reported report")
        void shouldRoundTripNotReported() throws Exception {
            var report = new HarnessUsageReport(TokenUsageCoverage.NOT_REPORTED, Map.of(
                    UsageFigure.INPUT, UsageFigureStatus.NOT_REPORTED,
                    UsageFigure.OUTPUT, UsageFigureStatus.NOT_REPORTED));

            assertEquals(report, HarnessUsageReport.fromJson(report.toJson()));
            assertFalse(report.missingFigures().isEmpty());
        }

        @Test
        @DisplayName("fails closed on an inconsistent summary and an unknown wire value")
        void shouldFailClosed() {
            var inputNotReported = Map.of(UsageFigure.INPUT, UsageFigureStatus.NOT_REPORTED);
            var inputReported = Map.of(UsageFigure.INPUT, UsageFigureStatus.REPORTED);
            assertThrows(IllegalArgumentException.class,
                    () -> new HarnessUsageReport(TokenUsageCoverage.COMPLETE, inputNotReported));
            assertThrows(IllegalArgumentException.class,
                    () -> new HarnessUsageReport(TokenUsageCoverage.PARTIAL, inputReported));
            assertThrows(IOException.class, () -> HarnessUsageReport.fromJson(
                    "{\"coverage\":\"complete\",\"figures\":{\"colour\":\"reported\"}}"));
            assertThrows(IOException.class, () -> HarnessUsageReport.fromJson(
                    "{\"coverage\":\"complete\",\"figures\":{\"input\":\"maybe\"}}"));
        }

        @Test
        @DisplayName("is a closed list of figures and statuses")
        void shouldBeClosedLists() {
            assertEquals(5, UsageFigure.values().length);
            assertEquals(3, UsageFigureStatus.values().length);
            assertEquals(UsageFigure.CACHE_WRITE, UsageFigure.fromWire("cache_write"));
            assertNull(UsageFigure.fromWire("colour"));
            assertEquals(UsageFigureStatus.NOT_APPLICABLE, UsageFigureStatus.fromWire("not_applicable"));
            assertNull(UsageFigureStatus.fromWire("maybe"));
            assertThrows(IllegalArgumentException.class, () -> UsageFigure.parse("colour"));
            assertThrows(IllegalArgumentException.class, () -> UsageFigureStatus.parse("maybe"));
        }
    }

    @Nested
    @DisplayName("HarnessVerification")
    class HarnessVerificationTests {

        @Test
        @DisplayName("round-trips the stages and the usage stage's result")
        void shouldRoundTrip() throws Exception {
            var verification = new HarnessVerification(Map.of(
                            HarnessVerificationStage.IDENTITY, VerificationStageStatus.PASSED,
                            HarnessVerificationStage.DETECTION, VerificationStageStatus.PASSED,
                            HarnessVerificationStage.LAUNCH, VerificationStageStatus.PASSED,
                            HarnessVerificationStage.ISOLATION, VerificationStageStatus.FAILED),
                    new HarnessUsageReport(TokenUsageCoverage.PARTIAL,
                            Map.of(UsageFigure.CACHE_WRITE, UsageFigureStatus.NOT_REPORTED)));

            var parsed = HarnessVerification.fromJson(verification.toJson());

            assertEquals(verification, parsed);
            assertEquals(Optional.of(HarnessVerificationStage.ISOLATION), parsed.firstFailure());
            assertFalse(parsed.passed());
            assertEquals(VerificationStageStatus.NOT_RUN, parsed.statusOf(HarnessVerificationStage.LIMITS));
        }

        @Test
        @DisplayName("reports a pass only when every stage of the catalogue passed")
        void shouldReportPass() {
            var stages = new EnumMap<HarnessVerificationStage, VerificationStageStatus>(
                    HarnessVerificationStage.class);
            for (var stage : HarnessVerificationStage.values()) {
                stages.put(stage, VerificationStageStatus.PASSED);
            }
            var verification = new HarnessVerification(stages, null);
            assertTrue(verification.passed());
            assertTrue(verification.firstFailure().isEmpty());

            var partial = new HarnessVerification(
                    Map.of(HarnessVerificationStage.IDENTITY, VerificationStageStatus.PASSED), null);
            assertFalse(partial.passed(), "a verification whose later stages did not run has not passed");
        }

        @Test
        @DisplayName("is a closed list of stages and statuses")
        void shouldBeClosedLists() {
            assertEquals(9, HarnessVerificationStage.values().length);
            assertEquals(3, VerificationStageStatus.values().length);
            assertEquals(HarnessVerificationStage.USAGE, HarnessVerificationStage.fromWire("usage"));
            assertNull(HarnessVerificationStage.fromWire("magic"));
            assertEquals(VerificationStageStatus.NOT_RUN, VerificationStageStatus.fromWire("not_run"));
            assertThrows(IllegalArgumentException.class, () -> HarnessVerificationStage.parse("magic"));
            assertThrows(IllegalArgumentException.class, () -> VerificationStageStatus.parse("maybe"));
        }
    }

    @Nested
    @DisplayName("HarnessScanResult with usage")
    class HarnessScanResultUsageTests {

        @Test
        @DisplayName("round-trips the per-figure usage report of a harness")
        void shouldRoundTripUsage() throws Exception {
            var usage = new HarnessUsageReport(TokenUsageCoverage.PARTIAL,
                    Map.of(UsageFigure.CACHE_WRITE, UsageFigureStatus.NOT_REPORTED));
            var harnessId = Generators.nonBlankStrings().next();
            var name = Generators.nonBlankStrings().next();
            var executable = Generators.nonBlankStrings().next();
            var version = Generators.nonBlankStrings().next();
            var harness = new HarnessScanResult(harnessId, name, executable,
                    version, true, true, true, TokenUsageCoverage.PARTIAL, List.of("cache_write"), true, usage);

            var parsed = HarnessScanResult.fromJson(harness.toJson());

            assertEquals(harness, parsed);
            assertNotNull(parsed.usage());
            assertEquals(List.of("cache_write"), parsed.usage().missingFigures());
        }

        @Test
        @DisplayName("refuses a top-level token usage that disagrees with the usage report")
        void shouldRefuseConflictingUsage() {
            var usage = new HarnessUsageReport(TokenUsageCoverage.PARTIAL,
                    Map.of(UsageFigure.CACHE_WRITE, UsageFigureStatus.NOT_REPORTED));

            assertThrows(IllegalArgumentException.class, () -> new HarnessScanResult(
                    "claude", "Claude Code", null, null, true, true, true,
                    TokenUsageCoverage.COMPLETE, List.of(), true, usage));
            var cacheReadMissing = List.of("cache_read");
            assertThrows(IllegalArgumentException.class, () -> new HarnessScanResult(
                    "claude", "Claude Code", null, null, true, true, true,
                    TokenUsageCoverage.PARTIAL, cacheReadMissing, true, usage));
        }
    }

    @ParameterizedTest
    @EnumSource(OnboardingAspect.class)
    @DisplayName("every aspect has a distinct wire value")
    void aspectsHaveDistinctWireValues(OnboardingAspect aspect) {
        assertEquals(aspect, OnboardingAspect.fromWire(aspect.wireValue()));
        assertEquals(7, Set.of(OnboardingAspect.values()).size());
    }

    @Test
    @DisplayName("exposes the closed-list accessors of consent, documents, and token coverage")
    void shouldExposeClosedListAccessors() {
        assertEquals("stays", ConsentKind.NoBehavior.STAYS.wireValue());
        assertEquals(ConsentKind.NoBehavior.BACK_TO_MODE, ConsentKind.AUTO_RUN.noBehavior());
        assertEquals(ConsentStatus.GRANTED, ConsentStatus.fromWire("granted"));
        assertNull(ConsentStatus.fromWire("nope"));
        assertNull(ConsentStatus.fromWire(null));

        assertEquals("copy", DocumentsMode.COPY.wireValue());
        assertEquals(DocumentsMode.MOVE, DocumentsMode.fromWire("move"));
        assertNull(DocumentsMode.fromWire("nope"));
        assertNull(DocumentsMode.fromWire(""));

        assertEquals(TokenUsageCoverage.COMPLETE, TokenUsageCoverage.fromWire("complete"));
        assertNull(TokenUsageCoverage.fromWire(null));
        assertNull(ConsentKind.fromWire(""));
        assertEquals("onboard.step.plans", OnboardingAspect.PLANS.stepNameKey());
    }
}
