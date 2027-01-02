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
import java.io.BufferedReader;
import java.io.PrintWriter;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import de.planmarshall.mock.StandardScenarios;
import de.planmarshall.operator.dialogue.ChoicePrompt;
import de.planmarshall.operator.dialogue.StateDialogue;
import de.planmarshall.operator.tui.Style;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Where {@code project setup} opens, over the mock's own projects: at the step that is named, or at what the
 * operator chooses to change ({@code doc/design/terminal-client/17-projects.adoc}).
 */
@EnableGeneratorController
@DisplayName("project setup opens where the operator wants to change something")
class ProjectSetupChangeTest {

    private static final String EN = "en_US.UTF-8";
    private static final String DE = "de_DE.UTF-8";
    /** A project that is set up, and one whose setup has not been finished. */
    private static final String READY = "pm-mcp-core";
    private static final String OPEN = "cui-parent";
    private static final String RELEASED = "legacy-portal";

    private static StartTestSupport.Outcome setup(String locale, String typed, String... args) throws Exception {
        var line = new String[args.length + 2];
        line[0] = "project";
        line[1] = "setup";
        System.arraycopy(args, 0, line, 2, args.length);
        return StartTestSupport.runIn(locale, StandardScenarios.PROJECTS_AND_START, typed, line);
    }

