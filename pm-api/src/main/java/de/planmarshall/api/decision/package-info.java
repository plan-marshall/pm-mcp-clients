/*
 * Copyright © 2026-present Oliver Wolff
 *
 * SPDX-License-Identifier: LicenseRef-Proprietary
 *
 * All rights reserved. This file is part of plan-marshall-mcp, which is proprietary software.
 * No right to use, copy, modify or distribute this file is granted; see the LICENSE.md file at
 * the root of this repository.
 */
/**
 * The decisions an operator answers, and the waiver requests a plan raises at a gate.
 * <p>
 * Carries the decision envelope, its parts and votes, the quorum rules, and the closed sets a
 * decision or a waiver names: its scope, its interpretation type, its answer type, its reversible
 * class, and the gate under waiver; and the paths a decision is read and answered at, below its scope.
 */
@NullMarked
package de.planmarshall.api.decision;

import org.jspecify.annotations.NullMarked;
