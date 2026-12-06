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
 * Data contracts, enumerations, and events for Machine Onboarding &amp; the Machine's Settings
 * (UC-ONB-1..10): the onboarding's aspects and their sub-workflows, the closed list of consent
 * kinds, the harness scan with its token-usage report and its per-figure detail, the unknown
 * harness's verification stages, the model catalogue, the role assignment, the plan defaults, the
 * automatic run's reasons and its result items, and the machine settings with the revision guard
 * that refuses a change made against an older revision with {@code conflict}.
 */
@NullMarked
package de.planmarshall.api.onboarding;

import org.jspecify.annotations.NullMarked;