    private static String plain(StartTestSupport.Outcome outcome) {
        return TestText.plain(outcome.rendered());
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', textBlock = """
                        own          | [4/10] Own settings
                        kit          | [4/10] Own settings
                        team         | [5/10] Team settings
                        architecture | [6/10] Architecture
                        landing      | [7/10] Landing
                        roles        | [8/10] Roles
                        """)
    @DisplayName("each step the verb names opens that step")
    void stepOpensThatStep(String step, String line) throws Exception {
        var text = plain(setup(EN, "q\n", READY, step));

        assertAll(
                            () -> assertTrue(text.contains(line + " · project " + READY), text),
                            () -> assertFalse(text.contains("Identity"), text));
    }

    @Test
    @DisplayName("the descriptions open behind the discovery of the modules")
    void descriptionsOpenBehindTheDiscovery() throws Exception {
        var text = plain(setup(EN, "q\n", READY, "descriptions"));

        assertTrue(text.contains("[9/10] Descriptions · project " + READY + " · Describe the modules of " + READY + "?"),
                            text);
    }

    @Test
    @DisplayName("the identity of a project that is set up is its name")
    void identityRenames() throws Exception {
        var name = Generators.letterStrings(4, 12).next();

        var outcome = setup(EN, "\n" + name + "\n", READY, "identity");

        var text = plain(outcome);
        assertAll(
                            () -> assertEquals(0, outcome.code(), text),
                            () -> assertTrue(text.contains("✓ " + READY + " is now called " + name), text),
                            () -> assertFalse(text.contains(READY + " is ready"), text));
    }

    @Test
    @DisplayName("a released project is enrolled again from its identity")
    void releasedProjectStartsAtItsIdentity() throws Exception {
        var outcome = setup(EN, "q\n", RELEASED, "identity");

        var text = plain(outcome);
        assertAll(
                            () -> assertEquals(3, outcome.code(), text),
                            () -> assertTrue(text.contains("[2/10] Identity \u00b7 project " + RELEASED), text));
    }

    @Test
    @DisplayName("a step the setup does not stand at is said, and Enter records nothing")
    void anotherStepIsSaidAndNothingIsRecorded() throws Exception {
        var outcome = setup(EN, "\n\n", OPEN, "roles");

        var text = plain(outcome);
        assertAll(
                            () -> assertEquals(3, outcome.code(), text),
                            () -> assertTrue(text.contains("stands at \"The project's name\", not at roles. Nothing was sent."),
                                                text),
                            () -> assertTrue(text.contains("pm-operator project setup " + OPEN), text),
                            () -> assertFalse(text.contains("is ready"), text));
    }

    @Test
    @DisplayName("a word that is no step is refused with the steps there are")
    void unknownStepIsRefused() throws Exception {
        var step = "x" + Generators.letterStrings(4, 9).next();

        var outcome = setup(EN, "", READY, step);

        var text = plain(outcome);
        assertAll(
                            () -> assertEquals(2, outcome.code(), text),
                            () -> assertTrue(text.contains(step + " is no step of the setup. Steps: identity, own, kit, team, "
                                                + "architecture, landing, roles, descriptions"), text));
    }

    @Test
    @DisplayName("CR2-178: a project that is set up asks what to change")
    void setUpProjectAsksWhatToChange() throws Exception {
        var text = plain(setup(EN, "4\nq\n", READY));

        assertAll(
                            () -> assertTrue(text.contains(READY + " · Setup · What do you want to change?"), text),
                            () -> assertTrue(text.contains("1) Go through the whole setup again"), text),
                            () -> assertTrue(text.contains("2) Own settings and kit"), text),
                            () -> assertTrue(text.contains("9) Name of the project"), text),
                            () -> assertTrue(text.contains("[5/10] Team settings · project " + READY), text));
    }

    @ParameterizedTest
    @ValueSource(strings = {"1", "2", "3", "5", "6"})
    @DisplayName("an aspect that is answered returns to the project and ends the setup")
    void answeredAspectEndsTheSetup(String number) throws Exception {
        var outcome = setup(EN, number + "\n\n", READY);

        var text = plain(outcome);
        assertAll(
                            () -> assertEquals(0, outcome.code(), text),
                            () -> assertTrue(text.contains(READY + " is ready"), text));
    }

    @Test
    @DisplayName("leaving the question sends nothing and names the project, in German too")
    void leavingTheQuestionNamesTheProject() throws Exception {
        var outcome = setup(DE, "?\nv\n", READY);

        var text = plain(outcome);
        assertAll(
                            () -> assertEquals(3, outcome.code(), text),
                            () -> assertTrue(text.contains(READY + " · Einrichtung · Was möchtest du ändern?"), text),
                            () -> assertTrue(text.contains("Tippe die Nummer dessen"), text),
                            () -> assertTrue(text.contains("Verlassen: " + READY + " · Einrichtung. Es wurde nichts gesendet"), text));
    }

    @Test
    @DisplayName("CR2-252: leaving a setup names the project")
    void leavingASetupNamesTheProject() throws Exception {
        var text = plain(setup(EN, "q\n", OPEN));

        assertTrue(text.contains("Left [2/10] Identity of " + OPEN), text);
    }

    @ParameterizedTest
    @CsvSource({"project.kit, kit, true", "project.kit, own, true", "project.models, own, true",
                        "project.kit, identity, false", "project.unknown, identity, false"})
    @DisplayName("a setup that stands at the kit opens there for the kit, and for no step that is another")
    void kitIsAStepOfItsOwn(String state, String step, boolean opens) throws Exception {
        var standing = new StateDialogue.Frame(state, "operator_wait", 4, 10, null, Map.of(),
                            List.of(new StateDialogue.Link("set", "submit", true)));
        var source = new StateDialogue.Source() {
            @Override
            public StateDialogue.Frame fetch() {
                return standing;
            }

            @Override
            public StateDialogue.Frame choose(String linkId) {
                throw new AssertionError("nothing is sent");
            }
        };
        var screen = new StringWriter();
        var out = new PrintWriter(screen, true);
        Function<String, ChoicePrompt> prompts = id -> new ChoicePrompt(new BufferedReader(new StringReader("")), out, "en", id);

        var opened = new ProjectSetupChange(source, out, "en", new Style(false, false), READY, false, text -> text)
                            .open(step, prompts, new StateDialogue(source, out, "en", prompts));

        assertAll(
                            () -> assertEquals(opens ? standing : null, opened.frame()),
                            () -> assertEquals(opens, screen.toString().isEmpty(), screen.toString()));
    }

    @Test
    @DisplayName("a link that opens another step than the named one is said, and the setup does not go on")
    void anotherStepThanTheNamedOneIsSaid() throws Exception {
        var ready = new StateDialogue.Frame("project.completed", "completed", 0, 10, null, Map.of(),
                            List.of(new StateDialogue.Link("aspect:finalize", "alt", false)));
        var other = new StateDialogue.Frame("project.team-settings", "operator_wait", 5, 10, null, Map.of(),
                            List.of(new StateDialogue.Link("set", "submit", true)));
        var sent = new ArrayList<String>();
        var source = new StateDialogue.Source() {
            @Override
            public StateDialogue.Frame fetch() {
                return ready;
            }

            @Override
            public StateDialogue.Frame choose(String linkId) {
                sent.add(linkId);
                return other;
            }

            @Override
            public String projectId() {
                return READY;
            }
        };
        var screen = new StringWriter();
        var out = new PrintWriter(screen, true);
        Function<String, ChoicePrompt> prompts = id -> new ChoicePrompt(new BufferedReader(new StringReader("")), out, "en", id);

        var opened = new ProjectSetupChange(source, out, "en", new Style(false, false), READY, false,
                            text -> text.replace("pm-operator ", "here: "))
                            .open("landing", prompts, new StateDialogue(source, out, "en", prompts));

        assertAll(
                            () -> assertEquals(3, opened.exitCode()),
                            () -> assertEquals(List.of("aspect:finalize"), sent),
                            () -> assertTrue(screen.toString().contains("not landing. Nothing was recorded."), screen.toString()),
                            () -> assertTrue(screen.toString().contains("here: project setup " + READY), screen.toString()));
    }

    @Test
    @DisplayName("a rename is reported only once the project says that it is set up again")
    void renameIsNotReportedBeforeItIsConfirmed() throws Exception {
        var ready = new StateDialogue.Frame("project.completed", "completed", 0, 10, null, Map.of(),
                            List.of(new StateDialogue.Link("rename", "alt", false)));
        var other = new StateDialogue.Frame("project.team-settings", "operator_wait", 5, 10, null, Map.of(),
                            List.of(new StateDialogue.Link("set", "submit", true)));
        var name = Generators.letterStrings(4, 12).next();
        var source = new StateDialogue.Source() {
            @Override
            public StateDialogue.Frame fetch() {
                return ready;
            }

            @Override
            public StateDialogue.Frame choose(String linkId) {
                return other;
            }

            @Override
            public StateDialogue.Frame choose(String linkId, Map<String, Object> values) {
                return other;
            }
        };
        var screen = new StringWriter();
        var out = new PrintWriter(screen, true);
        var typed = new BufferedReader(new StringReader(name + "\n"));
        Function<String, ChoicePrompt> prompts = id -> new ChoicePrompt(typed, out, "en", id);

        var opened = new ProjectSetupChange(source, out, "en", new Style(false, false), READY, false, text -> text)
                            .open("identity", prompts, new StateDialogue(source, out, "en", prompts));

        assertAll(
                            () -> assertEquals(3, opened.exitCode()),
                            () -> assertFalse(screen.toString().contains("is now called"), screen.toString()),
                            () -> assertTrue(screen.toString().contains("not identity. Nothing was recorded."), screen.toString()));
    }

    @ParameterizedTest
    @ValueSource(strings = {"3", "xx"})
    @DisplayName("a word that is no step is a wrong line, refused before the operator is checked and the runtime asked")
    void unknownStepIsAWrongLine(String step) throws Exception {
        var outcome = setup(EN, "", READY, step);

        var text = plain(outcome);
        assertAll(
                            () -> assertEquals(2, outcome.code(), text),
                            () -> assertTrue(text.contains("✗ " + step + " is no step of the setup."), text),
                            () -> assertTrue(ChecksItsLine.class.isAssignableFrom(ProjectCommand.SetupCommand.class)));
    }

    @Test
    @DisplayName("the help names what the verb takes: a step's name, and no number")
    void helpNamesTheStepName() throws Exception {
        var text = plain(setup(EN, "", "--help"));

        assertAll(
                            () -> assertTrue(text.contains("Setup step name"), text),
                            () -> assertFalse(text.contains("or number"), text));
    }
}
