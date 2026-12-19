/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.operator.transcript;

import static org.junit.jupiter.api.Assertions.fail;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Assumptions;

/**
 * The environment requirements of the native terminal integration tests. A silent skip would let
 * the native-image job pass without running the test, so under
 * {@code -Dpm.it.native.required=true} a missing requirement fails instead of skipping.
 */
final class NativeRequirements {

    private static final String SCRIPT = "/usr/bin/script";

    private NativeRequirements() {
    }

    /** Requires the PTY driver used by the dialogue tests. */
    static void requireScript() {
        if (Files.isExecutable(Path.of(SCRIPT))) {
            return;
        }
        if (Boolean.getBoolean("pm.it.native.required")) {
            fail(SCRIPT + " is required when -Dpm.it.native.required=true");
        }
        Assumptions.assumeTrue(false, SCRIPT + " is not available");
    }
}
