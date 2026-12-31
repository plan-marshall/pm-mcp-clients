/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator.reports;

import static org.junit.jupiter.api.Assertions.assertEquals;

import de.cuioss.test.generator.Generators;
import de.cuioss.test.generator.junit.EnableGeneratorController;
import java.time.Instant;
import java.util.Map;

import de.planmarshall.api.report.ReportFrom;
import de.planmarshall.api.report.ReportItem;
import de.planmarshall.api.report.ReportKind;
import de.planmarshall.operator.tui.Style;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * The role of an ended report's subject when the report carries no parameters: the words after the
 * ended marker decide it, and a subject whose words name no outcome keeps none. The subjects are the
 * rendered contract text the server sends, so they stay literal.
 */
@DisplayName("ReportRoles")
@EnableGeneratorController
class ReportRolesTest {

    private static final String PROJECT = "pm-mcp-clients";

    @ParameterizedTest(name = "[{index}] {0} -> {1}")
    @CsvSource(delimiter = '|', textBlock = """
                        ended: merged (#214)     | DONE
                        ist beendet: abgebrochen | DANGER
                        ended: no change         | NONE
                        failed: timeout          | NONE
                        """)
    @DisplayName("an ended plan without parameters takes the role its subject's outcome words name, and none where they name none")
    void endedRoleFromTheSubjectAlone(String subject, String expectedRole) {
        var expected = "NONE".equals(expectedRole) ? null : Style.Role.valueOf(expectedRole);

        assertEquals(expected, ReportRoles.subjectRole(endedReport(subject)), subject);
    }

    @ParameterizedTest(name = "[{index}] {0} {1} -> {2}")
    @CsvSource(delimiter = '|', textBlock = """
                        kit.updated     | updated  | DONE
                        system.upgraded | upgraded | DONE
                        system.upgraded | failed   | DANGER
                        """)
    @DisplayName("what the runtime updated by itself is done, and an upgrade that failed is a danger")
    void roleOfAnUpdateWithoutAQuestion(String kind, String result, String expectedRole) {
        var report = new ReportItem("rep-" + Generators.letterStrings(4, 8).next(),
                            new ReportFrom(Generators.letterStrings(4, 8).next(), null, null),
                            ReportKind.fromValue(kind), Generators.letterStrings(4, 12).next(),
                            Map.of("result", result), null, Instant.EPOCH, null, null, null, null, null);

        assertEquals(Style.Role.valueOf(expectedRole), ReportRoles.subjectRole(report));
    }

    private static ReportItem endedReport(String subject) {
        return new ReportItem("rep-1", new ReportFrom(PROJECT, null, "plan-1"), ReportKind.PLAN_ENDED,
                            subject, Map.of(), null, Instant.parse("2026-12-09T09:00:00Z"), null, null,
                            null, null, null);
    }
}
