/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
package de.planmarshall.relay;

/**
 * The identity a worker relay carries: its generation.
 *
 * @param job        {@code true} for a worker relay
 * @param generation the generation, {@code null} while unknown
 */
record RelayMode(boolean job, String generation) {

    /**
     * @param generation the worker's generation ({@code PM_MCP_JOB_ID})
     * @return a worker relay
     */
    static RelayMode worker(String generation) {
        return new RelayMode(true, generation);
    }
}
