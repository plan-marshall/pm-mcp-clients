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

import de.cuioss.tools.logging.LogRecord;
import de.cuioss.tools.logging.LogRecordModel;

import lombok.experimental.UtilityClass;

/**
 * The log messages of the test support of {@code pm-operator}. The module's production code logs
 * nothing; the {@code ERROR} messages use the identifiers 200 to 299 of the CUI logging standard.
 */
@UtilityClass
final class OperatorTestLogMessages {

    /** The {@code ERROR} messages. */
    @UtilityClass
    static final class ERROR {

        /** Logged when a thread that no running test started ends with an exception. */
        static final LogRecord THREAD_FAILED = LogRecordModel.builder()
                            .template("The thread %s ended with an exception and belongs to no running test")
                            .prefix("OPERATOR_TEST")
                            .identifier(200)
                            .build();
    }
}
