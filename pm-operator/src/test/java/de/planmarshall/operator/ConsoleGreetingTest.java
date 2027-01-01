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

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;

import de.planmarshall.mock.StandardScenarios;

/** What the console says before its first prompt ({@code doc/design/terminal-client/04-console.adoc}). */
@EnabledOnOs({OS.MAC, OS.LINUX})
@Timeout(value = 60, unit = TimeUnit.SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
@DisplayName("the greeting of the console")
class ConsoleGreetingTest {

    @Test
    @DisplayName("CR2-308: names the setup that is open and what Enter does with it")
    void namesAnOpenSetup() throws Exception {
        try (var session = ConsoleSession.start(StandardScenarios.PROJECTS_AND_START)) {
            session.run();
            session.awaitPrompt();

            var greeting = TestText.plain(session.virtual().rawOutput());

            assertTrue(greeting.contains(". Enter continues it."), greeting);
            assertTrue(greeting.indexOf("Open: ") < greeting.indexOf(". Enter continues it."), greeting);
        }
    }
}
