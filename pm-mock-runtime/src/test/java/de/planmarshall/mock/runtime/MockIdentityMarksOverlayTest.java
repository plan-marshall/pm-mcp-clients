/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.mock.runtime;

import static org.junit.jupiter.api.Assertions.assertEquals;


import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import de.planmarshall.api.identity.IdentityMark;
import de.planmarshall.api.json.JsonTree;

/** The member names are the wire names the {@code pm-api} records read, so they are literal here. */
@DisplayName("A chosen mark on the reads that name the project or epic")
@EnableGeneratorController
class MockIdentityMarksOverlayTest {

    private static final String PROJECT_MARK = "{\"letters\":\"CR\",\"colour\":\"indigo\"}";
    private static final String EPIC_MARK = "{\"letters\":\"RH\",\"colour\":\"tone:1\"}";

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', quoteCharacter = '~', textBlock = """
            a project of the explorer | {"all":[{"project_id":"$p"}]} | {"all":[{"project_id":"$p","mark":$PM}]}
            the places of a needs row | {"project":{"id":"$p"},"epic":{"id":"$e"}} | {"project":{"id":"$p","mark":$PM},"epic":{"id":"$e","mark":$EM}}
            a plan of an epic         | {"plan_id":"x","epic_id":"$e"} | {"plan_id":"x","epic_id":"$e","epic_mark":$EM}
            the origin of a report    | {"from":{"project_id":"$p","epic_id":"$e"}} | {"from":{"project_id":"$p","epic_id":"$e","project_mark":$PM,"epic_mark":$EM}}
            a decision                | {"revision":1,"project":"$p"} | {"revision":1,"project":"$p","project_mark":$PM}
            an epic resource          | {"epic_id":"$e","project_id":"$p"} | {"epic_id":"$e","project_id":"$p","mark":$EM,"project_mark":$PM}
            an epic process           | {"epic_id":"$e","project":"$p"} | {"epic_id":"$e","project":"$p","mark":$EM,"project_mark":$PM}
            an ended epic             | {"id":"$e","kind":"epic","ended_at":"t"} | {"id":"$e","kind":"epic","ended_at":"t","mark":$EM}
            a page of ended work      | {"project_id":"$p","items":[]} | {"project_id":"$p","items":[],"mark":$PM}
            a row of the epic list    | {"epics":[{"id":"$e","project":"$p"}]} | {"epics":[{"id":"$e","project":"$p","mark":$EM,"project_mark":$PM}]}
            a project without a mark  | {"project_id":"$p-other","epic_id":"$e-other"} | {"project_id":"$p-other","epic_id":"$e-other"}
            an opaque payload         | {"revision":1,"project":"$p","evidence":{"project_id":"$p","mark":"own"}} | {"revision":1,"project":"$p","project_mark":$PM,"evidence":{"project_id":"$p","mark":"own"}}
            """)
    @DisplayName("writes it under the member name of that place")
    void writesTheMark(String place, String read, String expected) throws Exception {
        var projectId = "p-" + Generators.letterStrings(4, 10).next();
        var epicId = "e-" + Generators.letterStrings(4, 10).next();
        var marks = new MockIdentityMarks();
        marks.setProject(projectId, new IdentityMark("CR", "indigo", null));
        marks.setEpic(epicId, new IdentityMark("RH", "tone:1", null));

        var overlaid = marks.overlaid(JsonTree.parse(read.replace("$p", projectId).replace("$e", epicId)));

        assertEquals(JsonTree.parse(expected.replace("$PM", PROJECT_MARK).replace("$EM", EPIC_MARK)
                .replace("$p", projectId).replace("$e", epicId)), overlaid, place);
    }
}
